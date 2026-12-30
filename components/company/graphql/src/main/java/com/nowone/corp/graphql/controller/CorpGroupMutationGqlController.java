/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-08-17 10:25:41
 */

package com.nowone.corp.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.corp.cmm.dto.CorpGroup;
import com.nowone.corp.graphql.service.CorpGroupGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("corpGroupMutationGqlController")
@SchemaMapping(typeName = "CorpGroupMutation")
public class CorpGroupMutationGqlController
        extends AbstractBaseMutationGqlController<CorpGroup.DTO, CorpGroup.Input, String> {

    protected final CorpGroupGqlService corpGroupGqlService;

    public CorpGroupMutationGqlController(
            CorpGroupGqlService corpGroupGqlService, LoggedInfoService loggedInfoInterService) {
        super(corpGroupGqlService, loggedInfoInterService);
        this.corpGroupGqlService = corpGroupGqlService;
    }

    @Override
    protected CorpGroup.DTO inputToDTO(CorpGroup.Input input) {
        return input.toDTO();
    }

    @Override
    protected CorpGroup.DTO idToDTO(String oid) {
        return CorpGroup.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "corpGroup")
    public CorpGroupMutationGate gateMutation() {
        return CorpGroupMutationGate.INSTANCE;
    }

    public static final class CorpGroupMutationGate {
        private static final CorpGroupMutationGate INSTANCE = new CorpGroupMutationGate();

        private CorpGroupMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changeParentOrder")
    public CorpGroup.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return corpGroupGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    @SchemaMapping(field = "changeUseYn")
    public CorpGroup.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        return corpGroupGqlService.changeUseYn(oid, useYn);
    }
}
