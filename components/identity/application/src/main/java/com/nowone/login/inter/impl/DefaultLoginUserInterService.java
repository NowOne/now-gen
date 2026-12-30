package com.nowone.login.inter.impl;

import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import com.nowone.login.service.LoginAlkService;
import com.nowone.login.service.LoginUserInfoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginUserInterService")
public class DefaultLoginUserInterService implements LoginUserInterService {

    protected final LoginUserInfoService loginUserInfoService;

    protected final LoginAlkService loginAlkService;

    public DefaultLoginUserInterService(LoginUserInfoService loginUserInfoService, LoginAlkService loginAlkService) {
        this.loginUserInfoService = loginUserInfoService;
        this.loginAlkService = loginAlkService;
    }

    @Override
    public LoginUserInfo.DTO getUserInfo(String userOid) {
        return loginUserInfoService.get(userOid);
    }

    @Override
    public LoginUserInfo.DTO getUserInfoByLoginId(String loginId) {

        return loginUserInfoService.getByLoginId(loginId);
    }

    @Override
    public LoginAlk.DTO getAlk(String alkType, String alkSite, String alkId) {
        return loginAlkService.getByAlk(alkType, alkSite, alkId);
    }

    @Override
    public LoginUserInfo.DTO getUserInfoByAlk(String alkType, String alkSite, String alkId) {

        LoginAlk.DTO alkDTO = getAlk(alkType, alkSite, alkId);

        if (alkDTO == null) {
            return null;
        }

        return loginUserInfoService.get(alkDTO.getUserOid());
    }

    @Override
    @Transactional
    public LoginUserInfo.DTO unlock(String userOid, String updateUser) {
        return loginUserInfoService.unlock(userOid, updateUser);
    }

    @Override
    @Transactional
    public LoginUserInfo.DTO edit(LoginUserInfo.DTO editDTO) {
        return loginUserInfoService.edit(editDTO);
    }

    @Override
    public void delayChangePassword(String userOid, int delayDay) {
        loginUserInfoService.delayChangePassword(userOid, delayDay);
    }

    @Override
    public void initPassword(String userOid, String password, String salt, String updateUser) {
        loginUserInfoService.initPassword(userOid, password, salt, updateUser);
    }

    @Override
    public void changePassword(String userOid, String password, String salt, String updateUser) {
        loginUserInfoService.changePassword(userOid, password, salt, updateUser);
    }

    @Override
    @Transactional
    public LoginUserInfo.DTO registerLoginInfo(LoginUserInfo.DTO loginInfoDTO) {
        if (loginInfoDTO == null) {
            return null;
        }

        return loginUserInfoService.add(loginInfoDTO);
    }

    @Override
    public void releaseRetiredLoginId(String oid, String compOid, String expectedId, String archivedId) {
        loginUserInfoService.releaseRetiredLoginId(oid, compOid, expectedId, archivedId);
    }

    @Override
    @Transactional
    public LoginUserInfo.DTO registerAlk(LoginAlk.DTO alkDTO) {
        if (alkDTO == null) {
            return null;
        }

        loginAlkService.add(alkDTO);

        return loginUserInfoService.get(alkDTO.getUserOid());
    }

    /**
     * create-only 서비스 등록이 성공한 뒤 반환된 연결 소유자의 로그인 정보를 조회한다.
     * 저장 실패/미지원 계약은 그대로 상위 트랜잭션에 전달하고 기존 upsert로 대체하지 않는다.
     *
     * @param alkDTO 등록할 연결 키와 내부 소유자
     * @return 서비스가 반환한 연결 소유자의 로그인 정보
     */
    @Override
    @Transactional
    public LoginUserInfo.DTO registerAlkIfAbsent(LoginAlk.DTO alkDTO) {
        LoginAlk.DTO registered = loginAlkService.addIfAbsent(alkDTO);
        return loginUserInfoService.get(registered.getUserOid());
    }

    @Override
    public void changeLoginStatus(String userOid, LoginConst.Status loginStatus, String updateUser) {
        loginUserInfoService.changeLoginStatus(userOid, loginStatus, updateUser);
    }

    @Override
    public LoginUserInfo.DTO lockAccount(String oid) {
        return loginUserInfoService.lockAccount(oid);
    }
}
