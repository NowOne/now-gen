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

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.corp.cmm.dto.CorpCompany;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("corpCompanyQueryGqlController")
@SchemaMapping(typeName = "CorpCompanyQuery")
public class CorpCompanyQueryGqlController extends AbstractBaseQueryGqlController<CorpCompany.DTO, String> {

    public CorpCompanyQueryGqlController(
            GqlService<CorpCompany.DTO, String> corpCompanyGqlService, LoggedInfoService loggedInfoInterService) {
        super(corpCompanyGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "corpCompany")
    public CorpCompanyQueryGate gateQuery() {
        return CorpCompanyQueryGate.INSTANCE;
    }

    public static final class CorpCompanyQueryGate {
        private static final CorpCompanyQueryGate INSTANCE = new CorpCompanyQueryGate();

        private CorpCompanyQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
