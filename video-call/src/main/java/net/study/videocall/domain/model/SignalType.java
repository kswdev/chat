package net.study.videocall.domain.model;

public enum SignalType {
    /** @deprecated LiveKit SFU 전환 후 클라이언트가 LiveKit 서버와 직접 협상하므로 relayTo 전용 경로가 불필요해짐 */
    @Deprecated
    OFFER,
    /** @deprecated LiveKit SFU 전환 후 클라이언트가 LiveKit 서버와 직접 협상하므로 relayTo 전용 경로가 불필요해짐 */
    @Deprecated
    ANSWER,
    /** @deprecated LiveKit SFU 전환 후 클라이언트가 LiveKit 서버와 직접 협상하므로 relayTo 전용 경로가 불필요해짐 */
    @Deprecated
    CANDIDATE,
    /** @deprecated LiveKit이 트랙 mute/publish 변경을 자체 프로토콜로 모든 참가자에게 네이티브 브로드캐스트함 */
    @Deprecated
    MEDIA_STATE,
    MEDIA_ACCESS, PEER_JOINED, PEER_LEFT
}
