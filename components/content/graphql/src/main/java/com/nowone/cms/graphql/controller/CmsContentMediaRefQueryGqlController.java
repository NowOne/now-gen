/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.graphql.service.CmsContentMediaRefGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentMediaRefQueryGqlController")
@SchemaMapping(typeName = "CmsContentMediaRefQuery")
public class CmsContentMediaRefQueryGqlController
        extends AbstractBaseQueryGqlController<CmsContentMediaRef.DTO, String> {

    protected final CmsContentMediaRefGqlService cmsContentMediaRefGqlService;

    public CmsContentMediaRefQueryGqlController(
            CmsContentMediaRefGqlService cmsContentMediaRefGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentMediaRefGqlService, loggedInfoService);

        this.cmsContentMediaRefGqlService = cmsContentMediaRefGqlService;
    }

    @QueryMapping(name = "cmsContentMediaRef")
    public CmsContentMediaRefQueryGate gateQuery() {
        return CmsContentMediaRefQueryGate.INSTANCE;
    }

    public static final class CmsContentMediaRefQueryGate {

        private static final CmsContentMediaRefQueryGate INSTANCE = new CmsContentMediaRefQueryGate();

        private CmsContentMediaRefQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 특정 리비전에 귀속된 활성 참조를 조회한다. */
    @SchemaMapping(field = "listByRevision")
    public List<CmsContentMediaRef.DTO> listByRevision(
            @Argument(name = "cntOid") String cntOid, @Argument(name = "revOid") String revOid) {
        return cmsContentMediaRefGqlService.listByRevision(cntOid, revOid);
    }

    /** 특정 미디어가 참조되는 활성 위치를 조회한다. */
    @SchemaMapping(field = "listByMedia")
    public List<CmsContentMediaRef.DTO> listByMedia(@Argument(name = "mediaOid") String mediaOid) {
        return cmsContentMediaRefGqlService.listByMedia(mediaOid);
    }
}
