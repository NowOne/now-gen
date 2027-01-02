/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.persistence.HrGroupMetaRepository;
import com.nowone.hr.service.HrGroupMetaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultHrGroupMetaService")
public class DefaultHrGroupMetaService extends AbstractCmService<HrGroupMeta.DTO, String, HrGroupMetaRepository>
        implements HrGroupMetaService {

    protected final EventPublisher eventPublisher;
    private HrFieldPolicy fieldPolicy = new HrFields(null, java.util.Optional.empty());

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void fields(HrFieldPolicy policy) {
        fieldPolicy = policy;
    }

    private final CmValidator<ValidTarget<HrGroupMeta.DTO>> hrGroupMetaValidator;

    public DefaultHrGroupMetaService(
            IdGenerator idGenerator,
            HrGroupMetaRepository hrGroupMetaRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrGroupMeta.DTO>> hrGroupMetaValidator) {
        super(idGenerator, hrGroupMetaRepository);

        this.eventPublisher = eventPublisher;
        this.hrGroupMetaValidator = hrGroupMetaValidator;
    }

    @Override
    @Transactional
    public HrGroupMeta.DTO add(HrGroupMeta.DTO dto) {
        hrGroupMetaValidator.validate(new ValidTarget<>(dto), "add");
        fieldPolicy.check("group", null, dto.getMetaType(), dto.getMetaValue());

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        HrGroupMeta.DTO savedDTO = repository.add(dto);

        if (eventPublisher != null) {
            eventPublisher.publish(
                    new HrGroupMeta.Event(HrGroupMeta.Event.ADD, savedDTO, dto, HrConst.CacheKey.groupEventParams()));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public HrGroupMeta.DTO edit(HrGroupMeta.DTO dto) {
        hrGroupMetaValidator.validate(new ValidTarget<>(dto), "edit");

        HrGroupMeta.DTO beforeDTO = get(dto.getOid());
        if (beforeDTO != null)
            fieldPolicy.check(
                    "group",
                    beforeDTO.getMetaType(),
                    dto.getMetaType(),
                    dto.getMetaValue() != null ? dto.getMetaValue() : beforeDTO.getMetaValue());
        HrGroupMeta.DTO savedDTO = super.edit(dto);

        if (eventPublisher != null) {
            eventPublisher.publish(new HrGroupMeta.Event(
                    HrGroupMeta.Event.EDIT, savedDTO, beforeDTO, HrConst.CacheKey.groupEventParams()));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public HrGroupMeta.DTO remove(HrGroupMeta.DTO dto) {
        HrGroupMeta.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null || CmConst.ItemStatus.DISABLED.equals(beforeDTO.getItemStatus())) {
            return beforeDTO;
        }

        // 원본 값과 소유자를 보존하고, 일반 수정 이벤트를 거치지 않고 삭제 결과만 발행한다.
        fieldPolicy.check("group", beforeDTO.getMetaType(), null, beforeDTO.getMetaValue());
        HrGroupMeta.DTO removedDTO = repository.edit(HrGroupMeta.DTO
                .builder()
                .oid(beforeDTO.getOid())
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser(dto.getUpdateUser())
                .build());

        if (eventPublisher != null) {
            eventPublisher.publish(new HrGroupMeta.Event(
                    HrGroupMeta.Event.REMOVE, removedDTO, beforeDTO, HrConst.CacheKey.groupEventParams()));
        }

        return removedDTO;
    }
}
