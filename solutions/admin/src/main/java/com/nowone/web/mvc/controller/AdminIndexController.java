package com.nowone.web.mvc.controller;

import com.nowone.web.mvc.cm.http.service.HttpModelService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminIndexController {

    private final HttpModelService httpModelService;

    private final String adminLoginUrl;

    private final String adminMainUrl;

    public AdminIndexController(
            HttpModelService httpModelService,
            @Value("${url.admin.login:/mng/login}") String adminLoginUrl,
            @Value("${url.admin.main:/adm}") String adminMainUrl) {
        this.httpModelService = httpModelService;

        this.adminLoginUrl = adminLoginUrl;
        this.adminMainUrl = adminMainUrl;
    }

    @GetMapping(value = "${url.admin.index:/}")
    public String index(Model model, HttpServletRequest request, HttpServletResponse response) {

        boolean isLogin = httpModelService.isLogin(request);

        if (isLogin) {
            return "redirect:" + adminMainUrl;
        } else {
            return "redirect:" + adminLoginUrl;
        }
    }
}
