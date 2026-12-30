/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.persistence.AmPermSubjectRepository;
import com.nowone.am.service.AmPermSubjectCondService;
import com.nowone.am.service.AmPermSubjectService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmPermSubjectService")
public class DefaultAmPermSubjectService extends AbstractCmService<AmPermSubject.DTO, String, AmPermSubjectRepository>
        implements AmPermSubjectService {

    protected final AmPermSubjectCondService amPermSubjectCondService;

    protected final EventPublisher eventPublisher;

    public DefaultAmPermSubjectService(
            IdGenerator idGenerator,
            AmPermSubjectRepository amPermSubjectRepository,
            AmPermSubjectCondService amPermSubjectCondService,
            EventPublisher eventPublisher) {
        super(idGenerator, amPermSubjectRepository);

        this.amPermSubjectCondService = amPermSubjectCondService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmPermSubject.DTO add(AmPermSubject.DTO dto) {

        String oid = dto.getOid();

        AmPermSubject.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            oid = newOid();
            builder.oid(oid);
        }

        if ("ATTR".equals(dto.getSubjectType())) {
            // perm_subject_cond 에서 조건 입력
            builder.subjectOid("ATTR");
        }

        dto = builder.build();

        AmPermSubject.DTO savedDTO = super.add(dto);
        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermSubject.Event(AmPermSubject.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPermSubject.DTO remove(AmPermSubject.DTO dto) {
        AmPermSubject.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmPermSubject.DTO removedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermSubject.Event(AmPermSubject.Event.REMOVE, removedDTO, beforeDTO));
        }

        return removedDTO;
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO addCond(AmPermSubjectCond.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        AmPermSubjectCond.DTO savedDTO = amPermSubjectCondService.add(dto);

        updateCondCount(savedDTO.getPermSubjectOid());

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermSubjectCond.Event(AmPermSubjectCond.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO removeCond(String oid) {
        AmPermSubjectCond.DTO dto = amPermSubjectCondService.get(oid);

        if (dto == null) {
            return null;
        }

        AmPermSubjectCond.DTO removedDTO = amPermSubjectCondService.remove(dto);

        updateCondCount(dto.getPermSubjectOid());

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermSubjectCond.Event(AmPermSubjectCond.Event.REMOVE, removedDTO, dto));
        }

        return dto;
    }

    @Override
    @Transactional
    public int updateCondCount(String oid) {
        SearchParam sp = SearchParam.builder().addColumn("permSubjectOid", oid).build();

        long count = amPermSubjectCondService.count(sp);
        int condCount = (int) count;

        AmPermSubject.DTO dto =
                AmPermSubject.DTO.builder().oid(oid).condCount(condCount).build();

        edit(dto);

        return condCount;
    }
}
