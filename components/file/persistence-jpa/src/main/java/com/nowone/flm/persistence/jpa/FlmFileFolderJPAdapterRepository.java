/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.persistence.FlmFileFolderRepository;
import com.nowone.flm.persistence.jpa.entity.FlmFileFolderEntity;
import com.nowone.flm.persistence.jpa.repository.FlmFileFolderJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("flmFileFolderJPAdapterRepository")
public class FlmFileFolderJPAdapterRepository
        extends AbstractTreeJPAAdapter<FlmFileFolder.DTO, FlmFileFolderEntity, String>
        implements FlmFileFolderRepository {

    protected final FlmFileFolderJPARepository jpaRepository;

    public FlmFileFolderJPAdapterRepository(
            FlmFileFolderJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {
        super(
                FlmFileFolder.DTO.class,
                FlmFileFolderEntity.class,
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
    protected SearchableJpaRepository<FlmFileFolderEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected FlmFileFolderEntity convertToEntity(FlmFileFolder.DTO dto) {
        if (dto == null) {
            return null;
        }

        FlmFileFolderEntity entity = new FlmFileFolderEntity();
        entity.setOid(dto.getOid());
        entity.setParentOid(dto.getParentOid());
        entity.setFolderName(dto.getFolderName());
        entity.setFolderType(dto.getFolderType());
        entity.setOwnerOid(dto.getOwnerOid());
        entity.setFullPath(dto.getFullPath());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setFolderNote(dto.getFolderNote());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        return entity;
    }

    @Override
    protected FlmFileFolder.DTO convertToDTO(FlmFileFolderEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return FlmFileFolder.DTO
                .builder()
                .oid(entity.getOid())
                .parentOid(entity.getParentOid())
                .folderName(entity.getFolderName())
                .folderType(entity.getFolderType())
                .ownerOid(entity.getOwnerOid())
                .fullPath(entity.getFullPath())
                .sortOrder(entity.getSortOrder())
                .nodeDepth(entity.getNodeDepth())
                .folderNote(entity.getFolderNote())
                .itemStatus(entity.getItemStatus())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected FlmFileFolderEntity updateToEntity(FlmFileFolderEntity entity, FlmFileFolder.DTO dto) {

        if (dto.getParentOid() != null) {
            if (StringCheck.isEmpty(dto.getParentOid())) {
                // 빈문자열이 들어오면 최상위로 null 처리
                entity.setParentOid(null);
            } else {
                entity.setParentOid(dto.getParentOid());
            }
        }

        if (dto.getFolderName() != null) {
            entity.setFolderName(dto.getFolderName());
        }

        if (dto.getFolderType() != null) {
            entity.setFolderType(dto.getFolderType());
        }

        if (dto.getOwnerOid() != null) {
            entity.setOwnerOid(dto.getOwnerOid());
        }

        if (dto.getFullPath() != null) {
            entity.setFullPath(dto.getFullPath());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getNodeDepth() != null) {
            entity.setNodeDepth(dto.getNodeDepth());
        }

        if (dto.getFolderNote() != null) {
            entity.setFolderNote(dto.getFolderNote());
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
    public FlmFileFolder.DTO edit(FlmFileFolder.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public FlmFileFolder.DTO remove(FlmFileFolder.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    @Override
    public FlmFileFolder.DTO lockByOid(String oid) {
        FlmFileFolderEntity entity =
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

    @Override
    protected String getTableName() {
        return "now_flm_file_folder";
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
