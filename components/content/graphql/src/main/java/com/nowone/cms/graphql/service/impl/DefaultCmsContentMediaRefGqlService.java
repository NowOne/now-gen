/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.graphql.service.CmsContentMediaRefGqlService;
import com.nowone.cms.service.CmsContentMediaRefService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentMediaRefGqlService")
public class DefaultCmsContentMediaRefGqlService extends AbstractGqlService<CmsContentMediaRef.DTO, String>
        implements CmsContentMediaRefGqlService {

    protected final CmsContentMediaRefService cmsContentMediaRefService;

    public DefaultCmsContentMediaRefGqlService(CmsContentMediaRefService cmsContentMediaRefService) {
        super(cmsContentMediaRefService);

        this.cmsContentMediaRefService = cmsContentMediaRefService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 미디어 참조를 연결하며 입력 값을 그대로 전달한다. */
    @Override
    public CmsContentMediaRef.DTO connect(
            String cntOid, String revOid, String fieldKey, String mediaOid, Long sortOrder) {
        return cmsContentMediaRefService.connect(cntOid, revOid, fieldKey, mediaOid, sortOrder);
    }

    /** 미디어 참조를 비활성화한다. */
    @Override
    public CmsContentMediaRef.DTO unlink(String oid) {
        return cmsContentMediaRefService.unlink(oid);
    }

    /** 리비전 범위 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsContentMediaRef.DTO> listByRevision(String cntOid, String revOid) {
        return cmsContentMediaRefService.listByRevision(cntOid, revOid);
    }

    /** 미디어 범위 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsContentMediaRef.DTO> listByMedia(String mediaOid) {
        return cmsContentMediaRefService.listByMedia(mediaOid);
    }
}
