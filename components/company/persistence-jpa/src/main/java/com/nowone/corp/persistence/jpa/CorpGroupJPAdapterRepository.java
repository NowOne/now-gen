/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-07 22:24:54
 */

package com.nowone.corp.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.corp.cmm.dto.CorpGroup;
import com.nowone.corp.persistence.CorpGroupRepository;
import com.nowone.corp.persistence.jpa.entity.CorpGroupEntity;
import com.nowone.corp.persistence.jpa.repository.CorpGroupJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("corpGroupJPAdapterRepository")
public class CorpGroupJPAdapterRepository extends AbstractTreeJPAAdapter<CorpGroup.DTO, CorpGroupEntity, String>
        implements CorpGroupRepository {

    protected final CorpGroupJPARepository jpaRepository;

    public CorpGroupJPAdapterRepository(
            CorpGroupJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {
        super(
                CorpGroup.DTO.class,
                CorpGroupEntity.class,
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
    protected SearchableJpaRepository<CorpGroupEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CorpGroupEntity convertToEntity(CorpGroup.DTO dto) {
        if (dto == null) {
            return null;
        }

        CorpGroupEntity entity = new CorpGroupEntity();
        entity.setOid(dto.getOid());
        entity.setParentOid(dto.getParentOid());
        entity.setGroupType(dto.getGroupType());
        entity.setGroupName(dto.getGroupName());
        entity.setGroupId(dto.getGroupId());
        entity.setGroupNote(dto.getGroupNote());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setThirdStr(dto.getThirdStr());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CorpGroup.DTO convertToDTO(CorpGroupEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CorpGroup.DTO
                .builder()
                .oid(entity.getOid())
                .parentOid(entity.getParentOid())
                .groupType(entity.getGroupType())
                .groupName(entity.getGroupName())
                .groupId(entity.getGroupId())
                .groupNote(entity.getGroupNote())
                .fullPath(entity.getFullPath())
                .sortOrder(entity.getSortOrder())
                .nodeDepth(entity.getNodeDepth())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .itemStatus(entity.getItemStatus())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CorpGroupEntity updateToEntity(CorpGroupEntity entity, CorpGroup.DTO dto) {

        if (dto.getParentOid() != null) {
            if (StringCheck.isEmpty(dto.getParentOid())) {
                // 빈문자열이 들어오면 최상위로 null 처리
                entity.setParentOid(null);
            } else {
                entity.setParentOid(dto.getParentOid());
            }
        }

        if (dto.getGroupType() != null) {
            entity.setGroupType(dto.getGroupType());
        }

        if (dto.getGroupName() != null) {
            entity.setGroupName(dto.getGroupName());
        }

        if (dto.getGroupId() != null) {
            entity.setGroupId(dto.getGroupId());
        }

        if (dto.getGroupNote() != null) {
            entity.setGroupNote(dto.getGroupNote());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getNodeDepth() != null) {
            entity.setNodeDepth(dto.getNodeDepth());
        }

        if (dto.getFirstStr() != null) {
            entity.setFirstStr(dto.getFirstStr());
        }

        if (dto.getSecondStr() != null) {
            entity.setSecondStr(dto.getSecondStr());
        }

        if (dto.getThirdStr() != null) {
            entity.setThirdStr(dto.getThirdStr());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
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
    public CorpGroup.DTO edit(CorpGroup.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CorpGroup.DTO remove(CorpGroup.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    @Override
    public CorpGroup.DTO lockByOid(String oid) {
        CorpGroupEntity entity =
                jpaRepository.findByOidForUpdate(oid).orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));

        return this.convertToDTO(entity);
    }

    /**
     * corp group은 compOid가 없다.
     */
    @Override
    @Transactional
    public int plusSiblingSortOrder(String parentOid, long sortOrder, int value) {

        if (StringCheck.isEmpty(parentOid)) {
            return jpaRepository.incrementRootSortOrder(sortOrder, value);
        } else {
            return jpaRepository.incrementSiblingSortOrder(parentOid, sortOrder, value);
        }
    }

    @Override
    protected String getTableName() {
        return "now_corp_group";
    }

    // 소스 생성후 추가된 메소드  =========================================================
}
