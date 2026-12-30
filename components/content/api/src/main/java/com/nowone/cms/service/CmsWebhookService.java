/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsWebhook;
import java.util.List;

/**
 * CmsWebhookService
 *
 */
public interface CmsWebhookService extends CmService<CmsWebhook.DTO, String> {

    /**
     * 존재하는 endpoint를 비활성화한다. 전달 이력은 변경하지 않고 EDIT 이벤트를 발행한다.
     *
     * @param oid 존재해야 하는 endpoint OID
     * @return secret이 제외된 비활성 endpoint
     */
    CmsWebhook.DTO disable(String oid);

    /**
     * 존재하는 endpoint를 활성화하고 EDIT 이벤트를 발행한다.
     *
     * @param oid 존재해야 하는 endpoint OID
     * @return secret이 제외된 활성 endpoint
     */
    CmsWebhook.DTO enable(String oid);

    /**
     * 활성 endpoint 중 지정 타입을 구독하거나 구독 목록이 비어 있는 전달 대상을 조회한다.
     * 저장·이벤트 발행 부수효과가 없으며 타입은 trim 후 대소문자를 무시해 비교한다.
     *
     * @param eventType 전달할 이벤트 타입
     * @return secret이 제외된 구독 endpoint 목록
     */
    List<CmsWebhook.DTO> listByEventType(String eventType);
}
