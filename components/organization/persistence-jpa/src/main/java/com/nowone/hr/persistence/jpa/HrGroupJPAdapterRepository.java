/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository("hrGroupJPAdapterRepository")
public class HrGroupJPAdapterRepository extends AbstractTreeJPAAdapter<HrGroup.DTO, HrGroupEntity, String>
        implements HrGroupRepository {

    protected final HrGroupJPARepository hrGroupJPARepository;

    public HrGroupJPAdapterRepository(
            HrGroupJPARepository hrGroupJPARepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {

        super(
                HrGroup.DTO.class,
                HrGroupEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                parentUseYnCountQuery,
                selfAndChildrenUseYnCountQuery,
                changeSelfAndChildrenUseYnQuery,
                updateChildrenGroupPath);

        this.hrGroupJPARepository = hrGroupJPARepository;
    }

    @Override
    protected SearchableJpaRepository<HrGroupEntity, String> getJPARepository() {
        return hrGroupJPARepository;
    }

    @Override
    protected HrGroupEntity convertToEntity(HrGroup.DTO dto) {
        if (dto == null) {
            return null;
        }

        HrGroupEntity entity = new HrGroupEntity();
        entity.setOid(dto.getOid());
        entity.setParentOid(dto.getParentOid());
        entity.setGroupType(dto.getGroupType());
        entity.setGroupId(dto.getGroupId());
        entity.setGroupName(dto.getGroupName());
        entity.setOwnerOid(dto.getOwnerOid());
        entity.setFullPath(dto.getFullPath());
        entity.setGroupNote(dto.getGroupNote());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setSyncYn(dto.getSyncYn());
        entity.setSyncSource(dto.getSyncSource());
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
    protected HrGroup.DTO convertToDTO(HrGroupEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return HrDtoMapper.groupFields(entity)
                .ownerOid(entity.getOwnerOid())
                .fullPath(entity.getFullPath())
                .nodeDepth(entity.getNodeDepth())
                .build();
    }

    protected HrGroupEntity updateToEntity(HrGroupEntity entity, HrGroup.DTO dto) {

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

        if (dto.getGroupId() != null) {
            entity.setGroupId(dto.getGroupId());
        }

        if (dto.getGroupName() != null) {
            entity.setGroupName(dto.getGroupName());
        }

        if (dto.getOwnerOid() != null) {
            entity.setOwnerOid(dto.getOwnerOid());
        }

        if (dto.getFullPath() != null) {
            entity.setFullPath(dto.getFullPath());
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

        if (dto.getSyncYn() != null) {
            entity.setSyncYn(dto.getSyncYn());
        }

        if (dto.getSyncSource() != null) {
            entity.setSyncSource(dto.getSyncSource());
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

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        entity.setUpdateTime(curTime);

        return entity;
    }

    @Override
    @Transactional
    public HrGroup.DTO edit(HrGroup.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public HrGroup.DTO remove(HrGroup.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    @Override
    public HrGroup.DTO lockByOid(String oid) {
        Optional<HrGroupEntity> locked = hrGroupJPARepository.findByOidForUpdate(oid);
        HrGroupEntity entity = locked.orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));

        return this.convertToDTO(entity);
    }

    @Override
    public boolean isSortOrderOccupied(String parentOid, long sortOrder) {
        return !hrGroupJPARepository.findByOrderForUpdate(parentOid, sortOrder).isEmpty();
    }

    @Override
    @Transactional
    public int plusSiblingSortOrder(String parentOid, long sortOrder, int value) {
        List<HrGroupEntity> siblings = StringCheck.isEmpty(parentOid)
                ? hrGroupJPARepository.lockRootsAfter(sortOrder)
                : hrGroupJPARepository.lockSiblingsAfter(parentOid, sortOrder);

        // 유일 키가 즉시 검사되는 DB에서도 빈 순번부터 채운다. 감소 시에는 작은 순번부터 이동한다.
        int changed = 0;
        for (HrGroupEntity sibling : value < 0 ? siblings.reversed() : siblings) {
            changed += hrGroupJPARepository.shiftSortOrder(sibling.getOid(), value);
        }
        return changed;
    }

    @Override
    protected String getTableName() {
        return "now_hr_group";
    }
}
