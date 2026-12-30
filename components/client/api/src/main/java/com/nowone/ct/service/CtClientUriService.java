/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:23
 */

package com.nowone.ct.service;

import com.nowone.cm.service.CmService;
import com.nowone.ct.cmm.dto.CtClientUri;

/**
 * CtClientUriService
 *
 */
public interface CtClientUriService extends CmService<CtClientUri.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     *  uri 타입을  정보를 가져온다.
     *
     * @param clientOid
     * @param uriType
     * @return
     */
    CtClientUri.DTO get(String clientOid, String uriType);
}
