package com.nowone.web.http.action.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.AuthCodeInterService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.security.PrivateKey;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;

@Slf4j
@Service("defaultLoginHttpAction")
public class DefaultLoginHttpAction extends AbstractHtmlHttpAction {

    protected final LoginInterService loginInterService;

    protected final LoginSessionInterService loginSessionInterService;

    protected final AuthCodeInterService authCodeInterService;

    protected final HttpParamService paramHttpService;

    protected final UserInfoInterService userInfoInterService;

    protected final HttpLoginSuccessService httpLoginSuccessService;

    protected final HttpLoginFailService httpLoginFailService;

    protected final SchemaInterService schemaInterService;

    protected final String loginSuccessUrl;

    protected final String loginFormHtml;

    protected final CmClientResolver cmClientResolver;

    public DefaultLoginHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            LoginInterService loginInterService,
            LoginSessionInterService loginSessionInterService,
            AuthCodeInterService authCodeInterService,
            HttpParamService paramHttpService,
            UserInfoInterService userInfoInterService,
            HttpLoginSuccessService httpLoginSuccessService,
            HttpLoginFailService httpLoginFailService,
            SchemaInterService schemaInterService,
            CmClientResolver cmClientResolver,
            @Value("${html.login.form:cm/loginForm}") String loginFormHtml,
            @Value("${url.login.success:/adm}") String loginSuccessUrl) {

        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, null, null);

        this.loginInterService = loginInterService;
        this.loginSessionInterService = loginSessionInterService;
        this.authCodeInterService = authCodeInterService;
        this.paramHttpService = paramHttpService;
        this.userInfoInterService = userInfoInterService;
        this.httpLoginSuccessService = httpLoginSuccessService;
        this.httpLoginFailService = httpLoginFailService;
        this.schemaInterService = schemaInterService;

        this.cmClientResolver = cmClientResolver;
        this.loginFormHtml = loginFormHtml;
        this.loginSuccessUrl = loginSuccessUrl;
    }

    protected Map<String, byte[]> decryptLoginParam(HttpServletRequest request) {

        String symKeyEnc = request.getParameter(CmParam.ENC_SYM_KEY);
        if (StringCheck.isEmpty(symKeyEnc)) {
            return Collections.emptyMap();
        }

        Map<String, String> encMap = new HashMap<>();
        encMap.put(CmParam.USER_ID_ENC, request.getParameter(CmParam.USER_ID_ENC));
        encMap.put(CmParam.USER_PW_ENC, request.getParameter(CmParam.USER_PW_ENC));
        encMap.put(CmParam.TWO_FACTOR_VALUE_ENC, request.getParameter(CmParam.TWO_FACTOR_VALUE_ENC));

        WebScriptCrypto webScriptCrypto = httpModelService.getWebScriptCrypto();
        PrivateKey privateKey = httpModelService.getKeyPairService().getPrivateKey();

        return webScriptCrypto.decryptMap(encMap, symKeyEnc, privateKey);
    }

    protected String loginForm(Model model, HttpServletRequest request) {
        setPublicModel(model, request);

        String pubKeyStr = httpModelService.getKeyPairService().publicToBase64();
        model.addAttribute("publicKey", pubKeyStr);

        String actionUrl = HttpUtil.getPath(request, false);

        model.addAttribute("actionUrl", actionUrl);

        return loginFormHtml;
    }

    /**
     * 사용자 인증후 처리 (실제 로그인 정보 입력 )
     * @param authResponse
     * @param request
     * @param response
     * @return
     */
    protected Login.Response afterAuth(
            AuthCheck.Response authResponse, HttpServletRequest request, HttpServletResponse response) {

        // HrUser.DTO hrUserDTO = hrUserCommonService.get(authResponse.getOid());

        Login.Info loginInfo = Login.Info.builder()
                .userId(authResponse.getUserId())
                .userOid(authResponse.getUserOid())
                .compOid(authResponse.getCompOid())
                .clientOid(cmClientResolver.require(authResponse.getUserOid(), null))
                .authMethod(CmConst.AuthMethod.IDPW)
                .build();

        Login.Request loginRequest =
                Login.Request.builder().loginDevice("WEB").info(loginInfo).build();

        HttpSession session = request.getSession(false);
        if (session != null) {
            String previousSid = (String) session.getAttribute(CmParam.SID);
            if (previousSid != null) {
                session.removeAttribute(CmParam.SID);
                loginSessionInterService.close(previousSid);
            }
        }
        Login.Response loginResponse = loginInterService.login(loginRequest);
        if (loginResponse == null || !loginResponse.isValid() || StringCheck.isEmpty(loginResponse.getSid())) {
            throw new CmException(CmErrorCode.INVALID_STATE);
        }
        String sid = loginResponse.getSid();
        try {
            String groupId = paramHttpService.getGroupId(request);
            paramHttpService.removeParamMap(request, groupId);
            return loginResponse;
        } catch (RuntimeException failure) {
            try {
                loginSessionInterService.close(sid);
            } catch (RuntimeException cleanup) {
                if (cleanup != failure) {
                    failure.addSuppressed(cleanup);
                }
            }
            throw failure;
        }
    }

    /**
     * 사용자가 유효한지 먼저 검사하고 compOid를 가져온다.
     * @param userId
     * @return
     */
    protected String getCompOidByUser(String userId) {
        Login.Request checkRequest = Login.Request.builder()
                .info(Login.Info.builder().userId(userId).build())
                .build();

        Login.Response checkResponse = loginInterService.validateUser(checkRequest);
        Login.Info loginUserInfo = checkResponse.getInfo();

        return loginUserInfo.getCompOid();
    }

    protected Login.Response login(HttpServletRequest request, HttpServletResponse response) {
        // String groupId = httpParamService.getGroupId(request);

        String userId = null;
        Map<String, byte[]> decMap = null;
        try {

            decMap = decryptLoginParam(request);

            userId = request.getParameter(CmParam.USER_ID);
            String pw = request.getParameter(CmParam.USER_PW);

            byte[] pwBytes = null;
            if (decMap.containsKey(CmParam.USER_ID_ENC)) {
                try {
                    userId = new String(decMap.get(CmParam.USER_ID_ENC), "UTF-8");
                } catch (Exception e) {
                    // do nothing
                }
            }

            if (decMap.containsKey(CmParam.USER_PW_ENC)) {
                pwBytes = decMap.get(CmParam.USER_PW_ENC);
            }

            request.setAttribute(CmParam.USER_ID, userId);

            String compOid = getCompOidByUser(userId);

            // 사용자에게 매핑된 schema로 변경
            String schemaId = schemaInterService.get(compOid, null);
            CmScopedHelper.ctx().setCompOid(compOid);
            CmScopedHelper.ctx().setSchemaId(schemaId != null ? schemaId : CmConst.Tenant.NO_SCHEMA);

            AuthCheck.Request authRequest = AuthCheck.Request.builder()
                    .userId(userId)
                    .passBytes(pwBytes)
                    .password(pw)
                    .build();

            AuthCheck.Response authResponse = loginInterService.authenticate(authRequest);

            // 비밀 번호 변경 여부
            if (authResponse.isChangePw()) {
                request.getSession().setAttribute(CmParam.CHANGE_PW, CmConst.YES);
            }

            return afterAuth(authResponse, request, response);

        } finally {
            if (decMap != null) {
                for (String key : decMap.keySet()) {
                    ClrUtil.clear(decMap.get(key));
                }
            }
        }
    }

    protected String getLoginSuccessUrl() {
        return "redirect:" + loginSuccessUrl;
    }

    @Override
    protected String doGet(Model model, HttpServletRequest request, HttpServletResponse response) {
        if (isLogin(request)) {
            return getLoginSuccessUrl();
        }

        paramHttpService.saveGetParam(request);

        return loginForm(model, request);
    }

    @Override
    protected String doPost(Model model, HttpServletRequest request, HttpServletResponse response) {
        if (isLogin(request)) {
            return getLoginSuccessUrl();
        }

        Login.Response loginResponse = null;
        try {
            loginResponse = login(request, response);

            Login.Info info = loginResponse.getInfo();
            CmUserInfo userInfo = userInfoInterService.get(info.getUserOid());
            request.setAttribute("USER_TYPE", userInfo.getUserType());
            request.setAttribute("AUTH_TYPE", info.getAuthMethod());
            httpLoginSuccessService.handle(userInfo, request, response, loginResponse.getSid());

            return getLoginSuccessUrl();

        } catch (Exception e) {
            if (loginResponse != null) {
                try {
                    loginSessionInterService.close(loginResponse.getSid());
                } catch (RuntimeException cleanup) {
                    if (cleanup != e) {
                        e.addSuppressed(cleanup);
                    }
                }
            }
            log.error(e.getMessage(), e);

            model.addAttribute("error_description", e.getMessage());

            String userId = request.getParameter(CmParam.USER_ID);
            if (StringCheck.isNotEmpty(userId)) {
                model.addAttribute("userId", userId);
            }

            CmException ce = null;
            if (e instanceof CmException) {
                ce = (CmException) e;
            } else {
                ce = new CmException(e);
            }

            try {
                httpLoginFailService.handle(ce, request, response);
            } catch (Exception ie) {
                // do noting
            }

            return loginForm(model, request);
        }
    }
}
