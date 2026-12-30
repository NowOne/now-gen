package com.nowone.web.cm.controller.abst;

import com.nowone.cm.util.StringCheck;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.validation.Validator;
import org.springframework.web.server.ResponseStatusException;

public abstract class AbstractHttpActionController {

    protected final HttpActionRegistry httpActionRegistry;

    protected final Validator commonValidator;

    public AbstractHttpActionController(HttpActionRegistry httpActionRegistry, Validator commonValidator) {
        this.httpActionRegistry = httpActionRegistry;

        this.commonValidator = commonValidator;
    }

    protected String normalizeName(String name) {
        if (StringCheck.isEmpty(name)) {
            throw new IllegalArgumentException("Unknown action name is empty! ");
        }

        return name.trim().replaceAll("^/|/$", "").replace("/", "-");
    }

    protected boolean checkAccess(HttpServletRequest request) {
        return false;
    }

    protected void requireAccess(HttpServletRequest request) {
        if (!checkAccess(request)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    protected String getRequestPath(HttpServletRequest request) {
        return HttpUtil.getRequestPath(request);
    }
}
