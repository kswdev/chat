package net.study.videocall.application.service;

import net.study.videocall.application.port.out.MediaAccessIssuer;
import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class MediaAccessServiceTest {

    @InjectMocks
    private MediaAccessService service;

    @Mock
    private MediaAccessIssuer mediaAccessIssuer;

    private final Peer peer = Peer.create(1L, "alice");
    private final String roomId = "room-1";

    @DisplayName("MediaAccessIssuer에 위임하고 발급된 토큰을 그대로 반환한다.")
    @Test
    void when_issue_then_delegates_to_media_access_issuer_and_returns_result() {
        MediaAccess mediaAccess = new MediaAccess("ws://localhost:7880", "jwt-token");
        given(mediaAccessIssuer.issue(roomId, peer)).willReturn(Mono.just(mediaAccess));

        Mono<MediaAccess> result = service.issue(roomId, peer);

        StepVerifier.create(result)
                .expectNext(mediaAccess)
                .verifyComplete();

        then(mediaAccessIssuer).should().issue(eq(roomId), eq(peer));
    }

    @DisplayName("MediaAccessIssuer가 에러를 내면 그대로 전파한다.")
    @Test
    void when_media_access_issuer_errors_then_propagates() {
        RuntimeException error = new RuntimeException("livekit 토큰 발급 실패");
        given(mediaAccessIssuer.issue(roomId, peer)).willReturn(Mono.error(error));

        Mono<MediaAccess> result = service.issue(roomId, peer);

        StepVerifier.create(result)
                .expectErrorMatches(e -> e == error)
                .verify();
    }
}
