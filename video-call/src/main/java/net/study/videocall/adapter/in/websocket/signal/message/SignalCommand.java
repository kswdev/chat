package net.study.videocall.adapter.in.websocket.signal.message;

/** @deprecated 두 구현체(DirectSignalCommand/BroadcastSignalCommand) 모두 deprecated되어 전체가 제거 대상 */
@Deprecated
public sealed interface SignalCommand permits DirectSignalCommand, BroadcastSignalCommand {

}
