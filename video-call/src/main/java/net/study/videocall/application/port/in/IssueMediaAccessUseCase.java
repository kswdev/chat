package net.study.videocall.application.port.in;

import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import reactor.core.publisher.Mono;

public interface IssueMediaAccessUseCase {
    Mono<MediaAccess> issue(String roomId, Peer peer);
}
