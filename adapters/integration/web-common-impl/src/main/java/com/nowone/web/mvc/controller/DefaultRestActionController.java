package com.nowone.web.mvc.controller;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.web.cm.controller.abst.AbstractRestActionController;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Validator;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DefaultRestActionController extends AbstractRestActionController {

    private final HttpLoggedInfoService loggedInfoInterService;

    private final CmAccessChecker accessChecker;

    public DefaultRestActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, ResponseEntity<?>> restActionExecutor,
            @Qualifier("commonValidator") Validator commonValidator,
            HttpLoggedInfoService loggedInfoInterService,
            CmAccessChecker accessChecker) {
        super(httpActionRegistry, restActionExecutor, commonValidator);
        this.loggedInfoInterService = loggedInfoInterService;
        this.accessChecker = accessChecker;
    }

    @Override
    protected boolean checkAccess(HttpServletRequest request) {
        CmUserInfo userInfo = loggedInfoInterService.loginUser(request);
        return userInfo != null && accessChecker.check(userInfo.getOid(), getRequestPath(request));
    }

    @RequestMapping(
            value = "/api/hi/{*cmd}",
            method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<?> executeRest(
            @PathVariable("cmd") String cmd, HttpServletRequest request, HttpServletResponse response) {

        requireAccess(request);

        String name = "api-hi-" + normalizeName(cmd);

        return execute(name, request, response, null);
    }
}
