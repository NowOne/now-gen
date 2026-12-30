/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.am.persistence.AmEntityHashRepository;
import com.nowone.am.persistence.jpa.entity.AmEntityHashEntity;
import com.nowone.am.persistence.jpa.repository.AmEntityHashJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amEntityHashJPAdapterRepository")
public class AmEntityHashJPAdapterRepository extends AbstractJPAAdapter<AmEntityHash.DTO, AmEntityHashEntity, String>
        implements AmEntityHashRepository {

    protected final AmEntityHashJPARepository jpaRepository;

    public AmEntityHashJPAdapterRepository(
            AmEntityHashJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmEntityHash.DTO.class, AmEntityHashEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<AmEntityHashEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmEntityHashEntity convertToEntity(AmEntityHash.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmEntityHashEntity entity = new AmEntityHashEntity();
        entity.setOid(dto.getOid());
        entity.setEntityType(dto.getEntityType());
        entity.setEntityTitle(dto.getEntityTitle());
        entity.setPermHashOid(dto.getPermHashOid());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        return entity;
    }

    @Override
    protected AmEntityHash.DTO convertToDTO(AmEntityHashEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmEntityHash.DTO
                .builder()
                .oid(entity.getOid())
                .entityType(entity.getEntityType())
                .entityTitle(entity.getEntityTitle())
                .permHashOid(entity.getPermHashOid())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected AmEntityHashEntity updateToEntity(AmEntityHashEntity entity, AmEntityHash.DTO dto) {

        if (dto.getEntityType() != null) {
            entity.setEntityType(dto.getEntityType());
        }

        if (dto.getEntityTitle() != null) {
            entity.setEntityTitle(dto.getEntityTitle());
        }

        if (dto.getPermHashOid() != null) {
            entity.setPermHashOid(dto.getPermHashOid());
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
    public AmEntityHash.DTO edit(AmEntityHash.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmEntityHash.DTO remove(AmEntityHash.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
