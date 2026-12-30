/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:17:47
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.persistence.ShareConfigRepository;
import com.nowone.share.persistence.jpa.entity.ShareConfigEntity;
import com.nowone.share.persistence.jpa.repository.ShareConfigJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareConfigJPAdapterRepository")
public class ShareConfigJPAdapterRepository extends AbstractJPAAdapter<ShareConfig.DTO, ShareConfigEntity, String>
        implements ShareConfigRepository {

    protected final ShareConfigJPARepository jpaRepository;

    public ShareConfigJPAdapterRepository(
            ShareConfigJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(ShareConfig.DTO.class, ShareConfigEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareConfigEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareConfigEntity convertToEntity(ShareConfig.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareConfigEntity entity = new ShareConfigEntity();
        entity.setOid(dto.getOid());
        entity.setConfigId(dto.getConfigId());
        entity.setGroupOid(dto.getGroupOid());
        entity.setConfigTitle(dto.getConfigTitle());
        entity.setConfigValue(dto.getConfigValue());
        entity.setConfigInfo(dto.getConfigInfo());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected ShareConfig.DTO convertToDTO(ShareConfigEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareConfig.DTO
                .builder()
                .oid(entity.getOid())
                .configId(entity.getConfigId())
                .groupOid(entity.getGroupOid())
                .configTitle(entity.getConfigTitle())
                .configValue(entity.getConfigValue())
                .configInfo(entity.getConfigInfo())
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
    protected ShareConfigEntity updateToEntity(ShareConfigEntity entity, ShareConfig.DTO dto) {

        if (dto.getConfigId() != null) {
            entity.setConfigId(dto.getConfigId());
        }

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getConfigTitle() != null) {
            entity.setConfigTitle(dto.getConfigTitle());
        }

        if (dto.getConfigValue() != null) {
            entity.setConfigValue(dto.getConfigValue());
        }

        if (dto.getConfigInfo() != null) {
            entity.setConfigInfo(dto.getConfigInfo());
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
    public ShareConfig.DTO edit(ShareConfig.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public ShareConfig.DTO remove(ShareConfig.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
