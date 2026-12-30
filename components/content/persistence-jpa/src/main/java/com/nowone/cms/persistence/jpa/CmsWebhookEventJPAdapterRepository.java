/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.persistence.CmsWebhookEventRepository;
import com.nowone.cms.persistence.jpa.entity.CmsWebhookEventEntity;
import com.nowone.cms.persistence.jpa.repository.CmsWebhookEventJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsWebhookEventJPAdapterRepository")
public class CmsWebhookEventJPAdapterRepository
        extends AbstractJPAAdapter<CmsWebhookEvent.DTO, CmsWebhookEventEntity, String>
        implements CmsWebhookEventRepository {

    protected final CmsWebhookEventJPARepository jpaRepository;

    public CmsWebhookEventJPAdapterRepository(
            CmsWebhookEventJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsWebhookEvent.DTO.class, CmsWebhookEventEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsWebhookEventEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsWebhookEventEntity convertToEntity(CmsWebhookEvent.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsWebhookEventEntity entity = new CmsWebhookEventEntity();
        entity.setOid(dto.getOid());
        entity.setWebhookOid(dto.getWebhookOid());
        entity.setEventType(dto.getEventType());
        entity.setPayload(dto.getPayload());
        entity.setStatus(dto.getStatus());
        entity.setRetryCount(dto.getRetryCount());
        entity.setResponseStatusCode(dto.getResponseStatusCode());
        entity.setResponseBody(dto.getResponseBody());
        entity.setErrorMessage(dto.getErrorMessage());
        entity.setScheduledTime(dto.getScheduledTime());
        entity.setDeliveredTime(dto.getDeliveredTime());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CmsWebhookEvent.DTO convertToDTO(CmsWebhookEventEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsWebhookEvent.DTO
                .builder()
                .oid(entity.getOid())
                .webhookOid(entity.getWebhookOid())
                .eventType(entity.getEventType())
                .payload(entity.getPayload())
                .status(entity.getStatus())
                .retryCount(entity.getRetryCount())
                .responseStatusCode(entity.getResponseStatusCode())
                .responseBody(entity.getResponseBody())
                .errorMessage(entity.getErrorMessage())
                .scheduledTime(entity.getScheduledTime())
                .deliveredTime(entity.getDeliveredTime())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .updateUser(entity.getUpdateUser())
                .insertTime(entity.getInsertTime())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsWebhookEventEntity updateToEntity(CmsWebhookEventEntity entity, CmsWebhookEvent.DTO dto) {

        if (dto.getWebhookOid() != null) {
            entity.setWebhookOid(dto.getWebhookOid());
        }

        if (dto.getEventType() != null) {
            entity.setEventType(dto.getEventType());
        }

        if (dto.getPayload() != null) {
            entity.setPayload(dto.getPayload());
        }

        if (dto.getStatus() != null) {
            entity.setStatus(dto.getStatus());
        }

        if (dto.getRetryCount() != null) {
            entity.setRetryCount(dto.getRetryCount());
        }

        if (dto.getResponseStatusCode() != null) {
            entity.setResponseStatusCode(dto.getResponseStatusCode());
        }

        if (dto.getResponseBody() != null) {
            entity.setResponseBody(dto.getResponseBody());
        }

        if (dto.getErrorMessage() != null) {
            entity.setErrorMessage(dto.getErrorMessage());
        }

        // 완료 결과는 null도 최신 결과다. 일반 부분 수정과 달리 이전 응답/오류가 남지 않게 한다.
        if ("SUCCESS".equals(dto.getStatus()) || "FAILED".equals(dto.getStatus())) {
            entity.setResponseStatusCode(dto.getResponseStatusCode());
            entity.setResponseBody(dto.getResponseBody());
            entity.setErrorMessage(dto.getErrorMessage());
        }

        if (dto.getScheduledTime() != null) {
            entity.setScheduledTime(dto.getScheduledTime());
        }

        if (dto.getDeliveredTime() != null) {
            entity.setDeliveredTime(dto.getDeliveredTime());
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

        return entity;
    }

    @Override
    @Transactional
    public CmsWebhookEvent.DTO edit(CmsWebhookEvent.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsWebhookEvent.DTO remove(CmsWebhookEvent.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    /** 호출 서비스 트랜잭션의 종료까지 행 잠금을 유지한다. */
    @Override
    @Transactional
    public CmsWebhookEvent.DTO findByOidForUpdate(String oid) {
        return jpaRepository.findByOidForUpdate(oid).map(this::convertToDTO).orElse(null);
    }
}
