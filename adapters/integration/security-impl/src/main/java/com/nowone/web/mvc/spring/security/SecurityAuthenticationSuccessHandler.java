package com.nowone.web.mvc.spring.security;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmmResponse;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CsrfToken;

public class SecurityAuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    // 로그인을 FORM으로 했을 경우
    public static final String FROM_LOGIN_FORM = "login_from_form";

    /** 비밀번호 변경 url */
    private String passwordChangeUrl;

    /** 로그인 url (loop 방지 )  */
    private String loginUrl;

    private final ClientNavigation navigation;

    public SecurityAuthenticationSuccessHandler(String defaultTargetUrl, String passwordChangeUrl, String loginUrl) {

        this(defaultTargetUrl, passwordChangeUrl, loginUrl, (auth, route) -> null);
    }

    public SecurityAuthenticationSuccessHandler(
            String defaultTargetUrl, String passwordChangeUrl, String loginUrl, ClientNavigation navigation) {
        this.navigation = navigation;
        setDefaultTargetUrl(defaultTargetUrl);

        this.passwordChangeUrl = passwordChangeUrl;
        this.loginUrl = loginUrl;
    }

    @Override
    protected String determineTargetUrl(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        String target = navigation.resolve(authentication, ClientNavigation.Route.START);
        return allowed(authentication, target) ? target : getDefaultTargetUrl();
    }

    private boolean allowed(Authentication authentication, String target) {
        if (!ClientNavigation.local(target)) return false;
        String path = java.net.URI.create(target).getPath();
        return !path.equalsIgnoreCase(loginUrl) && navigation.allowed(authentication, path);
    }

    protected boolean isAjax(HttpServletRequest request) {
        return HttpUtil.isAjax(request);
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws ServletException, IOException {

        Object principal = authentication.getPrincipal();

        request.getSession().setAttribute(FROM_LOGIN_FORM, CmConst.YES);

        // tab id 설정
        String tabId = (String) request.getAttribute(CmParam.TAB_ID);
        if (tabId != null) {
            request.getSession().setAttribute(CmParam.TAB_ID, tabId);
        }

        if (isAjax(request)) {

            Map<String, Object> resultMap = new HashMap<>();

            String changePw = (String) request.getAttribute(CmParam.CHANGE_PW);

            if (CmConst.YES.equalsIgnoreCase(changePw)) {
                // ajax 호출시 비밀번호 변경 저장
                request.getSession().setAttribute("SEC_" + CmParam.CHANGE_PW, CmConst.YES);
                resultMap.put(CmParam.CHANGE_PW, true);
            }

            CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
            if (csrfToken != null) {
                // session csrf를 이용할 때
                // 로그인후 세션 값이 변하기 때문에 csrf 토큰 다시 보내준다.
                resultMap.put(CmParam.CSRF, csrfToken.getToken());
            }

            /* ajax일 경우 사용자 정보는 보내지 않는다.
            if( principal instanceof SecurityUserDetails) {
            	UserInfo userInfo = ((SecurityUserDetails) principal).getUserInfo();

            	resultMap.put(CmParam.RESULT_USER_INFO, userInfo);
            }
            */

            // ajax 일 경우
            CmmResponse.DTO<Map<String, Object>> responseDTO = new CmmResponse.DTO<>(true, resultMap);

            String result = JsonUtil.objectToString(responseDTO);
            response.getWriter().print(result);
            response.getWriter().flush();

            return;
        }

        if (principal instanceof SecurityUserDetails) {

            String changePw = (String) request.getAttribute(CmParam.CHANGE_PW);

            if (CmConst.YES.equalsIgnoreCase(changePw)) {
                // filter에서 검사 하기위해서 설정
                request.getSession().setAttribute(CmParam.CHANGE_PW, CmConst.YES);
                // 비밀번호 변경이 필요하면
                clearAuthenticationAttributes(request);
                getRedirectStrategy().sendRedirect(request, response, passwordChangeUrl);
                return;
            }
        }

        HttpSession session = request.getSession();
        String original = PageRequestCache.consume(session);
        Object resume = session.getAttribute(CmParam.REDIRECT_URL);
        session.removeAttribute(CmParam.REDIRECT_URL);
        String target = allowed(authentication, original)
                ? original
                : resume instanceof String path && allowed(authentication, path)
                        ? path
                        : determineTargetUrl(request, response, authentication);
        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, target);
    }
}
