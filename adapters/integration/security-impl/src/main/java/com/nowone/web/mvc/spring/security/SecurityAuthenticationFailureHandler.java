package com.nowone.web.mvc.spring.security;

import com.nowone.cm.constant.AuditLogEvent;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmConst.UserType;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.dto.CmmResponse;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.NetUtil;
import com.nowone.cm.util.UrlUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

public class SecurityAuthenticationFailureHandler implements AuthenticationFailureHandler {

    private static final Logger logger = LoggerFactory.getLogger(SecurityAuthenticationFailureHandler.class);

    protected final LogDataService logDataService;

    protected final ErrorMsgService errorMsgService;

    protected final String loginUrl;
    protected final String errorUrl;

    protected final CmMessages cmMessageService;

    protected final String serverName;

    protected final String serverIp;

    protected final String defaultCompOid;

    public SecurityAuthenticationFailureHandler(LogDataService logDataService) {
        this(logDataService, null);
    }

    public SecurityAuthenticationFailureHandler(LogDataService logDataService, String loginUrl) {
        this(logDataService, loginUrl, null);
    }

    public SecurityAuthenticationFailureHandler(LogDataService logDataService, String loginUrl, String errorUrl) {
        this(logDataService, loginUrl, errorUrl, null, null, null);
    }

    public SecurityAuthenticationFailureHandler(
            LogDataService logDataService,
            String loginUrl,
            String errorUrl,
            CmMessages cmMessageService,
            String defaultCompOid,
            String serverName) {

        this(logDataService, loginUrl, errorUrl, cmMessageService, defaultCompOid, serverName, null);
    }

    public SecurityAuthenticationFailureHandler(
            LogDataService logDataService,
            String loginUrl,
            String errorUrl,
            CmMessages cmMessageService,
            String defaultCompOid,
            String serverName,
            ErrorMsgService errorMsgService) {

        this.logDataService = logDataService;

        this.errorMsgService = errorMsgService;

        this.cmMessageService = cmMessageService;

        this.loginUrl = loginUrl != null ? loginUrl : "/login";
        this.errorUrl = errorUrl != null ? errorUrl : "/error";

        this.defaultCompOid = defaultCompOid != null ? defaultCompOid : "no_company";

        this.serverName = serverName != null ? serverName : "";

        this.serverIp = NetUtil.getLocalIp();
    }

    protected boolean isErrorMsgSimple() {
        return errorMsgService.isSimple();
    }

    protected boolean isErrorMsgSimple(String errorId) {
        return errorMsgService.isSimple(errorId);
    }

    protected boolean isAjax(HttpServletRequest request) {
        return HttpUtil.isAjax(request);
    }

    protected String getUrl(HttpServletRequest request, String url) {
        return HttpUtil.getContextPathUrl(request, url);
    }

    protected String getServerIp() {
        return serverIp;
    }

    protected String getServerName() {
        return this.serverName;
    }

    protected String getDefaultCompOid() {
        return this.defaultCompOid;
    }

    /** 인증 실패 시 현재 HTTP 세션에 연결된 접속을 종료하고 세션을 무효화한다. */
    public static void closeSession(
            HttpServletRequest request,
            HttpServletResponse response,
            LoginSessionInterService loginSessionInterService) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                loginSessionInterService.close((String) session.getAttribute(CmParam.SID));
            } catch (RuntimeException failure) {
                logger.warn("인증 실패 세션 접속 종료 실패 type={}", failure.getClass().getSimpleName());
            } finally {
                new SecurityContextLogoutHandler().logout(request, response, null);
            }
        }
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {

        // loginHistory(request, response, exception);
        // addAuditLog(request, response, exception);

        String userType = CmConst.UserType.ADMIN.equals((String) request.getAttribute("USER_TYPE")) ? "am" : "ur";

        String errorId = CmErrorCode.USER_LOGIN_ERROR.getErrorId();

        if (isAjax(request)) {
            Throwable cause = exception.getCause();
            logger.error("SecurityAuthenticationFailureHandler.onAuthenticationFailure", cause);

            String errorMsg = CmErrorCode.USER_LOGIN_ERROR.getMsgId();
            if (cmMessageService != null) {
                errorMsg = cmMessageService.i18n(CmErrorCode.USER_LOGIN_ERROR.getMsgId(), request);
            }
            // ajax 일 경우
            CmmResponse.DTO<Map<String, Object>> errorDTO =
                    new CmmResponse.DTO<Map<String, Object>>(false, errorId, errorMsg);

            String result = JsonUtil.objectToString(errorDTO);
            response.getWriter().print(result);
            response.getWriter().flush();

            return;
        }

        if (exception instanceof SecurityAuthenticationException) {

            errorId = ((SecurityAuthenticationException) exception).getErrorId();

            Throwable cause = exception.getCause();
            String logMsg = errorId;
            String redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + errorId;

            if (cause instanceof CmException) {
                CmException e = (CmException) cause;

                // String description = "Error:" + exception.getMessage();
                // if( cmMessageService != null) {
                //	description = cmMessageService.i18n(msgCode, request);

                if (CmErrorCode.USER_PASSWORD_INCORRECT.isEqual(errorId)) {
                    Object failCount = e.getDataMap().get(CmParam.LOGIN_FAIL_COUNT);
                    logMsg += " fail_count:" + failCount;

                    if (isErrorMsgSimple(errorId)) {
                        String errorMsg = cmMessageService.i18n(CmErrorCode.USER_LOGIN_ERROR.getMsgId(), request);

                        redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + CmErrorCode.USER_LOGIN_ERROR.getErrorId()
                                + "&" + CmParam.ERROR_MSG + "=" + UrlUtil.encode(errorMsg);
                    } else {
                        String errorMsg = cmMessageService.i18n(e, request) + "(fail_count:" + failCount + ")";
                        redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + errorId + "&" + CmParam.ERROR_MSG + "="
                                + UrlUtil.encode(errorMsg);
                    }

                } else if (CmErrorCode.USER_ACCOUNT_IS_SLEEPER.isEqual(errorId)) {

                    logMsg += " User Sleeper";
                    redirectUrl = errorUrl + "?" + CmParam.ERROR + "=" + errorId + "&u_t=" + userType;
                } else if (CmErrorCode.USER_ACCOUNT_IS_LOCKED.isEqual(errorId)) {

                    logMsg += " User locked";
                    if (e.getDataMap() != null && e.getDataMap().containsKey(CmParam.LOGIN_FAIL_COUNT)) {
                        logMsg += ", fail_count:" + e.getDataMap().get(CmParam.LOGIN_FAIL_COUNT);
                    }

                    redirectUrl = errorUrl + "?" + CmParam.ERROR + "=" + errorId + "&u_t=" + userType;
                } else if (CmErrorCode.IP_NOT_ALLOWED.isEqual(errorId)) {

                    logMsg += "ip not allowed";
                    redirectUrl = errorUrl + "?" + CmParam.ERROR + "=" + CmErrorCode.ACCESS_DENIED.getErrorId();
                } else {

                    if (isErrorMsgSimple(errorId)) {
                        String errorMsg = cmMessageService.i18n(CmErrorCode.USER_LOGIN_ERROR.getMsgId(), request);

                        redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + CmErrorCode.USER_LOGIN_ERROR.getErrorId()
                                + "&" + CmParam.ERROR_MSG + "=" + UrlUtil.encode(errorMsg);
                    } else {
                        String errorMsg = cmMessageService.i18n(e, request);
                        redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + errorId + "&" + CmParam.ERROR_MSG + "="
                                + UrlUtil.encode(errorMsg);
                    }
                }

            } else {

                if (isErrorMsgSimple(errorId)) {
                    String errorMsg = cmMessageService.i18n(CmErrorCode.USER_LOGIN_ERROR.getMsgId(), request);

                    redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + CmErrorCode.USER_LOGIN_ERROR.getErrorId() + "&"
                            + CmParam.ERROR_MSG + "=" + UrlUtil.encode(errorMsg);
                } else {
                    String msgId = ((SecurityAuthenticationException) exception).getMsgId();
                    String errorMsg = cmMessageService.i18n(msgId, request);
                    redirectUrl = loginUrl + "?" + CmParam.ERROR + "=" + errorId + "&" + CmParam.ERROR_MSG + "="
                            + UrlUtil.encode(errorMsg);
                }
            }

            logger.error(logMsg, cause);

            response.sendRedirect(getUrl(request, redirectUrl));

            return;
        }

        logger.error("errorCode:" + errorId + ", msg:{}", exception.getMessage(), exception);

        if (isErrorMsgSimple(errorId)) {
            response.sendRedirect(
                    getUrl(request, loginUrl) + "?" + CmParam.ERROR + "=" + CmErrorCode.USER_LOGIN_ERROR.getErrorId());
        } else {
            response.sendRedirect(getUrl(request, loginUrl) + "?" + CmParam.ERROR + "=" + errorId);
        }
    }

    protected void loginHistory(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) {

        try {

            String userOid = (String) request.getAttribute("USER_OID");
            String userId = (String) request.getAttribute(CmParam.USER_ID);
            String sessionId = request.getSession().getId();
            String remoteIp = HttpUtil.getRemoteIp(request);
            String userType = (String) request.getAttribute("USER_TYPE");
            String authType = (String) request.getAttribute("AUTH_TYPE");
            String compOid = (String) request.getAttribute("COMP_OID");

            if (exception instanceof SecurityAuthenticationException sae) {
                if (userId == null) {
                    userId = sae.getUserId();
                }

                if (compOid == null) {
                    compOid = sae.getCompOid();
                }
            }

            if (compOid == null) {
                compOid = this.getDefaultCompOid();
            }

            String message = exception.getMessage();
            if (cmMessageService != null && exception instanceof SecurityAuthenticationException) {
                SecurityAuthenticationException sae = (SecurityAuthenticationException) exception;
                if (sae.getErrorId() != null) {
                    message = cmMessageService.i18n(sae.getMsgId(), sae.getMsgArgs(), request);
                }

                if (sae.getCompOid() != null) {
                    compOid = sae.getCompOid();
                }
            }

            CmmDTO.Holder holder = CmmDTO.Holder.builder()
                    .data("compOid", compOid)
                    .data("userOid", userOid)
                    .data("userId", userId)
                    .data("sessionId", sessionId)
                    .data("remoteIp", remoteIp)
                    .data("userType", userType)
                    .data("authType", authType)
                    .data("successYn", CmConst.NO)
                    .data("message", message)
                    .build();

            logDataService.addLog(LogDataService.LOGIN_HISTORY, holder);
        } catch (Exception e) {
            logger.error("User login History Error", e);
        }
    }

    protected void addAuditLog(
            HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) {

        if (logDataService == null) {
            logger.error("SecurityAuthenticationFailureHandler : logDataService == null");
            return;
        }

        try {
            String userId = (String) request.getAttribute(CmParam.USER_ID);
            String remoteIp = HttpUtil.getRemoteIp(request);
            String userType = (String) request.getAttribute("USER_TYPE");
            String userOid = (String) request.getAttribute("USER_OID");

            String auditlogEvent = AuditLogEvent.USER_AUTH;
            String msgCode = "audit.event.user.auth";
            if (UserType.ADMIN.equals(userType)) {
                auditlogEvent = AuditLogEvent.ADMIN_AUTH;
                msgCode = "audit.event.admin.auth";
            }

            String description = "Error:" + exception.getMessage();
            if (cmMessageService != null) {
                description = cmMessageService.i18n(msgCode, request);
                if (exception instanceof SecurityAuthenticationException) {
                    SecurityAuthenticationException sae = (SecurityAuthenticationException) exception;
                    if (sae.getErrorId() != null) {

                        if (CmErrorCode.USER_ACCOUNT_IS_LOCKED.isEqual(sae.getErrorId())) {

                            if (CmConst.UserType.ADMIN.equals(userType)) {
                                auditlogEvent = AuditLogEvent.ADMIN_LOCK;
                                msgCode = "audit.event.admin.lock";
                            } else {
                                auditlogEvent = AuditLogEvent.USER_LOCK;
                                msgCode = "audit.event.user.lock";
                            }

                            description = cmMessageService.i18n(msgCode, request);
                        }

                        description += ", Error:" + cmMessageService.i18n(sae.getMsgId(), sae.getMsgArgs(), request);
                    } else {
                        description += ", Error:" + exception.getMessage();
                    }

                } else {
                    description += ", Error:" + exception.getMessage();
                }
            }

            long curTime = DateUtil.currentTime();

            CmmDTO.Holder holder = CmmDTO.Holder.builder()
                    .data("eventType", auditlogEvent)
                    .data("entityData", userId)
                    .data("serverName", getServerName())
                    .data("accessIp", remoteIp)
                    .data("description", description)
                    .data("serverIp", getServerIp())
                    .data("userId", userId)
                    .data("successYn", CmConst.NO)
                    .data("userOid", userOid)
                    .data("eventTime", curTime)
                    .data("insertTime", curTime)
                    .build();

            logDataService.addLog(LogDataService.LOGIN_HISTORY, holder);
        } catch (Exception e) {
            logger.error("User login Audit Log Error", e);
        }
    }
}
