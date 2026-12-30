/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-14 11:56:33
 */

package com.nowone.share.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.share.cmm.dto.ShareAuthCode;

/**
 * Interface
 * @Resource(name="${bean.share.authcode.repository:shareAuthCodeJPAdapterRepository}")
 */
public interface ShareAuthCodeRepository extends CmRepository<ShareAuthCode.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
