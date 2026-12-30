/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.login.cmm.dto.LoginInUser;

/**
 * Interface
 * @Resource(name="${bean.login.inuser.repository:loginInUserJPAdapterRepository}")
 */
public interface LoginInUserRepository extends CmRepository<LoginInUser.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /** 회사와 사용자에 속한 활성 접속을 한 번만 만료시키고 전환 행 수를 돌려준다. */
    int expireActive(String compOid, String userOid, String oid, String cause, String actor, long now);
}
