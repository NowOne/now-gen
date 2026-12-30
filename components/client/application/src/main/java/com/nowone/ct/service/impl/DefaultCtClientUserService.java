/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:36
 */

package com.nowone.ct.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.ct.cmm.dto.CtClientUser;
import com.nowone.ct.persistence.CtClientUserRepository;
import com.nowone.ct.service.CtClientUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCtClientUserService")
public class DefaultCtClientUserService extends AbstractCmService<CtClientUser.DTO, String, CtClientUserRepository>
        implements CtClientUserService {

    protected final EventPublisher eventPublisher;

    public DefaultCtClientUserService(
            IdGenerator idGenerator, CtClientUserRepository ctClientUserRepository, EventPublisher eventPublisher) {
        super(idGenerator, ctClientUserRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public CtClientUser.DTO add(CtClientUser.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CtClientUser.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClientUser.Event(CtClientUser.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CtClientUser.DTO edit(CtClientUser.DTO dto) {
        CtClientUser.DTO preDTO = get(dto.getOid());

        CtClientUser.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClientUser.Event(CtClientUser.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CtClientUser.DTO remove(CtClientUser.DTO dto) {
        CtClientUser.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CtClientUser.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClientUser.Event(CtClientUser.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    @Override
    public CtClientUser.DTO get(String clientOid, String userOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("clientOid", clientOid)
                .addColumn("userOid", userOid)
                .build();

        return getFirst(searchParam);
    }
}
