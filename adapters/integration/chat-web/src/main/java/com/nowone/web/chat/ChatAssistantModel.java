package com.nowone.web.chat;

import java.util.List;

/** 입력에 식별자와 권한을 포함하지 않는다. 구현은 회사별 요청을 저장하거나 도구를 호출하지 않는다. */
public interface ChatAssistantModel {
    @FunctionalInterface
    interface Policy {
        /** 회사에 명시적으로 허용된 단일 모델만 선택한다. */
        java.util.Optional<ChatAssistantModel> selectFor(com.nowone.chat.cmm.Chat.Actor actor);
    }

    enum Reply {
        ACK,
        CHECK_TASK,
        CHECK_TIME
    }

    record Selection(List<Integer> highlights, List<Integer> actions, Reply reply) {}
    /** 회사 설정이 선택하는 모델 식별자다. */
    String name();
    /** 현재 요청의 일반 텍스트에서 근거 위치와 답변 유형만 선택한다. */
    Selection select(List<String> texts);
}
