package com.nowone.web.mvc.cm.filter.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.web.mvc.cm.filter.AbstractWebmvcFilter;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * 로그인한 사용자가 url 접근 가능 여부 필터
 */
public class CmAccessUrlHttpFilter extends AbstractWebmvcFilter {

    private final CmAccessChecker accessChecker;

    private final HttpLoggedInfoService httpLoggedInfoService;

    public CmAccessUrlHttpFilter(CmAccessChecker accessChecker, HttpLoggedInfoService httpLoggedInfoService) {

        this.accessChecker = accessChecker;
        this.httpLoggedInfoService = httpLoggedInfoService;
    }

    /**
     * 접근 허용 여부 검사
     * @param request
     * @return
     */
    protected boolean checkAccess(HttpServletRequest request) {

        if (!httpLoggedInfoService.isLogin(request)) {
            return false;
        }

        CmUserInfo userInfo = httpLoggedInfoService.loginUser(request);

        String requestPath = HttpUtil.getRequestPath(request);

        return userInfo != null && accessChecker.check(userInfo.getOid(), requestPath);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (!checkAccess(request)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        filterChain.doFilter(request, response);
    }
}
