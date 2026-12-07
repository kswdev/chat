package net.study.videocall.adapter.out.livekit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class LiveKitPropertiesTest {

    @Autowired LiveKitProperties liveKitProperties;

    @Test
    void livekit_properties_test() {
        assertThat(liveKitProperties.url()).isEqualTo("ws://localhost:7880");
        assertThat(liveKitProperties.apiKey()).isEqualTo("devkey");
        assertThat(liveKitProperties.apiSecret()).isEqualTo("secret");
        assertThat(liveKitProperties.tokenTtl()).isEqualTo(Duration.ofHours(1L));
    }
}