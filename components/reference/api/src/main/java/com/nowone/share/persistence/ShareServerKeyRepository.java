/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.share.cmm.dto.ShareServerKey;

/**
 * Interface
 * @Resource(name="${bean.share.serverkey.repository:shareServerKeyJPAdapterRepository}")
 */
public interface ShareServerKeyRepository extends CmRepository<ShareServerKey.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 사용가능한 상태로 변경한다.
     * @param oid
     * @param updateUser
     * @return
     */
    ShareServerKey.DTO enable(String oid, String updateUser);

    /**
     * 키를 파기 시킨다.
     * @param oid
     * @param updateUser
     * @return
     */
    ShareServerKey.DTO expire(String oid, String updateUser);
}
