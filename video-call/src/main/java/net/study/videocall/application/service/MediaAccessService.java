package net.study.videocall.application.service;

import lombok.RequiredArgsConstructor;
import net.study.videocall.application.port.in.IssueMediaAccessUseCase;
import net.study.videocall.application.port.out.MediaAccessIssuer;
import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class MediaAccessService implements IssueMediaAccessUseCase {

    private final MediaAccessIssuer mediaAccessIssuer;

    @Override
    public Mono<MediaAccess> issue(String roomId, Peer peer) {
        return mediaAccessIssuer.issue(roomId, peer);
    }
}
