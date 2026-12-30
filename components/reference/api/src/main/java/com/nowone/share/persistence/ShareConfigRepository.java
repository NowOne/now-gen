/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:17:47
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.share.cmm.dto.ShareConfig;

/**
 * Interface
 * @Resource(name="${bean.share.config.repository:shareConfigJPAdapterRepository}")
 */
public interface ShareConfigRepository extends CmRepository<ShareConfig.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
