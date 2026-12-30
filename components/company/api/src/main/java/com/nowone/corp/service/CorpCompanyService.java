/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 10:57:30
 */

package com.nowone.corp.service;

import com.nowone.cm.service.CmService;
import com.nowone.corp.cmm.dto.CorpCompany;

/**
 * Interface
 * @Resource(name="${bean.corp.company.service:defaultCorpCompanyService}")
 */
public interface CorpCompanyService extends CmService<CorpCompany.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    CorpCompany.DTO getById(String compId);

    /**
     * compId를 이용해서 oid를 가져온다.
     * @param compId
     * @return
     */
    String getOid(String compId);
}
