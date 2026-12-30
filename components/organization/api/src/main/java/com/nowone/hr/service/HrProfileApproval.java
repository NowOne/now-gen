package com.nowone.hr.service;

/** 회사별 승인 원장과 연결하는 선택 계약. */
@FunctionalInterface
public interface HrProfileApproval {
    /** 승인된 변경의 회사·요청자·대상·필드·신규 값이 모두 일치하는지 확인한다. */
    boolean approved(String company, String actor, String target, String field, String value);
}
