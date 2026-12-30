/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.graphql.service.CmsPreviewTokenGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsPreviewTokenQueryGqlController")
@SchemaMapping(typeName = "CmsPreviewTokenQuery")
public class CmsPreviewTokenQueryGqlController extends AbstractBaseQueryGqlController<CmsPreviewToken.DTO, String> {

    protected final CmsPreviewTokenGqlService cmsPreviewTokenGqlService;

    public CmsPreviewTokenQueryGqlController(
            CmsPreviewTokenGqlService cmsPreviewTokenGqlService, LoggedInfoService loggedInfoService) {
        super(cmsPreviewTokenGqlService, loggedInfoService);

        this.cmsPreviewTokenGqlService = cmsPreviewTokenGqlService;
    }

    @QueryMapping(name = "cmsPreviewToken")
    public CmsPreviewTokenQueryGate gateQuery() {
        return CmsPreviewTokenQueryGate.INSTANCE;
    }

    public static final class CmsPreviewTokenQueryGate {

        private static final CmsPreviewTokenQueryGate INSTANCE = new CmsPreviewTokenQueryGate();

        private CmsPreviewTokenQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 아직 만료되지 않은 활성 토큰 목록을 조회한다.
     *
     * @return 활성 토큰 목록
     */
    @SchemaMapping(field = "listActive")
    public List<CmsPreviewToken.DTO> listActive() {
        return cmsPreviewTokenGqlService.listActive();
    }

    /**
     * 만료된 토큰 목록을 조회한다.
     *
     * @return 만료된 토큰 목록
     */
    @SchemaMapping(field = "listExpired")
    public List<CmsPreviewToken.DTO> listExpired() {
        return cmsPreviewTokenGqlService.listExpired();
    }
}
