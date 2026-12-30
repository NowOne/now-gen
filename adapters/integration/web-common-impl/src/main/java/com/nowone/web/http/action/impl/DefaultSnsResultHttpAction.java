package com.nowone.web.http.action.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.sns.service.OauthSnsAuthService;
import com.nowone.cm.sns.service.SnsInterService;
import com.nowone.cm.sns.service.SnsServiceResolver;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.AuthCodeInterService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;
import org.springframework.web.util.WebUtils;

/**
 * SNS OAuth / 연동 콜백은 기본적으로 리다이렉트 기반이라 GET 요청으로 들어오는 경우가 많습니다.
 * 반면 Apple 로그인(Sign in with Apple)은 인증 결과나 사용자 정보(code, state, user 등)를 전달할 때 response_mode=form_post를 사용하는 경우가 흔해, 콜백 엔드포인트로 POST 요청이 날아올 수 있습니다.
 * 원칙적으로 콜백은 GET만 받되, Apple(alkSite.equals("apple"))에 한해서만 POST도 허용
 * SNS 회원가입 및 로그인
 *
 */
@Service("defaultSnsResultHttpAction")
public class DefaultSnsResultHttpAction extends AbstractHtmlHttpAction {

    protected final LoginInterService loginInterService;

    protected final AuthCodeInterService authCodeInterService;

    private static final String LOGIN_CLIENT = DefaultSnsResultHttpAction.class.getName() + ".client";

    private record LoginClient(String id, String oid) {}

    protected final HttpParamService paramHttpService;

    protected final SnsInterService snsInterService;

    protected final UserInfoInterService userInfoInterService;

    protected final HttpLoginSuccessService httpLoginSuccessService;

    protected final LoginSessionInterService loginSessionInterService;

    protected final SnsServiceResolver snsServiceResolver;

    /** 기본 client 정보 */
    protected final CmClientResolver cmClientResolver;

    protected final String defaultClientId;

    protected final String loginSuccessUrl;
    protected final String loginFormHtml;

    public DefaultSnsResultHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            SnsServiceResolver snsServiceResolver,
            SnsInterService snsInterService,
            LoginInterService loginInterService,
            AuthCodeInterService authCodeInterService,
            HttpParamService paramHttpService,
            UserInfoInterService userInfoInterService,
            HttpLoginSuccessService httpLoginSuccessService,
            CmClientResolver cmClientResolver,
            LoginSessionInterService loginSessionInterService,
            @Value("${default.client.id:sso_client}") String defaultClientId,
            @Value("${html.login.form:cm/loginForm}") String loginFormHtml,
            @Value("${url.login.success:/adm}") String loginSuccessUrl) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, null, null);

        this.snsServiceResolver = snsServiceResolver;
        this.loginInterService = loginInterService;
        this.snsInterService = snsInterService;
        this.authCodeInterService = authCodeInterService;
        this.paramHttpService = Objects.requireNonNull(paramHttpService, "paramHttpService");
        this.userInfoInterService = userInfoInterService;
        this.httpLoginSuccessService = httpLoginSuccessService;
        this.loginSessionInterService = loginSessionInterService;

        this.cmClientResolver = cmClientResolver;
        this.defaultClientId = defaultClientId;

        this.loginFormHtml = loginFormHtml;
        this.loginSuccessUrl = loginSuccessUrl;
    }

    protected String loginForm(Model model, HttpServletRequest request) {
        setPublicModel(model, request);

        // httpModelService.getLoginUrl()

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

        LoginClient client = (LoginClient) request.getAttribute(LOGIN_CLIENT);
        String clientId = client == null ? null : client.id();
        String clientOid = cmClientResolver.require(authResponse.getUserOid(), client == null ? null : client.oid());

        if (StringCheck.isEmpty(clientId)) {
            clientId = this.defaultClientId;
        }

        Login.Info loginInfo = Login.Info.builder()
                .userId(authResponse.getUserId())
                .userOid(authResponse.getUserOid())
                .compOid(authResponse.getCompOid())
                .clientOid(clientOid)
                .clientId(clientId)
                .authMethod(authResponse.getAuthMethod())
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
        return loginInterService.login(loginRequest);
    }

    protected Login.Response login(SnsUserInfo snsUserInfo, HttpServletRequest request, HttpServletResponse response) {

        String alkType = "SNS";
        String alkSite = snsUserInfo.getAlkSite();
        String alkId = snsInterService.hashCode(snsUserInfo.getSubject());

        AuthCheck.Request authRequest = AuthCheck.Request.builder()
                .alkType(alkType)
                .alkSite(alkSite)
                .alkId(alkId)
                .authMethod(CmConst.AuthMethod.ALK)
                .build();

        AuthCheck.Response authResponse = loginInterService.authenticate(authRequest);

        return afterAuth(authResponse, request, response);
    }

    protected String getLoginSuccessUrl() {
        return "redirect:" + loginSuccessUrl;
    }

    /**
     * 새로운 SNS 정보 등록
     * @param userOid
     * @param snsUserInfo
     * @param request
     * @return
     */
    protected CmUserInfo newSnsUser(String userOid, SnsUserInfo snsUserInfo, HttpServletRequest request) {
        return snsInterService.newSnsUser(userOid, snsUserInfo);
    }

    @Override
    protected String doGet(Model model, HttpServletRequest request, HttpServletResponse response) {
        return handleCallback(model, request, response);
    }

    @Override
    protected String doPost(Model model, HttpServletRequest request, HttpServletResponse response) {
        return handleCallback(model, request, response);
    }

    /** GET 및 Apple form_post만 같은 state 소비 경계를 통과시킨다. Apple GET은 기존 호환으로 허용한다. */
    protected String handleCallback(Model model, HttpServletRequest request, HttpServletResponse response) {
        try {
            String alkSite = (String) request.getAttribute("site");
            if (StringCheck.isEmpty(alkSite)) {
                throw new CmException(CmErrorCode.PARAM_NOT_FOUND, new String[] {"site"});
            }

            OauthSnsAuthService snsAuthService = snsServiceResolver.get(alkSite);
            if (snsAuthService == null) {
                throw new CmException(CmErrorCode.SNS_SITE_NOT_SUPPORTED, new String[] {alkSite});
            }

            // apple은 POST 허용
            if (!"GET".equals(request.getMethod())
                    && !("POST".equals(request.getMethod()) && "apple".equals(alkSite))) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }

            String code = request.getParameter(CmParam.AUTH_CODE);
            boolean denied = "access_denied".equals(request.getParameter(CmParam.ERROR));
            if (!denied && (code == null || code.isBlank())) {
                throw new CmException(CmErrorCode.PARAM_NOT_FOUND, new String[] {"code"});
            }

            String state = request.getParameter("state");
            if (StringCheck.isEmpty(state)) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }

            Map<String, String> params = consumeState(request, state);
            String checkTimeStr = params.get(CmParam.STATE + ":" + state);

            if (StringCheck.isEmpty(checkTimeStr)) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }

            long now = DateUtil.currentTime();
            long checkTime = Long.parseLong(checkTimeStr);

            if (now > (checkTime + 300000)) {
                // 5분 지났으면 시간 초과
                throw new CmException(CmErrorCode.TIME_EXPIRED);
            }

            boolean loggedIn = isLogin(request);

            CmUserInfo userInfo = loggedIn ? getLoginInfo(request) : null;
            String userOid = userInfo == null ? null : userInfo.getOid();

            if (loggedIn && (userOid == null || userOid.isBlank())) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }

            String nonce = params.get(CmParam.NONCE);
            if (StringCheck.isEmpty(nonce)) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }
            // 동의 취소도 현재 세션의 요청을 한 번만 소비한다. 코드가 함께 와도 교환하지 않는다.
            if (denied) {
                throw CmException.builder()
                        .errorCode(CmErrorCode.ACCESS_DENIED)
                        .statusCode(HttpServletResponse.SC_BAD_REQUEST)
                        .build();
            }
            request.setAttribute(
                    LOGIN_CLIENT, new LoginClient(params.get(CmParam.CLIENT_ID), params.get(CmParam.CLIENT_OID)));
            SnsUserInfo snsUserInfo = snsAuthService.snsUserInfo(code, state, nonce);
            if (loggedIn) {
                cmClientResolver.require(userOid, params.get(CmParam.CLIENT_OID));
                String ownerOid = snsInterService.getUserOid(snsUserInfo);
                if (ownerOid == null) {
                    // 로그인 되어 있는 상태에서 새로운 SNS 등록을 위해서
                    newSnsUser(userOid, snsUserInfo, request);
                } else if (!ownerOid.equals(userOid)) {
                    throw new CmException(CmErrorCode.SNS_FAILED);
                }

                // 로그인 성공
                return getLoginSuccessUrl();
            }

            if (!snsInterService.isExist(snsUserInfo)) {
                newSnsUser(null, snsUserInfo, request);
            }

            return processLogin(snsUserInfo, model, request, response);
        } finally {
            request.removeAttribute(LOGIN_CLIENT);
        }
    }

    /** 현재 세션의 인증 요청만 한 번 꺼낸다. 이전 콜백은 새 요청을 지울 수 없다. */
    private Map<String, String> consumeState(HttpServletRequest request, String state) {
        var session = request.getSession(false);
        if (session == null) {
            throw new CmException(CmErrorCode.INVALID_STATE);
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            if (!state.equals(session.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID))) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }
            Map<String, String> params = paramHttpService.removeParamMap(request, state);
            if (params == null) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }
            session.removeAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID);
            return params;
        }
    }

    protected String processLogin(
            SnsUserInfo snsUserInfo, Model model, HttpServletRequest request, HttpServletResponse response) {

        Login.Response loginResponse = login(snsUserInfo, request, response);

        if (loginResponse == null || !loginResponse.isValid() || StringCheck.isEmpty(loginResponse.getSid())) {
            throw new CmException(CmErrorCode.INVALID_STATE);
        }
        String sid = loginResponse.getSid();
        try {
            Login.Info info = loginResponse.getInfo();
            CmUserInfo userInfo = userInfoInterService.get(info.getUserOid());
            if (userInfo == null) {
                throw new CmException(CmErrorCode.USER_NOT_FOUND);
            }

            // HR 조회 결과에 회사가 없을 수 있으므로 접속 등록 시 검증한 계정의 회사로 이력과 세션을 설정한다.
            if (userInfo.getCompOid() != null
                    && info.getCompOid() != null
                    && !userInfo.getCompOid().equals(info.getCompOid())) {
                throw new CmException(CmErrorCode.INVALID_STATE);
            }
            if (userInfo.getCompOid() == null) {
                userInfo = userInfo.toBuilder().compOid(info.getCompOid()).build();
            }
            request.setAttribute("USER_TYPE", userInfo.getUserType());
            request.setAttribute("AUTH_TYPE", info.getAuthMethod());
            httpLoginSuccessService.handle(userInfo, request, response, sid);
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

        return getLoginSuccessUrl();
    }
}
