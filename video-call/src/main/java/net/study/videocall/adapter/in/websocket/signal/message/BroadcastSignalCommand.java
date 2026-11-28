package net.study.videocall.adapter.in.websocket.signal.message;

import net.study.videocall.domain.model.SignalType;

public record BroadcastSignalCommand(SignalType type, String payload) implements SignalCommand {
}
