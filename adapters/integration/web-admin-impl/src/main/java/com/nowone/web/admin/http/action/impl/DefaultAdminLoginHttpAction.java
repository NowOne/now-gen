package com.nowone.web.admin.http.action.impl;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.inter.AuthCodeInterService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;

@Service("defaultAdminLoginHttpAction")
public class DefaultAdminLoginHttpAction extends AbstractHtmlHttpAction {

    protected final HttpParamService paramHttpService;

    protected final String adminLoginProcessUrl;

    protected final String adminLoginSuccessUrl;

    protected final String adminLoginForm;

    public DefaultAdminLoginHttpAction(
            @Qualifier("adminHttpModelService") HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            @Value("${main.js.version:2.0.0}") String mainJsVersion,
            @Value("${main.file.version:202502200001}") String mainFileVersion,
            @Value("${ext.js.version:}") String extJsVersion,
            LoginInterService loginService,
            AuthCodeInterService authCodeService,
            HttpParamService paramHttpService,
            @Value("${url.admin.login.process:/mng/login/process}") String adminLoginProcessUrl,
            @Value("${url.admin.login.success:/adm}") String adminLoginSuccessUrl,
            @Value("${html.admin.login.form:admin/loginForm}") String adminLoginForm) {

        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, null, null);

        this.paramHttpService = paramHttpService;

        this.adminLoginProcessUrl = adminLoginProcessUrl;
        this.adminLoginSuccessUrl = adminLoginSuccessUrl;
        this.adminLoginForm = adminLoginForm;
    }

    protected String adminLoginForm(Model model, HttpServletRequest request) {

        String error = request.getParameter(CmParam.ERROR);
        String errorMsg = request.getParameter(CmParam.ERROR_MSG);

        if (StringCheck.isNotEmpty(error) && StringCheck.isEmpty(errorMsg)) {
            errorMsg = error;
        }

        if (StringCheck.isNotEmpty(error)) {
            model.addAttribute(CmParam.ERROR, error);
        }

        if (StringCheck.isNotEmpty(errorMsg)) {
            model.addAttribute(CmParam.ERROR_MSG, errorMsg);
        }

        setPublicModel(model, request);
        model.addAllAttributes(httpModelService.getRequestInfo(request));
        model.addAttribute("actionUrl", adminLoginProcessUrl);

        String pubKeyStr = httpModelService.getKeyPairService().publicToBase64();
        model.addAttribute("publicKey", pubKeyStr);

        return adminLoginForm;
    }

    protected String getLoginSuccessUrl() {
        return "redirect:" + adminLoginSuccessUrl;
    }

    @Override
    public String doGet(Model model, HttpServletRequest request, HttpServletResponse response) {

        if (isLogin(request)) {
            return getLoginSuccessUrl();
        }

        paramHttpService.saveGetParam(request);

        return adminLoginForm(model, request);
    }
}
