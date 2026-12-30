package com.nowone.cm.service;

/** 업무별 발송 필요성 검사. 담당 이벤트가 아니면 허용하고 일시 장애는 예외로 전달한다. */
@FunctionalInterface
public interface NoticeRule {
    boolean stillRequired(String company, String recipient, String eventId);
}
