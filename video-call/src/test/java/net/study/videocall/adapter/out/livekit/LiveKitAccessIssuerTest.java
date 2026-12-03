package net.study.videocall.adapter.out.livekit;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.SignatureVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class LiveKitAccessIssuerTest {
    private static final String URL = "ws://localhost:7880";
    private static final String API_KEY = "devkey";
    private static final String API_SECRET = "secret";
    private static final Duration TTL = Duration.ofHours(1);
    private static final String ROOM_ID = "room-1";

    private final LiveKitAccessIssuer issuer = new LiveKitAccessIssuer(
            new LiveKitProperties(URL, API_KEY, API_SECRET, TTL));

    private final Peer peer = Peer.create(1L, "alice");

    @DisplayName("설정한 LiveKit 주소를 돌려준다.")
    @Test
    void when_issue_then_returns_configured_server_url() {
        MediaAccess access = issue(ROOM_ID, peer);

        assertThat(access.serverUrl()).isEqualTo(URL);
    }

    @DisplayName("토큰은 비밀 키로 서명되어 있다.")
    @Test
    void when_issue_then_token_is_signed_with_api_secret() {
        String token = issue(ROOM_ID, peer).token();

        assertThat(verify(token, API_SECRET).getIssuer()).isEqualTo(API_KEY);
        assertThatThrownBy(() -> verify(token, "other-secret"))
                .isInstanceOf(SignatureVerificationException.class);
    }

    @DisplayName("토큰의 참여자 id는 userId다.")
    @Test
    void when_issue_then_identity_is_user_id() {
        DecodedJWT decoded = verify(issue(ROOM_ID, peer).token(), API_SECRET);

        assertThat(decoded.getSubject()).isEqualTo("1");
    }

    @DisplayName("토큰은 그 방에만 들어갈 수 있다.")
    @Test
    void when_issue_then_token_grants_join_only_to_room() {
        DecodedJWT decoded = verify(issue(ROOM_ID, peer).token(), API_SECRET);

        Map<String, Object> video = decoded.getClaim("video").asMap();
        assertThat(video)
                .containsEntry("room", ROOM_ID)
                .containsEntry("roomJoin", true);
    }

    @DisplayName("토큰은 설정한 시간 뒤에 만료된다.")
    @Test
    void when_issue_then_token_expires_after_ttl() {
        Instant issuedAt = Instant.now();

        DecodedJWT decoded = verify(issue(ROOM_ID, peer).token(), API_SECRET);

        assertThat(decoded.getExpiresAt().toInstant())
                .isCloseTo(issuedAt.plus(TTL), within(5, ChronoUnit.SECONDS));
    }

    private MediaAccess issue(String roomId, Peer peer) {
        return issuer.issue(roomId, peer).block();
    }

    private DecodedJWT verify(String token, String secret) {
        return JWT.require(Algorithm.HMAC256(secret))
                .build()
                .verify(token);
    }
}