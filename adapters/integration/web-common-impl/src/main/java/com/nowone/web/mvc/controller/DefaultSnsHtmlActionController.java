package com.nowone.web.mvc.controller;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.web.cm.controller.abst.AbstractHtmlActionController;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 *  SNS 회원가입 및 로그인
 */
@Controller
public class DefaultSnsHtmlActionController extends AbstractHtmlActionController {

    public DefaultSnsHtmlActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, String> htmlActionExecutor,
            @Qualifier("commonValidator") Validator commonValidator) {
        super(httpActionRegistry, htmlActionExecutor, commonValidator);
    }

    @Override
    protected boolean checkAccess(HttpServletRequest request) {
        return true;
    }

    @RequestMapping(
            value = "/cm/sns/auth/{site}",
            method = {RequestMethod.GET, RequestMethod.POST})
    public String cmHtmlAction(
            @PathVariable("site") String site, HttpServletRequest request, HttpServletResponse response, Model model) {

        String name = "cm-sns-auth";

        request.setAttribute("site", site);

        return execute(name, request, response, model);
    }

    @RequestMapping(
            value = "/cm/sns/result/{site}",
            method = {RequestMethod.GET, RequestMethod.POST})
    public String actHtmlAction(
            @PathVariable("site") String site, HttpServletRequest request, HttpServletResponse response, Model model) {

        String name = "cm-sns-result";

        request.setAttribute("site", site);

        return execute(name, request, response, model);
    }
}
