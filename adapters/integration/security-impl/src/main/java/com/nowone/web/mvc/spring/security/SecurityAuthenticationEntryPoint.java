package com.nowone.web.mvc.spring.security;

import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

/**
 * 인증되지 않은 사용자가 보호된 자원(URL)에 접근하려고 할 때, 로그인 페이지로 안내하는 진입점(Entry Point)
 * 인증되지 않는 사용자가 ajax및 grpahql 호출시 처리하기 위해서
 */
public class SecurityAuthenticationEntryPoint extends LoginUrlAuthenticationEntryPoint {

    public SecurityAuthenticationEntryPoint(String loginFormUrl) {
        super(loginFormUrl);
    }

    protected boolean isAjax(HttpServletRequest request) {
        return HttpUtil.isAjax(request) || HttpUtil.isGraphQl(request);
    }

    public void commence(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException, ServletException {

        if (isAjax(request)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
        } else {
            super.commence(request, response, authException);
        }
    }
}
