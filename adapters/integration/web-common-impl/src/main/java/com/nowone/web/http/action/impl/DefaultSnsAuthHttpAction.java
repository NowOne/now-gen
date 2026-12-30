package com.nowone.web.http.action.impl;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmClientRoutes;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.sns.service.OauthSnsAuthService;
import com.nowone.cm.sns.service.SnsServiceResolver;
import com.nowone.cm.util.RandomUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.UuidUtil;
import com.nowone.web.mvc.cm.http.action.abst.AbstractHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.SmartValidator;
import org.springframework.web.util.UrlPathHelper;
import org.springframework.web.util.WebUtils;

/**
 * SNS 회원가입 및 로그인
 *
 */
@Service("defaultSnsAuthHttpAction")
public class DefaultSnsAuthHttpAction extends AbstractHtmlHttpAction {

    private final CmClientRoutes cmClientRoutes;

    protected final HttpParamService paramHttpService;

    protected final SnsServiceResolver snsServiceResolver;

    protected final String loginSuccessUrl;

    public DefaultSnsAuthHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            SmartValidator validator,
            SnsServiceResolver snsServiceResolver,
            HttpParamService paramHttpService,
            CmClientRoutes cmClientRoutes,
            @Value("${url.login.success:/adm}") String loginSuccessUrl) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator, null, null);

        this.snsServiceResolver = snsServiceResolver;
        this.paramHttpService = Objects.requireNonNull(paramHttpService, "paramHttpService");
        this.cmClientRoutes = Objects.requireNonNull(cmClientRoutes, "cmClientRoutes");
        this.loginSuccessUrl = loginSuccessUrl;
    }

    protected String getLoginSuccessUrl() {
        return "redirect:" + loginSuccessUrl;
    }

    @Override
    protected String doGet(Model model, HttpServletRequest request, HttpServletResponse response) {
        boolean loggedIn = isLogin(request);

        if (loggedIn) {
            return getLoginSuccessUrl();
        }

        // 인증 시작 시 세션 그룹과 콜백 검증 값은 서버에서만 발급한다.
        if ("true".equalsIgnoreCase(request.getParameter("link"))
                || request.getParameterMap().keySet().stream()
                        .anyMatch(key -> CmParam.PARAM_CM_CACHE_GROUP_ID.equals(key)
                                || CmParam.STATE.equals(key)
                                || key.startsWith(CmParam.STATE + ":")
                                || CmParam.NONCE.equals(key)
                                || "userOid".equals(key))) {
            throw new CmException(CmErrorCode.INVALID_STATE);
        }
        String alkSite = (String) request.getAttribute("site");
        if (StringCheck.isEmpty(alkSite)) {
            throw new CmException(CmErrorCode.PARAM_NOT_FOUND, new String[] {"site"});
        }

        OauthSnsAuthService snsAuthService = snsServiceResolver.get(alkSite);

        if (snsAuthService == null) {
            throw new CmException(CmErrorCode.SNS_SITE_NOT_SUPPORTED, new String[] {alkSite});
        }

        String clientId = snsAuthService.getClientId();
        if (clientId == null || clientId.isBlank()) {
            throw new CmException(CmErrorCode.INVALID_STATE);
        }

        String nowStr = System.currentTimeMillis() + "";

        String state = UuidUtil.v4ToBase64Url();
        String nonce = RandomUtil.getBase64Url(16);

        // 공급자 URL 생성에 실패하면 기존 인증 문맥을 유지한다.
        String authUrl = snsAuthService.getAuthUrl(state, nonce);

        // 범용 GET 저장의 재사용 시간 안에도 이번 요청의 인증 값만 게시한다.
        var params = new HashMap<String, String>();
        params.put(CmParam.CLIENT_ID, clientId);
        // 콜백의 경로가 달라도 최초 요청에서 식별한 앱을 다시 검증할 수 있도록 state에 보관한다.
        String clientOid = cmClientRoutes.select(
                request.getServerName(),
                UrlPathHelper.defaultInstance.getPathWithinApplication(request),
                request.getParameter(CmParam.CLIENT_OID));
        if (clientOid != null) {
            params.put(CmParam.CLIENT_OID, clientOid);
        }
        params.put(CmParam.STATE + ":" + state, nowStr);
        params.put(CmParam.NONCE, nonce);

        var session = request.getSession();
        synchronized (WebUtils.getSessionMutex(session)) {
            if (session.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID) instanceof String previous
                    && paramHttpService.getParamMapValue(request, previous, CmParam.STATE + ":" + previous) != null) {
                paramHttpService.removeParamMap(request, previous);
            }
            paramHttpService.setGroupId(request, state);
            paramHttpService.setParamMap(request, state, params);
        }

        return "redirect:" + authUrl;
    }
}
