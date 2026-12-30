/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.persistence.CmsWebhookRepository;
import com.nowone.cms.persistence.jpa.entity.CmsWebhookEntity;
import com.nowone.cms.persistence.jpa.repository.CmsWebhookJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsWebhookJPAdapterRepository")
public class CmsWebhookJPAdapterRepository extends AbstractJPAAdapter<CmsWebhook.DTO, CmsWebhookEntity, String>
        implements CmsWebhookRepository {

    protected final CmsWebhookJPARepository jpaRepository;

    public CmsWebhookJPAdapterRepository(
            CmsWebhookJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsWebhook.DTO.class, CmsWebhookEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsWebhookEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsWebhookEntity convertToEntity(CmsWebhook.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsWebhookEntity entity = new CmsWebhookEntity();
        entity.setOid(dto.getOid());
        entity.setWebhookName(dto.getWebhookName());
        entity.setWebhookUrl(dto.getWebhookUrl());
        entity.setWebhookSecret(dto.getWebhookSecret());
        entity.setEventTypes(dto.getEventTypes());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateTime(dto.getUpdateTime());
        entity.setRetryCount(dto.getRetryCount());
        entity.setTimeoutMs(dto.getTimeoutMs());
        return entity;
    }

    @Override
    protected CmsWebhook.DTO convertToDTO(CmsWebhookEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsWebhook.DTO
                .builder()
                .oid(entity.getOid())
                .webhookName(entity.getWebhookName())
                .webhookUrl(entity.getWebhookUrl())
                .webhookSecret(entity.getWebhookSecret())
                .eventTypes(entity.getEventTypes())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .updateUser(entity.getUpdateUser())
                .insertTime(entity.getInsertTime())
                .updateTime(entity.getUpdateTime())
                .retryCount(entity.getRetryCount())
                .timeoutMs(entity.getTimeoutMs())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsWebhookEntity updateToEntity(CmsWebhookEntity entity, CmsWebhook.DTO dto) {

        if (dto.getWebhookName() != null) {
            entity.setWebhookName(dto.getWebhookName());
        }

        if (dto.getWebhookUrl() != null) {
            entity.setWebhookUrl(dto.getWebhookUrl());
        }

        if (dto.getWebhookSecret() != null) {
            entity.setWebhookSecret(dto.getWebhookSecret());
        }

        if (dto.getEventTypes() != null) {
            entity.setEventTypes(dto.getEventTypes());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
        }

        if (dto.getDeleteUser() != null) {
            entity.setDeleteUser(dto.getDeleteUser());
        }

        if (dto.getDeleteTime() != null) {
            entity.setDeleteTime(dto.getDeleteTime());
        }

        if (dto.getInsertUser() != null) {
            entity.setInsertUser(dto.getInsertUser());
        }

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        entity.setUpdateTime(curTime);
        if (dto.getRetryCount() != null) {
            entity.setRetryCount(dto.getRetryCount());
        }

        if (dto.getTimeoutMs() != null) {
            entity.setTimeoutMs(dto.getTimeoutMs());
        }

        return entity;
    }

    @Override
    @Transactional
    public CmsWebhook.DTO edit(CmsWebhook.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsWebhook.DTO remove(CmsWebhook.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
