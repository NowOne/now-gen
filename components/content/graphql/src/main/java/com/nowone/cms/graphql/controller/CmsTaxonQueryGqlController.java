/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:50
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.graphql.service.CmsTaxonGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsTaxonQueryGqlController")
@SchemaMapping(typeName = "CmsTaxonQuery")
public class CmsTaxonQueryGqlController extends AbstractBaseQueryGqlController<CmsTaxon.DTO, String> {

    protected final CmsTaxonGqlService cmsTaxonGqlService;

    public CmsTaxonQueryGqlController(CmsTaxonGqlService cmsTaxonGqlService, LoggedInfoService loggedInfoService) {
        super(cmsTaxonGqlService, loggedInfoService);

        this.cmsTaxonGqlService = cmsTaxonGqlService;
    }

    @QueryMapping(name = "cmsTaxon")
    public CmsTaxonQueryGate gateQuery() {
        return CmsTaxonQueryGate.INSTANCE;
    }

    public static final class CmsTaxonQueryGate {

        private static final CmsTaxonQueryGate INSTANCE = new CmsTaxonQueryGate();

        private CmsTaxonQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 직계 자식 분류를 조회한다. 부모 생략은 루트 조회다. */
    @SchemaMapping(field = "listByParent")
    public List<CmsTaxon.DTO> listByParent(@Argument(name = "parentOid") String parentOid) {
        return cmsTaxonGqlService.listByParent(parentOid);
    }

    /** 분류 트리를 DFS 전위 순회로 평탄화해 조회한다. */
    @SchemaMapping(field = "listTree")
    public List<CmsTaxon.DTO> listTree(@Argument(name = "rootOid") String rootOid) {
        return cmsTaxonGqlService.listTree(rootOid);
    }
}
