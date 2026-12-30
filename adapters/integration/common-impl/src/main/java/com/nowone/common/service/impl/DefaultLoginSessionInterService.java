package com.nowone.common.service.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.common.dto.LoginCheck;
import com.nowone.common.inter.AuthInterService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.inter.LoginUserInterService;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service("defaultLoginSessionInterService")
public class DefaultLoginSessionInterService implements LoginSessionInterService {

    private final AuthInterService authInterService;
    private final LoginUserInterService loginUserInterService;
    private final LoginInfoInterService loginInfoInterService;
    private final LoginInterService loginInterService;

    public DefaultLoginSessionInterService(
            AuthInterService authInterService,
            LoginUserInterService loginUserInterService,
            LoginInfoInterService loginInfoInterService,
            LoginInterService loginInterService) {
        this.authInterService = authInterService;
        this.loginUserInterService = loginUserInterService;
        this.loginInfoInterService = loginInfoInterService;
        this.loginInterService = loginInterService;
    }

    /** 현재 계정·회사와 접속의 연결 및 아직 사용 가능한지 확인한다. */
    @Override
    public void verify(CmUserInfo user, String sid) {
        LoginInUser.DTO loginUserDTO = sid == null ? null : loginInfoInterService.getLoginInfo(sid);
        if (loginUserDTO == null
                || loginUserDTO.isExpired()
                || !loginUserDTO.isUse()
                || !Objects.equals(loginUserDTO.getUserOid(), user.getOid())
                || !Objects.equals(loginUserDTO.getCompOid(), user.getCompOid())) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        verifyAccount(user, loginUserInterService.getUserInfo(user.getOid()));
        loginInterService.isLogin(LoginCheck.Request.builder().sid(sid).build(), loginUserDTO);
    }

    private void verifyAccount(CmUserInfo user, LoginUserInfo.DTO account) {
        if (account == null
                || !Objects.equals(account.getCompOid(), user.getCompOid())
                || !Objects.equals(account.getUserId(), user.getUserId())) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }
        authInterService.validateSession(account);
    }

    /** 서버 세션에 연결된 접속 한 건만 종료한다. */
    @Override
    public void close(String sid) {
        if (sid != null) {
            loginInfoInterService.expire(sid, "SESSION_CLOSED", null);
        }
    }

    /** 해당 회사의 인증된 사용자 접속만 전체 종료한다. */
    @Override
    public void closeAll(CmUserInfo user) {
        loginInfoInterService.expireAll(user.getCompOid(), user.getOid(), "LOGOUT_ALL", user.getOid());
    }
}
