package com.nowone.common.inter;

import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.dto.LoginCheck;
import com.nowone.common.dto.Logout;
import com.nowone.login.cmm.dto.LoginInUser;

/**
 * Resource(name="${bean.login.service:defaultLoginService}")
 */
public interface LoginInterService {

    /**
     * 로그인 여부 검사
     * @param request
     * @return
     */
    LoginCheck.Response isLogin(LoginCheck.Request request);

    /** 이미 조회한 접속 정보의 SID, 상태와 만료 시간을 검사하고 필요한 경우 만료 시간을 갱신한다. */
    LoginCheck.Response isLogin(LoginCheck.Request request, LoginInUser.DTO loginInUser);

    /**
     * 사용자 로그인 (authenticate 성공시 다음 진행)
     * @param userId
     * @param passwordArray
     * @param requestDTO
     * @return
     */
    Login.Response login(Login.Request request);

    /**
     * 아이디가 유효한지 검사 한다.
     * @param request
     * @return
     */
    AuthCheck.Response authenticate(AuthCheck.Request request);

    /**
     * 아이디가 유효한지 검사 한다.
     * @param request
     * @return
     */
    Login.Response validateUser(Login.Request request);

    /**
     * 로그 아웃 시킨다.
     * @param request
     * @return
     */
    Logout.Response logout(Logout.Request request);
}
