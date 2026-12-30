package com.nowone.web.admin.controller.abst;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.web.cm.controller.abst.AbstractHtmlActionController;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

public abstract class AbstractAdminHttpActionController extends AbstractHtmlActionController {

    public AbstractAdminHttpActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, String> htmlActionExecutor,
            Validator commonValidator) {
        super(httpActionRegistry, htmlActionExecutor, commonValidator);
    }

    @GetMapping(value = "${url.admin.login:/mng/login}")
    public String adminLoginGet(HttpServletRequest request, HttpServletResponse response, Model model) {

        String name = "admin-login";

        return execute(name, request, response, model);
    }

    @RequestMapping(
            value = "${url.admin.change.password:/adm/change/pw}",
            method = {RequestMethod.GET, RequestMethod.POST})
    public String adminChangePassword(HttpServletRequest request, HttpServletResponse response, Model model) {

        String name = "admin-change-pw";

        return execute(name, request, response, model);
    }
}
