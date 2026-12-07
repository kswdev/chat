import { useEffect, useRef } from 'react';
import { useVideoCall } from '../../contexts/VideoCallContext';

function RemoteVideoTile({ peerId, stream }: { peerId: number; stream: MediaStream }) {
  const videoRef = useRef<HTMLVideoElement | null>(null);

  useEffect(() => {
    if (videoRef.current) {
      videoRef.current.srcObject = stream;
    }
  }, [stream]);

  return (
    <video
      key={peerId}
      ref={videoRef}
      autoPlay
      playsInline
      className="max-w-full max-h-full rounded-lg bg-black"
    />
  );
}

export default function CallView() {
  const { callStatus, localStream, remoteStreams, micEnabled, cameraEnabled, leaveCall, toggleMic, toggleCamera } =
    useVideoCall();

  const localVideoRef = useRef<HTMLVideoElement | null>(null);

  useEffect(() => {
    if (localVideoRef.current) {
      localVideoRef.current.srcObject = localStream;
    }
  }, [localStream]);

  const statusLabel = {
    idle: '',
    connecting: '연결 중...',
    connected: '연결됨',
    error: '연결 오류',
  }[callStatus];

  const peers = Object.entries(remoteStreams).map(([peerId, stream]) => ({
    peerId: Number(peerId),
    stream,
  }));

  return (
    <div className="fixed inset-0 z-40 bg-gray-950 flex flex-col">
      {/* 상태 표시 */}
      <div className="px-6 py-3 text-sm text-gray-400">{statusLabel}</div>

      {/* 비디오 영역 */}
      <div className="flex-1 relative flex flex-wrap items-center justify-center gap-3 bg-black p-3">
        {peers.length === 0 ? (
          <p className="text-gray-500 text-sm">다른 참가자를 기다리는 중...</p>
        ) : (
          peers.map(({ peerId, stream }) => (
            <div key={peerId} className="flex-1 min-w-[240px] h-full flex items-center justify-center">
              <RemoteVideoTile peerId={peerId} stream={stream} />
            </div>
          ))
        )}
        <video
          ref={localVideoRef}
          autoPlay
          playsInline
          muted
          className="absolute bottom-6 right-6 w-48 rounded-lg shadow-xl border border-gray-700"
        />
      </div>

      {/* 컨트롤 바 */}
      <div className="px-6 py-4 flex items-center justify-center gap-4 border-t border-gray-800">
        <button
          onClick={toggleMic}
          className={`px-4 py-2 rounded-full text-sm font-medium transition-colors ${
            micEnabled ? 'bg-gray-700 text-white hover:bg-gray-600' : 'bg-red-600 text-white hover:bg-red-700'
          }`}
        >
          {micEnabled ? '마이크 끄기' : '마이크 켜기'}
        </button>
        <button
          onClick={toggleCamera}
          className={`px-4 py-2 rounded-full text-sm font-medium transition-colors ${
            cameraEnabled ? 'bg-gray-700 text-white hover:bg-gray-600' : 'bg-red-600 text-white hover:bg-red-700'
          }`}
        >
          {cameraEnabled ? '카메라 끄기' : '카메라 켜기'}
        </button>
        <button
          onClick={leaveCall}
          className="px-4 py-2 rounded-full text-sm font-medium bg-red-600 hover:bg-red-700 text-white transition-colors"
        >
          나가기
        </button>
      </div>
    </div>
  );
}
