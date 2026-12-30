/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.login.cmm.dto.LoginUserInfo;

/**
 * Interface
 * @Resource(name="${bean.login.userinfo.repository:loginUserInfoJPAdapterRepository}")
 */
public interface LoginUserInfoRepository extends CmRepository<LoginUserInfo.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * userId로 고유 oid를 가져온다.
     * @param userId
     * @return
     */
    String getOid(String userId);

    /**
     * 로그인 카운터 수정
     * @param oid
     * @param delta
     * @param now
     * @return
     */
    int updateLoggedCount(String oid, int delta);

    /** OID, 회사, 이전 ID가 일치할 때만 아카이브 ID와 인증 차단 상태를 기록한다. */
    int releaseRetiredLoginId(String oid, String compOid, String expectedId, String archivedId, long now);

    /** 기존 트랜잭션에서 계정과 그 접속에 관한 쓰기를 직렬화한다. */
    LoginUserInfo.DTO lockAccount(String oid);
}
