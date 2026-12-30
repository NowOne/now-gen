package com.nowone.common.inter;

import com.nowone.common.dto.AuthCheck;
import com.nowone.login.cmm.dto.LoginUserInfo;

/**
 * 사용자 인증
 * Resource(name="${bean.auth.service:defaultAuthService}")
 */
public interface AuthInterService {

    /**
     * 사용자 인증만 하고 결과를 돌려준다.
     * @param request
     * @return
     */
    AuthCheck.Response authenticate(AuthCheck.Request request);

    /**
     * 로그인 사용자 정보 유효설 검증
     * @param loginInfo
     * @return
     */
    boolean validateUser(LoginUserInfo.DTO loginInfo);

    /** 인증된 계정과 연결된 HR 원본을 검증해 기존 세션의 계속 사용을 허용한다. */
    void validateSession(LoginUserInfo.DTO loginInfo);
}
