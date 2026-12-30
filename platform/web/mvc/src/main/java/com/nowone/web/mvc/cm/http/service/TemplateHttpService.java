package com.nowone.web.mvc.cm.http.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;

/**
 * @Resource(name="${bean.template.http.service:templateHttpService}")
 * 페이지 요청 서비스
 *
 */
public interface TemplateHttpService {

    /**
     * get으로 요청시는 전체 페이지를 보낸다.
     */
    public String getHtml(Model model, HttpServletRequest request, HttpServletResponse response);

    /**
     * post 요청시는 fragment 부분만 보낸다.
     */
    public String postHtml(Model model, HttpServletRequest request, HttpServletResponse response);

    /**
     * ajax 호출시 처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    ResponseEntity<?> requestApi(Model model, HttpServletRequest request, HttpServletResponse response);
}
