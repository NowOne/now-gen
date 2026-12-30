package com.nowone.web.admin.http.action.impl;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;

@Slf4j
@Service("defaultAdminChangePwHttpAction")
public class DefaultAdminChangePwHttpAction extends AbstractHtmlHttpAction {

    protected final PasswordInterService passwordService;

    protected final String changePasswordFormHtml;

    protected final String loginSuccessUrl;

    public DefaultAdminChangePwHttpAction(
            @Qualifier("adminHttpModelService") HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            PasswordInterService passwordService,
            ConversionService conversionService,
            SmartValidator validator,
            @Value("${html.admin.change.password.form:admin/changePasswordForm}") String changePasswordFormHtml,
            @Value("${url.admin.login.success:/adm}") String loginSuccessUrl) {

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

    protected String changePW(Model model, HttpServletRequest request, HttpServletResponse response) {
        CmUserInfo userInfo = getLoginInfo(request);

        Map<String, byte[]> decMap = null;
        try {
            decMap = decryptChangePwParam(request);
            PasswordChange.apply(passwordService, userInfo, decMap);
            return "redirect:" + getLoginSuccessUrl(request);
        } catch (Exception e) {
            log.error("admin change pw:: {}", e);

            CmException cme = CmException.of(e);

            String errorId = cme.getErrorId();
            String msgId = cme.getMsgId();

            String errorMsg = cmMessageService.i18n(msgId, request);
            if (errorMsgService.isSimple(errorId)) {
                errorMsg = cmMessageService.i18n(CmErrorCode.PASSWORD_CHANGE_ERROR.getMsgId(), request);
            }

            model.addAttribute(CmParam.ERROR, errorId);
            model.addAttribute(CmParam.ERROR_MSG, errorMsg);

            return changePwForm(model, request);

        } finally {
            if (decMap != null) {
                decMap.clear();
            }
        }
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

        return changePW(model, request, response);
    }
}
