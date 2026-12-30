/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.graphql.service.AmResourceGqlService;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import graphql.GraphQLContext;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amResourceMutationGqlController")
@SchemaMapping(typeName = "AmResourceMutation")
public class AmResourceMutationGqlController
        extends AbstractBaseMutationGqlController<AmResource.DTO, AmResource.Input, String> {

    protected final AmResourceGqlService amResourceGqlService;

    public AmResourceMutationGqlController(
            AmResourceGqlService amResourceGqlService, LoggedInfoService loggedInfoInterService) {
        super(amResourceGqlService, loggedInfoInterService);
        this.amResourceGqlService = amResourceGqlService;
    }

    @Override
    protected AmResource.DTO inputToDTO(AmResource.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmResource.DTO idToDTO(String oid) {
        return AmResource.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amResource")
    public AmResourceMutationGate gateMutation() {
        return AmResourceMutationGate.INSTANCE;
    }

    public static final class AmResourceMutationGate {
        private static final AmResourceMutationGate INSTANCE = new AmResourceMutationGate();

        private AmResourceMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changeParentOrder")
    public AmResource.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return amResourceGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    @SchemaMapping(field = "changeUseYn")
    public AmResource.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        return amResourceGqlService.changeUseYn(oid, useYn);
    }

    @SchemaMapping(field = "addPermList")
    public AmResource.DTO addPermList(
            @Argument(name = "oid") String oid,
            @Argument(name = "permList") List<String> permList,
            GraphQLContext context) {
        return amResourceGqlService.addPermList(oid, permList);
    }

    @SchemaMapping(field = "removePerm")
    public AmResource.DTO removePerm(
            @Argument(name = "oid") String oid, @Argument(name = "permOid") String permOid, GraphQLContext context) {
        return amResourceGqlService.removePerm(oid, permOid);
    }
}
