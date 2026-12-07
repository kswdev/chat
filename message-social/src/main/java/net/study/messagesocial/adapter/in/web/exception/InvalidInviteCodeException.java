package net.study.messagesocial.adapter.in.web.exception;

import net.study.messagesocial.adapter.in.web.dto.error.ErrorCode;

public class InvalidInviteCodeException extends FriendException {

    public InvalidInviteCodeException(ErrorCode errorCode) {
        super(errorCode);
    }
}
