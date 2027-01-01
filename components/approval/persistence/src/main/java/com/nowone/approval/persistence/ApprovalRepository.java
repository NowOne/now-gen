package com.nowone.approval.persistence;

import com.nowone.approval.inter.ApprovalService.*;
import java.util.Optional;

/** 로그인한 회사의 스키마 내에서 결재를 기록한다. */
public interface ApprovalRepository {
    record Entry(
            String oid,
            String action,
            String requester,
            String requestKey,
            Subject subject,
            Decision decision,
            Status status,
            long version) {
        public Receipt receipt() {
            return new Receipt(oid, status, version);
        }
    }

    /** 실제 접속 스키마가 인증 문맥과 일치할 때만 처리한다. */
    void requireSchema(String schema);

    /** 신청자와 동작에 속한 재전송 키를 찾는다. */
    Optional<Entry> previous(String action, String requester, String requestKey);

    /** 동작이 같은 요청만 읽고 결정 전에 쓰기 잠금을 획득한다. */
    Optional<Entry> get(String action, String oid, boolean lock);

    /** 요청·단계·결재자 배정과 신청 이력을 함께 저장한다. */
    void add(Entry entry);

    /** 잠긴 요청의 결정 및 절차 이력을 기록하고 즉시 반영할 경우 실행을 시작한다. */
    void finish(String oid, String actor, Decision decision);

    /** 업무 반영이 성공한 경우 실행 결과와 절차 이력을 저장한다. */
    void applied(String oid, String actor);
}
