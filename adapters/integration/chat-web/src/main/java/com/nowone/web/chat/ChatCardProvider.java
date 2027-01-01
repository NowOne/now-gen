package com.nowone.web.chat;

@FunctionalInterface
public interface ChatCardProvider {
    /** 호스트가 선택한 카드 유형과 버전의 A2UI 표시 정의를 제공한다. */
    ChatCardView view();
}
