package net.study.videocall.adapter.in.websocket.signal.message;

public sealed interface SignalCommand permits DirectSignalCommand, BroadcastSignalCommand {

}
