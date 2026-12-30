package com.nowone.web.mvc.spring.security.service;

import com.nowone.cm.dto.CmmDTO;

public interface SecurityLogService {

    void addAuditEvent(CmmDTO.Holder holder);

    void addLoginHistory(CmmDTO.Holder holder);
}
