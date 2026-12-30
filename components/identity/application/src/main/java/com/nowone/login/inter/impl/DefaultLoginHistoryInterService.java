package com.nowone.login.inter.impl;

import com.nowone.login.cmm.dto.LoginHistory;
import com.nowone.login.inter.LoginHistoryInterService;
import com.nowone.login.service.LoginHistoryService;
import org.springframework.stereotype.Service;

@Service("defaultLoginHistoryInterService")
public class DefaultLoginHistoryInterService implements LoginHistoryInterService {

    protected final LoginHistoryService loginHistoryService;

    public DefaultLoginHistoryInterService(LoginHistoryService loginHistoryService) {
        this.loginHistoryService = loginHistoryService;
    }

    @Override
    public LoginHistory.DTO add(LoginHistory.DTO dto) {
        return loginHistoryService.add(dto);
    }
}
