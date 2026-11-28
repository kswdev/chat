import React, {
  createContext,
  useContext,
  useRef,
  useState,
  useCallback,
  useEffect,
} from 'react';
import * as videoCallApi from '../api/videoCallApi';
import type { RoomSummary, Signal, SignalCommand, SignalType } from '../types';

const WS_BASE_URL = 'ws://192.168.0.5:8080/ws/v1/video-call';
const ICE_SERVERS: RTCConfiguration = {
  iceServers: [{ urls: 'stun:stun.l.google.com:19302' }],
};

type CallStatus = 'idle' | 'connecting' | 'connected' | 'error';

interface ActiveCall {
  roomId: string;
}

interface VideoCallContextValue {
  rooms: RoomSummary[];
  isLobbyOpen: boolean;
  activeCall: ActiveCall | null;
  callStatus: CallStatus;
  localStream: MediaStream | null;
  /** peerId별 원격 스트림 — 참가자 수만큼 존재 */
  remoteStreams: Record<number, MediaStream>;
  micEnabled: boolean;
  cameraEnabled: boolean;
  openLobby: () => void;
  closeLobby: () => void;
  refreshRooms: () => Promise<void>;
  createRoom: (name: string) => Promise<void>;
  joinRoom: (roomId: string) => Promise<void>;
  leaveCall: () => void;
  toggleMic: () => void;
  toggleCamera: () => void;
}

const VideoCallContext = createContext<VideoCallContextValue | null>(null);

export function VideoCallProvider({ children }: { children: React.ReactNode }) {
  const [rooms, setRooms] = useState<RoomSummary[]>([]);
  const [isLobbyOpen, setIsLobbyOpen] = useState(false);
  const [activeCall, setActiveCall] = useState<ActiveCall | null>(null);
  const [callStatus, setCallStatus] = useState<CallStatus>('idle');
  const [localStream, setLocalStream] = useState<MediaStream | null>(null);
  const [remoteStreams, setRemoteStreams] = useState<Record<number, MediaStream>>({});
  const [micEnabled, setMicEnabled] = useState(true);
  const [cameraEnabled, setCameraEnabled] = useState(true);

  const wsRef = useRef<WebSocket | null>(null);
  const localStreamRef = useRef<MediaStream | null>(null);
  /** peerId별 RTCPeerConnection — 참가자마다 별도 연결(풀메시) */
  const peerConnectionsRef = useRef<Map<number, RTCPeerConnection>>(new Map());
  const pendingCandidatesRef = useRef<Map<number, RTCIceCandidateInit[]>>(new Map());
  const remoteDescSetRef = useRef<Map<number, boolean>>(new Map());

  const refreshRooms = useCallback(async () => {
    try {
      const list = await videoCallApi.listRooms();
      setRooms(list);
    } catch (e) {
      console.error('[VideoCall] 방 목록 조회 실패', e);
    }
  }, []);

  const openLobby = useCallback(() => {
    setIsLobbyOpen(true);
    refreshRooms();
  }, [refreshRooms]);

  const closeLobby = useCallback(() => setIsLobbyOpen(false), []);

  const sendSignal = useCallback((type: SignalType, payload: unknown, to?: number) => {
    if (wsRef.current?.readyState === WebSocket.OPEN) {
      const command: SignalCommand = to === undefined ? { type, payload } : { type, to, payload };
      wsRef.current.send(JSON.stringify(command));
    }
  }, []);

  const removePeerConnection = useCallback((peerId: number) => {
    peerConnectionsRef.current.get(peerId)?.close();
    peerConnectionsRef.current.delete(peerId);
    pendingCandidatesRef.current.delete(peerId);
    remoteDescSetRef.current.delete(peerId);
    setRemoteStreams((prev) => {
      if (!(peerId in prev)) return prev;
      const next = { ...prev };
      delete next[peerId];
      return next;
    });
  }, []);

  const getOrCreatePeerConnection = useCallback(
    (peerId: number) => {
      const existing = peerConnectionsRef.current.get(peerId);
      if (existing) return existing;

      const pc = new RTCPeerConnection(ICE_SERVERS);
      peerConnectionsRef.current.set(peerId, pc);
      pendingCandidatesRef.current.set(peerId, []);
      remoteDescSetRef.current.set(peerId, false);

      localStreamRef.current
        ?.getTracks()
        .forEach((track) => pc.addTrack(track, localStreamRef.current!));

      const remote = new MediaStream();
      setRemoteStreams((prev) => ({ ...prev, [peerId]: remote }));
      pc.ontrack = (event) => {
        event.streams[0]?.getTracks().forEach((track) => remote.addTrack(track));
      };

      pc.onicecandidate = (event) => {
        if (event.candidate) {
          sendSignal('CANDIDATE', event.candidate.toJSON(), peerId);
        }
      };

      pc.onconnectionstatechange = () => {
        if (['failed', 'disconnected', 'closed'].includes(pc.connectionState)) {
          removePeerConnection(peerId);
        }
      };

      return pc;
    },
    [sendSignal, removePeerConnection],
  );

  const flushPendingCandidates = useCallback(async (peerId: number, pc: RTCPeerConnection) => {
    const queued = pendingCandidatesRef.current.get(peerId) ?? [];
    pendingCandidatesRef.current.set(peerId, []);
    for (const candidate of queued) {
      await pc.addIceCandidate(candidate);
    }
  }, []);

  const sendOfferTo = useCallback(
    async (peerId: number) => {
      const pc = getOrCreatePeerConnection(peerId);
      try {
        const offer = await pc.createOffer();
        await pc.setLocalDescription(offer);
        sendSignal('OFFER', offer, peerId);
      } catch (e) {
        console.error('[VideoCall] offer 생성 실패', e);
      }
    },
    [getOrCreatePeerConnection, sendSignal],
  );

  const handleSignal = useCallback(
    async (signal: Signal) => {
      const peerId = signal.senderId;
      switch (signal.type) {
        case 'PEER_JOINED': {
          // 방에 먼저 있던 참가자 — 내가 이 상대에게 offer를 보낸다
          await sendOfferTo(peerId);
          break;
        }
        case 'OFFER': {
          const pc = getOrCreatePeerConnection(peerId);
          await pc.setRemoteDescription(
            new RTCSessionDescription(signal.payload as RTCSessionDescriptionInit),
          );
          remoteDescSetRef.current.set(peerId, true);
          await flushPendingCandidates(peerId, pc);
          const answer = await pc.createAnswer();
          await pc.setLocalDescription(answer);
          sendSignal('ANSWER', answer, peerId);
          break;
        }
        case 'ANSWER': {
          const pc = peerConnectionsRef.current.get(peerId);
          if (!pc) break;
          await pc.setRemoteDescription(
            new RTCSessionDescription(signal.payload as RTCSessionDescriptionInit),
          );
          remoteDescSetRef.current.set(peerId, true);
          await flushPendingCandidates(peerId, pc);
          break;
        }
        case 'CANDIDATE': {
          const pc = peerConnectionsRef.current.get(peerId);
          if (!pc) break;
          const candidate = signal.payload as RTCIceCandidateInit;
          if (remoteDescSetRef.current.get(peerId)) {
            await pc.addIceCandidate(candidate);
          } else {
            const queue = pendingCandidatesRef.current.get(peerId) ?? [];
            queue.push(candidate);
            pendingCandidatesRef.current.set(peerId, queue);
          }
          break;
        }
        case 'PEER_LEFT':
          removePeerConnection(peerId);
          break;
        case 'MEDIA_STATE':
          // 상대방 mute/카메라 상태 표시는 추후 확장
          break;
      }
    },
    [flushPendingCandidates, getOrCreatePeerConnection, removePeerConnection, sendOfferTo, sendSignal],
  );

  const connectCall = useCallback(
    async (roomId: string) => {
      setCallStatus('connecting');
      peerConnectionsRef.current.forEach((pc) => pc.close());
      peerConnectionsRef.current.clear();
      pendingCandidatesRef.current.clear();
      remoteDescSetRef.current.clear();
      setRemoteStreams({});

      const stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
      localStreamRef.current = stream;
      setLocalStream(stream);

      const token = sessionStorage.getItem('token') ?? '';
      const ws = new WebSocket(`${WS_BASE_URL}/${roomId}?token=${encodeURIComponent(token)}`);
      wsRef.current = ws;

      ws.onopen = () => setCallStatus('connected');

      ws.onmessage = (event: MessageEvent) => {
        try {
          const signal = JSON.parse(event.data as string) as Signal;
          handleSignal(signal);
        } catch (e) {
          console.error('[VideoCall] 시그널 파싱 실패', e);
        }
      };

      ws.onerror = () => setCallStatus('error');
    },
    [handleSignal],
  );

  const createRoom = useCallback(
    async (name: string) => {
      const roomId = await videoCallApi.createRoom(name);
      setActiveCall({ roomId });
      setIsLobbyOpen(false);
      await connectCall(roomId);
    },
    [connectCall],
  );

  const joinRoom = useCallback(
    async (roomId: string) => {
      setActiveCall({ roomId });
      setIsLobbyOpen(false);
      await connectCall(roomId);
    },
    [connectCall],
  );

  const leaveCall = useCallback(() => {
    wsRef.current?.close();
    wsRef.current = null;
    peerConnectionsRef.current.forEach((pc) => pc.close());
    peerConnectionsRef.current.clear();
    pendingCandidatesRef.current.clear();
    remoteDescSetRef.current.clear();
    localStreamRef.current?.getTracks().forEach((track) => track.stop());
    localStreamRef.current = null;
    setLocalStream(null);
    setRemoteStreams({});
    setActiveCall(null);
    setCallStatus('idle');
    setMicEnabled(true);
    setCameraEnabled(true);
    refreshRooms();
  }, [refreshRooms]);

  const toggleMic = useCallback(() => {
    if (!localStream) return;
    localStream.getAudioTracks().forEach((track) => (track.enabled = !track.enabled));
    setMicEnabled((prev) => !prev);
  }, [localStream]);

  const toggleCamera = useCallback(() => {
    if (!localStream) return;
    localStream.getVideoTracks().forEach((track) => (track.enabled = !track.enabled));
    setCameraEnabled((prev) => !prev);
  }, [localStream]);

  // 언마운트 시 정리
  useEffect(() => {
    return () => {
      wsRef.current?.close();
      peerConnectionsRef.current.forEach((pc) => pc.close());
    };
  }, []);

  return (
    <VideoCallContext.Provider
      value={{
        rooms,
        isLobbyOpen,
        activeCall,
        callStatus,
        localStream,
        remoteStreams,
        micEnabled,
        cameraEnabled,
        openLobby,
        closeLobby,
        refreshRooms,
        createRoom,
        joinRoom,
        leaveCall,
        toggleMic,
        toggleCamera,
      }}
    >
      {children}
    </VideoCallContext.Provider>
  );
}

export function useVideoCall() {
  const ctx = useContext(VideoCallContext);
  if (!ctx) throw new Error('useVideoCall must be used within VideoCallProvider');
  return ctx;
}
