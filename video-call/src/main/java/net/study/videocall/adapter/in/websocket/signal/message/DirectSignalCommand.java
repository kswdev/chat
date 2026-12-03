package net.study.videocall.adapter.in.websocket.signal.message;

import net.study.videocall.domain.model.SignalType;

/** @deprecated direct(1:1) wire type(OFFER/ANSWER/CANDIDATE) 전용. LiveKit SFU 전환 후 제거 대상 */
@Deprecated
public record DirectSignalCommand(SignalType type, Long to, String payload) implements SignalCommand {
}
