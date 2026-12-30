/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.persistence;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.cm.persistence.CmTreeRepository;
import java.util.List;

/**
 * Interface
 * @Resource(name="${bean.am.resource.repository:amResourceJPAdapterRepository}")
 */
public interface AmResourceRepository extends CmTreeRepository<AmResource.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 퍼미션 목록으로  메뉴 리소스 가져오기
     * @param perms
     * @return
     */
    List<AmResource.DTO> listMenuByPerms(List<String> perms);

    /**
     * 퍼미션 및 client 로 리소스 목록 가져오기
     * @param clientOid
     * @param perms
     * @return
     */
    List<AmResource.DTO> listMenuByPerms(String clientOid, List<String> perms);
}
