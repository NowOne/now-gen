/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.share.cmm.dto.ShareDbCache;

/**
 * Interface
 * @Resource(name="${bean.share.dbcache.repository:shareDbCacheJPAdapterRepository}")
 */
public interface ShareDbCacheRepository extends CmSolidCacheRepository<ShareDbCache.DTO> {

    /**
     * 정확한 키를 잠가 값을 삭제하고 반환한다. 없거나 만료되었으면 null이며 만료 행도 삭제한다.
     * 외부 트랜잭션이 없으면 반환 전에 커밋하고, 있으면 참여하므로 외부 롤백 시 값이 복원될 수 있다.
     */
    byte[] removeAndGetValueByKey(String key);
}
