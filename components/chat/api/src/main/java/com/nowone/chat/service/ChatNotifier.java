package com.nowone.chat.service;

import com.nowone.chat.cmm.Chat.Changed;

@FunctionalInterface
public interface ChatNotifier {
    /** 커밋 후 해당 회사와 방의 유효 참여자에게만 재조회 신호를 전달한다. */
    void notifyChange(Changed changed);
}
