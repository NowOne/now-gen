/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.graphql.service.CmsContentTaxonGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentTaxonQueryGqlController")
@SchemaMapping(typeName = "CmsContentTaxonQuery")
public class CmsContentTaxonQueryGqlController extends AbstractBaseQueryGqlController<CmsContentTaxon.DTO, String> {

    protected final CmsContentTaxonGqlService cmsContentTaxonGqlService;

    public CmsContentTaxonQueryGqlController(
            CmsContentTaxonGqlService cmsContentTaxonGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentTaxonGqlService, loggedInfoService);

        this.cmsContentTaxonGqlService = cmsContentTaxonGqlService;
    }

    @QueryMapping(name = "cmsContentTaxon")
    public CmsContentTaxonQueryGate gateQuery() {
        return CmsContentTaxonQueryGate.INSTANCE;
    }

    public static final class CmsContentTaxonQueryGate {

        private static final CmsContentTaxonQueryGate INSTANCE = new CmsContentTaxonQueryGate();

        private CmsContentTaxonQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 분류의 활성 매핑 목록을 조회한다. */
    @SchemaMapping(field = "listByTaxon")
    public List<CmsContentTaxon.DTO> listByTaxon(@Argument(name = "taxonOid") String taxonOid) {
        return cmsContentTaxonGqlService.listByTaxon(taxonOid);
    }
}
