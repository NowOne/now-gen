package com.nowone.web.mvc.controller;

import com.nowone.web.cm.controller.abst.AbstractCmErrorController;
import com.nowone.web.mvc.cm.http.service.ErrorHttpService;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.stereotype.Controller;

@Controller
public class DefaultErrorController extends AbstractCmErrorController implements ErrorController {

    protected HttpModelService httpModelService;

    public DefaultErrorController(ErrorHttpService errorHttpService) {
        super(errorHttpService);
    }
}
