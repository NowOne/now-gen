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

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.corp.cmm.dto.CorpGroup;
import com.nowone.corp.graphql.service.CorpGroupGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("corpGroupQueryGqlController")
@SchemaMapping(typeName = "CorpGroupQuery")
public class CorpGroupQueryGqlController extends AbstractBaseQueryGqlController<CorpGroup.DTO, String> {

    public CorpGroupQueryGqlController(
            CorpGroupGqlService corpGroupGqlService, LoggedInfoService loggedInfoInterService) {
        super(corpGroupGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "corpGroup")
    public CorpGroupQueryGate gateQuery() {
        return CorpGroupQueryGate.INSTANCE;
    }

    public static final class CorpGroupQueryGate {
        private static final CorpGroupQueryGate INSTANCE = new CorpGroupQueryGate();

        private CorpGroupQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
