/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 16:18:10
 */

package com.nowone.am.service;

import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.cm.service.CmService;
import java.util.List;

/**
 * Interface
 *
 */
public interface AmRoleSubjectService extends CmService<AmRoleSubject.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 역할 OID로 해당 역할을 보유한 사용자 OID 목록을 조회한다.
     * 사용자에게 직접 할당된 역할과 그룹을 통해 간접 할당된 역할 모두 포함.
     *
     * @param roleOid 역할 OID
     * @return 사용자 OID 목록
     */
    List<String> listUserOidsByRoleOid(String roleOid);

    /**
     * 그룹 OID로 해당 그룹에 소속된 사용자 OID 목록을 조회한다.
     *
     * @param groupOid 그룹 OID
     * @return 사용자 OID 목록
     */
    List<String> listUserOidsByGroupOid(String groupOid);
}
