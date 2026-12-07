package net.study.videocall.adapter.out.livekit;

import io.livekit.server.AccessToken;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;
import lombok.RequiredArgsConstructor;
import net.study.videocall.application.port.out.MediaAccessIssuer;
import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class LiveKitAccessIssuer implements MediaAccessIssuer {

    private final LiveKitProperties properties;

    @Override
    public Mono<MediaAccess> issue(String roomId, Peer peer) {
        return Mono.fromCallable(() -> {
            AccessToken token = new AccessToken(properties.apiKey(), properties.apiSecret());
            token.setIdentity(String.valueOf(peer.getId()));
            token.setName(peer.getName());
            token.addGrants(new RoomJoin(true), new RoomName(roomId));
            token.setTtl(properties.tokenTtl().toMillis());

            return new MediaAccess(properties.url(), token.toJwt());
        });
    }
}