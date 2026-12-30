package com.nowone.web.mvc.cm.http.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;

public interface ErrorHttpService {

    /**
     * error code를 보여주지 않고 redirect 시킬 경우 처리
     * @param request
     * @param model
     * @return
     */
    String errorRedirect(Model model, HttpServletRequest request, HttpServletResponse response);

    /**
     * error code를 보여주지 않고 redirect 시킬 경우 처리
     * @param request
     * @param model
     * @return
     */
    String userLock(Model model, HttpServletRequest request, HttpServletResponse response);

    String handleError(Model model, HttpServletRequest request, HttpServletResponse response);

    /**
     * 403 access denied 처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    String accessDenied(Model model, HttpServletRequest request, HttpServletResponse response);
}
