package net.study.videocall.adapter.in.websocket.signal;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.study.videocall.adapter.in.websocket.signal.message.BroadcastSignalCommand;
import net.study.videocall.adapter.in.websocket.signal.message.DirectSignalCommand;
import net.study.videocall.adapter.in.websocket.signal.util.codec;
import net.study.videocall.application.port.in.RelaySignalUseCase;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.function.Consumer;

@Component
@Slf4j
@RequiredArgsConstructor
public class SignalMessageHandler {

    private final codec codec;
    private final RelaySignalUseCase relaySignal;

    public Mono<Void> handle(SignalWebSocketHandler.Context context, String text, Consumer<String> reply) {
        return Mono.fromCallable(() -> codec.fromJson(text))
                .flatMap(message -> switch (message) {
                    case DirectSignalCommand direct -> relaySignal.relayTo(
                            context.roomId(), context.peer(), direct.to(), direct.type(), direct.payload());
                    case BroadcastSignalCommand broadcast -> relaySignal.relay(
                            context.roomId(), context.peer(), broadcast.type(), broadcast.payload());
                })
                .onErrorResume(error -> {
                    log.info(error.getMessage());
                    reply.accept(error.getMessage());
                    return Mono.empty();
                });
    }
}