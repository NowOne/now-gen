package com.nowone.common.service.impl;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.util.DateUtil;
import com.nowone.login.cmm.dto.LoginHistory;
import com.nowone.login.inter.LoginHistoryInterService;
import org.springframework.stereotype.Service;

@Service("defaultLogDataInterService")
public class DefaultLogDataInterService implements LogDataService {

    protected final LoginHistoryInterService loginHistoryInterService;

    public DefaultLogDataInterService(LoginHistoryInterService loginHistoryInterService) {
        this.loginHistoryInterService = loginHistoryInterService;
    }

    @Override
    public void addLog(String type, CmmDTO.Holder holder) {
        if (LOGIN_HISTORY.equals(type)) {
            addLoginHistory(holder);
        }
    }

    protected void addLoginHistory(CmmDTO.Holder holder) {

        long curTime = DateUtil.currentTime();

        String request = holder.get("firstStr");
        String sequence = holder.get("secondStr");
        CmRequestContext context = CmScopedHelper.ctx();
        if (request == null && sequence == null && context != null) {
            request = context.getRequestId();
            sequence = Integer.toString(context.nextRequestSeq());
        }
        LoginHistory.DTO dto = LoginHistory.DTO
                .builder()
                .compOid(holder.get("compOid"))
                .userOid(holder.get("userOid"))
                .userId(holder.get("userId"))
                .userName(holder.get("userName"))
                .clientOid(holder.get("clientOid"))
                .clientId(holder.get("clientId"))
                .loginIp(holder.get("remoteIp"))
                .sessionId(holder.get("sessionId"))
                .successYn(holder.get("successYn"))
                .userType(holder.get("userType"))
                .authType(holder.get("authType"))
                .message(holder.get("message"))
                .firstStr(request)
                .secondStr(sequence)
                .customInfo(holder.get("customInfo"))
                .insertUser(holder.get("insertUser"))
                .insertTime(curTime)
                .updateUser(holder.get("updateUser"))
                .updateTime(curTime)
                .build();

        loginHistoryInterService.add(dto);
    }
}
