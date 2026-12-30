/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:53
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.persistence.AmPermSubjectCondRepository;
import com.nowone.am.service.AmPermSubjectCondService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmPermSubjectCondService")
public class DefaultAmPermSubjectCondService
        extends AbstractCmService<AmPermSubjectCond.DTO, String, AmPermSubjectCondRepository>
        implements AmPermSubjectCondService {

    protected final EventPublisher eventPublisher;

    public DefaultAmPermSubjectCondService(
            IdGenerator idGenerator,
            AmPermSubjectCondRepository amPermSubjectCondRepository,
            EventPublisher eventPublisher) {
        super(idGenerator, amPermSubjectCondRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO add(AmPermSubjectCond.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        AmPermSubjectCond.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermSubjectCond.Event(AmPermSubjectCond.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO remove(AmPermSubjectCond.DTO dto) {
        AmPermSubjectCond.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmPermSubjectCond.DTO removedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermSubjectCond.Event(AmPermSubjectCond.Event.REMOVE, removedDTO, beforeDTO));
        }

        return dto;
    }
}
