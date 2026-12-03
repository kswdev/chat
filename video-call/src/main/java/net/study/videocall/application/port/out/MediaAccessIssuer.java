package net.study.videocall.application.port.out;

import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import reactor.core.publisher.Mono;

public interface MediaAccessIssuer {
    Mono<MediaAccess> issue(String roomId, Peer peer);
}
