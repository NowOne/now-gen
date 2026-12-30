/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-25 08:08:37
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.am.persistence.AmRoleRepository;
import com.nowone.am.service.AmRoleService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmRoleService")
public class DefaultAmRoleService extends AbstractCmService<AmRole.DTO, String, AmRoleRepository>
        implements AmRoleService {

    protected final EventPublisher eventPublisher;

    public DefaultAmRoleService(
            IdGenerator idGenerator, AmRoleRepository amRoleRepository, EventPublisher eventPublisher) {
        super(idGenerator, amRoleRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmRole.DTO add(AmRole.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        AmRole.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRole.Event(AmRole.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmRole.DTO edit(AmRole.DTO dto) {
        AmRole.DTO preDTO = get(dto.getOid());
        if (preDTO == null) {
            return null;
        }

        AmRole.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRole.Event(AmRole.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmRole.DTO remove(AmRole.DTO dto) {
        AmRole.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmRole.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmRole.Event(AmRole.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    public Map<String, List<String>> listRoleAll() {
        return repository.listRoleAll();
    }

    @Override
    public List<String> listRoleByUser(String userOid) {
        return repository.listRoleByUser(userOid);
    }
}
