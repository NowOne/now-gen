package com.nowone.web.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.util.NetUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service("defaultHttpLoginFailService")
public class DefaultHttpLoginFailService implements HttpLoginFailService {

    protected final LogDataService logDataService;

    protected final CmMessages cmMessageService;

    protected final String serverName;

    protected final String serverIp;

    protected final String defaultCompOid;

    public DefaultHttpLoginFailService(
            LogDataService logDataService,
            CmMessages cmMessageService,
            @Value("${ssx.default.compoid:no_company}") String defaultCompOid,
            @Value("${ssx.server.name:nowone server:}") String serverName) {
        this.logDataService = logDataService;
        this.cmMessageService = cmMessageService;

        this.defaultCompOid = defaultCompOid;
        this.serverName = serverName != null ? serverName : "";
        this.serverIp = NetUtil.getLocalIp();
    }

    protected String getServerIp() {
        return serverIp;
    }

    protected String getServerName() {
        return serverName;
    }

    protected void loginHistory(CmException ce, HttpServletRequest request, HttpServletResponse response) {

        try {
            String userOid = (String) request.getAttribute("USER_OID");
            String userId = (String) request.getAttribute(CmParam.USER_ID);
            String compOid = (String) request.getAttribute("COMP_OID");
            String sessionId = request.getSession().getId();
            String remoteIp = HttpUtil.getRemoteIp(request);
            String userType = request.getAttribute("USER_TYPE") != null
                    ? (String) request.getAttribute("USER_TYPE")
                    : CmConst.UserType.ADMIN;
            String authType = request.getAttribute("AUTH_TYPE") != null
                    ? (String) request.getAttribute("AUTH_TYPE")
                    : CmConst.AuthMethod.IDPW;

            if (ce.getData("compOid") != null) {
                compOid = (String) ce.getData("compOid");
            }

            if (ce.getData("userId") != null) {
                userId = (String) ce.getData("userId");
            }

            if (StringCheck.isEmpty(compOid)) {
                compOid = this.defaultCompOid;
            }

            String message = cmMessageService.i18n(ce, request);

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
            log.error("User login History Error", e);
        }
    }

    protected void doAdminHandle(CmException ce, HttpServletRequest request, HttpServletResponse response) {

        loginHistory(ce, request, response);
    }

    protected void doUserHandle(CmException ce, HttpServletRequest request, HttpServletResponse response) {

        loginHistory(ce, request, response);
    }

    @Override
    public void handle(CmException ce, HttpServletRequest request, HttpServletResponse response) {

        String userType = (String) request.getAttribute("USER_TYPE");
        if (CmConst.UserType.ADMIN.equals(userType)) {
            doAdminHandle(ce, request, response);
        } else {
            doUserHandle(ce, request, response);
        }
    }
}
