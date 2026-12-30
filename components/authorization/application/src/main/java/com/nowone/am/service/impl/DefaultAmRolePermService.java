/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 17:09:18
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.am.persistence.AmRolePermRepository;
import com.nowone.am.service.AmRolePermService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmRolePermService")
public class DefaultAmRolePermService extends AbstractCmService<AmRolePerm.DTO, String, AmRolePermRepository>
        implements AmRolePermService {

    protected final EventPublisher eventPublisher;

    public DefaultAmRolePermService(
            IdGenerator idGenerator, AmRolePermRepository amRolePermRepository, EventPublisher eventPublisher) {
        super(idGenerator, amRolePermRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmRolePerm.DTO add(AmRolePerm.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        AmRolePerm.DTO savedDTO = super.add(dto);

        if (eventPublisher != null) {
            eventPublisher.publish(new AmRolePerm.Event(AmRolePerm.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmRolePerm.DTO edit(AmRolePerm.DTO dto) {

        AmRolePerm.DTO preDTO = get(dto.getOid());
        if (preDTO == null) {
            return null;
        }

        AmRolePerm.DTO savedDTO = super.edit(dto);

        if (eventPublisher != null) {
            eventPublisher.publish(new AmRolePerm.Event(AmRolePerm.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmRolePerm.DTO remove(AmRolePerm.DTO dto) {
        AmRolePerm.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmRolePerm.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRolePerm.Event(AmRolePerm.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }
}
