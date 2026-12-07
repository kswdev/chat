package net.study.videocall.adapter.in.websocket.signal.message;

import net.study.videocall.domain.model.SignalType;

/** @deprecated broadcast wire type(MEDIA_STATE) 전용. LiveKit SFU 전환 후 제거 대상 */
@Deprecated
public record BroadcastSignalCommand(SignalType type, String payload) implements SignalCommand {
}
