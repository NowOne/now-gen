/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.service;

import com.nowone.cm.service.CmService;
import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginUserInfo;

/**
 * Interface
 * @Resource(name="${bean.login.userinfo.service:defaultLoginUserInfoService}")
 */
public interface LoginUserInfoService extends CmService<LoginUserInfo.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================
    /**
     * 로그인 아이디로 가져오기 (oid, userId, email, 등등)
     * @param loginId (oid, userId, email, 등등)
     * @return
     */
    LoginUserInfo.DTO getByLoginId(String loginId);

    /**
     * 동일 로그인 사용자의 count만큼 추가한다 (count 음수면 감소한다.)
     * @param oid
     * @param count
     * @return
     */
    void plusLoggedCount(String oid, Integer count);

    /**
     * lock
     * @param oid
     * @param updateUser
     * @return
     */
    LoginUserInfo.DTO lock(String oid, String updateUser);

    /**
     * unlock
     * @param oid
     * @param updateUser
     * @return
     */
    LoginUserInfo.DTO unlock(String oid, String updateUser);

    /**
     * 비밀번호 초기화
     * @param oid
     * @param password
     * @param salt
     * @param updateUser
     * @return
     */
    void initPassword(String oid, String password, String salt, String updateUser);

    /**
     * 비밀번호 변경
     * @param oid
     * @param password
     * @param salt
     * @param updateUser
     * @return
     */
    void changePassword(String oid, String password, String salt, String updateUser);

    /**
     * 사용자 Login 상태를 변경 시킨다.
     * @param oid
     * @param loginStatus
     * @param updateUser
     */
    void changeLoginStatus(String oid, LoginConst.Status loginStatus, String updateUser);

    /**
     * 비밀번호 변경 시간을 지연시킨다.
     * @param oid
     * @param delayDay
     * @return
     */
    void delayChangePassword(String oid, int delayDay);

    /**
     * userId를 이용해서 oid를 가져온다.
     * @param userId
     * @return
     */
    String getOid(String userId);

    /** 재사용 승인 시 기존 계정 OID로 이전 ID를 보관하고 조회 대상으로부터 제외한다. */
    void releaseRetiredLoginId(String oid, String compOid, String expectedId, String archivedId);

    /** 계정 관련 접속 갱신을 직렬화하기 위해 호출 트랜잭션에서 계정 행을 잠근다. */
    LoginUserInfo.DTO lockAccount(String oid);
}
