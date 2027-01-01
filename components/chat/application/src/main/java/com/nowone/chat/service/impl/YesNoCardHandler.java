package com.nowone.chat.service.impl;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.service.ChatCardHandler;
import com.nowone.chat.service.ChatException;

public final class YesNoCardHandler implements ChatCardHandler {
    @Override
    public boolean supports(String type, int version) {
        return "YES_NO".equals(type) && version == 1;
    }

    @Override
    public void validate(Content content) {
        // 질문은 Content에서 검증한 일반 텍스트 그대로 사용한다.
    }

    @Override
    public void validateAnswer(Actor actor, Message message, String value) {
        if (actor.user().equals(message.sender())) throw new ChatException(ChatException.Code.DENIED);
        if (!"YES".equals(value) && !"NO".equals(value)) throw new ChatException(ChatException.Code.INVALID);
    }
}
