/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-10-13 17:58:01
 */

package com.nowone.login.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.login.cmm.dto.LoginConfig;
import com.nowone.login.persistence.LoginConfigRepository;
import com.nowone.login.service.LoginConfigService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginConfigService")
public class DefaultLoginConfigService extends AbstractCmService<LoginConfig.DTO, String, LoginConfigRepository>
        implements LoginConfigService {

    protected final EventPublisher eventPublisher;

    public DefaultLoginConfigService(
            IdGenerator idGenerator, LoginConfigRepository loginConfigRepository, EventPublisher eventPublisher) {
        super(idGenerator, loginConfigRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public LoginConfig.DTO add(LoginConfig.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        LoginConfig.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new LoginConfig.Event(LoginConfig.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public LoginConfig.DTO edit(LoginConfig.DTO dto) {
        LoginConfig.DTO preDTO = get(dto.getOid());

        LoginConfig.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {

            eventPublisher.publish(new LoginConfig.Event(LoginConfig.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public LoginConfig.DTO remove(LoginConfig.DTO dto) {
        LoginConfig.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        LoginConfig.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new LoginConfig.Event(LoginConfig.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }
}
