package net.study.videocall.application.port.in;

import net.study.videocall.domain.model.Peer;
import net.study.videocall.domain.model.SignalType;
import reactor.core.publisher.Mono;

/** @deprecated 클라이언트→서버 커스텀 시그널링 경로 전체(OFFER/ANSWER/CANDIDATE/MEDIA_STATE)가 LiveKit로 대체되어 제거 대상 */
@Deprecated
public interface RelaySignalUseCase {

    @Deprecated
    Mono<Void> relay(String roomId, Peer sender, SignalType type, String payload);

    @Deprecated
    Mono<Void> relayTo(String roomId, Peer sender, Long to, SignalType type, String payload);
}
