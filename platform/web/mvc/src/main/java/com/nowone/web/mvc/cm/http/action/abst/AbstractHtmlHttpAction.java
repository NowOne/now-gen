package com.nowone.web.mvc.cm.http.action.abst;

import com.nowone.cm.service.ErrorMsgService;
import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.abst.AbstractTemplateHttpService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;

public abstract class AbstractHtmlHttpAction extends AbstractTemplateHttpService implements HtmlAction {

    public AbstractHtmlHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            Validator validator,
            String basePath,
            @Value("${prefix.tpl:ttpl.admin.}") String prefixTpl) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, basePath, prefixTpl);
    }

    /**
     * get으로 요청시는 전체 페이지를 보낸다.
     */
    protected String doGet(Model model, HttpServletRequest request, HttpServletResponse response) {
        return getHtml(model, request, response);
    }

    /**
     * post 요청시는 fragment 부분만 보낸다.
     */
    protected String doPost(Model model, HttpServletRequest request, HttpServletResponse response) {
        return postHtml(model, request, response);
    }

    @Override
    public String perform(HttpParam param) {
        HttpServletRequest request = param.getRequest();
        HttpServletResponse response = param.getResponse();

        Model model = param.getModel();

        if (param.getMethod().equals("GET")) {
            return doGet(model, request, response);
        }

        return doPost(model, request, response);
    }
}
