/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import java.util.List;

/**
 * CmsContentRevisionService
 *
 */
public interface CmsContentRevisionService extends CmService<CmsContentRevision.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * <p>리비전은 불변이므로 이 조회는 읽기 전용이다. 저장은 콘텐츠 저장 경로에서만 이루어진다.</p>
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    List<CmsContentRevision.DTO> listByContent(String cntOid);
}
