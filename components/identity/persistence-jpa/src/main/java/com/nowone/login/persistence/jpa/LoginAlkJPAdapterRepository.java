/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.persistence.LoginAlkRepository;
import com.nowone.login.persistence.jpa.entity.LoginAlkEntity;
import com.nowone.login.persistence.jpa.repository.LoginAlkJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("loginAlkJPAdapterRepository")
public class LoginAlkJPAdapterRepository extends AbstractJPAAdapter<LoginAlk.DTO, LoginAlkEntity, String>
        implements LoginAlkRepository {

    // @Autowired
    protected final LoginAlkJPARepository jpaRepository;

    public LoginAlkJPAdapterRepository(
            LoginAlkJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(LoginAlk.DTO.class, LoginAlkEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<LoginAlkEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected LoginAlkEntity convertToEntity(LoginAlk.DTO dto) {
        if (dto == null) {
            return null;
        }

        LoginAlkEntity entity = new LoginAlkEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setAlkType(dto.getAlkType());
        entity.setAlkSite(dto.getAlkSite());
        entity.setAlkId(dto.getAlkId());
        entity.setAlkNote(dto.getAlkNote());
        entity.setUserOid(dto.getUserOid());
        entity.setUserId(dto.getUserId());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setThirdStr(dto.getThirdStr());
        entity.setFourthStr(dto.getFourthStr());
        entity.setFifthStr(dto.getFifthStr());
        entity.setCustomInfo(dto.getCustomInfo());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected LoginAlk.DTO convertToDTO(LoginAlkEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return LoginAlk.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .alkType(entity.getAlkType())
                .alkSite(entity.getAlkSite())
                .alkId(entity.getAlkId())
                .alkNote(entity.getAlkNote())
                .userOid(entity.getUserOid())
                .userId(entity.getUserId())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .fourthStr(entity.getFourthStr())
                .fifthStr(entity.getFifthStr())
                .customInfo(entity.getCustomInfo())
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
    protected LoginAlkEntity updateToEntity(LoginAlkEntity entity, LoginAlk.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        /*
        if( dto.getAlkType() != null ) {
            entity.setAlkType(dto.getAlkType());
        }

        if( dto.getAlkSite() != null ) {
            entity.setAlkSite(dto.getAlkSite());
        }

        if( dto.getAlkId() != null ) {
            entity.setAlkId(dto.getAlkId());
        }
        */

        if (dto.getAlkNote() != null) {
            entity.setAlkNote(dto.getAlkNote());
        }

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
        }

        if (dto.getUserId() != null) {
            entity.setUserId(dto.getUserId());
        }

        if (dto.getFirstStr() != null) {
            entity.setFirstStr(dto.getFirstStr());
        }

        if (dto.getSecondStr() != null) {
            entity.setSecondStr(dto.getSecondStr());
        }

        if (dto.getThirdStr() != null) {
            entity.setThirdStr(dto.getThirdStr());
        }

        if (dto.getFourthStr() != null) {
            entity.setFourthStr(dto.getFourthStr());
        }

        if (dto.getFifthStr() != null) {
            entity.setFifthStr(dto.getFifthStr());
        }

        if (dto.getCustomInfo() != null) {
            entity.setCustomInfo(dto.getCustomInfo());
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
    public LoginAlk.DTO edit(LoginAlk.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public LoginAlk.DTO remove(LoginAlk.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
