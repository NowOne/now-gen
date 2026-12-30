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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.graphql.service.CmsRouteGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsRouteMutationGqlController")
@SchemaMapping(typeName = "CmsRouteMutation")
public class CmsRouteMutationGqlController
        extends AbstractBaseMutationGqlController<CmsRoute.DTO, CmsRoute.Input, String> {

    private final CmsRouteGqlService cmsRouteGqlService;

    /**
     * 변경 컨트롤러를 구성한다.
     * @param cmsRouteGqlService 라우트 GraphQL 서비스
     * @param loggedInfoService 로그인 정보 서비스
     */
    public CmsRouteMutationGqlController(CmsRouteGqlService cmsRouteGqlService, LoggedInfoService loggedInfoService) {
        super(cmsRouteGqlService, loggedInfoService);
        this.cmsRouteGqlService = cmsRouteGqlService;
    }

    /**
     * 로그인 사용자의 감사 정보를 반영해 입력을 변환한다.
     * @param input 변경 입력
     * @return 변경 명령
     */
    @Override
    protected CmsRoute.DTO inputToDTO(CmsRoute.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    /**
     * 식별자 기반 삭제 명령을 만든다.
     * @param oid 라우트 식별자
     * @return 삭제 명령
     */
    @Override
    protected CmsRoute.DTO idToDTO(String oid) {
        return CmsRoute.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    /** @return 라우트 변경 네임스페이스 게이트 */
    @MutationMapping(name = "cmsRoute")
    public CmsRouteMutationGate gateMutation() {
        return CmsRouteMutationGate.INSTANCE;
    }

    public static final class CmsRouteMutationGate {

        private static final CmsRouteMutationGate INSTANCE = new CmsRouteMutationGate();

        private CmsRouteMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 식별자로 라우트를 비활성화한다. 회사는 요청 컨텍스트에서 결정한다.
     * @param oid 라우트 식별자
     * @return 변경된 라우트
     */
    @SchemaMapping(field = "disable")
    public CmsRoute.DTO disable(@Argument(name = "oid") String oid) {
        return cmsRouteGqlService.disable(oid);
    }

    /**
     * 식별자로 라우트를 재활성화한다. 회사는 요청 컨텍스트에서 결정한다.
     * @param oid 라우트 식별자
     * @return 변경된 라우트
     */
    @SchemaMapping(field = "enable")
    public CmsRoute.DTO enable(@Argument(name = "oid") String oid) {
        return cmsRouteGqlService.enable(oid);
    }
}
