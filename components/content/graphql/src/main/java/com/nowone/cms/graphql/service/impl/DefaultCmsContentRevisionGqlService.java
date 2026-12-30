/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소드의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.graphql.service.CmsContentRevisionGqlService;
import com.nowone.cms.service.CmsContentRevisionService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentRevisionGqlService")
public class DefaultCmsContentRevisionGqlService extends AbstractGqlService<CmsContentRevision.DTO, String>
        implements CmsContentRevisionGqlService {

    protected final CmsContentRevisionService cmsContentRevisionService;

    public DefaultCmsContentRevisionGqlService(CmsContentRevisionService cmsContentRevisionService) {
        super(cmsContentRevisionService);

        this.cmsContentRevisionService = cmsContentRevisionService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    @Override
    public List<CmsContentRevision.DTO> listByContent(String cntOid) {
        return cmsContentRevisionService.listByContent(cntOid);
    }
}
