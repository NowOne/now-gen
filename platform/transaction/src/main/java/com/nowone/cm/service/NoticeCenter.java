package com.nowone.cm.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 회사별로 분리된 내부 알림함. 사용자와 회사 식별자는 인증된 서버 문맥에서 전달한다. */
public interface NoticeCenter {
    enum Level {
        CRITICAL,
        REQUIRED,
        NORMAL,
        OPTIONAL
    }

    record Message(String company, String eventId, Level level, String title, String body, long dueAt) {
        public Message {
            if (company == null
                    || company.isBlank()
                    || company.length() > 50
                    || eventId == null
                    || eventId.isBlank()
                    || eventId.length() > 128
                    || title == null
                    || title.isBlank()
                    || title.length() > 250
                    || body == null
                    || body.length() > 2000
                    || dueAt < 0) {
                throw new IllegalArgumentException("알림 회사·이벤트·제목·본문·시각이 올바르지 않습니다.");
            }
            Objects.requireNonNull(level);
        }
    }
    /** 발송 커밋 후 로컬 구독자에게 보내는 신호다. 알림 원문은 전달하지 않는다. */
    record Delivered(String company, String recipient, String eventId) {}

    /** 호출자 트랜잭션에 수신자별 요청을 적재한다. 같은 회사·이벤트·수신자 키의 재전달은 중복되지 않는다. */
    void enqueue(Message message, Collection<String> recipients);
    /** 지정한 회사에서 기한이 지난 요청을 제한된 개수만 처리하고 신규 전달 건수를 돌려준다. */
    int deliverDue(String company, long now, int limit);
    /** 본인이 수신 가능하고 전달이 완료된 메시지만 최신순으로 조회한다. */
    List<Message> inbox(String company, String recipient, int limit);
    /** 현재 수신 설정을 회사와 본인 기준으로 읽는다. */
    Map<Level, Boolean> preferences(String company, String recipient);
    /** 일반·선택 알림의 수신 여부를 설정한다. 필수 알림 해제는 거부한다. */
    void preference(String company, String recipient, Level level, boolean enabled);
}
