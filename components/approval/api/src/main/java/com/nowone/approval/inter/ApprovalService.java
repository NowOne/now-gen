package com.nowone.approval.inter;

import com.nowone.cm.dto.CmUserInfo;

/** 실행 앱이 선택한 업무 연동부를 통해서만 결재한다. 원문은 업무에 남긴다. */
public interface ApprovalService {
    enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }

    record Subject(String target, String version, String reviewer) {}

    record Receipt(String oid, Status status, long version) {}

    record Decision(long version, Status status, String reason, String key) {}

    interface Action<T> {
        /** 서버가 등록한 동작 이름이다. */
        String name();
        /** 회사와 현재 스키마의 연결, 해당 업무의 활성 여부를 확인한다. */
        void checkScope(String company, String schema);
        /** 원본과 신청 권한을 확인하고 요청 OID로 업무 변경안을 저장한다. */
        Subject prepare(CmUserInfo actor, String oid, T input);
        /** 재전송 시 원래 신청과 같은 입력인지 확인한다. */
        boolean matches(String oid, T input);
        /** 지정 결정자의 현행 권한을 확인한다. */
        boolean canReview(String company, String reviewer);
        /** 원본을 다시 검사한 뒤 같은 트랜잭션에서 한 번 반영한다. */
        void apply(String company, String requester, String oid, Subject subject);
    }
    /** 같은 신청자의 동일 재전송은 기존 접수 결과를 반환한다. */
    <T> Receipt request(Action<T> action, String key, T input);
    /** 본인 또는 현재 권한이 있는 지정 결재자만 상태를 조회한다. */
    Receipt get(Action<?> action, String oid);
    /** 대기 중인 요청을 승인하거나 사유와 함께 반려한다. */
    Receipt decide(Action<?> action, String oid, Decision decision);
}
