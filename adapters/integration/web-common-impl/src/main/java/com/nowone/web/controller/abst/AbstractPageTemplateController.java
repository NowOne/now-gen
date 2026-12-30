package com.nowone.web.controller.abst;

import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.mvc.cm.http.action.impl.DefaultHttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 일반 페이지 템플릿 페이지
 */
public abstract class AbstractPageTemplateController {

    protected final HtmlAction templateHtmlHttpAction;

    public AbstractPageTemplateController(HtmlAction templateHtmlHttpAction) {
        this.templateHtmlHttpAction = templateHtmlHttpAction;
    }

    @GetMapping(value = "${url.page.tpl.url:/page/**}")
    public String getHtml(Model model, HttpServletRequest request, HttpServletResponse response) {

        HttpParam param = new DefaultHttpParam(request, response, model);

        return templateHtmlHttpAction.perform(param);
    }

    @PostMapping(value = "${url.page.tpl.url:/page/**}")
    public String postHtml(Model model, HttpServletRequest request, HttpServletResponse response) {

        HttpParam param = new DefaultHttpParam(request, response, model);

        return templateHtmlHttpAction.perform(param);
    }
}
