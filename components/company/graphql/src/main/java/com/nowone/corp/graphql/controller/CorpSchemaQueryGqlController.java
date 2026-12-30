/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 16:04:52
 */

package com.nowone.corp.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.corp.cmm.dto.CorpSchema;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("corpSchemaQueryGqlController")
@SchemaMapping(typeName = "CorpSchemaQuery")
public class CorpSchemaQueryGqlController extends AbstractBaseQueryGqlController<CorpSchema.DTO, String> {

    public CorpSchemaQueryGqlController(
            GqlService<CorpSchema.DTO, String> corpSchemaGqlService, LoggedInfoService loggedInfoInterService) {
        super(corpSchemaGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "corpSchema")
    public CorpSchemaQueryGate gateQuery() {
        return CorpSchemaQueryGate.INSTANCE;
    }

    public static final class CorpSchemaQueryGate {
        private static final CorpSchemaQueryGate INSTANCE = new CorpSchemaQueryGate();

        private CorpSchemaQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
