/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.persistence.CmsPreviewTokenRepository;
import com.nowone.cms.persistence.jpa.entity.CmsPreviewTokenEntity;
import com.nowone.cms.persistence.jpa.repository.CmsPreviewTokenJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsPreviewTokenJPAdapterRepository")
public class CmsPreviewTokenJPAdapterRepository
        extends AbstractJPAAdapter<CmsPreviewToken.DTO, CmsPreviewTokenEntity, String>
        implements CmsPreviewTokenRepository {

    protected final CmsPreviewTokenJPARepository jpaRepository;

    public CmsPreviewTokenJPAdapterRepository(
            CmsPreviewTokenJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsPreviewToken.DTO.class, CmsPreviewTokenEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsPreviewTokenEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsPreviewTokenEntity convertToEntity(CmsPreviewToken.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsPreviewTokenEntity entity = new CmsPreviewTokenEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setCntLocale(dto.getCntLocale());
        entity.setCntPath(dto.getCntPath());
        entity.setTokenHash(dto.getTokenHash());
        entity.setExpireTime(dto.getExpireTime());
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
    protected CmsPreviewToken.DTO convertToDTO(CmsPreviewTokenEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsPreviewToken.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .cntLocale(entity.getCntLocale())
                .cntPath(entity.getCntPath())
                .tokenHash(entity.getTokenHash())
                .expireTime(entity.getExpireTime())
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
    protected CmsPreviewTokenEntity updateToEntity(CmsPreviewTokenEntity entity, CmsPreviewToken.DTO dto) {

        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getCntLocale() != null) {
            entity.setCntLocale(dto.getCntLocale());
        }

        if (dto.getCntPath() != null) {
            entity.setCntPath(dto.getCntPath());
        }

        if (dto.getTokenHash() != null) {
            entity.setTokenHash(dto.getTokenHash());
        }

        if (dto.getExpireTime() != null) {
            entity.setExpireTime(dto.getExpireTime());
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
    public CmsPreviewToken.DTO edit(CmsPreviewToken.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsPreviewToken.DTO remove(CmsPreviewToken.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
