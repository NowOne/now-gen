/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.persistence.jpa.entity.FlmFileItemEntity;
import com.nowone.flm.persistence.jpa.repository.FlmFileItemJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("flmFileItemJPAdapterRepository")
public class FlmFileItemJPAdapterRepository extends AbstractJPAAdapter<FlmFileItem.DTO, FlmFileItemEntity, String>
        implements FlmFileItemRepository {

    protected final FlmFileItemJPARepository jpaRepository;

    public FlmFileItemJPAdapterRepository(
            FlmFileItemJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(FlmFileItem.DTO.class, FlmFileItemEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<FlmFileItemEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected FlmFileItemEntity convertToEntity(FlmFileItem.DTO dto) {
        if (dto == null) {
            return null;
        }

        FlmFileItemEntity entity = new FlmFileItemEntity();
        entity.setOid(dto.getOid());
        entity.setFileOid(dto.getFileOid());
        entity.setItemName(dto.getItemName());
        entity.setItemExt(dto.getItemExt());
        entity.setContentType(dto.getContentType());
        entity.setFileSize(dto.getFileSize());
        entity.setFileHash(dto.getFileHash());
        entity.setThumbnailPath(dto.getThumbnailPath());
        entity.setStorageType(dto.getStorageType());
        entity.setStorageBucket(dto.getStorageBucket());
        entity.setStorageKey(dto.getStorageKey());
        entity.setTextContent(dto.getTextContent());
        entity.setUploadStatus(dto.getUploadStatus());
        entity.setScanStatus(dto.getScanStatus());
        entity.setParseStatus(dto.getParseStatus());
        entity.setImageWidth(dto.getImageWidth());
        entity.setImageHeight(dto.getImageHeight());
        entity.setVideoDuration(dto.getVideoDuration());
        entity.setPageCount(dto.getPageCount());
        entity.setVersionNo(dto.getVersionNo());
        entity.setSourceType(dto.getSourceType());
        entity.setSourceId(dto.getSourceId());
        entity.setSourceVersion(dto.getSourceVersion());
        entity.setSourceUri(dto.getSourceUri());
        entity.setSourceModifiedTime(dto.getSourceModifiedTime());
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
    protected FlmFileItem.DTO convertToDTO(FlmFileItemEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        String textContent = null;
        if (isOrigin) {
            textContent = entity.getTextContent();
        }

        return FlmFileItem.DTO
                .builder()
                .oid(entity.getOid())
                .fileOid(entity.getFileOid())
                .itemName(entity.getItemName())
                .itemExt(entity.getItemExt())
                .contentType(entity.getContentType())
                .fileSize(entity.getFileSize())
                .fileHash(entity.getFileHash())
                .thumbnailPath(entity.getThumbnailPath())
                .storageType(entity.getStorageType())
                .storageBucket(entity.getStorageBucket())
                .storageKey(entity.getStorageKey())
                .textContent(textContent)
                .uploadStatus(entity.getUploadStatus())
                .scanStatus(entity.getScanStatus())
                .parseStatus(entity.getParseStatus())
                .imageWidth(entity.getImageWidth())
                .imageHeight(entity.getImageHeight())
                .videoDuration(entity.getVideoDuration())
                .pageCount(entity.getPageCount())
                .versionNo(entity.getVersionNo())
                .sourceType(entity.getSourceType())
                .sourceId(entity.getSourceId())
                .sourceVersion(entity.getSourceVersion())
                .sourceUri(entity.getSourceUri())
                .sourceModifiedTime(entity.getSourceModifiedTime())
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
    protected FlmFileItemEntity updateToEntity(FlmFileItemEntity entity, FlmFileItem.DTO dto) {

        if (dto.getFileOid() != null) {
            entity.setFileOid(dto.getFileOid());
        }

        if (dto.getItemName() != null) {
            entity.setItemName(dto.getItemName());
        }

        if (dto.getItemExt() != null) {
            entity.setItemExt(dto.getItemExt());
        }

        if (dto.getContentType() != null) {
            entity.setContentType(dto.getContentType());
        }

        if (dto.getFileSize() != null) {
            entity.setFileSize(dto.getFileSize());
        }

        if (dto.getFileHash() != null) {
            entity.setFileHash(dto.getFileHash());
        }

        if (dto.getThumbnailPath() != null) {
            entity.setThumbnailPath(dto.getThumbnailPath());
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

        if (dto.getTextContent() != null) {
            entity.setTextContent(dto.getTextContent());
        }

        if (dto.getUploadStatus() != null) {
            entity.setUploadStatus(dto.getUploadStatus());
        }

        if (dto.getScanStatus() != null) {
            entity.setScanStatus(dto.getScanStatus());
        }

        if (dto.getParseStatus() != null) {
            entity.setParseStatus(dto.getParseStatus());
        }

        if (dto.getImageWidth() != null) {
            entity.setImageWidth(dto.getImageWidth());
        }

        if (dto.getImageHeight() != null) {
            entity.setImageHeight(dto.getImageHeight());
        }

        if (dto.getVideoDuration() != null) {
            entity.setVideoDuration(dto.getVideoDuration());
        }

        if (dto.getPageCount() != null) {
            entity.setPageCount(dto.getPageCount());
        }

        if (dto.getVersionNo() != null) {
            entity.setVersionNo(dto.getVersionNo());
        }

        if (dto.getSourceType() != null) {
            entity.setSourceType(dto.getSourceType());
        }

        if (dto.getSourceId() != null) {
            entity.setSourceId(dto.getSourceId());
        }

        if (dto.getSourceVersion() != null) {
            entity.setSourceVersion(dto.getSourceVersion());
        }

        if (dto.getSourceUri() != null) {
            entity.setSourceUri(dto.getSourceUri());
        }

        if (dto.getSourceModifiedTime() != null) {
            entity.setSourceModifiedTime(dto.getSourceModifiedTime());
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
    public FlmFileItem.DTO edit(FlmFileItem.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public FlmFileItem.DTO remove(FlmFileItem.DTO dto) {
        String oid = dto.getOid();

        FlmFileItemEntity entity = this.getEntity(oid);
        if (entity == null) {
            return null;
        }

        Long curTime = DateUtil.currentTime();

        entity.setItemStatus(CmConst.ItemStatus.DISABLED);
        entity.setUpdateTime(curTime);

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        return convertToDTO(entity);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    @Transactional(readOnly = true)
    public FlmFileItem.DTO get(String oid) {
        return convertToDTO(getEntity(oid), true);
    }

    @Override
    @Transactional
    public FlmFileItem.DTO remove(String oid) {
        FlmFileItem.DTO itemDTO = FlmFileItem.DTO.builder().oid(oid).build();

        return remove(itemDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlmFileItem.DTO> expiredTemporary(long cutoff, int limit) {
        return entityManager
                .createQuery("""
            select i from FlmFileItemEntity i where i.insertTime <= :cutoff
              and (i.deleteTime is null or i.deleteTime=0)
              and i.storageType='LOCAL' and i.sourceType='UPLOAD' and i.uploadStatus='READY'
              and exists (select a.oid from FlmAttachEntity a where a.oid=i.fileOid
                    and a.bizType='TEMP' and a.itemStatus='DISABLED' and a.insertUser=i.insertUser)
              order by i.insertTime,i.oid
            """, FlmFileItemEntity.class)
                .setParameter("cutoff", cutoff)
                .setMaxResults(limit)
                .getResultList()
                .stream()
                .map(item -> convertToDTO(item, true))
                .toList();
    }
}
