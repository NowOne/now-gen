/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;

/**
 * CmsWebhookEventRepository
 *
 */
public interface CmsWebhookEventRepository extends CmRepository<CmsWebhookEvent.DTO, String> {

    /** 현재 트랜잭션에서 이벤트 행을 배타 잠금하여 조회한다. 없으면 null이다. */
    CmsWebhookEvent.DTO findByOidForUpdate(String oid);
}
