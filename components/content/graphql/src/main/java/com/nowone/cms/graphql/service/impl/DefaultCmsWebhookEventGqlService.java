/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.graphql.service.CmsWebhookEventGqlService;
import com.nowone.cms.service.CmsWebhookEventService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsWebhookEventGqlService")
public class DefaultCmsWebhookEventGqlService extends AbstractGqlService<CmsWebhookEvent.DTO, String>
        implements CmsWebhookEventGqlService {

    private final CmsWebhookEventService cmsWebhookEventService;

    public DefaultCmsWebhookEventGqlService(CmsWebhookEventService cmsWebhookEventService) {
        super(cmsWebhookEventService);
        this.cmsWebhookEventService = cmsWebhookEventService;
    }

    /** 수동 재시도를 업무 서비스에 위임하며 도메인 예외를 보존한다. */
    @Override
    public CmsWebhookEvent.DTO retry(String oid) {
        return cmsWebhookEventService.retry(oid);
    }

    /** 웹훅별 전달 이력 조회를 업무 서비스에 위임한다. */
    @Override
    public List<CmsWebhookEvent.DTO> listByWebhook(String webhookOid) {
        return cmsWebhookEventService.listByWebhook(webhookOid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
