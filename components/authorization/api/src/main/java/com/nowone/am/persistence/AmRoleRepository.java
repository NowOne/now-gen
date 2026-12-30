/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 13:05:07
 */

package com.nowone.am.persistence;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.cm.persistence.CmRepository;
import java.util.List;
import java.util.Map;

/**
 * Interface
 * @Resource(name="${bean.am.role.repository:amRoleJPAdapterRepository}")
 */
public interface AmRoleRepository extends CmRepository<AmRole.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 모든 사용자 역할 목록
     * @return
     */
    Map<String, List<String>> listRoleAll();

    /**
     * 사용자별 역할 목록
     * @param userOid
     * @return
     */
    List<String> listRoleByUser(String userOid);
}
