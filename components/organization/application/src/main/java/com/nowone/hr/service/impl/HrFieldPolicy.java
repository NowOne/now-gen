package com.nowone.hr.service.impl;

/** 사용자와 그룹의 메타 값 변경에 같은 회사별 필드 정책을 적용한다. */
interface HrFieldPolicy {
    void check(String model, String oldKey, String key, String value);
}
