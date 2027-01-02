package com.nowone.chat.service;

import com.nowone.chat.cmm.Chat.*;

public interface ChatWorkProvider extends ChatCardHandler {
    /** 요청 키로 중복을 방지하고 채팅 트랜잭션 안에서 참조를 발급한다. */
    String create(Actor actor, Work command);
    /** 원본 권한을 다시 확인한다. 완료 요청은 반복해도 결과가 같다. */
    WorkDetail detail(Actor actor, String reference, boolean finish);
}
