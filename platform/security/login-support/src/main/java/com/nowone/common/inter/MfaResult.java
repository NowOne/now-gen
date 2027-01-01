package com.nowone.common.inter;

/** 인증 실패, 유효기간 만료와 제공자 미연결을 구분한다. */
public enum MfaResult {
    SUCCESS,
    FAILED,
    EXPIRED,
    UNAVAILABLE
}
