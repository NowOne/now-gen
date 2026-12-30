package com.nowone.web.mvc.controller;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.cm.service.CmAccessChecker;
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

@Controller
public class DefaultHtmlActionController extends AbstractHtmlActionController {

    private final HttpLoggedInfoService loggedInfoInterService;

    private final CmAccessChecker accessChecker;

    public DefaultHtmlActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, String> htmlActionExecutor,
            @Qualifier("commonValidator") Validator commonValidator,
            HttpLoggedInfoService loggedInfoInterService,
            CmAccessChecker accessChecker) {
        super(httpActionRegistry, htmlActionExecutor, commonValidator);
        this.loggedInfoInterService = loggedInfoInterService;
        this.accessChecker = accessChecker;
    }

    @Override
    protected boolean checkAccess(HttpServletRequest request) {
        CmUserInfo userInfo = loggedInfoInterService.loginUser(request);
        return userInfo != null && accessChecker.check(userInfo.getOid(), getRequestPath(request));
    }

    @RequestMapping(
            value = "/cm/{*cmd}",
            method = {RequestMethod.GET, RequestMethod.POST})
    public String cmHtmlAction(
            @PathVariable("cmd") String cmd, HttpServletRequest request, HttpServletResponse response, Model model) {

        String name = "cm-" + normalizeName(cmd);

        return execute(name, request, response, model);
    }

    @RequestMapping(
            value = "/hi/{*cmd}",
            method = {RequestMethod.GET, RequestMethod.POST})
    public String actHtmlAction(
            @PathVariable("cmd") String cmd, HttpServletRequest request, HttpServletResponse response, Model model) {

        requireAccess(request);

        String name = "hi-" + normalizeName(cmd);

        return execute(name, request, response, model);
    }
}
