/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:57
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentReview;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentReviewQueryGqlController")
@SchemaMapping(typeName = "CmsContentReviewQuery")
public class CmsContentReviewQueryGqlController extends AbstractBaseQueryGqlController<CmsContentReview.DTO, String> {

    public CmsContentReviewQueryGqlController(
            GqlService<CmsContentReview.DTO, String> cmsContentReviewGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentReviewGqlService, loggedInfoService);
    }

    @QueryMapping(name = "cmsContentReview")
    public CmsContentReviewQueryGate gateQuery() {
        return CmsContentReviewQueryGate.INSTANCE;
    }

    public static final class CmsContentReviewQueryGate {

        private static final CmsContentReviewQueryGate INSTANCE = new CmsContentReviewQueryGate();

        private CmsContentReviewQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
