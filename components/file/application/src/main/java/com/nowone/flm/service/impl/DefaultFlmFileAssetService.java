/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-09-06 10:59:13
 */

package com.nowone.flm.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.flm.cmm.dto.FlmFileAsset;
import com.nowone.flm.persistence.FlmFileAssetRepository;
import com.nowone.flm.service.FlmFileAssetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultFlmFileAssetService")
public class DefaultFlmFileAssetService extends AbstractCmService<FlmFileAsset.DTO, String, FlmFileAssetRepository>
        implements FlmFileAssetService {

    protected final EventPublisher eventPublisher;

    public DefaultFlmFileAssetService(
            IdGenerator idGenerator, FlmFileAssetRepository flmFileAssetRepository, EventPublisher eventPublisher) {
        super(idGenerator, flmFileAssetRepository);

        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public FlmFileAsset.DTO add(FlmFileAsset.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        FlmFileAsset.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileAsset.Event(FlmFileAsset.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileAsset.DTO edit(FlmFileAsset.DTO dto) {
        FlmFileAsset.DTO preDTO = get(dto.getOid());

        FlmFileAsset.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {

            eventPublisher.publish(new FlmFileAsset.Event(FlmFileAsset.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public FlmFileAsset.DTO remove(FlmFileAsset.DTO dto) {
        FlmFileAsset.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        FlmFileAsset.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new FlmFileAsset.Event(FlmFileAsset.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }
}
