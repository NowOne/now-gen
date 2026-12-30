/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:50:00
 */

package com.nowone.am.service;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.cm.service.CmService;
import java.util.List;

/**
 * Interface
 * @Resource(name="${bean.am.permhashlist.service:defaultAmPermHashListService}")
 */
public interface AmPermHashListService extends CmService<AmPermHashList.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    void addList(String hashOid, List<String> permList);
}
