package com.nowone.cm.service;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;

/** 인증 시작과 콜백에서 같은 서버 매핑을 사용한다. */
@FunctionalInterface
public interface CmClientRoutes {
    /** 서버 이름과 애플리케이션 내부 경로가 일치하는 첫 앱 OID를 반환한다. 매핑이 없으면 null이다. */
    String match(String host, String path);

    /** 명시한 앱과 서버 매핑이 다르면 거부한다. 둘 다 없을 때만 기본 설정에 선택을 위임한다. */
    default String select(String host, String path, String explicitOid) {
        String mappedOid = match(host, path);
        if (explicitOid == null) {
            return mappedOid;
        }
        if (explicitOid.isBlank() || (mappedOid != null && !explicitOid.equals(mappedOid))) {
            throw new CmException(CmErrorCode.CLIENT_INVALID);
        }
        return explicitOid;
    }
}
