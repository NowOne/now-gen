/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 소스 생성일: 2026-11-03 13:31:50
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.persistence.CmsTaxonRepository;
import com.nowone.cms.persistence.jpa.entity.CmsTaxonEntity;
import com.nowone.cms.persistence.jpa.repository.CmsTaxonJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsTaxonJPAdapterRepository")
public class CmsTaxonJPAdapterRepository extends AbstractTreeJPAAdapter<CmsTaxon.DTO, CmsTaxonEntity, String>
        implements CmsTaxonRepository {

    protected final CmsTaxonJPARepository jpaRepository;

    public CmsTaxonJPAdapterRepository(
            CmsTaxonJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {

        super(
                CmsTaxon.DTO.class,
                CmsTaxonEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                parentUseYnCountQuery,
                selfAndChildrenUseYnCountQuery,
                changeSelfAndChildrenUseYnQuery,
                updateChildrenGroupPath);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsTaxonEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsTaxonEntity convertToEntity(CmsTaxon.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsTaxonEntity entity = new CmsTaxonEntity();
        entity.setOid(dto.getOid());
        entity.setTaxonType(dto.getTaxonType());
        entity.setTaxonCode(dto.getTaxonCode());
        entity.setTaxonName(dto.getTaxonName());
        entity.setTaxonSlug(dto.getTaxonSlug());
        entity.setParentOid(dto.getParentOid());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setFullPath(dto.getFullPath());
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
    protected CmsTaxon.DTO convertToDTO(CmsTaxonEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsTaxon.DTO
                .builder()
                .oid(entity.getOid())
                .taxonType(entity.getTaxonType())
                .taxonCode(entity.getTaxonCode())
                .taxonName(entity.getTaxonName())
                .taxonSlug(entity.getTaxonSlug())
                .parentOid(entity.getParentOid())
                .sortOrder(entity.getSortOrder())
                .nodeDepth(entity.getNodeDepth())
                .fullPath(entity.getFullPath())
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
    protected CmsTaxonEntity updateToEntity(CmsTaxonEntity entity, CmsTaxon.DTO dto) {

        if (dto.getTaxonType() != null) {
            entity.setTaxonType(dto.getTaxonType());
        }

        if (dto.getTaxonCode() != null) {
            entity.setTaxonCode(dto.getTaxonCode());
        }

        if (dto.getTaxonName() != null) {
            entity.setTaxonName(dto.getTaxonName());
        }

        if (dto.getTaxonSlug() != null) {
            entity.setTaxonSlug(dto.getTaxonSlug());
        }

        if (dto.getParentOid() != null) {
            entity.setParentOid(dto.getParentOid());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getNodeDepth() != null) {
            entity.setNodeDepth(dto.getNodeDepth());
        }

        if (dto.getFullPath() != null) {
            entity.setFullPath(dto.getFullPath());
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
    public CmsTaxon.DTO edit(CmsTaxon.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsTaxon.DTO remove(CmsTaxon.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // tree 추가 메소드 -------------
    @Override
    protected String getTableName() {
        return "now_cms_taxon";
    }

    @Override
    public CmsTaxon.DTO lockByOid(String oid) {
        CmsTaxonEntity entity =
                jpaRepository.findByOidForUpdate(oid).orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));

        return this.convertToDTO(entity);
    }

    @Override
    @Transactional
    public int plusSiblingSortOrder(String parentOid, long sortOrder, int value) {

        if (StringCheck.isEmpty(parentOid)) {
            // root 변경
            return jpaRepository.incrementRootSortOrder(sortOrder, value);
        } else {
            return jpaRepository.incrementSiblingSortOrder(parentOid, sortOrder, value);
        }
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
