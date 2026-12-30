/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 10:57:30
 */

package com.nowone.corp.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.corp.cmm.dto.CorpCompany;
import java.util.List;
import java.util.Map;

/**
 * Interface
 * @Resource(name="${bean.corp.company.repository:corpCompanyJPAdapterRepository}")
 */
public interface CorpCompanyRepository extends CmRepository<CorpCompany.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * oid의 이름을 Map 으로 돌려준다.
     * @param oids
     * @return
     */
    Map<String, String> getNames(List<String> oids);

    /**
     * compId를 이용해서 oid를 가져온다.
     * @param compId
     * @return
     */
    String getOid(String compId);
    ;
}
