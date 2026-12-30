/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:49:37
 */

package com.nowone.am.service;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.cm.service.CmService;
import java.util.List;

/**
 * Interface
 * @Resource(name="${bean.am.permhash.service:defaultAmPermHashService}")
 */
public interface AmPermHashService extends CmService<AmPermHash.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    AmPermHash.DTO getByHashCode(String hashCode);

    AmPermHash.DTO save(AmPermHash.DTO dto);

    List<String> listPerms(String permOid);
}
