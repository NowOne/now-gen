/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-30 11:49:21
 */

package com.nowone.login.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.login.cmm.dto.LoginHistory;
import com.nowone.login.persistence.LoginHistoryRepository;
import com.nowone.login.persistence.jpa.entity.LoginHistoryEntity;
import com.nowone.login.persistence.jpa.repository.LoginHistoryJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("loginHistoryJPAdapterRepository")
public class LoginHistoryJPAdapterRepository extends AbstractJPAAdapter<LoginHistory.DTO, LoginHistoryEntity, String>
        implements LoginHistoryRepository {

    // @Autowired
    protected final LoginHistoryJPARepository jpaRepository;

    public LoginHistoryJPAdapterRepository(
            LoginHistoryJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(LoginHistory.DTO.class, LoginHistoryEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<LoginHistoryEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected LoginHistoryEntity convertToEntity(LoginHistory.DTO dto) {
        if (dto == null) {
            return null;
        }

        LoginHistoryEntity entity = new LoginHistoryEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setUserOid(dto.getUserOid());
        entity.setUserId(dto.getUserId());
        entity.setUserName(dto.getUserName());
        entity.setClientOid(dto.getClientOid());
        entity.setClientId(dto.getClientId());
        entity.setLoginIp(dto.getLoginIp());
        entity.setSessionId(dto.getSessionId());
        entity.setSuccessYn(dto.getSuccessYn());
        entity.setUserType(dto.getUserType());
        entity.setAuthType(dto.getAuthType());
        entity.setMessage(dto.getMessage());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setCustomInfo(dto.getCustomInfo());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected LoginHistory.DTO convertToDTO(LoginHistoryEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return LoginHistory.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .userOid(entity.getUserOid())
                .userId(entity.getUserId())
                .userName(entity.getUserName())
                .clientOid(entity.getClientOid())
                .clientId(entity.getClientId())
                .loginIp(entity.getLoginIp())
                .sessionId(entity.getSessionId())
                .successYn(entity.getSuccessYn())
                .userType(entity.getUserType())
                .authType(entity.getAuthType())
                .message(entity.getMessage())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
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
    protected LoginHistoryEntity updateToEntity(LoginHistoryEntity entity, LoginHistory.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
        }

        if (dto.getUserId() != null) {
            entity.setUserId(dto.getUserId());
        }

        if (dto.getUserName() != null) {
            entity.setUserName(dto.getUserName());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getClientId() != null) {
            entity.setClientId(dto.getClientId());
        }

        if (dto.getLoginIp() != null) {
            entity.setLoginIp(dto.getLoginIp());
        }

        if (dto.getSessionId() != null) {
            entity.setSessionId(dto.getSessionId());
        }

        if (dto.getSuccessYn() != null) {
            entity.setSuccessYn(dto.getSuccessYn());
        }

        if (dto.getUserType() != null) {
            entity.setUserType(dto.getUserType());
        }

        if (dto.getAuthType() != null) {
            entity.setAuthType(dto.getAuthType());
        }

        if (dto.getMessage() != null) {
            entity.setMessage(dto.getMessage());
        }

        if (dto.getFirstStr() != null) {
            entity.setFirstStr(dto.getFirstStr());
        }

        if (dto.getSecondStr() != null) {
            entity.setSecondStr(dto.getSecondStr());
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
    public LoginHistory.DTO edit(LoginHistory.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public LoginHistory.DTO remove(LoginHistory.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
