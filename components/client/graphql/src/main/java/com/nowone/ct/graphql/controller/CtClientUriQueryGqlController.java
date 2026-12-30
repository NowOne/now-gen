/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:23
 */

package com.nowone.ct.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClientUri;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("ctClientUriQueryGqlController")
@SchemaMapping(typeName = "CtClientUriQuery")
public class CtClientUriQueryGqlController extends AbstractBaseQueryGqlController<CtClientUri.DTO, String> {

    public CtClientUriQueryGqlController(
            GqlService<CtClientUri.DTO, String> ctClientUriGqlService, LoggedInfoService loggedInfoService) {
        super(ctClientUriGqlService, loggedInfoService);
    }

    @QueryMapping(name = "ctClientUri")
    public CtClientUriQueryGate gateQuery() {
        return CtClientUriQueryGate.INSTANCE;
    }

    public static final class CtClientUriQueryGate {

        private static final CtClientUriQueryGate INSTANCE = new CtClientUriQueryGate();

        private CtClientUriQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
