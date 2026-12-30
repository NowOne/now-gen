/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.graphql.service.CmsWebhookGqlService;
import com.nowone.cms.service.CmsWebhookService;
import org.springframework.stereotype.Service;

@Service("defaultCmsWebhookGqlService")
public class DefaultCmsWebhookGqlService extends AbstractGqlService<CmsWebhook.DTO, String>
        implements CmsWebhookGqlService {

    private final CmsWebhookService cmsWebhookService;

    public DefaultCmsWebhookGqlService(CmsWebhookService cmsWebhookService) {
        super(cmsWebhookService);
        this.cmsWebhookService = cmsWebhookService;
    }

    /** 비활성화를 업무 서비스에 위임한다. */
    @Override
    public CmsWebhook.DTO disable(String oid) {
        return cmsWebhookService.disable(oid);
    }

    /** 활성화를 업무 서비스에 위임한다. */
    @Override
    public CmsWebhook.DTO enable(String oid) {
        return cmsWebhookService.enable(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
