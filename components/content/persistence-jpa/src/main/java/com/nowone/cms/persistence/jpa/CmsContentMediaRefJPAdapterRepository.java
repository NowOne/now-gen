/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.persistence.CmsContentMediaRefRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentMediaRefEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentMediaRefJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsContentMediaRefJPAdapterRepository")
public class CmsContentMediaRefJPAdapterRepository
        extends AbstractJPAAdapter<CmsContentMediaRef.DTO, CmsContentMediaRefEntity, String>
        implements CmsContentMediaRefRepository {

    protected final CmsContentMediaRefJPARepository jpaRepository;

    public CmsContentMediaRefJPAdapterRepository(
            CmsContentMediaRefJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContentMediaRef.DTO.class, CmsContentMediaRefEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsContentMediaRefEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsContentMediaRefEntity convertToEntity(CmsContentMediaRef.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentMediaRefEntity entity = new CmsContentMediaRefEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setRevOid(dto.getRevOid());
        entity.setFieldKey(dto.getFieldKey());
        entity.setMediaOid(dto.getMediaOid());
        entity.setSortOrder(dto.getSortOrder());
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
    protected CmsContentMediaRef.DTO convertToDTO(CmsContentMediaRefEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsContentMediaRef.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .revOid(entity.getRevOid())
                .fieldKey(entity.getFieldKey())
                .mediaOid(entity.getMediaOid())
                .sortOrder(entity.getSortOrder())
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
    protected CmsContentMediaRefEntity updateToEntity(CmsContentMediaRefEntity entity, CmsContentMediaRef.DTO dto) {
        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getRevOid() != null) {
            entity.setRevOid(dto.getRevOid());
        }

        if (dto.getFieldKey() != null) {
            entity.setFieldKey(dto.getFieldKey());
        }

        if (dto.getMediaOid() != null) {
            entity.setMediaOid(dto.getMediaOid());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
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
    public CmsContentMediaRef.DTO edit(CmsContentMediaRef.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsContentMediaRef.DTO remove(CmsContentMediaRef.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
