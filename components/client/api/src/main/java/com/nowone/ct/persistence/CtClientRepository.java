/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */

package com.nowone.ct.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.ct.cmm.dto.CtClient;

/**
 * CtClientRepository
 *
 */
public interface CtClientRepository extends CmRepository<CtClient.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * clientId를 이용해서 oid를 가져온다.
     * @param clientId
     * @return
     */
    String getOid(String clientId);
}
