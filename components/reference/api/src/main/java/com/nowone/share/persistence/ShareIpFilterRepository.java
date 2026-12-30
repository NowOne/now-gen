/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-04 18:27:07
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.share.cmm.dto.ShareIpFilter;

/**
 * Interface
 * @Resource(name="${bean.share.ipfilter.repository:shareIpFilterJPAdapterRepository}")
 */
public interface ShareIpFilterRepository extends CmRepository<ShareIpFilter.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /** 호출자의 쓰기 트랜잭션에서 대상 행을 잠그고 최신 변경 전 값을 반환한다. */
    ShareIpFilter.DTO getForUpdate(String oid);
}
