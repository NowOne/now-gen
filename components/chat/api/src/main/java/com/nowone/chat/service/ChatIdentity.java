package com.nowone.chat.service;

import com.nowone.chat.cmm.Chat.Actor;

public interface ChatIdentity {
    /** 호스트가 확인한 현재 회사와 사용자를 돌려주고 미인증·만료는 거절한다. */
    Actor current();
    /** 같은 회사에 속하고 대화가 허용된 상대인지 확인한다. */
    boolean canChatWith(Actor actor, String peer);

    /** 현재 인증의 회사별 보존 관리 권한을 확인한다. */
    default boolean retentionAdmin(Actor actor) {
        return false;
    }
}
