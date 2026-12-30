/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import java.util.List;

/**
 * CmsWebhookEventGqlService
 *
 */
public interface CmsWebhookEventGqlService extends GqlService<CmsWebhookEvent.DTO, String> {

    /** 실패한 이벤트를 즉시 재시도 후보로 예약한다. 도메인 예외는 그대로 전달한다. */
    CmsWebhookEvent.DTO retry(String oid);

    /** 웹훅 식별자에 해당하는 전달 이력을 조회한다. */
    List<CmsWebhookEvent.DTO> listByWebhook(String webhookOid);

    // 소스 생성후 추가된 메소드  =========================================================

}
