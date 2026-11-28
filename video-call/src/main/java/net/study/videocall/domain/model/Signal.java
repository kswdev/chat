package net.study.videocall.domain.model;

import com.fasterxml.jackson.annotation.JsonRawValue;

public record Signal(
        Long senderId,
        SignalType type,
        @JsonRawValue String payload) {
}
