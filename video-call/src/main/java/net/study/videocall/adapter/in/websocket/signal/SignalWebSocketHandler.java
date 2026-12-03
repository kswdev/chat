package net.study.videocall.adapter.in.websocket.signal;

import lombok.RequiredArgsConstructor;
import net.study.videocall.adapter.in.security.PeerIdentityResolver;
import net.study.videocall.adapter.out.websocket.SignalOutbox;
import net.study.videocall.application.port.in.EnterRoomUseCase;
import net.study.videocall.application.port.in.IssueMediaAccessUseCase;
import net.study.videocall.application.port.in.QuitRoomUseCase;
import net.study.videocall.application.port.out.PeerConnections;
import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import net.study.videocall.domain.model.Room;
import net.study.videocall.domain.model.Signal;
import net.study.videocall.domain.model.SignalType;
import net.study.videocall.util.JsonUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.function.Consumer;

@Component
@RequiredArgsConstructor
public class SignalWebSocketHandler implements WebSocketHandler {

    private static final String PATH_PREFIX = "/ws/v1/video-call/";

    private final PeerIdentityResolver peerIdentityResolver;
private final SignalMessageHandler messageHandler;
    private final EnterRoomUseCase enterRoom;
    private final QuitRoomUseCase quitRoom;
    private final IssueMediaAccessUseCase issueMediaAccess;
    private final PeerConnections peerConnections;
    private final JsonUtil jsonUtil;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        return Mono.fromCallable(() -> resolve(session))
                .flatMap(context -> run(session, context));
    }

    private Context resolve(WebSocketSession session) {
        String roomId = extractRoomId(session.getHandshakeInfo().getUri());
        Peer peer = peerIdentityResolver.resolve(session.getHandshakeInfo().getHeaders());
        return new Context(roomId, peer);
    }

    private Mono<Void> run(WebSocketSession session, Context context) {
        SignalOutbox outbox = new SignalOutbox();

        Flux<WebSocketMessage> output = outbox.outbound().map(session::textMessage);

        // receive()/doFinally는 연결 종료 감지(퇴장 처리) 용도로 계속 필요 — 아래 한 줄만 deprecated: LiveKit 전환 후 클라이언트→서버 커스텀 시그널링 미사용
        Mono<Void> input = session.receive()
                .map(WebSocketMessage::getPayloadAsText)
                // .flatMap(command -> messageHandler.handle(context, command, outbox::send))
                .doFinally(signal -> {
                    outbox.close();
                    leave(context).subscribe();
                })
                .then();

        return join(context, outbox::send)
                .then(session.send(output).and(input));
    }

    Mono<Void> join(Context context, Consumer<String> sink) {
        return peerConnections.register(context.peer().getId(), sink)
                .then(enterRoom.enter(context.roomId(), context.peer())
                        .doOnNext(room -> notifyExistingPeers(context.peer(), room, sink))
                        .flatMap(room -> issueMediaAccess.issue(context.roomId(), context.peer()))
                        .doOnNext(mediaAccess -> notifyMediaAccess(context.peer(), mediaAccess, sink))
                        .onErrorResume(e -> peerConnections.remove(context.peer().getId())
                                .then(Mono.error(e))
                        )
                )
                .then();
    }

    private void notifyExistingPeers(Peer self, Room room, Consumer<String> sink) {
        room.otherThan(self).forEach(other ->
                jsonUtil.toJson(new Signal(other.getId(), SignalType.PEER_JOINED, null)).ifPresent(sink));
    }

    Mono<Void> leave(Context context) {
        return peerConnections.remove(context.peer().getId())
                .then(quitRoom.quit(context.roomId(), context.peer()))
                .flatMap(room -> notifyRemainingPeers(context.peer(), room))
                .onErrorResume(e -> Mono.empty())
                .then();
    }

    private Mono<Void> notifyRemainingPeers(Peer self, Room room) {
        return Flux.fromIterable(room.otherThan(self))
                .flatMap(peer -> peerConnections.send(peer.getId(), new Signal(self.getId(), SignalType.PEER_LEFT, null)))
                .then();
    }

    private void notifyMediaAccess(Peer self, MediaAccess mediaAccess, Consumer<String> sink) {
        jsonUtil.toJson(mediaAccess)
                .flatMap(payload -> jsonUtil.toJson(new Signal(self.getId(), SignalType.MEDIA_ACCESS, payload)))
                .ifPresent(sink);
    }

    static String extractRoomId(URI uri) {
        String path = uri.getPath();
        if (!path.startsWith(PATH_PREFIX)) {
            throw new IllegalArgumentException("roomId가 URI에 없습니다: " + uri);
        }

        String roomId = path.substring(PATH_PREFIX.length());
        if (roomId.endsWith("/")) {
            roomId = roomId.substring(0, roomId.length() - 1);
        }
        if (roomId.isBlank()) {
            throw new IllegalArgumentException("roomId가 URI에 없습니다: " + uri);
        }

        return roomId;
    }

    record Context(String roomId, Peer peer) {}
}
