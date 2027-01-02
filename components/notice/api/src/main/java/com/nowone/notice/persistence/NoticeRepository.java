package com.nowone.notice.persistence;

import com.nowone.cm.service.NoticeCenter.*;
import java.util.List;
import java.util.Optional;

/** 같은 업무 트랜잭션에 참여한다. 전달 키는 회사·수신자·이벤트를 모두 포함한다. */
public interface NoticeRepository {
    enum State {
        INELIGIBLE,
        OBSOLETE,
        MUTED,
        DELIVERED,
        FAILED,
        RETRY
    }

    record Pending(Level level, int attempts) {}

    /** 기존 키는 본문과 시도 이력을 보존하고 최초 등록만 저장한다. */
    void enqueue(Message message, String recipient);
    /** 처리 시각에 도달한 키를 회사별로 제한해 반환한다. */
    List<Delivered> due(String company, long now, int limit);
    /** 아직 처리 가능한 행만 트랜잭션 종료까지 잠근다. */
    Optional<Pending> lockDue(Delivered target, long now);
    /** 잠근 행의 결과와 시도 이력을 함께 기록한다. */
    void record(Delivered target, long now, State state, long nextAt);
    /** 전달된 본인 알림을 최신순으로 읽는다. */
    List<Message> inbox(String company, String recipient, int limit);
    /** 본인의 확인 요청을 이벤트 키 순으로 나누어 조회한다. */
    List<Message> pending(String company, String recipient, String after, int limit);
    /** 기한을 넘긴 전달 건만 OID 순으로 조회한다. */
    List<Candidate> overdue(String company, long now, String after, int limit);

    record Candidate(String oid, Delivered target) {}
    /** 본인에게 전달된 한 행을 잠그고 최신 확인 정보를 읽는다. */
    Optional<Receipt> lockReceipt(Delivered target);
    /** 같은 트랜잭션에서 잠근 행의 최초 읽음·확인·보고 시각만 저장한다. */
    void saveReceipt(Delivered target, Receipt receipt);
    /** 회사와 수신자별 중요도 수신 거부 여부를 반환한다. */
    boolean muted(String company, String recipient, Level level);
    /** 지정한 중요도의 수신 거부를 설정하거나 해제한다. */
    void setMuted(String company, String recipient, Level level, boolean muted);
}
