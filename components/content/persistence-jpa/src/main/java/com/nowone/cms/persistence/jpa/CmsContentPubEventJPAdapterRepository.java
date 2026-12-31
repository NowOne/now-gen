/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentPubEventJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;
import org.hibernate.exception.ConstraintViolationException;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsContentPubEventJPAdapterRepository")
public class CmsContentPubEventJPAdapterRepository
        extends AbstractJPAAdapter<CmsContentPubEvent.DTO, CmsContentPubEventEntity, String>
        implements CmsContentPubEventRepository {

    protected final CmsContentPubEventJPARepository jpaRepository;

    public CmsContentPubEventJPAdapterRepository(
            CmsContentPubEventJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContentPubEvent.DTO.class, CmsContentPubEventEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsContentPubEventEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsContentPubEventEntity convertToEntity(CmsContentPubEvent.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentPubEventEntity entity = new CmsContentPubEventEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setRevOid(dto.getRevOid());
        entity.setPubStatus(dto.getPubStatus());
        entity.setScheduledTime(dto.getScheduledTime());
        entity.setPublishedTime(dto.getPublishedTime());
        entity.setPublishedUser(dto.getPublishedUser());
        entity.setErrorCode(dto.getErrorCode());
        entity.setErrorMessage(dto.getErrorMessage());
        entity.setFailedTime(dto.getFailedTime());
        entity.setRetryCount(dto.getRetryCount());
        entity.setSchedKey(dto.getSchedKey());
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
    protected CmsContentPubEvent.DTO convertToDTO(CmsContentPubEventEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsContentPubEvent.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .revOid(entity.getRevOid())
                .pubStatus(entity.getPubStatus())
                .scheduledTime(entity.getScheduledTime())
                .publishedTime(entity.getPublishedTime())
                .publishedUser(entity.getPublishedUser())
                .errorCode(entity.getErrorCode())
                .errorMessage(entity.getErrorMessage())
                .failedTime(entity.getFailedTime())
                .retryCount(entity.getRetryCount())
                .schedKey(entity.getSchedKey())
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
    protected CmsContentPubEventEntity updateToEntity(CmsContentPubEventEntity entity, CmsContentPubEvent.DTO dto) {

        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getRevOid() != null) {
            entity.setRevOid(dto.getRevOid());
        }

        if (dto.getPubStatus() != null) {
            entity.setPubStatus(dto.getPubStatus());
        }

        if (dto.getScheduledTime() != null) {
            entity.setScheduledTime(dto.getScheduledTime());
        }

        if (dto.getPublishedTime() != null) {
            entity.setPublishedTime(dto.getPublishedTime());
        }

        if (dto.getPublishedUser() != null) {
            entity.setPublishedUser(dto.getPublishedUser());
        }

        if (dto.getErrorCode() != null) {
            entity.setErrorCode(dto.getErrorCode());
        }

        if (dto.getErrorMessage() != null) {
            entity.setErrorMessage(dto.getErrorMessage());
        }

        if (dto.getFailedTime() != null) {
            entity.setFailedTime(dto.getFailedTime());
        }

        if (dto.getRetryCount() != null) {
            entity.setRetryCount(dto.getRetryCount());
        }

        if (dto.getSchedKey() != null) {
            entity.setSchedKey(dto.getSchedKey());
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
    public CmsContentPubEvent.DTO edit(CmsContentPubEvent.DTO dto) {
        CmsContentPubEventEntity entity = this.getEntity(dto.getOid());

        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        updateToEntity(entity, dto);

        // FAILED → SCHEDULED는 null을 생략하지 않고 실패 정보를 실제로 지운다.
        if (("SCHEDULED".equals(dto.getPubStatus())
                        || "APPROVED".equals(dto.getPubStatus())
                        || "WAITING".equals(dto.getPubStatus()))
                && dto.getRetryCount() != null) {
            entity.setErrorCode(dto.getErrorCode());
            entity.setErrorMessage(dto.getErrorMessage());
            entity.setFailedTime(dto.getFailedTime());
        }

        return convertToDTO(entity);
    }

    @Override
    @Transactional
    public CmsContentPubEvent.DTO remove(CmsContentPubEvent.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** DB UNIQUE를 즉시 검사하여 커밋 시점 이전에 동일한 업무 오류로 변환한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO add(CmsContentPubEvent.DTO dto) {
        try {
            CmsContentPubEvent.DTO saved = super.add(dto);
            entityManager.flush();
            return saved;
        } catch (RuntimeException exception) {
            Throwable cause = exception;
            while (cause != null) {
                if (cause instanceof ConstraintViolationException violation
                        && violation.getConstraintName() != null
                        && violation
                                .getConstraintName()
                                .toLowerCase(Locale.ROOT)
                                .contains("uq_now_cms_cnt_pub_evt_cnt_oid_sched_key")) {
                    throw CmException.builder()
                            .errorId(CmsConst.PubEventError.DUPLICATE_SCHEDULE)
                            .cause(exception)
                            .build();
                }
                cause = cause.getCause();
            }
            throw exception;
        }
    }

    @Override
    public CmsContentPubEvent.DTO active(String cntOid) {
        return jpaRepository.active(cntOid, PageRequest.ofSize(1)).stream()
                .findFirst()
                .map(this::convertToDTO)
                .orElse(null);
    }

    @Override
    public CmsContentPubEvent.DTO latestPublication(String cntOid, String revOid) {
        return jpaRepository.latestPublication(cntOid, revOid, PageRequest.ofSize(1)).stream()
                .findFirst()
                .map(this::convertToDTO)
                .orElse(null);
    }

    @Override
    public String contentId(String oid) {
        return jpaRepository.contentId(oid);
    }

    @Override
    public List<String> expiredClaims(long before, int limit) {
        return jpaRepository.expiredClaims(before, PageRequest.ofSize(limit));
    }

    /** 호출자의 트랜잭션에서 이벤트 행을 잠근다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO getForUpdate(String oid) {
        return jpaRepository.findByOidForUpdate(oid).map(this::convertToDTO).orElse(null);
    }

    /** 도래한 대기 이벤트만 제한 조회한다. */
    @Override
    public List<CmsContentPubEvent.DTO> findDue(long now, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return jpaRepository.findDueCandidates(CmsConst.PubStatus.SCHEDULED, now, PageRequest.of(0, limit)).stream()
                .map(this::convertToDTO)
                .toList();
    }
}
