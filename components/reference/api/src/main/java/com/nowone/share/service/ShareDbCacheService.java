/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.service;

import com.nowone.cm.service.CmSolidCacheService;
import com.nowone.share.cmm.dto.ShareDbCache;

/**
 * Interface
 * @Resource(name="${bean.share.dbcache.service:defaultShareDbCacheService}")
 */
public interface ShareDbCacheService extends CmSolidCacheService<ShareDbCache.DTO> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 키의 값을 원자적으로 삭제하고 UTF-8 문자열로 반환한다. 없거나 만료되었으면 null이다.
     * 외부 트랜잭션에 참여한 삭제는 해당 트랜잭션의 롤백으로 복원될 수 있다.
     */
    String removeAndGetValueByKey(String key);
}
