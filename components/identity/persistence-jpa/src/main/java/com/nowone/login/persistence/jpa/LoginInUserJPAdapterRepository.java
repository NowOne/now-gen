/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.persistence.LoginInUserRepository;
import com.nowone.login.persistence.jpa.entity.LoginInUserEntity;
import com.nowone.login.persistence.jpa.repository.LoginInUserJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("loginInUserJPAdapterRepository")
public class LoginInUserJPAdapterRepository extends AbstractJPAAdapter<LoginInUser.DTO, LoginInUserEntity, String>
        implements LoginInUserRepository {

    // @Autowired
    protected final LoginInUserJPARepository jpaRepository;

    public LoginInUserJPAdapterRepository(
            LoginInUserJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(LoginInUser.DTO.class, LoginInUserEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<LoginInUserEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected LoginInUserEntity convertToEntity(LoginInUser.DTO dto) {
        if (dto == null) {
            return null;
        }

        LoginInUserEntity entity = new LoginInUserEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setUserOid(dto.getUserOid());
        entity.setClientOid(dto.getClientOid());
        entity.setLoginIp(dto.getLoginIp());
        entity.setAuthMethod(dto.getAuthMethod());
        entity.setLoginDevice(dto.getLoginDevice());
        entity.setOnceId(dto.getOnceId());
        entity.setSessionId(dto.getSessionId());
        entity.setDeviceId(dto.getDeviceId());
        entity.setBwsEncValue(dto.getBwsEncValue());
        entity.setLoginParam(dto.getLoginParam());
        entity.setExpiredYn(dto.getExpiredYn());
        entity.setExpiredTime(dto.getExpiredTime());
        entity.setExpiredCause(dto.getExpiredCause());
        entity.setStartTime(dto.getStartTime());
        entity.setNextAge(dto.getNextAge());
        entity.setNextExpiredTime(dto.getNextExpiredTime());
        entity.setMaxExpiredTime(dto.getMaxExpiredTime());
        entity.setLastConnTime(dto.getLastConnTime());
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
    protected LoginInUser.DTO convertToDTO(LoginInUserEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return LoginInUser.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .userOid(entity.getUserOid())
                .clientOid(entity.getClientOid())
                .loginIp(entity.getLoginIp())
                .authMethod(entity.getAuthMethod())
                .loginDevice(entity.getLoginDevice())
                .onceId(entity.getOnceId())
                .sessionId(entity.getSessionId())
                .deviceId(entity.getDeviceId())
                .bwsEncValue(entity.getBwsEncValue())
                .loginParam(entity.getLoginParam())
                .expiredYn(entity.getExpiredYn())
                .expiredTime(entity.getExpiredTime())
                .expiredCause(entity.getExpiredCause())
                .startTime(entity.getStartTime())
                .nextAge(entity.getNextAge())
                .nextExpiredTime(entity.getNextExpiredTime())
                .maxExpiredTime(entity.getMaxExpiredTime())
                .lastConnTime(entity.getLastConnTime())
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
    protected LoginInUserEntity updateToEntity(LoginInUserEntity entity, LoginInUser.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getLoginIp() != null) {
            entity.setLoginIp(dto.getLoginIp());
        }

        if (dto.getAuthMethod() != null) {
            entity.setAuthMethod(dto.getAuthMethod());
        }

        if (dto.getLoginDevice() != null) {
            entity.setLoginDevice(dto.getLoginDevice());
        }

        if (dto.getOnceId() != null) {
            entity.setOnceId(dto.getOnceId());
        }

        if (dto.getSessionId() != null) {
            entity.setSessionId(dto.getSessionId());
        }

        if (dto.getDeviceId() != null) {
            entity.setDeviceId(dto.getDeviceId());
        }

        if (dto.getBwsEncValue() != null) {
            entity.setBwsEncValue(dto.getBwsEncValue());
        }

        if (dto.getLoginParam() != null) {
            entity.setLoginParam(dto.getLoginParam());
        }

        if (dto.getExpiredYn() != null) {
            entity.setExpiredYn(dto.getExpiredYn());
        }

        if (dto.getExpiredTime() != null) {
            entity.setExpiredTime(dto.getExpiredTime());
        }

        if (dto.getExpiredCause() != null) {
            entity.setExpiredCause(dto.getExpiredCause());
        }

        if (dto.getStartTime() != null) {
            entity.setStartTime(dto.getStartTime());
        }

        if (dto.getNextAge() != null) {
            entity.setNextAge(dto.getNextAge());
        }

        if (dto.getNextExpiredTime() != null) {
            entity.setNextExpiredTime(dto.getNextExpiredTime());
        }

        if (dto.getMaxExpiredTime() != null) {
            entity.setMaxExpiredTime(dto.getMaxExpiredTime());
        }

        if (dto.getLastConnTime() != null) {
            entity.setLastConnTime(dto.getLastConnTime());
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
    public LoginInUser.DTO edit(LoginInUser.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public LoginInUser.DTO remove(LoginInUser.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public int expireActive(String compOid, String userOid, String oid, String cause, String actor, long now) {
        return jpaRepository.expireActive(
                compOid, userOid, oid == null ? userOid : oid, oid == null, cause, actor, now);
    }
}
