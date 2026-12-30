/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:57
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentReviewEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentReviewJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsContentReviewJPAdapterRepository")
public class CmsContentReviewJPAdapterRepository
        extends AbstractJPAAdapter<CmsContentReview.DTO, CmsContentReviewEntity, String>
        implements CmsContentReviewRepository {

    protected final CmsContentReviewJPARepository jpaRepository;

    public CmsContentReviewJPAdapterRepository(
            CmsContentReviewJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContentReview.DTO.class, CmsContentReviewEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsContentReviewEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsContentReviewEntity convertToEntity(CmsContentReview.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentReviewEntity entity = new CmsContentReviewEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setReviewType(dto.getReviewType());
        entity.setReviewerOid(dto.getReviewerOid());
        entity.setFeedback(dto.getFeedback());
        entity.setFromStatus(dto.getFromStatus());
        entity.setToStatus(dto.getToStatus());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        return entity;
    }

    @Override
    protected CmsContentReview.DTO convertToDTO(CmsContentReviewEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsContentReview.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .reviewType(entity.getReviewType())
                .reviewerOid(entity.getReviewerOid())
                .feedback(entity.getFeedback())
                .fromStatus(entity.getFromStatus())
                .toStatus(entity.getToStatus())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsContentReviewEntity updateToEntity(CmsContentReviewEntity entity, CmsContentReview.DTO dto) {

        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getReviewType() != null) {
            entity.setReviewType(dto.getReviewType());
        }

        if (dto.getReviewerOid() != null) {
            entity.setReviewerOid(dto.getReviewerOid());
        }

        if (dto.getFeedback() != null) {
            entity.setFeedback(dto.getFeedback());
        }

        if (dto.getFromStatus() != null) {
            entity.setFromStatus(dto.getFromStatus());
        }

        if (dto.getToStatus() != null) {
            entity.setToStatus(dto.getToStatus());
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

        return entity;
    }

    @Override
    @Transactional
    public CmsContentReview.DTO edit(CmsContentReview.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsContentReview.DTO remove(CmsContentReview.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
