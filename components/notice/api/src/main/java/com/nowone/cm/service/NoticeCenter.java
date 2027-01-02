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

    /** 발송 상태와 별도로 관리하는 수신자별 최초 처리 시각이다. */
    record Receipt(boolean ackRequired, Long ackDueAt, Long readAt, Long ackAt, Long escalatedAt) {
        public Receipt {
            if (ackDueAt != null && (!ackRequired || ackDueAt <= 0))
                throw new IllegalArgumentException("확인 기한을 확인하세요.");
        }
        /** 기한과 확인이 모두 있는 경우에만 기한 준수 여부를 판정한다. */
        public Boolean onTime() {
            return ackDueAt == null || ackAt == null ? null : ackAt <= ackDueAt;
        }
    }

    record Message(
            String company, String eventId, Level level, String title, String body, long dueAt, Receipt receipt) {
        public Message(String company, String eventId, Level level, String title, String body, long dueAt) {
            this(company, eventId, level, title, body, dueAt, new Receipt(false, null, null, null, null));
        }
        /** 기한이 없으면 명시적 확인만 요청하고 상위 보고는 하지 않는다. */
        public Message requiringConfirmation(Long deadline) {
            return new Message(
                    company, eventId, level, title, body, dueAt, new Receipt(true, deadline, null, null, null));
        }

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
            Objects.requireNonNull(receipt);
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
    /** 이벤트 키 이후의 본인 확인 대기 항목을 순서대로 조회한다. */
    List<Message> pending(String company, String recipient, String after, int limit);
    /** 개별 열람 시 최초 읽은 시각을 보존한다. */
    Receipt markRead(String company, String recipient, String eventId);
    /** 본인에게 전달된 확인 요청에만 응답하며 원 업무는 변경하지 않는다. */
    Receipt confirm(String company, String recipient, String eventId);
    /** 기한이 지난 유효한 미확인 건을 상급자에게 한 번씩 등록한다. */
    int reportOverdue(String company, long now, int limit);
    /** 다른 탭의 수신함을 다시 읽게 하는 커밋 후 신호다. */
    record ReceiptChanged(String company, String recipient) {}
    /** 현재 수신 설정을 회사와 본인 기준으로 읽는다. */
    Map<Level, Boolean> preferences(String company, String recipient);
    /** 일반·선택 알림의 수신 여부를 설정한다. 필수 알림 해제는 거부한다. */
    void preference(String company, String recipient, Level level, boolean enabled);
}
