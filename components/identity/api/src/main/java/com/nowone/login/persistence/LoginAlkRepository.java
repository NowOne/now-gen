/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.login.cmm.dto.LoginAlk;

/**
 * Interface
 * @Resource(name="${bean.login.alk.repository:loginAlkJPAdapterRepository}")
 */
public interface LoginAlkRepository extends CmRepository<LoginAlk.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
