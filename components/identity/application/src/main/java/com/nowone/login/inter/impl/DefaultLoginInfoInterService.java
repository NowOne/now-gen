package com.nowone.login.inter.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.cmm.dto.LoginInUser.DTO;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.service.LoginInUserService;
import com.nowone.login.service.LoginUserInfoService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginInfoInterService")
public class DefaultLoginInfoInterService implements LoginInfoInterService {

    protected final LoginInUserService loginInUserService;

    protected final LoginUserInfoService loginUserInfoService;

    public DefaultLoginInfoInterService(
            LoginInUserService loginInUserService, LoginUserInfoService loginUserInfoService) {
        this.loginInUserService = loginInUserService;
        this.loginUserInfoService = loginUserInfoService;
    }

    @Override
    public List<DTO> listValid(String userOid, String loginDevice) {
        return loginInUserService.listValid(userOid, loginDevice);
    }

    @Override
    public String changeNextExpiredTime(String userOid, Long nextExpiredTime) {
        return loginInUserService.changeNextExpiredTime(userOid, nextExpiredTime);
    }

    @Override
    @Transactional
    public void expire(String oid, String expiredCause, String updateUser) {
        LoginInUser.DTO session = loginInUserService.get(oid);
        if (session == null || session.isExpired()) {
            return;
        }

        loginUserInfoService.lockAccount(session.getUserOid());
        if (loginInUserService.expire(oid, expiredCause, updateUser) != null) {
            loginUserInfoService.plusLoggedCount(session.getUserOid(), -1);
        }
    }

    @Override
    @Transactional
    public void expireAll(String compOid, String userOid, String cause, String actor) {
        LoginUserInfo.DTO account = loginUserInfoService.lockAccount(userOid);
        if (account == null || !compOid.equals(account.getCompOid())) {
            return;
        }

        int expired = loginInUserService.expireAll(compOid, userOid, cause, actor);
        if (expired > 0) {
            loginUserInfoService.plusLoggedCount(userOid, -expired);
        }
    }

    @Override
    public LoginInUser.DTO getLoginInfo(String oid) {
        return loginInUserService.get(oid);
    }

    @Override
    @Transactional
    public LoginInUser.DTO add(LoginInUser.DTO dto) {
        LoginUserInfo.DTO account = loginUserInfoService.lockAccount(dto.getUserOid());
        if (account == null || !account.getCompOid().equals(dto.getCompOid())) {
            throw new CmException(CmErrorCode.USER_NOT_FOUND);
        }

        LoginInUser.DTO savedDTO = loginInUserService.add(dto);
        loginUserInfoService.plusLoggedCount(savedDTO.getUserOid(), 1);

        return savedDTO;
    }
}
