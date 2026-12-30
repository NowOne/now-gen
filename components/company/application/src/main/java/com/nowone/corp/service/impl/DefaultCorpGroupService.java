/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-08-17 10:25:41
 */

package com.nowone.corp.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.corp.cmm.dto.CorpGroup;
import com.nowone.corp.persistence.CorpGroupRepository;
import com.nowone.corp.service.CorpGroupService;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCorpGroupService")
public class DefaultCorpGroupService extends AbstractTreeService<CorpGroup.DTO, CorpGroupRepository>
        implements CorpGroupService {

    protected final EventPublisher eventPublisher;

    public DefaultCorpGroupService(
            IdGenerator idGenerator, CorpGroupRepository corpGroupRepository, EventPublisher eventPublisher) {
        super(idGenerator, corpGroupRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public CorpGroup.DTO add(CorpGroup.DTO dto) {
        // 부모 lock을 설정
        lockParentScope(dto.getParentOid());

        CorpGroup.DTO psDTO = processAdd(dto);

        CorpGroup.DTO savedDTO = super.add(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new CorpGroup.Event(CorpGroup.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public CorpGroup.DTO edit(CorpGroup.DTO dto) {
        CorpGroup.DTO beforeDTO = get(dto.getOid());

        CorpGroup.DTO psDTO = processEdit(dto);

        CorpGroup.DTO savedDTO = super.edit(psDTO);

        if (!Objects.equals(beforeDTO.getParentOid(), savedDTO.getParentOid())) {
            // 부모가 변경되 었으면
            Integer depthOffset = savedDTO.getNodeDepth() - beforeDTO.getNodeDepth();

            updateChildrenPath(savedDTO.getOid(), depthOffset);
        }

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new CorpGroup.Event(CorpGroup.Event.EDIT, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public CorpGroup.DTO remove(CorpGroup.DTO dto) {
        CorpGroup.DTO beforeDTO = get(dto.getOid());
        if (beforeDTO == null) {
            return null;
        }

        CorpGroup.DTO psDTO = processRemove(beforeDTO, true);

        CorpGroup.DTO savedDTO = super.edit(psDTO);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new CorpGroup.Event(CorpGroup.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public CorpGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {

        return processChangeParentOrder(
                oid,
                parentOid,
                preOid,
                (psDTO, parentDTO) -> {
                    // 이벤트 발행
                    if (!psDTO.getGroupType().equals(parentDTO.getGroupType())) {
                        // type은 변경 할 수 없다.
                        throw new CmException(CmErrorCode.TYPE_MISMATCH, new String[] {"groupType"});
                    }

                    return psDTO.toBuilder().groupType(parentDTO.getGroupType()).build();
                },
                (savedDTO, beforeDTO) -> {
                    // 이벤트 발행
                    if (eventPublisher != null) {
                        // 부모가 다를 경우
                        eventPublisher.publish(new CorpGroup.Event(CorpGroup.Event.PATH_CHANGE, savedDTO, beforeDTO));
                    }
                });
    }

    @Override
    @Transactional
    public CorpGroup.DTO changeUseYn(String oid, String useYn) {

        return processChangeUseYn(oid, useYn, (sDTO, oDTO) -> {
            // 이벤트 발행
            if (eventPublisher != null) {
                eventPublisher.publish(new CorpGroup.Event(CorpGroup.Event.USE_YN_CHANGE, sDTO, oDTO));
            }
        });
    }
}
