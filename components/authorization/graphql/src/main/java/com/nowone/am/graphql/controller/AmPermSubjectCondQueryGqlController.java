/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:53
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.graphql.service.AmPermSubjectCondGqlService;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermSubjectCondQueryGqlController")
@SchemaMapping(typeName = "AmPermSubjectCondQuery")
public class AmPermSubjectCondQueryGqlController extends AbstractBaseQueryGqlController<AmPermSubjectCond.DTO, String> {

    public AmPermSubjectCondQueryGqlController(
            AmPermSubjectCondGqlService amPermSubjectCondGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermSubjectCondGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amPermSubjectCond")
    public AmPermSubjectCondQueryGate gateQuery() {
        return AmPermSubjectCondQueryGate.INSTANCE;
    }

    public static final class AmPermSubjectCondQueryGate {
        private static final AmPermSubjectCondQueryGate INSTANCE = new AmPermSubjectCondQueryGate();

        private AmPermSubjectCondQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
