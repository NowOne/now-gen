package com.nowone.hr.approval;

import com.nowone.approval.inter.ApprovalService.*;

interface AliasReview extends Action<String> {
    record Details(String oid, Status status, long version, String requester, String alias) {}
    /** 공통 서비스가 조회 권한을 확인한 접수 건에 HR 변경안을 결합한다. */
    Details details(Receipt receipt);
}
