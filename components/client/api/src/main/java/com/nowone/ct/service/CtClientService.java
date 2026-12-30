/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */

package com.nowone.ct.service;

import com.nowone.cm.service.CmService;
import com.nowone.ct.cmm.dto.CtClient;

/**
 * CtClientService
 *
 */
public interface CtClientService extends CmService<CtClient.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * clientId를 이용해서 가져온다.
     * @param clientId
     * @return
     */
    CtClient.DTO getById(String clientId);

    /**
     * secret를 새로 생성시킨다.
     * @param oid
     * @param updateUser
     * @return
     */
    CtClient.DTO changeSecret(String oid, String updateUser);

    /**
     * client에 전달할 형식으로 변경
     * @param oid
     * @return
     */
    String portableClientSecret(String oid);

    /**
     * clientId를 이용해서 oid를 가져온다.
     * @param clientId
     * @return
     */
    String getOid(String clientId);
}
