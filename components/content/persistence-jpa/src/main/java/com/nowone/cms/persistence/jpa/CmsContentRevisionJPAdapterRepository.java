/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsContentRevisionJPAdapterRepository")
public class CmsContentRevisionJPAdapterRepository
        extends AbstractJPAAdapter<CmsContentRevision.DTO, CmsContentRevisionEntity, String>
        implements CmsContentRevisionRepository {

    protected final CmsContentRevisionJPARepository jpaRepository;

    public CmsContentRevisionJPAdapterRepository(
            CmsContentRevisionJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContentRevision.DTO.class, CmsContentRevisionEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsContentRevisionEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsContentRevisionEntity convertToEntity(CmsContentRevision.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentRevisionEntity entity = new CmsContentRevisionEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setVersionNo(dto.getVersionNo());
        entity.setCntTitle(dto.getCntTitle());
        entity.setCntSummary(dto.getCntSummary());
        entity.setBodyFormat(dto.getBodyFormat());
        entity.setCntBody(dto.getCntBody());
        entity.setMetaJson(dto.getMetaJson());
        entity.setSeoTitle(dto.getSeoTitle());
        entity.setSeoDescription(dto.getSeoDescription());
        entity.setCanonicalUrl(dto.getCanonicalUrl());
        entity.setRobots(dto.getRobots());
        entity.setOgImageMediaOid(dto.getOgImageMediaOid());
        entity.setChangeNote(dto.getChangeNote());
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
    protected CmsContentRevision.DTO convertToDTO(CmsContentRevisionEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsContentRevision.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .versionNo(entity.getVersionNo())
                .cntTitle(entity.getCntTitle())
                .cntSummary(entity.getCntSummary())
                .bodyFormat(entity.getBodyFormat())
                .cntBody(entity.getCntBody())
                .metaJson(entity.getMetaJson())
                .seoTitle(entity.getSeoTitle())
                .seoDescription(entity.getSeoDescription())
                .canonicalUrl(entity.getCanonicalUrl())
                .robots(entity.getRobots())
                .ogImageMediaOid(entity.getOgImageMediaOid())
                .changeNote(entity.getChangeNote())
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
    protected CmsContentRevisionEntity updateToEntity(CmsContentRevisionEntity entity, CmsContentRevision.DTO dto) {
        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getVersionNo() != null) {
            entity.setVersionNo(dto.getVersionNo());
        }

        if (dto.getCntTitle() != null) {
            entity.setCntTitle(dto.getCntTitle());
        }

        if (dto.getCntSummary() != null) {
            entity.setCntSummary(dto.getCntSummary());
        }

        if (dto.getBodyFormat() != null) {
            entity.setBodyFormat(dto.getBodyFormat());
        }

        if (dto.getCntBody() != null) {
            entity.setCntBody(dto.getCntBody());
        }

        if (dto.getMetaJson() != null) {
            entity.setMetaJson(dto.getMetaJson());
        }

        if (dto.getSeoTitle() != null) {
            entity.setSeoTitle(dto.getSeoTitle());
        }

        if (dto.getSeoDescription() != null) {
            entity.setSeoDescription(dto.getSeoDescription());
        }

        if (dto.getCanonicalUrl() != null) {
            entity.setCanonicalUrl(dto.getCanonicalUrl());
        }

        if (dto.getRobots() != null) {
            entity.setRobots(dto.getRobots());
        }

        if (dto.getOgImageMediaOid() != null) {
            entity.setOgImageMediaOid(dto.getOgImageMediaOid());
        }

        if (dto.getChangeNote() != null) {
            entity.setChangeNote(dto.getChangeNote());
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
    public CmsContentRevision.DTO edit(CmsContentRevision.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsContentRevision.DTO remove(CmsContentRevision.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 최신 리비전 버전 번호를 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 최대 버전 번호. 리비전이 없으면 null
     */
    @Override
    @Transactional(readOnly = true)
    public Integer findMaxVersionNo(String cntOid) {
        if (cntOid == null) {
            return null;
        }

        return jpaRepository.findMaxVersionNoByCntOid(cntOid);
    }
}
