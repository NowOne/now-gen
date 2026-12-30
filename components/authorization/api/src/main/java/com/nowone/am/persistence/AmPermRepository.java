/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
 */

package com.nowone.am.persistence;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.cm.persistence.CmRepository;
import java.util.List;
import java.util.Map;

/**
 * Interface
 * @Resource(name="${bean.am.perm.repository:amPermJPAdapterRepository}")
 */
public interface AmPermRepository extends CmRepository<AmPerm.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 모든 사용자 퍼미션 목록
     * @return
     */
    Map<String, List<String>> listPermAll();

    /**
     * 사용자별 퍼미션 목록
     * @param userOid
     * @return
     */
    List<String> listPermByUser(String userOid);
}
