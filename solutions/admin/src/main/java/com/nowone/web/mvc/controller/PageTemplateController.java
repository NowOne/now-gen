package com.nowone.web.mvc.controller;

import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.controller.abst.AbstractPageTemplateController;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;

@Controller
public class PageTemplateController extends AbstractPageTemplateController {

    public PageTemplateController(@Qualifier("pageTemplateHtmlHttpAction") HtmlAction templateHtmlHttpAction) {
        super(templateHtmlHttpAction);
    }
}
