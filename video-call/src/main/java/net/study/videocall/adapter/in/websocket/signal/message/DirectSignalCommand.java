package net.study.videocall.adapter.in.websocket.signal.message;

import net.study.videocall.domain.model.SignalType;

public record DirectSignalCommand(SignalType type, Long to, String payload) implements SignalCommand {
}
