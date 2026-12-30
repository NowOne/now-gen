package com.nowone.web.mvc.spring.security;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.CmmResponse;
import com.nowone.cm.service.LogDataService;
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
import org.springframework.security.web.authentication.logout.SimpleUrlLogoutSuccessHandler;

public class SecurityLogoutSuccessHandler extends SimpleUrlLogoutSuccessHandler {

    protected LogDataService logDataService;
    private final ClientNavigation navigation;

    public SecurityLogoutSuccessHandler(LogDataService logDataService) {
        this(logDataService, null);
    }

    public SecurityLogoutSuccessHandler(LogDataService logDataService, String logoutSuccessUrl) {
        this(logDataService, logoutSuccessUrl, (auth, route) -> null);
    }

    public SecurityLogoutSuccessHandler(
            LogDataService logDataService, String logoutSuccessUrl, ClientNavigation navigation) {
        this.navigation = navigation;
        this.logDataService = logDataService;

        if (logoutSuccessUrl != null) {
            this.setDefaultTargetUrl(logoutSuccessUrl);
        }
    }

    protected boolean isAjax(HttpServletRequest request) {
        return HttpUtil.isAjax(request);
    }

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(CmParam.TAB_ID);
            session.removeAttribute(CmParam.REDIRECT_URL);
        }

        loginHistory(request, response, authentication);

        String target = navigation.resolve(authentication, ClientNavigation.Route.LOGOUT);
        String destination = ClientNavigation.local(target) ? target : getDefaultTargetUrl();
        if (isAjax(request)) {

            Map<String, Object> resultMap = new HashMap<>();

            resultMap.put(CmParam.REDIRECT_URL, request.getContextPath() + destination);
            response.setContentType("application/json;charset=UTF-8");
            CmmResponse.DTO<Map<String, Object>> responseDTO = new CmmResponse.DTO<>(true, resultMap);

            String result = JsonUtil.objectToString(responseDTO);
            response.getWriter().print(result);
            response.getWriter().flush();

            return;
        }

        getRedirectStrategy().sendRedirect(request, response, destination);
    }

    protected void loginHistory(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        try {

            if (authentication == null) {
                logger.error("logout authentication is null!");
                return;
            }

            Object principal = authentication.getPrincipal();
            if (principal == null) {
                logger.error("logout principal is null!");
                return;
            }

            CmUserInfo userInfo = null;
            if (principal instanceof SecurityUserDetails) {
                userInfo = ((SecurityUserDetails) principal).getUserInfo();
            }

            if (userInfo == null) {
                logger.error("logout UserInfo is null!");
                return;
            }

            String compOid = userInfo.getCompOid();
            String userId = userInfo.getUserId();
            String sessionId = request.getSession().getId();
            String remoteIp = HttpUtil.getRemoteIp(request);
            String userType = userInfo.getUserType();
            String userOid = userInfo.getOid();
            String authType = CmConst.AuthMethod.LOGOUT;

            CmmDTO.Holder holder = CmmDTO.Holder.builder()
                    .data("compOid", compOid)
                    .data("userOid", userOid)
                    .data("userId", userId)
                    .data("sessionId", sessionId)
                    .data("remoteIp", remoteIp)
                    .data("userType", userType)
                    .data("authType", authType)
                    .data("successYn", CmConst.YES)
                    .data("insertUser", userOid)
                    .data("updateUser", userOid)
                    .build();

            logDataService.addLog(LogDataService.LOGIN_HISTORY, holder);

        } catch (Exception e) {
            logger.error("User logout History Error", e);
        }
    }
}
