package com.nowone.web.mvc.cm.http.service.impl;

import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.abst.AbstractErrorHttpService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

@Service("defaultErrorHttpService")
public class DefaultErrorHttpService extends AbstractErrorHttpService {

    private static final String PUBLIC_ERROR_MESSAGE = "화면 처리 중 오류가 발생했습니다.";
    private static final String GENERIC_ERROR_VIEW = "error/error";

    public DefaultErrorHttpService(HttpModelService httpModelService) {
        super(httpModelService);
    }

    @Override
    public String handleError(Model model, HttpServletRequest request, HttpServletResponse response) {
        return renderStatusError(model, request, response);
    }

    @Override
    public String errorRedirect(Model model, HttpServletRequest request, HttpServletResponse response) {
        // 기존 매핑 이름과 관계없이 일반 오류와 같은 계약으로 뷰를 반환한다.
        return renderStatusError(model, request, response);
    }

    @Override
    public String userLock(Model model, HttpServletRequest request, HttpServletResponse response) {
        return renderError(model, response, HttpServletResponse.SC_FORBIDDEN, "error/userlock");
    }

    @Override
    public String accessDenied(Model model, HttpServletRequest request, HttpServletResponse response) {
        return renderError(model, response, HttpServletResponse.SC_FORBIDDEN, "error/403");
    }

    private String renderStatusError(Model model, HttpServletRequest request, HttpServletResponse response) {
        int status = resolveStatus(request, response);
        String viewName = switch (status) {
            case HttpServletResponse.SC_FORBIDDEN -> "error/403";
            case HttpServletResponse.SC_NOT_FOUND -> "error/404";
            case HttpServletResponse.SC_INTERNAL_SERVER_ERROR -> "error/500";
            default -> GENERIC_ERROR_VIEW;
        };
        return renderError(model, response, status, viewName);
    }

    private static int resolveStatus(HttpServletRequest request, HttpServletResponse response) {
        Object statusAttribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (statusAttribute instanceof Integer status && isErrorStatus(status)) {
            return status;
        }
        int responseStatus = response.getStatus();
        return isErrorStatus(responseStatus) ? responseStatus : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
    }

    private static boolean isErrorStatus(int status) {
        return status >= 400 && status <= 599;
    }

    private String renderError(Model model, HttpServletResponse response, int status, String viewName) {
        if (!response.isCommitted() && response.getStatus() != status) {
            response.setStatus(status);
        }

        // 버전 모델을 먼저 복사하고 공개 오류 키는 요청 데이터와 무관한 값으로 설정한다.
        model.addAllAttributes(httpModelService.getVersionInfo());
        model.addAttribute("status", status);
        model.addAttribute("message", PUBLIC_ERROR_MESSAGE);
        if (GENERIC_ERROR_VIEW.equals(viewName)) {
            model.addAttribute("error_msg", PUBLIC_ERROR_MESSAGE);
        }
        return viewName;
    }
}
