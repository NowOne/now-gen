/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.persistence.FlmFileRepository;
import com.nowone.flm.persistence.jpa.entity.FlmFileEntity;
import com.nowone.flm.persistence.jpa.entity.FlmFileItemEntity;
import com.nowone.flm.persistence.jpa.repository.FlmFileJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("flmFileJPAdapterRepository")
public class FlmFileJPAdapterRepository extends AbstractJPAAdapter<FlmFile.DTO, FlmFileEntity, String>
        implements FlmFileRepository {

    protected final FlmFileJPARepository jpaRepository;

    protected final FlmFileItemRepository itemJpaRepository;

    public FlmFileJPAdapterRepository(
            FlmFileJPARepository jpaRepository,
            FlmFileItemRepository itemJpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(FlmFile.DTO.class, FlmFileEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
        this.itemJpaRepository = itemJpaRepository;
    }

    @Override
    protected SearchableJpaRepository<FlmFileEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected FlmFileEntity convertToEntity(FlmFile.DTO dto) {
        if (dto == null) {
            return null;
        }

        FlmFileEntity entity = new FlmFileEntity();
        entity.setOid(dto.getOid());
        entity.setFolderOid(dto.getFolderOid());
        entity.setFileName(dto.getFileName());
        entity.setFileExt(dto.getFileExt());
        entity.setContentType(dto.getContentType());
        entity.setCurrentItemOid(dto.getCurrentItemOid());
        entity.setCurrentVersionNo(dto.getCurrentVersionNo());
        entity.setFileSize(dto.getFileSize());
        entity.setFileType(dto.getFileType());
        entity.setFileStatus(dto.getFileStatus());
        entity.setLockYn(dto.getLockYn());
        entity.setLockUserOid(dto.getLockUserOid());
        entity.setLockTime(dto.getLockTime());
        entity.setThumbnailPath(dto.getThumbnailPath());
        entity.setFileDesc(dto.getFileDesc());
        entity.setTagText(dto.getTagText());
        entity.setDownCount(dto.getDownCount());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected FlmFile.DTO convertToDTO(FlmFileEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        FlmFileItem.DTO itemDTO = null;
        if (isOrigin) {
            FlmFileItemEntity itemEntity = entity.getCurrentItem();

            itemDTO = FlmFileItem.DTO
                    .builder()
                    .oid(itemEntity.getOid())
                    .fileOid(itemEntity.getFileOid())
                    .itemName(itemEntity.getItemName())
                    .itemExt(itemEntity.getItemExt())
                    .contentType(itemEntity.getContentType())
                    .fileSize(itemEntity.getFileSize())
                    .fileHash(itemEntity.getFileHash())
                    .thumbnailPath(entity.getThumbnailPath())
                    .sourceType(itemEntity.getSourceType())
                    .storageType(itemEntity.getStorageType())
                    .storageBucket(itemEntity.getStorageBucket())
                    .storageKey(itemEntity.getStorageKey())
                    .textContent(itemEntity.getTextContent())
                    .uploadStatus(itemEntity.getUploadStatus())
                    .scanStatus(itemEntity.getScanStatus())
                    .imageWidth(itemEntity.getImageWidth())
                    .imageHeight(itemEntity.getImageHeight())
                    .videoDuration(itemEntity.getVideoDuration())
                    .pageCount(itemEntity.getPageCount())
                    .itemStatus(itemEntity.getItemStatus())
                    .insertUser(itemEntity.getInsertUser())
                    .insertTime(itemEntity.getInsertTime())
                    .updateUser(itemEntity.getUpdateUser())
                    .updateTime(itemEntity.getUpdateTime())
                    .deleteUser(itemEntity.getDeleteUser())
                    .deleteTime(itemEntity.getDeleteTime())
                    .build();
        }

        return FlmFile.DTO
                .builder()
                .oid(entity.getOid())
                .folderOid(entity.getFolderOid())
                .fileName(entity.getFileName())
                .fileExt(entity.getFileExt())
                .contentType(entity.getContentType())
                .currentItemOid(entity.getCurrentItemOid())
                .currentVersionNo(entity.getCurrentVersionNo())
                .fileSize(entity.getFileSize())
                .fileType(entity.getFileType())
                .fileStatus(entity.getFileStatus())
                .lockYn(entity.getLockYn())
                .lockUserOid(entity.getLockUserOid())
                .lockTime(entity.getLockTime())
                .thumbnailPath(entity.getThumbnailPath())
                .fileDesc(entity.getFileDesc())
                .tagText(entity.getTagText())
                .downCount(entity.getDownCount())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime())
                .item(itemDTO)
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected FlmFileEntity updateToEntity(FlmFileEntity entity, FlmFile.DTO dto) {

        if (dto.getFolderOid() != null) {
            entity.setFolderOid(dto.getFolderOid());
        }

        if (dto.getFileName() != null) {
            entity.setFileName(dto.getFileName());
        }

        if (dto.getFileExt() != null) {
            entity.setFileExt(dto.getFileExt());
        }

        if (dto.getContentType() != null) {
            entity.setContentType(dto.getContentType());
        }

        if (dto.getCurrentItemOid() != null) {
            entity.setCurrentItemOid(dto.getCurrentItemOid());
        }

        if (dto.getCurrentVersionNo() != null) {
            entity.setCurrentVersionNo(dto.getCurrentVersionNo());
        }

        if (dto.getFileSize() != null) {
            entity.setFileSize(dto.getFileSize());
        }

        if (dto.getFileType() != null) {
            entity.setFileType(dto.getFileType());
        }

        if (dto.getFileStatus() != null) {
            entity.setFileStatus(dto.getFileStatus());
        }

        if (dto.getLockYn() != null) {
            entity.setLockYn(dto.getLockYn());
        }

        if (dto.getLockUserOid() != null) {
            entity.setLockUserOid(dto.getLockUserOid());
        }

        if (dto.getLockTime() != null) {
            entity.setLockTime(dto.getLockTime());
        }

        if (dto.getThumbnailPath() != null) {
            entity.setThumbnailPath(dto.getThumbnailPath());
        }

        if (dto.getFileDesc() != null) {
            entity.setFileDesc(dto.getFileDesc());
        }

        if (dto.getTagText() != null) {
            entity.setTagText(dto.getTagText());
        }

        if (dto.getDownCount() != null) {
            entity.setDownCount(dto.getDownCount());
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
    public FlmFile.DTO edit(FlmFile.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public FlmFile.DTO remove(FlmFile.DTO dto) {
        String oid = dto.getOid();

        FlmFileEntity entity = this.getEntity(oid);
        if (entity == null) {
            return null;
        }

        Long curTime = DateUtil.currentTime();

        entity.setItemStatus(CmConst.ItemStatus.DISABLED);
        entity.setUpdateTime(curTime);

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        FlmFileItem.DTO itemDTO = FlmFileItem.DTO
                .builder()
                .oid(entity.getCurrentItemOid())
                .updateUser(entity.getUpdateUser())
                .build();

        itemJpaRepository.remove(itemDTO);

        return convertToDTO(entity);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    @Transactional(readOnly = true)
    public FlmFile.DTO get(String fileOid) {
        return convertToDTO(getEntity(fileOid), true);
    }

    @Override
    @Transactional
    public int changeFolder(String type, String folderOid, List<String> fileIdList) {

        if (folderOid == null) {
            return 0;
        }

        if (fileIdList == null || fileIdList.isEmpty()) {
            return 0;
        }

        if ("move".equals(type)) {
            for (String oid : fileIdList) {
                FlmFileEntity entity = this.getEntity(oid);

                if (entity == null || folderOid.equals(entity.getFolderOid())) {
                    continue;
                }

                entity.setFolderOid(folderOid);
            }
        } else {
            for (String oid : fileIdList) {
                FlmFile.DTO dto = this.get(oid);

                if (dto == null || folderOid.equals(dto.getFolderOid())) {
                    continue;
                }
                String itemOid = newOid();
                String fileOid = newOid();

                FlmFileItem.DTO itemDTO = dto.getItem();

                itemDTO = itemDTO.toBuilder().oid(itemOid).fileOid(fileOid).build();

                itemJpaRepository.add(itemDTO);

                dto = dto.toBuilder()
                        .oid(fileOid)
                        .folderOid(folderOid)
                        .currentItemOid(itemOid)
                        .build();

                this.add(dto);
            }
        }

        return fileIdList.size();
    }
}
