package com.nowone.common.inter;

import com.nowone.common.dto.AuthCode;

/**
 * 사용자 로그인 검증
 * Resource(name="${bean.auth.code.service:defaultAuthCodeService}")
 */
public interface AuthCodeInterService {

    /**
     * 새로운 인증 코드 생성
     * @param request
     * @return
     */
    AuthCode.Response newAuthCode(AuthCode.Request request);

    /**
     * 유효한지 여부 및 정보
     * @param oid
     * @return
     */
    AuthCode.Response checkAndInfo(AuthCode.Request request);

    /**
     * expired로 설정한다.
     * @param request
     */
    void expire(AuthCode.Request request);
}
