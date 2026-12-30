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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.graphql.service.CmsTaxonGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsTaxonMutationGqlController")
@SchemaMapping(typeName = "CmsTaxonMutation")
public class CmsTaxonMutationGqlController
        extends AbstractBaseMutationGqlController<CmsTaxon.DTO, CmsTaxon.Input, String> {

    protected final CmsTaxonGqlService cmsTaxonGqlService;

    public CmsTaxonMutationGqlController(CmsTaxonGqlService cmsTaxonGqlService, LoggedInfoService loggedInfoService) {
        super(cmsTaxonGqlService, loggedInfoService);

        this.cmsTaxonGqlService = cmsTaxonGqlService;
    }

    @Override
    protected CmsTaxon.DTO inputToDTO(CmsTaxon.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsTaxon.DTO idToDTO(String oid) {
        return CmsTaxon.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "cmsTaxon")
    public CmsTaxonMutationGate gateMutation() {
        return CmsTaxonMutationGate.INSTANCE;
    }

    public static final class CmsTaxonMutationGate {

        private static final CmsTaxonMutationGate INSTANCE = new CmsTaxonMutationGate();

        private CmsTaxonMutationGate() {}
    }

    @SchemaMapping(field = "changeParentOrder")
    public CmsTaxon.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return cmsTaxonGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    @SchemaMapping(field = "changeUseYn")
    public CmsTaxon.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        return cmsTaxonGqlService.changeUseYn(oid, useYn);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
