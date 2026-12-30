/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsContentRevision;

/**
 * CmsContentRevisionRepository
 *
 */
public interface CmsContentRevisionRepository extends CmRepository<CmsContentRevision.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 최신 리비전 버전 번호를 조회한다.
     *
     * <p>리비전이 하나도 없으면 null 을 돌려준다. 버전 번호 할당에 사용한다.</p>
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 최대 버전 번호. 리비전이 없으면 null
     */
    Integer findMaxVersionNo(String cntOid);
}
