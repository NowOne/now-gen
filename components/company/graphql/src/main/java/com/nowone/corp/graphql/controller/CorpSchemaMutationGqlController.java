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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.corp.cmm.dto.CorpSchema;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("corpSchemaMutationGqlController")
@SchemaMapping(typeName = "CorpSchemaMutation")
public class CorpSchemaMutationGqlController
        extends AbstractBaseMutationGqlController<CorpSchema.DTO, CorpSchema.Input, String> {

    public CorpSchemaMutationGqlController(
            GqlService<CorpSchema.DTO, String> corpSchemaGqlService, LoggedInfoService loggedInfoInterService) {
        super(corpSchemaGqlService, loggedInfoInterService);
    }

    @Override
    protected CorpSchema.DTO inputToDTO(CorpSchema.Input input) {
        return input.toDTO();
    }

    @Override
    protected CorpSchema.DTO idToDTO(String oid) {
        return CorpSchema.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "corpSchema")
    public CorpSchemaMutationGate gateMutation() {
        return CorpSchemaMutationGate.INSTANCE;
    }

    public static final class CorpSchemaMutationGate {
        private static final CorpSchemaMutationGate INSTANCE = new CorpSchemaMutationGate();

        private CorpSchemaMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
