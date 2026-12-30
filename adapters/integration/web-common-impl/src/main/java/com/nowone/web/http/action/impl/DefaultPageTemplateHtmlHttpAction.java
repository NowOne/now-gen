package com.nowone.web.http.action.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.validation.SmartValidator;

@Service("defaultPageTemplateHtmlHttpAction")
public class DefaultPageTemplateHtmlHttpAction extends AbstractHtmlHttpAction {

    protected final CmAccessChecker accessChecker;

    public DefaultPageTemplateHtmlHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            CmAccessChecker accessChecker,
            @Value("${site.page.base.path:/page}") String basePath,
            @Value("${prefix.page.tpl:ttpl.page.}") String prefixTpl) {

        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, basePath, prefixTpl);

        this.accessChecker = accessChecker;
    }

    /**
     * 로그인 여부로 판단
     */
    @Override
    protected boolean checkUrlAccessible(HttpServletRequest request) {
        CmUserInfo userInfo = httpModelService.getLoginInfo(request);
        if (userInfo == null) {
            return false;
        }

        return true;
    }
}
