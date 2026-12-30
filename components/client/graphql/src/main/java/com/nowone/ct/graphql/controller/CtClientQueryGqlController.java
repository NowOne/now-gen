/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:10
 */

package com.nowone.ct.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClient;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("ctClientQueryGqlController")
@SchemaMapping(typeName = "CtClientQuery")
public class CtClientQueryGqlController extends AbstractBaseQueryGqlController<CtClient.DTO, String> {

    public CtClientQueryGqlController(
            GqlService<CtClient.DTO, String> ctClientGqlService, LoggedInfoService loggedInfoService) {
        super(ctClientGqlService, loggedInfoService);
    }

    @QueryMapping(name = "ctClient")
    public CtClientQueryGate gateQuery() {
        return CtClientQueryGate.INSTANCE;
    }

    public static final class CtClientQueryGate {

        private static final CtClientQueryGate INSTANCE = new CtClientQueryGate();

        private CtClientQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
