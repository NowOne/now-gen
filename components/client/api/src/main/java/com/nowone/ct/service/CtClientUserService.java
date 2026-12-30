/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:36
 */

package com.nowone.ct.service;

import com.nowone.cm.service.CmService;
import com.nowone.ct.cmm.dto.CtClientUser;

/**
 * CtClientUserService
 *
 */
public interface CtClientUserService extends CmService<CtClientUser.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    CtClientUser.DTO get(String clientOid, String userOid);
}
