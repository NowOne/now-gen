package com.nowone.common.inter;

/** 호출자가 확인한 회사와 사용자 식별자, 보호할 작업 이름을 전달한다. */
public record MfaRequest(String compOid, String userOid, String action) {
    public MfaRequest {
        if (compOid == null
                || compOid.isBlank()
                || userOid == null
                || userOid.isBlank()
                || action == null
                || action.isBlank()) {
            throw new IllegalArgumentException("회사, 사용자와 작업이 필요합니다.");
        }
    }
}
