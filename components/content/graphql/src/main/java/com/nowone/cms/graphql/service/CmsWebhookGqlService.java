/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsWebhook;

/**
 * CmsWebhookGqlService
 *
 */
public interface CmsWebhookGqlService extends GqlService<CmsWebhook.DTO, String> {

    /** 웹훅 endpoint를 비활성화하고 변경 결과를 반환한다. */
    CmsWebhook.DTO disable(String oid);

    /** 웹훅 endpoint를 활성화하고 변경 결과를 반환한다. */
    CmsWebhook.DTO enable(String oid);

    // 소스 생성후 추가된 메소드  =========================================================

}
