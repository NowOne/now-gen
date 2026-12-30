package com.nowone.web.service.impl;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.constant.AuditLogEvent;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.http.service.abst.AbstractHttpLoginSuccessService;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.NetUtil;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service("defaultHttpLoginSuccessService")
public class DefaultHttpLoginSuccessService extends AbstractHttpLoginSuccessService {

    protected final AmModelInterService amModelInterService;

    protected final LogDataService logDataService;

    protected final CmMessages cmMessageService;

    protected final SchemaInterService schemaInterService;

    protected final String serverName;

    protected final String serverIp;

    public DefaultHttpLoginSuccessService(
            AmModelInterService amModelInterService,
            LogDataService logDataService,
            CmMessages cmMessageService,
            SchemaInterService schemaInterService,
            @Value("${ssx.server.name:nowone server:}") String serverName) {
        this.amModelInterService = amModelInterService;
        this.logDataService = logDataService;
        this.cmMessageService = cmMessageService;
        this.schemaInterService = schemaInterService;

        this.serverName = serverName != null ? serverName : "";
        this.serverIp = NetUtil.getLocalIp();
    }

    protected String getServerIp() {
        return serverIp;
    }

    protected String getServerName() {
        return serverName;
    }

    protected void loginHistory(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response) {

        try {
            String userOid = userInfo.getOid();

            String compOid = userInfo.getCompOid();
            String userId = userInfo.getUserId();
            String userName = userInfo.getUserName();
            String sessionId = request.getSession().getId();
            String remoteIp = HttpUtil.getRemoteIp(request);
            String userType = request.getAttribute("USER_TYPE") != null
                    ? (String) request.getAttribute("USER_TYPE")
                    : CmConst.UserType.ADMIN;
            String authType = request.getAttribute("AUTH_TYPE") != null
                    ? (String) request.getAttribute("AUTH_TYPE")
                    : CmConst.AuthMethod.IDPW;

            CmmDTO.Holder holder = CmmDTO.Holder.builder()
                    .data("compOid", compOid)
                    .data("userOid", userOid)
                    .data("userId", userId)
                    .data("userName", userName)
                    .data("sessionId", sessionId)
                    .data("remoteIp", remoteIp)
                    .data("userType", userType)
                    .data("authType", authType)
                    .data("successYn", CmConst.YES)
                    .data("insertUser", userOid)
                    .data("updateUser", userOid)
                    .build();

            logDataService.addLog(LogDataService.LOGIN_HISTORY, holder);

        } catch (Exception e) {
            log.error("User login History Error", e);
        }
    }

    protected void addAuditLog(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response) {

        if (logDataService == null) {
            log.error("SecurityAuthenticationSuccessHandler : logDataService == null");
            return;
        }

        try {
            String userOid = userInfo.getOid();
            String compOid = userInfo.getCompOid();
            String userId = userInfo.getUserId();
            String remoteIp = HttpUtil.getRemoteIp(request);
            String userType = request.getAttribute("USER_TYPE") != null
                    ? (String) request.getAttribute("USER_TYPE")
                    : CmConst.UserType.ADMIN;
            String authType = request.getAttribute("AUTH_TYPE") != null
                    ? (String) request.getAttribute("AUTH_TYPE")
                    : CmConst.AuthMethod.IDPW;

            String auditlogEvent = AuditLogEvent.USER_AUTH;
            String msgCode = "audit.event.user.auth";
            if (CmConst.UserType.ADMIN.equals(userType)) {
                auditlogEvent = AuditLogEvent.ADMIN_AUTH;
                msgCode = "audit.event.admin.auth";
            }

            String description = cmMessageService.i18n(msgCode, request);

            long curTime = DateUtil.currentTime();

            CmmDTO.Holder holder = CmmDTO.Holder.builder()
                    .data("compOid", compOid)
                    .data("eventType", auditlogEvent)
                    .data("entityData", userId)
                    .data("serverName", getServerName())
                    .data("remoteIp", remoteIp)
                    .data("description", description)
                    .data("authType", authType)
                    .data("serverIp", getServerIp())
                    .data("userType", userType)
                    .data("userOid", userOid)
                    .data("userId", userId)
                    .data("successYn", CmConst.YES)
                    .data("eventTime", curTime)
                    .data("insertTime", curTime)
                    // .data("useYn", CmConst.YES)
                    .build();

            logDataService.addLog(LogDataService.LOGIN_HISTORY, holder);

        } catch (Exception e) {
            log.error("User login Audit Log Error", e);
        }
    }

    @Override
    protected void afterHandle(
            CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response, String sid) {
        request.getSession(false).setAttribute(CmParam.SID, sid);
        loginHistory(userInfo, request, response);
    }

    /**
     * 세션 고정 공격(Session Fixation)을 방지하기 위해 SID 등 세션 속성을 유지하며 기존 HTTP 세션 ID를 변경한다.
     * Servlet 3.1 이상 지원
     *
     * @param request
     */
    protected void changeSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            // 기존 세션 ID만 새로 발급 (속성들은 유지되고 세션 ID만 바뀜)
            request.changeSessionId();
        }
    }

    @Override
    public CmUserInfo doHandle(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response) {

        String compOid = userInfo.getCompOid();
        String userOid = userInfo.getOid();

        List<String> roleList = amModelInterService.listRoles(userOid);

        List<String> permList = amModelInterService.listPerms(userOid);

        log.info("role list size:{}", roleList.size());
        log.info("perm list size:{}", permList.size());

        if (compOid != null) {
            request.getSession().setAttribute(CmConst.SESSION_COMPOID, compOid);

            String schemaId = schemaInterService.get(compOid, CmConst.Tenant.NO_SCHEMA);
            request.getSession().setAttribute(CmConst.SESSION_SCHEMA, schemaId);
        }

        changeSession(request);

        return userInfo;
    }
}
