/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:49
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.graphql.service.CmsContentRevisionGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentRevisionQueryGqlController")
@SchemaMapping(typeName = "CmsContentRevisionQuery")
public class CmsContentRevisionQueryGqlController
        extends AbstractBaseQueryGqlController<CmsContentRevision.DTO, String> {

    public CmsContentRevisionQueryGqlController(
            CmsContentRevisionGqlService cmsContentRevisionGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentRevisionGqlService, loggedInfoService);
    }

    @QueryMapping(name = "cmsContentRevision")
    public CmsContentRevisionQueryGate gateQuery() {
        return CmsContentRevisionQueryGate.INSTANCE;
    }

    public static final class CmsContentRevisionQueryGate {

        private static final CmsContentRevisionQueryGate INSTANCE = new CmsContentRevisionQueryGate();

        private CmsContentRevisionQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
