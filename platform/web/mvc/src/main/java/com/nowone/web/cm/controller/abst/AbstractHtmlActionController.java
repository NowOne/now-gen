package com.nowone.web.cm.controller.abst;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.mvc.cm.http.action.impl.DefaultHttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;

public abstract class AbstractHtmlActionController extends AbstractHttpActionController {

    protected final CmActionExecutor<HttpParam, String> htmlActionExecutor;

    public AbstractHtmlActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, String> htmlActionExecutor,
            Validator commonValidator) {
        super(httpActionRegistry, commonValidator);

        this.htmlActionExecutor = htmlActionExecutor;
    }

    /**
     * Action 실행
     * @param name
     * @param request
     * @param response
     * @param model
     * @return
     */
    protected String execute(String name, HttpServletRequest request, HttpServletResponse response, Model model) {

        Validator validator = httpActionRegistry.getValidator(name, commonValidator);

        String actionName = httpActionRegistry.getActionName(name);

        HttpParam httpParam = new DefaultHttpParam(request, response, model, validator);

        return htmlActionExecutor.execute(actionName, httpParam);
    }
}
