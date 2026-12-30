/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:23
 */

package com.nowone.ct.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.ct.cmm.dto.CtClientUri;
import com.nowone.ct.persistence.CtClientUriRepository;
import com.nowone.ct.service.CtClientUriService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCtClientUriService")
public class DefaultCtClientUriService extends AbstractCmService<CtClientUri.DTO, String, CtClientUriRepository>
        implements CtClientUriService {

    protected final EventPublisher eventPublisher;

    public DefaultCtClientUriService(
            IdGenerator idGenerator, CtClientUriRepository ctClientUriRepository, EventPublisher eventPublisher) {
        super(idGenerator, ctClientUriRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public CtClientUri.DTO add(CtClientUri.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CtClientUri.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClientUri.Event(CtClientUri.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CtClientUri.DTO edit(CtClientUri.DTO dto) {
        CtClientUri.DTO preDTO = get(dto.getOid());

        CtClientUri.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClientUri.Event(CtClientUri.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CtClientUri.DTO remove(CtClientUri.DTO dto) {
        CtClientUri.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CtClientUri.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClientUri.Event(CtClientUri.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    @Override
    public CtClientUri.DTO get(String clientOid, String uriType) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("clientOid", clientOid)
                .addColumn("uriType", uriType)
                .build();

        return getFirst(searchParam);
    }
}
