/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 10:57:30
 */

package com.nowone.corp.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.corp.cmm.dto.CorpCompany;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("corpCompanyMutationGqlController")
@SchemaMapping(typeName = "CorpCompanyMutation")
public class CorpCompanyMutationGqlController
        extends AbstractBaseMutationGqlController<CorpCompany.DTO, CorpCompany.Input, String> {

    public CorpCompanyMutationGqlController(
            GqlService<CorpCompany.DTO, String> corpCompanyGqlService, LoggedInfoService loggedInfoInterService) {
        super(corpCompanyGqlService, loggedInfoInterService);
    }

    @Override
    protected CorpCompany.DTO inputToDTO(CorpCompany.Input input) {
        return input.toDTO();
    }

    @Override
    protected CorpCompany.DTO idToDTO(String oid) {
        return CorpCompany.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "corpCompany")
    public CorpCompanyMutationGate gateMutation() {
        return CorpCompanyMutationGate.INSTANCE;
    }

    public static final class CorpCompanyMutationGate {
        private static final CorpCompanyMutationGate INSTANCE = new CorpCompanyMutationGate();

        private CorpCompanyMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
