/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.graphql.service.CmsRouteGqlService;
import com.nowone.cms.service.CmsRouteService;
import org.springframework.stereotype.Service;

@Service("defaultCmsRouteGqlService")
public class DefaultCmsRouteGqlService extends AbstractGqlService<CmsRoute.DTO, String> implements CmsRouteGqlService {

    private final CmsRouteService cmsRouteService;

    /**
     * 업무 서비스 위임을 구성한다.
     * @param cmsRouteService 라우트 업무 서비스
     */
    public DefaultCmsRouteGqlService(CmsRouteService cmsRouteService) {
        super(cmsRouteService);
        this.cmsRouteService = cmsRouteService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 경로 해석을 업무 서비스에 위임한다.
     * @param locale 선택 로케일
     * @param path 경로
     * @return 해석 결과 또는 null
     */
    @Override
    public CmsRoute.ResolveResult resolve(String locale, String path) {
        return cmsRouteService.resolve(locale, path);
    }

    /**
     * 비활성화를 위임한다.
     *
     * @param oid 라우트
     * @return 변경된 라우트
     */
    @Override
    public CmsRoute.DTO disable(String oid) {
        return cmsRouteService.disable(oid);
    }

    /**
     * 재활성화를 위임한다.
     *
     * @param oid 라우트
     * @return 변경된 라우트
     */
    @Override
    public CmsRoute.DTO enable(String oid) {
        return cmsRouteService.enable(oid);
    }
}
