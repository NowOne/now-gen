/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.service;

import com.nowone.cm.service.CmService;
import com.nowone.login.cmm.dto.LoginInUser;
import java.util.List;

/**
 * Interface
 * @Resource(name="${bean.login.inuser.service:defaultLoginInUserService}")
 */
public interface LoginInUserService extends CmService<LoginInUser.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 중복로그인 목록
     * @param userOid
     * @param loginDevice
     * @return
     */
    List<LoginInUser.DTO> listValid(String userOid, String loginDevice);

    /**
     * 다음 검사 시간을 변경한다.
     * @param oid
     * @param nextExpiredTime
     * @return 시간이 변경된 oid
     */
    String changeNextExpiredTime(String oid, Long nextExpiredTime);

    /**
     * 로그인 상태를 만료 시킨다.
     * @param oid
     * @param expiredCause
     * @param updateUser
     * @return 처음 만료된 접속 OID. 이미 만료된 경우 null
     */
    String expire(String oid, String expiredCause, String updateUser);

    /** 해당 회사의 활성 접속을 모두 만료시키고 실제 전환 행 수를 돌려준다. */
    int expireAll(String compOid, String userOid, String cause, String actor);
}
