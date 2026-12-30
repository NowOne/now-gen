package com.nowone.cm.service;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;

/** 현재 요청에 적용할 Client를 판정한다. */
@FunctionalInterface
public interface CmClientResolver {
    /** 요청과 인증 문맥의 Client를 확인한다. 식별된 앱이 유효하지 않거나 접근할 수 없으면 null을 반환한다. */
    String resolve(String userOid, String explicitOid);

    /** 로그인과 메뉴처럼 유효한 Client가 필요한 경우 선택 실패 시 처리를 중단한다. */
    default String require(String userOid, String explicitOid) {
        String oid = resolve(userOid, explicitOid);
        if (oid == null) {
            throw new CmException(CmErrorCode.CLIENT_INVALID);
        }
        return oid;
    }
}
