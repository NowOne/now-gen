/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 17:09:18
 */

package com.nowone.am.persistence;

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.cm.persistence.CmRepository;

/**
 * Interface
 * @Resource(name="${bean.am.roleperm.repository:amRolePermJPAdapterRepository}")
 */
public interface AmRolePermRepository extends CmRepository<AmRolePerm.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
