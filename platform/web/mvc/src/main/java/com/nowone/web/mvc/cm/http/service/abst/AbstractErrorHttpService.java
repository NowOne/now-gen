package com.nowone.web.mvc.cm.http.service.abst;

import com.nowone.web.mvc.cm.http.service.ErrorHttpService;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.ui.Model;

public abstract class AbstractErrorHttpService implements ErrorHttpService {

    protected final HttpModelService httpModelService;

    public AbstractErrorHttpService(HttpModelService httpModelService) {
        this.httpModelService = httpModelService;
    }

    @Override
    public String errorRedirect(Model model, HttpServletRequest request, HttpServletResponse response) {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public String userLock(Model model, HttpServletRequest request, HttpServletResponse response) {
        // TODO Auto-generated method stub
        return null;
    }

    @Override
    public String handleError(Model model, HttpServletRequest request, HttpServletResponse response) {
        String originalUri = (String) request.getAttribute("jakarta.servlet.error.request_uri");
        Object status = request.getAttribute("jakarta.servlet.error.status_code");
        Object exception = request.getAttribute("jakarta.servlet.error.exception");
        String method = request.getMethod();

        model.addAttribute("status", status);
        model.addAttribute("message", "화면 처리 중 오류가 발생했습니다.");

        Map<String, Object> versionInfoMap = httpModelService.getVersionInfo();
        model.addAllAttributes(versionInfoMap);

        // return "ERROR PAGE";
        return "error/500";
    }

    @Override
    public String accessDenied(Model model, HttpServletRequest request, HttpServletResponse response) {
        // TODO Auto-generated method stub
        return null;
    }
}
