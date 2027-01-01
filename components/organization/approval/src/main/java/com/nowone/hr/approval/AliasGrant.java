package com.nowone.hr.approval;

import com.nowone.hr.service.HrProfileApproval;

interface AliasGrant extends HrProfileApproval {
    /** 지정 변경안을 반영하는 동안만 기존 HR 승인 검사에 결과를 제공한다. */
    void apply(String company, HrProfileChangeEntity proposal, Runnable change);
}
