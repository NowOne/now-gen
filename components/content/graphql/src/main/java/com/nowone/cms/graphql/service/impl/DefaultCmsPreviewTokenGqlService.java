/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.graphql.service.CmsPreviewTokenGqlService;
import com.nowone.cms.service.CmsPreviewTokenService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsPreviewTokenGqlService")
public class DefaultCmsPreviewTokenGqlService extends AbstractGqlService<CmsPreviewToken.DTO, String>
        implements CmsPreviewTokenGqlService {

    protected final CmsPreviewTokenService cmsPreviewTokenService;

    public DefaultCmsPreviewTokenGqlService(CmsPreviewTokenService cmsPreviewTokenService) {
        super(cmsPreviewTokenService);

        this.cmsPreviewTokenService = cmsPreviewTokenService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 토큰 발급을 업무 서비스에 위임한다. */
    @Override
    public CmsPreviewToken.Issued issue(String cntOid, String cntLocale, String cntPath, Long expireTime) {
        return cmsPreviewTokenService.issue(cntOid, cntLocale, cntPath, expireTime);
    }

    /** 토큰 폐기를 업무 서비스에 위임한다. */
    @Override
    public CmsPreviewToken.DTO revoke(String oid, String userOid) {
        return cmsPreviewTokenService.revoke(oid, userOid);
    }

    /** 활성 토큰 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsPreviewToken.DTO> listActive() {
        return cmsPreviewTokenService.listActive();
    }

    /** 만료 토큰 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsPreviewToken.DTO> listExpired() {
        return cmsPreviewTokenService.listExpired();
    }
}
