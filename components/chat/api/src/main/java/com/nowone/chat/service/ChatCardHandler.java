package com.nowone.chat.service;

import com.nowone.chat.cmm.Chat.*;

public interface ChatCardHandler {
    /** 이 처리기가 담당하는 카드 유형과 버전을 판별한다. */
    boolean supports(String type, int version);
    /** 등록할 질문의 형식을 검증하고 허용되지 않은 내용은 거절한다. */
    void validate(Content content);
    /** 참여자 검사를 마친 뒤 원본 카드와 응답자의 자격, 답의 형식을 검증한다. */
    void validateAnswer(Actor actor, Message message, String value);
}
