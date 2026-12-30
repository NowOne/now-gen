package com.nowone.cm.service;

public interface CmAccessChecker {

    /**
     * 사용자가 특정 경로에 접근 가능한지 판단한다.
     *
     * @param userOid 사용자 OID
     * @param requestPath 접근 시도 경로
     * @return 접근 가능 여부
     */
    boolean check(String userOid, String requestPath);
}
