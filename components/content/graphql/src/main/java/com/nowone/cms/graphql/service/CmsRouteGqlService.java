/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsRoute;

/**
 * CmsRouteGqlService
 *
 */
public interface CmsRouteGqlService extends GqlService<CmsRoute.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 활성 경로와 서비스중 콘텐츠를 해석한다.
     *
     * @param locale 선택 로케일
     * @param path 경로
     * @return 해석 결과 또는 null
     */
    CmsRoute.ResolveResult resolve(String locale, String path);

    /**
     * 경로 점유를 유지하며 비활성화한다.
     *
     * @param oid 라우트 식별자
     * @return 변경된 라우트
     */
    CmsRoute.DTO disable(String oid);

    /**
     * 비활성 라우트를 재활성화한다.
     *
     * @param oid 라우트 식별자
     * @return 변경된 라우트
     */
    CmsRoute.DTO enable(String oid);
}
