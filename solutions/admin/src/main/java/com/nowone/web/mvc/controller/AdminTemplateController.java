package com.nowone.web.mvc.controller;

import com.nowone.web.admin.controller.abst.AbstractAdminTemplateController;
import com.nowone.web.cm.http.action.HtmlAction;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;

@Controller
public class AdminTemplateController extends AbstractAdminTemplateController {

    public AdminTemplateController(@Qualifier("adminTemplateHtmlHttpAction") HtmlAction templateHtmlHttpAction) {
        super(templateHtmlHttpAction);
    }
}
