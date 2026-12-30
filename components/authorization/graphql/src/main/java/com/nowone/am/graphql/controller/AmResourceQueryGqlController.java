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

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.graphql.service.AmResourceGqlService;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import graphql.GraphQLContext;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amResourceQueryGqlController")
@SchemaMapping(typeName = "AmResourceQuery")
public class AmResourceQueryGqlController extends AbstractBaseQueryGqlController<AmResource.DTO, String> {

    protected final AmResourceGqlService amResourceGqlService;

    public AmResourceQueryGqlController(
            AmResourceGqlService amResourceGqlService, LoggedInfoService loggedInfoInterService) {
        super(amResourceGqlService, loggedInfoInterService);
        this.amResourceGqlService = amResourceGqlService;
    }

    @QueryMapping(name = "amResource")
    public AmResourceQueryGate gateQuery() {
        return AmResourceQueryGate.INSTANCE;
    }

    public static final class AmResourceQueryGate {
        private static final AmResourceQueryGate INSTANCE = new AmResourceQueryGate();

        private AmResourceQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "listPerms")
    public List<AmPermHashList.DTO> listPerms(
            @Argument(name = "oid") String oid,
            @Argument(name = "searchParam") SearchInput.Param searchInput,
            GraphQLContext context) {
        return amResourceGqlService.listPerms(oid, toSearchParam(searchInput));
    }
}
