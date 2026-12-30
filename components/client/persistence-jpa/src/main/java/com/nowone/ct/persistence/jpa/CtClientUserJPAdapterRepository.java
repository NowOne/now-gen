/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:36
 */

package com.nowone.ct.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.ct.cmm.dto.CtClientUser;
import com.nowone.ct.persistence.CtClientUserRepository;
import com.nowone.ct.persistence.jpa.entity.CtClientUserEntity;
import com.nowone.ct.persistence.jpa.repository.CtClientUserJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("ctClientUserJPAdapterRepository")
public class CtClientUserJPAdapterRepository extends AbstractJPAAdapter<CtClientUser.DTO, CtClientUserEntity, String>
        implements CtClientUserRepository {

    protected final CtClientUserJPARepository jpaRepository;

    public CtClientUserJPAdapterRepository(
            CtClientUserJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CtClientUser.DTO.class, CtClientUserEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CtClientUserEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CtClientUserEntity convertToEntity(CtClientUser.DTO dto) {
        if (dto == null) {
            return null;
        }

        CtClientUserEntity entity = new CtClientUserEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setClientOid(dto.getClientOid());
        entity.setUserOid(dto.getUserOid());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CtClientUser.DTO convertToDTO(CtClientUserEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CtClientUser.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .clientOid(entity.getClientOid())
                .userOid(entity.getUserOid())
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
    protected CtClientUserEntity updateToEntity(CtClientUserEntity entity, CtClientUser.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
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
    public CtClientUser.DTO edit(CtClientUser.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CtClientUser.DTO remove(CtClientUser.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
