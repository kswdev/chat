package net.study.videocall.application.port.in;

import net.study.videocall.domain.model.Peer;
import net.study.videocall.domain.model.SignalType;
import reactor.core.publisher.Mono;

public interface RelaySignalUseCase {
    Mono<Void> relay(String roomId, Peer sender, SignalType type, String payload);

    Mono<Void> relayTo(String roomId, Peer sender, Long to, SignalType type, String payload);
}
