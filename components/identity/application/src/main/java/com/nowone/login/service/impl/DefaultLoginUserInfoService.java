/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.PasswdConst;
import com.nowone.cm.passwd.PasswordEncoderFactory;
import com.nowone.cm.passwd.PwEncodeDTO;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.persistence.LoginInUserRepository;
import com.nowone.login.persistence.LoginUserInfoRepository;
import com.nowone.login.service.LoginUserInfoService;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginUserInfoService")
public class DefaultLoginUserInfoService extends AbstractCmService<LoginUserInfo.DTO, String, LoginUserInfoRepository>
        implements LoginUserInfoService {

    protected final PasswordEncoderFactory passwordEncoderFactory;

    private final LoginInUserRepository loginInUserRepository;

    public DefaultLoginUserInfoService(
            IdGenerator idGenerator,
            LoginUserInfoRepository loginUserInfoRepository,
            PasswordEncoderFactory passwordEncoderFactory,
            LoginInUserRepository loginInUserRepository) {
        super(idGenerator, loginUserInfoRepository);

        this.passwordEncoderFactory = passwordEncoderFactory;
        this.loginInUserRepository = loginInUserRepository;
    }

    /**
     * 랜덤 문자열 생성
     * @return
     */
    protected String getRandomString() {
        return UUID.randomUUID().toString();
    }

    /**
     * salt 생성
     * @return
     */
    protected String getSalt() {
        return idGenerator.id();
    }

    /**
     * 비밀번호 인코더를 가져온다.
     * @param params
     * @return
     */
    protected IPasswordEncoder getPasswordEncoder(Map<String, Object> params) {
        PwEncodeDTO encodeDTO = new PwEncodeDTO(PasswdConst.USER_PASSWD_ENCODER, params);
        return passwordEncoderFactory.getPasswordEncoder(encodeDTO);
    }

    /**
     * 암호화된 비밀번화 salt를 생성한다. 비밀번호는 random이란 알수 없다.
     * @param params
     * @return
     */
    protected Map<String, String> newPasswordInfo(Map<String, Object> params) {
        IPasswordEncoder pwEncoder = getPasswordEncoder(params);

        String ecnPw = pwEncoder.encode(getRandomString());

        String salt = getSalt();

        Map<String, String> passInfo = new HashMap<>();
        passInfo.put("password", ecnPw);
        passInfo.put("salt", salt);

        return passInfo;
    }

    /**
     * 새로 입력한 사용자는 기본적으로 lock을 푼다.
     */
    @Override
    @Transactional
    public LoginUserInfo.DTO add(LoginUserInfo.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid())) {
            // 사용자를 선택하지 않았을 경우
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }

        LoginUserInfo.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        builder.lockedYn(CmConst.NO);

        if (dto.getLoginStatus() == null) {
            builder.loginStatus(LoginConst.Status.INIT.name());
        }

        if (dto.getLoginStartTime() == null) {
            builder.loginStartTime(0L);
        }

        if (dto.getLoginEndTime() == null) {
            builder.loginEndTime(0L);
        }

        builder.lockedTime(0L);
        builder.passFailTime(0L);
        builder.lastLoginTime(0L);
        builder.preLoginTime(0L);
        builder.loggedCount(0);
        builder.passFailCount(0);

        if (dto.getPassword() == null) {
            // 알수 없는 기본 비밀번호 지정
            Map<String, Object> params = new HashMap<>();
            params.put("dto", dto);

            Map<String, String> passInfo = newPasswordInfo(params);

            builder.password(passInfo.get("password"));

            if (passInfo.get("salt") != null) {
                builder.passwordSalt(passInfo.get("salt"));
            }
        }

        dto = builder.build();

        return repository.add(dto);
    }

    @Override
    public LoginUserInfo.DTO getByLoginId(String loginId) {
        SearchParam searchParam =
                SearchParam.builder().addColumn("userId", loginId).build();

        return getFirst(searchParam);
    }

    @Override
    public void plusLoggedCount(String oid, Integer count) {
        repository.updateLoggedCount(oid, count);
    }

    @Override
    public LoginUserInfo.DTO lock(String oid, String updateUser) {
        Long curTime = DateUtil.currentTime();
        LoginUserInfo.DTO editDto = LoginUserInfo.DTO
                .builder()
                .oid(oid)
                .updateTime(curTime)
                .updateUser(updateUser)
                .lockedYn(CmConst.YES)
                .lockedTime(curTime)
                .passFailTime(0L)
                .build();

        return edit(editDto);
    }

    @Override
    public LoginUserInfo.DTO unlock(String oid, String updateUser) {
        Long curTime = DateUtil.currentTime();
        LoginUserInfo.DTO editDto = LoginUserInfo.DTO
                .builder()
                .oid(oid)
                .updateTime(curTime)
                .updateUser(updateUser)
                .lockedYn(CmConst.NO)
                .passFailCount(0)
                .build();

        return edit(editDto);
    }

    @Override
    public void delayChangePassword(String oid, int delayDay) {

        LoginUserInfo.DTO savedDTO = get(oid);

        long curTime = DateUtil.currentTime();
        long passwordChangedTime = curTime + (long) delayDay * CmConst.MILLIS_PER_DAY;

        if (savedDTO.getPassChangedTime() > passwordChangedTime) {
            // delay 시간보다 저장되어 있는 시간이 더크면 변경 하지 않는다.
            return;
        }

        LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                .builder()
                .oid(oid)
                .passChangedTime(passwordChangedTime)
                .updateTime(curTime)
                .build();

        edit(editDTO);
    }

    @Override
    @Transactional
    public void changePassword(String oid, String password, String salt, String updateUser) {

        long curTime = DateUtil.currentTime();

        LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                .builder()
                .oid(oid)
                .loginStatus(LoginConst.Status.ACTIVE.name())
                .password(password)
                .passwordSalt(salt)
                .passChangedTime(curTime)
                .updateTime(curTime)
                .updateUser(updateUser)
                .build();

        edit(editDTO);
    }

    @Override
    @Transactional
    public void initPassword(String oid, String password, String salt, String updateUser) {

        long curTime = DateUtil.currentTime();

        LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                .builder()
                .oid(oid)
                .loginStatus(LoginConst.Status.CHANGE_PW.name())
                .password(password)
                .passwordSalt(salt)
                .passChangedTime(curTime)
                .updateTime(curTime)
                .updateUser(updateUser)
                .build();

        edit(editDTO);
    }

    @Override
    @Transactional
    public void releaseRetiredLoginId(String oid, String compOid, String expectedId, String archivedId) {
        if (repository.releaseRetiredLoginId(oid, compOid, expectedId, archivedId, DateUtil.currentTime()) != 1) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
    }

    @Override
    public String getOid(String userId) {
        return repository.getOid(userId);
    }

    @Override
    @Transactional
    public void changeLoginStatus(String oid, LoginConst.Status loginStatus, String updateUser) {

        long curTime = DateUtil.currentTime();

        LoginUserInfo.DTO editDTO = LoginUserInfo.DTO
                .builder()
                .oid(oid)
                .loginStatus(loginStatus.name())
                .updateTime(curTime)
                .updateUser(updateUser)
                .build();

        edit(editDTO);
    }

    @Override
    @Transactional
    public LoginUserInfo.DTO edit(LoginUserInfo.DTO patch) {
        boolean changesAvailability = patch.getItemStatus() != null || patch.getLoginStatus() != null;
        LoginUserInfo.DTO previous = changesAvailability ? repository.lockAccount(patch.getOid()) : null;
        LoginUserInfo.DTO account = super.edit(patch);
        if (changesAvailability && (!account.isUse() || !account.getStatus().isValid())) {
            long now = DateUtil.currentTime();
            int expired = loginInUserRepository.expireActive(
                    account.getCompOid(), account.getOid(), null, "ACCOUNT_DISABLED", patch.getUpdateUser(), now);
            if (previous != null && !Objects.equals(previous.getCompOid(), account.getCompOid())) {
                expired += loginInUserRepository.expireActive(
                        previous.getCompOid(), account.getOid(), null, "ACCOUNT_DISABLED", patch.getUpdateUser(), now);
            }
            if (expired > 0) {
                repository.updateLoggedCount(account.getOid(), -expired);
                return repository.get(account.getOid());
            }
        }
        return account;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public LoginUserInfo.DTO lockAccount(String oid) {
        return repository.lockAccount(oid);
    }
}
