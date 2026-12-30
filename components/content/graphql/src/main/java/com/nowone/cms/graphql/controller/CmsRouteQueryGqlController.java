/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.graphql.service.CmsRouteGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsRouteQueryGqlController")
@SchemaMapping(typeName = "CmsRouteQuery")
public class CmsRouteQueryGqlController extends AbstractBaseQueryGqlController<CmsRoute.DTO, String> {

    private final CmsRouteGqlService cmsRouteGqlService;

    /**
     * 조회 컨트롤러를 구성한다.
     * @param cmsRouteGqlService 라우트 GraphQL 서비스
     * @param loggedInfoService 로그인 정보 서비스
     */
    public CmsRouteQueryGqlController(CmsRouteGqlService cmsRouteGqlService, LoggedInfoService loggedInfoService) {
        super(cmsRouteGqlService, loggedInfoService);
        this.cmsRouteGqlService = cmsRouteGqlService;
    }

    /** @return 라우트 조회 네임스페이스 게이트 */
    @QueryMapping(name = "cmsRoute")
    public CmsRouteQueryGate gateQuery() {
        return CmsRouteQueryGate.INSTANCE;
    }

    public static final class CmsRouteQueryGate {

        private static final CmsRouteQueryGate INSTANCE = new CmsRouteQueryGate();

        private CmsRouteQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 요청 컨텍스트 회사의 경로를 해석한다.
     * @param locale 선택 로케일
     * @param path 필수 경로
     * @return 해석 결과 또는 null
     */
    @SchemaMapping(field = "resolve")
    public CmsRoute.ResolveResult resolve(
            @Argument(name = "locale") String locale, @Argument(name = "path") String path) {
        return cmsRouteGqlService.resolve(locale, path);
    }
}
