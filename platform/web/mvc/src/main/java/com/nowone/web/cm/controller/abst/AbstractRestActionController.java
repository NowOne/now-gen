package com.nowone.web.cm.controller.abst;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.mvc.cm.http.action.impl.DefaultHttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;

public abstract class AbstractRestActionController extends AbstractHttpActionController {

    protected final CmActionExecutor<HttpParam, ResponseEntity<?>> restActionExecutor;

    public AbstractRestActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, ResponseEntity<?>> restActionExecutor,
            Validator commonValidator) {
        super(httpActionRegistry, commonValidator);

        this.restActionExecutor = restActionExecutor;
    }

    /**
     * Action 실행
     * @param name
     * @param request
     * @param response
     * @param model
     * @return
     */
    protected ResponseEntity<?> execute(
            String name, HttpServletRequest request, HttpServletResponse response, Model model) {

        Validator validator = httpActionRegistry.getValidator(name, commonValidator);

        String actionName = httpActionRegistry.getActionName(name);

        HttpParam httpParam = new DefaultHttpParam(request, response, model, validator);

        return restActionExecutor.execute(actionName, httpParam);
    }
}
