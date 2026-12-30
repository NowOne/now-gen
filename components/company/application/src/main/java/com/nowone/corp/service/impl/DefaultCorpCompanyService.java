/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 10:57:30
 */

package com.nowone.corp.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.persistence.CorpCompanyRepository;
import com.nowone.corp.service.CorpCompanyService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCorpCompanyService")
public class DefaultCorpCompanyService extends AbstractCmService<CorpCompany.DTO, String, CorpCompanyRepository>
        implements CorpCompanyService {

    protected final EventPublisher eventPublisher;

    public DefaultCorpCompanyService(
            IdGenerator idGenerator, CorpCompanyRepository corpCompanyRepository, EventPublisher eventPublisher) {
        super(idGenerator, corpCompanyRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public CorpCompany.DTO add(CorpCompany.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CorpCompany.DTO savedDTO = super.add(dto);

        // add event
        eventPublisher.publish(new CorpCompany.Event(CorpCompany.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public void addAll(List<CorpCompany.DTO> dtoList) {

        if (dtoList == null || dtoList.isEmpty()) {
            return;
        }

        for (CorpCompany.DTO dto : dtoList) {
            add(dto);
        }
    }

    @Override
    @Transactional
    public CorpCompany.DTO edit(CorpCompany.DTO dto) {
        CorpCompany.DTO savedDTO = super.edit(dto);

        // edit event
        eventPublisher.publish(new CorpCompany.Event(CorpCompany.Event.EDIT, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CorpCompany.DTO remove(CorpCompany.DTO dto) {
        CorpCompany.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CorpCompany.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new CorpCompany.Event(CorpCompany.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    public CorpCompany.DTO getById(String compId) {
        SearchParam searchParam =
                SearchParam.builder().addColumn("compId", compId).build();

        return getFirst(searchParam);
    }

    @Override
    public String getOid(String compId) {
        return repository.getOid(compId);
    }
}
