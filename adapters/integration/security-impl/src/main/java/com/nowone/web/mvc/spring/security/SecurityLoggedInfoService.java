package com.nowone.web.mvc.spring.security;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.web.mvc.spring.security.util.SecurityLoginUtil;
import org.springframework.stereotype.Service;

/**
 * spring security에서 로그인 한 사용자 정보를 가져온다.
 * @author nowone
 *
 */
@Service("securityLoggedInfoService")
public class SecurityLoggedInfoService implements LoggedInfoService {

    @Override
    public CmUserInfo loginUser() {
        return SecurityLoginUtil.getUserInfo();
    }

    @Override
    public boolean isLogin() {
        return SecurityLoginUtil.isLogin();
    }
}
