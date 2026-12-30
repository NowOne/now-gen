/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-09-06 10:59:13
 */

package com.nowone.flm.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmFileAsset;
import com.nowone.flm.persistence.FlmFileAssetRepository;
import com.nowone.flm.persistence.jpa.entity.FlmFileAssetEntity;
import com.nowone.flm.persistence.jpa.repository.FlmFileAssetJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("flmFileAssetJPAdapterRepository")
public class FlmFileAssetJPAdapterRepository extends AbstractJPAAdapter<FlmFileAsset.DTO, FlmFileAssetEntity, String>
        implements FlmFileAssetRepository {

    protected final FlmFileAssetJPARepository jpaRepository;

    public FlmFileAssetJPAdapterRepository(
            FlmFileAssetJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(FlmFileAsset.DTO.class, FlmFileAssetEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<FlmFileAssetEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected FlmFileAssetEntity convertToEntity(FlmFileAsset.DTO dto) {
        if (dto == null) {
            return null;
        }

        FlmFileAssetEntity entity = new FlmFileAssetEntity();
        entity.setOid(dto.getOid());
        entity.setFileOid(dto.getFileOid());
        entity.setFileItemOid(dto.getFileItemOid());
        entity.setAssetType(dto.getAssetType());
        entity.setAssetOption(dto.getAssetOption());
        entity.setAssetStatus(dto.getAssetStatus());
        entity.setPageNo(dto.getPageNo());
        entity.setStorageType(dto.getStorageType());
        entity.setStorageBucket(dto.getStorageBucket());
        entity.setStorageKey(dto.getStorageKey());
        entity.setContentType(dto.getContentType());
        entity.setContentSize(dto.getContentSize());
        entity.setContentText(dto.getContentText());
        entity.setImageWidth(dto.getImageWidth());
        entity.setImageHeight(dto.getImageHeight());
        entity.setLangCode(dto.getLangCode());
        entity.setErrorMsg(dto.getErrorMsg());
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
    protected FlmFileAsset.DTO convertToDTO(FlmFileAssetEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return FlmFileAsset.DTO
                .builder()
                .oid(entity.getOid())
                .fileOid(entity.getFileOid())
                .fileItemOid(entity.getFileItemOid())
                .assetType(entity.getAssetType())
                .assetOption(entity.getAssetOption())
                .assetStatus(entity.getAssetStatus())
                .pageNo(entity.getPageNo())
                .storageType(entity.getStorageType())
                .storageBucket(entity.getStorageBucket())
                .storageKey(entity.getStorageKey())
                .contentType(entity.getContentType())
                .contentSize(entity.getContentSize())
                .contentText(entity.getContentText())
                .imageWidth(entity.getImageWidth())
                .imageHeight(entity.getImageHeight())
                .langCode(entity.getLangCode())
                .errorMsg(entity.getErrorMsg())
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
    protected FlmFileAssetEntity updateToEntity(FlmFileAssetEntity entity, FlmFileAsset.DTO dto) {

        if (dto.getFileOid() != null) {
            entity.setFileOid(dto.getFileOid());
        }

        if (dto.getFileItemOid() != null) {
            entity.setFileItemOid(dto.getFileItemOid());
        }

        if (dto.getAssetType() != null) {
            entity.setAssetType(dto.getAssetType());
        }

        if (dto.getAssetOption() != null) {
            entity.setAssetOption(dto.getAssetOption());
        }

        if (dto.getAssetStatus() != null) {
            entity.setAssetStatus(dto.getAssetStatus());
        }

        if (dto.getPageNo() != null) {
            entity.setPageNo(dto.getPageNo());
        }

        if (dto.getStorageType() != null) {
            entity.setStorageType(dto.getStorageType());
        }

        if (dto.getStorageBucket() != null) {
            entity.setStorageBucket(dto.getStorageBucket());
        }

        if (dto.getStorageKey() != null) {
            entity.setStorageKey(dto.getStorageKey());
        }

        if (dto.getContentType() != null) {
            entity.setContentType(dto.getContentType());
        }

        if (dto.getContentSize() != null) {
            entity.setContentSize(dto.getContentSize());
        }

        if (dto.getContentText() != null) {
            entity.setContentText(dto.getContentText());
        }

        if (dto.getImageWidth() != null) {
            entity.setImageWidth(dto.getImageWidth());
        }

        if (dto.getImageHeight() != null) {
            entity.setImageHeight(dto.getImageHeight());
        }

        if (dto.getLangCode() != null) {
            entity.setLangCode(dto.getLangCode());
        }

        if (dto.getErrorMsg() != null) {
            entity.setErrorMsg(dto.getErrorMsg());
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
        if (dto.getDeleteUser() != null) {
            entity.setDeleteUser(dto.getDeleteUser());
        }

        if (dto.getDeleteTime() != null) {
            entity.setDeleteTime(dto.getDeleteTime());
        }

        return entity;
    }

    @Override
    @Transactional
    public FlmFileAsset.DTO edit(FlmFileAsset.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public FlmFileAsset.DTO remove(FlmFileAsset.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
