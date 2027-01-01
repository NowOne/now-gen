package com.nowone.approval.inter;

import com.nowone.approval.inter.ApprovalService.*;

/** 인증된 회사 문맥을 설정한 실행 앱의 내부 작업 전용 계약이다. HTTP 요청에 직접 노출하지 않는다. */
public interface ApprovalJobs {
    /** 현재 회사의 기한 도래 건과 실행 의뢰를 제한 수만큼 처리한다. */
    int run(int limit);
    /** 결재 처리 실패 후 별도 작업을 계속하기 전에 현재 회사 문맥과 실제 연결 스키마를 확인한다. */
    void verifyScope();
    /** 업무 고유 예약의 재시도·실패·성공을 업무와 같은 트랜잭션에서 기록한다. */
    void external(Action<?> action, String oid, Execution status, String reference);
    /** 의뢰한 업무와 시도 OID가 모두 같은 비동기 결과만 기록한다. */
    Execution recordResult(Action<?> action, String oid, String attempt, boolean success, String result);
}
