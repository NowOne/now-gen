/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.persistence.jpa.entity.FlmAttachEntity;
import com.nowone.flm.persistence.jpa.repository.FlmAttachJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("flmAttachJPAdapterRepository")
public class FlmAttachJPAdapterRepository extends AbstractJPAAdapter<FlmAttach.DTO, FlmAttachEntity, String>
        implements FlmAttachRepository {

    protected final FlmAttachJPARepository jpaRepository;

    public FlmAttachJPAdapterRepository(
            FlmAttachJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(FlmAttach.DTO.class, FlmAttachEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<FlmAttachEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected FlmAttachEntity convertToEntity(FlmAttach.DTO dto) {
        if (dto == null) {
            return null;
        }

        FlmAttachEntity entity = new FlmAttachEntity();
        entity.setOid(dto.getOid());
        entity.setBizType(dto.getBizType());
        entity.setBizOid(dto.getBizOid());
        entity.setBizTitle(dto.getBizTitle());
        entity.setFileCount(dto.getFileCount());
        entity.setFileSize(dto.getFileSize());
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
    protected FlmAttach.DTO convertToDTO(FlmAttachEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return FlmAttach.DTO
                .builder()
                .oid(entity.getOid())
                .bizType(entity.getBizType())
                .bizOid(entity.getBizOid())
                .bizTitle(entity.getBizTitle())
                .fileCount(entity.getFileCount())
                .fileSize(entity.getFileSize())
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
    protected FlmAttachEntity updateToEntity(FlmAttachEntity entity, FlmAttach.DTO dto) {

        if (dto.getBizType() != null) {
            entity.setBizType(dto.getBizType());
        }

        if (dto.getBizOid() != null) {
            entity.setBizOid(dto.getBizOid());
        }

        if (dto.getBizTitle() != null) {
            entity.setBizTitle(dto.getBizTitle());
        }

        if (dto.getFileCount() != null) {
            entity.setFileCount(dto.getFileCount());
        }

        if (dto.getFileSize() != null) {
            entity.setFileSize(dto.getFileSize());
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
    public FlmAttach.DTO edit(FlmAttach.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public FlmAttach.DTO remove(FlmAttach.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 다른 요청의 확정 직후에는 영속성 문맥에 남은 TEMP 상태를 사용하지 않는다. */
    @Override
    @Transactional
    public FlmAttach.DTO getForUpdate(String oid) {
        FlmAttachEntity entity = entityManager.find(FlmAttachEntity.class, oid, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null) {
            return null;
        }
        entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE);
        return convertToDTO(entity);
    }
}
