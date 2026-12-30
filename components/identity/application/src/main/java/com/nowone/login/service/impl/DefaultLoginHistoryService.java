/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-30 11:49:21
 */

package com.nowone.login.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.login.cmm.dto.LoginHistory;
import com.nowone.login.persistence.LoginHistoryRepository;
import com.nowone.login.service.LoginHistoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginHistoryService")
public class DefaultLoginHistoryService extends AbstractCmService<LoginHistory.DTO, String, LoginHistoryRepository>
        implements LoginHistoryService {

    public DefaultLoginHistoryService(IdGenerator idGenerator, LoginHistoryRepository loginHistoryRepository) {
        super(idGenerator, loginHistoryRepository);
    }

    @Override
    @Transactional
    public LoginHistory.DTO add(LoginHistory.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        return super.add(dto);
    }
}
