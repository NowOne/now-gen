package com.nowone.web.mvc.spring.security.util;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.rememberme.AbstractRememberMeServices;

/**
 * spring security 로그인 정보
 * @author nowone
 *
 */
public class SecurityLoginUtil {

    private SecurityLoginUtil() {}

    public static boolean isLogin() {
        return isAuthenticated(SecurityContextHolder.getContext().getAuthentication());
    }

    private static boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && !(authentication instanceof AnonymousAuthenticationToken)
                && authentication.isAuthenticated();
    }

    public static CmUserInfo getUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!isAuthenticated(authentication)) {
            return null;
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof SecurityUserDetails) {
            return ((SecurityUserDetails) principal).getUserInfo();
        }

        return null;
    }

    public static void refreshUserDetails(CmUserInfo userInfo) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!isAuthenticated(authentication)) {
            return;
        }

        final UserDetails userDetails = new SecurityUserDetails(userInfo, "", authentication.getAuthorities());

        final Authentication newAuth =
                new UsernamePasswordAuthenticationToken(userDetails, "", authentication.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(newAuth);
    }

    /**
     * 로그인한 사용자 아이디
     * @return
     */
    public static String getLoginId() {
        CmUserInfo userInfo = getUserInfo();

        if (userInfo == null) {
            return null;
        }

        return userInfo.getUserId();
    }

    /**
     * 로그아웃 처리
     * @param request
     * @param response
     */
    public static void logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null) {
            new SecurityContextLogoutHandler().logout(request, response, authentication);
            new CookieClearingLogoutHandler(AbstractRememberMeServices.SPRING_SECURITY_REMEMBER_ME_COOKIE_KEY)
                    .logout(request, response, authentication);
        }
    }
}
