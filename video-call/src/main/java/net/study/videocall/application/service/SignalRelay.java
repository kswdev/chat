package net.study.videocall.application.service;

import lombok.RequiredArgsConstructor;
import net.study.videocall.application.port.in.RelaySignalUseCase;
import net.study.videocall.application.port.out.LoadRoom;
import net.study.videocall.application.port.out.PeerConnections;
import net.study.videocall.domain.model.Peer;
import net.study.videocall.domain.model.Signal;
import net.study.videocall.domain.model.SignalType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class SignalRelay implements RelaySignalUseCase {

    private final LoadRoom loadRoom;
    private final PeerConnections peerConnections;

    @Override
    public Mono<Void> relay(String roomId, Peer sender, SignalType type, String payload) {
        return loadRoom.loadById(roomId)
                .flatMapMany(room -> Flux.fromIterable(room.otherThan(sender)))
                .flatMap(other -> peerConnections.send(other.getId(), new Signal(sender.getId(), type, payload)))
                .then();
    }

    @Override
    public Mono<Void> relayTo(String roomId, Peer sender, Long to, SignalType type, String payload) {
        return loadRoom.loadById(roomId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("방이 없습니다. : " + roomId)))
                .flatMap(room -> {
                    if (!room.isJoined(sender))
                        return Mono.error(new IllegalArgumentException("방 참여자가 아닙니다. : " + sender.getId()));
                    if (sender.getId().equals(to))
                        return Mono.error(new IllegalArgumentException("자기 자신에게 보낼 수 없습니다."));

                    return Mono.justOrEmpty(room.getPeer(to))
                            .switchIfEmpty(Mono.error(new IllegalArgumentException("대상이 방에 없습니다. : " + to)))
                            .flatMap(peer -> peerConnections.send(peer.getId(), new Signal(sender.getId(), type, payload)));
                });
    }
}
