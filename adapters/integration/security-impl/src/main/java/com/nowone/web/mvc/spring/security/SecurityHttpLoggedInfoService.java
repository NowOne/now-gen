package com.nowone.web.mvc.spring.security;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.web.mvc.spring.security.util.SecurityLoginUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

/**
 * spring security에서 로그인 한 사용자 정보를 가져온다.
 * @author nowone
 *
 */
@Service("securityHttpLoggedInfoService")
public class SecurityHttpLoggedInfoService implements HttpLoggedInfoService {

    @Override
    public CmUserInfo loginUser(HttpServletRequest request) {

        return SecurityLoginUtil.getUserInfo();
    }

    @Override
    public boolean isLogin(HttpServletRequest request) {
        return SecurityLoginUtil.isLogin();
    }
}
