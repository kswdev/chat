package net.study.videocall.application.port.out;

import net.study.videocall.domain.model.MediaAccess;
import net.study.videocall.domain.model.Peer;

public interface MediaAccessIssuer {
    MediaAccess issue(String roomId, Peer peer);
}
