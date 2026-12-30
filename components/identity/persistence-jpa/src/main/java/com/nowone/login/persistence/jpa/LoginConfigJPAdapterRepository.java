/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-10-13 17:58:01
 */

package com.nowone.login.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.login.cmm.dto.LoginConfig;
import com.nowone.login.persistence.LoginConfigRepository;
import com.nowone.login.persistence.jpa.entity.LoginConfigEntity;
import com.nowone.login.persistence.jpa.repository.LoginConfigJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("loginConfigJPAdapterRepository")
public class LoginConfigJPAdapterRepository extends AbstractJPAAdapter<LoginConfig.DTO, LoginConfigEntity, String>
        implements LoginConfigRepository {

    protected final LoginConfigJPARepository jpaRepository;

    public LoginConfigJPAdapterRepository(
            LoginConfigJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(LoginConfig.DTO.class, LoginConfigEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<LoginConfigEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected LoginConfigEntity convertToEntity(LoginConfig.DTO dto) {
        if (dto == null) {
            return null;
        }

        LoginConfigEntity entity = new LoginConfigEntity();
        entity.setOid(dto.getOid());
        entity.setConfigId(dto.getConfigId());
        entity.setConfigGroup(dto.getConfigGroup());
        entity.setConfigTitle(dto.getConfigTitle());
        entity.setConfigValue(dto.getConfigValue());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected LoginConfig.DTO convertToDTO(LoginConfigEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return LoginConfig.DTO
                .builder()
                .oid(entity.getOid())
                .configId(entity.getConfigId())
                .configGroup(entity.getConfigGroup())
                .configTitle(entity.getConfigTitle())
                .configValue(entity.getConfigValue())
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
    protected LoginConfigEntity updateToEntity(LoginConfigEntity entity, LoginConfig.DTO dto) {

        if (dto.getConfigId() != null) {
            entity.setConfigId(dto.getConfigId());
        }

        if (dto.getConfigGroup() != null) {
            entity.setConfigGroup(dto.getConfigGroup());
        }

        if (dto.getConfigTitle() != null) {
            entity.setConfigTitle(dto.getConfigTitle());
        }

        if (dto.getConfigValue() != null) {
            entity.setConfigValue(dto.getConfigValue());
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
    public LoginConfig.DTO edit(LoginConfig.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public LoginConfig.DTO remove(LoginConfig.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
