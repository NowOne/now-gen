package com.nowone.web.admin.http.action.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.web.mvc.cm.http.action.MenuHtmlAction;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;
import org.springframework.web.server.ResponseStatusException;

@Service("defaultAdminTemplateHtmlHttpAction")
public class DefaultAdminTemplateHtmlHttpAction extends AbstractHtmlHttpAction implements MenuHtmlAction {

    protected final CmAccessChecker accessChecker;

    public DefaultAdminTemplateHtmlHttpAction(
            @Qualifier("adminHttpModelService") HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            @Value("${site.base.path:/adm}") String basePath,
            @Value("${prefix.tpl:ttpl.admin.}") String prefixTpl,
            CmAccessChecker accessChecker) {

        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, basePath, prefixTpl);

        this.accessChecker = accessChecker;
    }

    /** 메뉴 전환은 현재 경로의 권한과 초기값만 준비한다. 미등록 경로를 홈으로 대체하지 않는다. */
    @Override
    public String prepareMenu(Model model, HttpServletRequest request) {
        if (!isLogin(request)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!checkUrlAccessible(request)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);

        String pageId = getPageId(request);
        String view = getProperty(pageId);
        if (view == null || !view.startsWith("admin/")) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        setPageModel(model, pageId, request);
        setPageConfig(model, pageId, request);
        return view;
    }

    @Override
    protected boolean checkUrlAccessible(HttpServletRequest request) {
        CmUserInfo userInfo = httpModelService.getLoginInfo(request);
        if (userInfo == null) {
            return false;
        }
        return accessChecker.check(userInfo.getOid(), getRequestPath(request));
    }
}
