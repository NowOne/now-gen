/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.service.FlmFileItemService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultFlmFileItemService")
public class DefaultFlmFileItemService extends AbstractCmService<FlmFileItem.DTO, String, FlmFileItemRepository>
        implements FlmFileItemService {

    protected final EventPublisher eventPublisher;

    public DefaultFlmFileItemService(
            IdGenerator idGenerator,
            FlmFileItemRepository flmFileItemRepository,
            EventPublisher eventPublisher,
            com.nowone.flm.persistence.FlmAttachRepository flmAttachRepository) {
        super(idGenerator, flmFileItemRepository);

        this.flmAttachRepository = flmAttachRepository;
        this.eventPublisher = eventPublisher;
    }

    private final com.nowone.flm.persistence.FlmAttachRepository flmAttachRepository;

    private void protect(FlmFileItem.DTO item) {
        if (item != null && item.getFileOid() != null && flmAttachRepository.getForUpdate(item.getFileOid()) != null)
            throw new IllegalArgumentException("글 또는 임시 첨부로 사용 중인 원본은 직접 변경하거나 삭제할 수 없습니다.");
    }

    @Override
    @Transactional
    public FlmFileItem.DTO add(FlmFileItem.DTO dto) {

        /*
        if(StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }
        */

        protect(dto);
        FlmFileItem.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileItem.Event(FlmFileItem.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileItem.DTO edit(FlmFileItem.DTO dto) {
        FlmFileItem.DTO preDTO = get(dto.getOid());

        protect(preDTO);
        protect(dto);
        FlmFileItem.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {

            eventPublisher.publish(new FlmFileItem.Event(FlmFileItem.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileItem.DTO remove(FlmFileItem.DTO dto) {
        FlmFileItem.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        protect(beforeDTO);
        FlmFileItem.DTO removedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileItem.Event(FlmFileItem.Event.REMOVE, removedDTO, beforeDTO));
        }

        return removedDTO;
    }
}
