package com.nowone.web.mvc.controller;

import com.nowone.cm.action.CmActionExecutor;
import com.nowone.web.admin.controller.abst.AbstractAdminHttpActionController;
import com.nowone.web.cm.http.action.HttpActionRegistry;
import com.nowone.web.cm.http.action.HttpParam;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.validation.Validator;

@Controller
public class AdminHtmlActionController extends AbstractAdminHttpActionController {

    public AdminHtmlActionController(
            HttpActionRegistry httpActionRegistry,
            CmActionExecutor<HttpParam, String> htmlActionExecutor,
            @Qualifier("commonValidator") Validator commonValidator) {
        super(httpActionRegistry, htmlActionExecutor, commonValidator);
    }
}
