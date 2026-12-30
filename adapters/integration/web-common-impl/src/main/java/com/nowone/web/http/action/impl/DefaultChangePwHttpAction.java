package com.nowone.web.http.action.impl;

import com.nowone.cm.service.ErrorMsgService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.web.http.action.PasswordChange;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;

@Service("defaultChangePwHttpAction")
public class DefaultChangePwHttpAction extends AbstractHtmlHttpAction {

    protected final PasswordInterService passwordService;

    protected final String changePasswordFormHtml;

    protected final String loginSuccessUrl;

    public DefaultChangePwHttpAction(
            @Qualifier("httpModelService") HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            PasswordInterService passwordService,
            @Value("${html.change.password.form:cm/changePasswordForm}") String changePasswordFormHtml,
            @Value("${url.login.success:/}") String loginSuccessUrl) {

        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, null, null);

        this.passwordService = passwordService;

        this.loginSuccessUrl = loginSuccessUrl;

        this.changePasswordFormHtml = changePasswordFormHtml;
    }

    protected Map<String, byte[]> decryptChangePwParam(HttpServletRequest request) {
        return PasswordChange.decrypt(
                request::getParameter,
                (fields, key) -> httpModelService
                        .getWebScriptCrypto()
                        .decryptMap(
                                fields,
                                key,
                                httpModelService.getKeyPairService().getPrivateKey()));
    }

    protected String getLoginSuccessUrl(HttpServletRequest request) {
        return loginSuccessUrl;
    }

    protected String changePwForm(Model model, HttpServletRequest request) {
        setPublicModel(model, request);

        String pubKeyStr = httpModelService.getKeyPairService().publicToBase64();
        model.addAttribute("publicKey", pubKeyStr);

        String actionUrl = HttpUtil.getPath(request, false);

        model.addAttribute("actionUrl", actionUrl);

        return changePasswordFormHtml;
    }

    protected String doGet(Model model, HttpServletRequest request, HttpServletResponse response) {

        if (!isLogin(request)) {
            return "redirect:" + getLoginUrl(request);
        }

        return changePwForm(model, request);
    }

    protected String doPost(Model model, HttpServletRequest request, HttpServletResponse response) {

        if (!isLogin(request)) {
            return getLoginUrl(request);
        }

        PasswordChange.apply(passwordService, getLoginInfo(request), decryptChangePwParam(request));
        return "redirect:" + getLoginSuccessUrl(request);
    }
}
