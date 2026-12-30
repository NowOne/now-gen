/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.persistence.jpa;

import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.persistence.LoginUserInfoRepository;
import com.nowone.login.persistence.jpa.entity.LoginUserInfoEntity;
import com.nowone.login.persistence.jpa.repository.LoginUserInfoJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("loginUserInfoJPAdapterRepository")
public class LoginUserInfoJPAdapterRepository extends AbstractJPAAdapter<LoginUserInfo.DTO, LoginUserInfoEntity, String>
        implements LoginUserInfoRepository {

    // @Autowired
    protected final LoginUserInfoJPARepository jpaRepository;

    public LoginUserInfoJPAdapterRepository(
            LoginUserInfoJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(LoginUserInfo.DTO.class, LoginUserInfoEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<LoginUserInfoEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected LoginUserInfoEntity convertToEntity(LoginUserInfo.DTO dto) {
        if (dto == null) {
            return null;
        }

        LoginUserInfoEntity entity = new LoginUserInfoEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setUserId(dto.getUserId());
        entity.setPassword(dto.getPassword());
        entity.setPasswordSalt(dto.getPasswordSalt());
        entity.setLoginStatus(dto.getLoginStatus());
        entity.setLoginEncValue(dto.getLoginEncValue());
        entity.setTwoFactorYn(dto.getTwoFactorYn());
        entity.setLockedYn(dto.getLockedYn());
        entity.setHrAccessYn(dto.getHrAccessYn());
        entity.setHrLinkedYn(dto.getHrLinkedYn());
        entity.setLockedTime(dto.getLockedTime());
        entity.setPassFailCount(dto.getPassFailCount());
        entity.setPassFailTime(dto.getPassFailTime());
        entity.setPassChangedTime(dto.getPassChangedTime());
        entity.setLastLoginTime(dto.getLastLoginTime());
        entity.setPreLoginTime(dto.getPreLoginTime());
        entity.setLoggedCount(dto.getLoggedCount());
        entity.setLoginStartTime(dto.getLoginStartTime());
        entity.setLoginEndTime(dto.getLoginEndTime());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected LoginUserInfo.DTO convertToDTO(LoginUserInfoEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return LoginUserInfo.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .userId(entity.getUserId())
                .password(entity.getPassword())
                .passwordSalt(entity.getPasswordSalt())
                .loginStatus(entity.getLoginStatus())
                .loginEncValue(entity.getLoginEncValue())
                .twoFactorYn(entity.getTwoFactorYn())
                .lockedYn(entity.getLockedYn())
                .hrAccessYn(entity.getHrAccessYn())
                .hrLinkedYn(entity.getHrLinkedYn())
                .lockedTime(entity.getLockedTime())
                .passFailCount(entity.getPassFailCount())
                .passFailTime(entity.getPassFailTime())
                .passChangedTime(entity.getPassChangedTime())
                .lastLoginTime(entity.getLastLoginTime())
                .preLoginTime(entity.getPreLoginTime())
                .loggedCount(entity.getLoggedCount())
                .loginStartTime(entity.getLoginStartTime())
                .loginEndTime(entity.getLoginEndTime())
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
    protected LoginUserInfoEntity updateToEntity(LoginUserInfoEntity entity, LoginUserInfo.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getUserId() != null) {
            entity.setUserId(dto.getUserId());
        }

        if (dto.getPassword() != null) {
            entity.setPassword(dto.getPassword());
            // password 있으면
            entity.setPasswordSalt(dto.getPasswordSalt());
        }

        if (dto.getLoginStatus() != null) {
            entity.setLoginStatus(dto.getLoginStatus());
        }

        if (dto.getLoginEncValue() != null) {
            entity.setLoginEncValue(dto.getLoginEncValue());
        }

        if (dto.getTwoFactorYn() != null) {
            entity.setTwoFactorYn(dto.getTwoFactorYn());
        }

        if (dto.getLockedYn() != null) {
            entity.setLockedYn(dto.getLockedYn());
        }

        if (dto.getHrAccessYn() != null) {
            entity.setHrAccessYn(dto.getHrAccessYn());
        }

        if (dto.getLockedTime() != null) {
            entity.setLockedTime(dto.getLockedTime());
        }

        if (dto.getPassFailCount() != null) {
            entity.setPassFailCount(dto.getPassFailCount());
        }

        if (dto.getPassFailTime() != null) {
            entity.setPassFailTime(dto.getPassFailTime());
        }

        if (dto.getPassChangedTime() != null) {
            entity.setPassChangedTime(dto.getPassChangedTime());
        }

        if (dto.getLastLoginTime() != null) {
            entity.setLastLoginTime(dto.getLastLoginTime());
        }

        if (dto.getPreLoginTime() != null) {
            entity.setPreLoginTime(dto.getPreLoginTime());
        }

        if (dto.getLoggedCount() != null) {
            entity.setLoggedCount(dto.getLoggedCount());
        }

        if (dto.getLoginStartTime() != null) {
            entity.setLoginStartTime(dto.getLoginStartTime());
        }

        if (dto.getLoginEndTime() != null) {
            entity.setLoginEndTime(dto.getLoginEndTime());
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
    public LoginUserInfo.DTO edit(LoginUserInfo.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public LoginUserInfo.DTO remove(LoginUserInfo.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public int releaseRetiredLoginId(String oid, String compOid, String expectedId, String archivedId, long now) {
        return jpaRepository.releaseRetiredLoginId(oid, compOid, expectedId, archivedId, now);
    }

    @Override
    public String getOid(String userId) {
        return jpaRepository.findOidByUserId(userId).orElse(null);
    }

    @Override
    public int updateLoggedCount(String oid, int delta) {
        return jpaRepository.updateLoggedCount(oid, delta, DateUtil.currentSecond());
    }

    @Override
    public LoginUserInfo.DTO lockAccount(String oid) {
        return jpaRepository.lockAccount(oid).map(this::convertToDTO).orElse(null);
    }

    /** 인증자료는 계정 조회 조건으로 받지 않는다. */
    @Override
    protected SearchColumn transformSearchColumn(SearchColumn column) {
        if (FieldGrade.of(column.getColumn()).search() == FieldGrade.Search.FORBIDDEN) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        return column;
    }
}
