/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:23
 */

package com.nowone.ct.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.ct.cmm.dto.CtClientUri;
import com.nowone.ct.persistence.CtClientUriRepository;
import com.nowone.ct.persistence.jpa.entity.CtClientUriEntity;
import com.nowone.ct.persistence.jpa.repository.CtClientUriJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("ctClientUriJPAdapterRepository")
public class CtClientUriJPAdapterRepository extends AbstractJPAAdapter<CtClientUri.DTO, CtClientUriEntity, String>
        implements CtClientUriRepository {

    protected final CtClientUriJPARepository jpaRepository;

    public CtClientUriJPAdapterRepository(
            CtClientUriJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CtClientUri.DTO.class, CtClientUriEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CtClientUriEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CtClientUriEntity convertToEntity(CtClientUri.DTO dto) {
        if (dto == null) {
            return null;
        }

        CtClientUriEntity entity = new CtClientUriEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setClientOid(dto.getClientOid());
        entity.setUriType(dto.getUriType());
        entity.setClientUri(dto.getClientUri());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CtClientUri.DTO convertToDTO(CtClientUriEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CtClientUri.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .clientOid(entity.getClientOid())
                .uriType(entity.getUriType())
                .clientUri(entity.getClientUri())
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
    protected CtClientUriEntity updateToEntity(CtClientUriEntity entity, CtClientUri.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getUriType() != null) {
            entity.setUriType(dto.getUriType());
        }

        if (dto.getClientUri() != null) {
            entity.setClientUri(dto.getClientUri());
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
    public CtClientUri.DTO edit(CtClientUri.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CtClientUri.DTO remove(CtClientUri.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
