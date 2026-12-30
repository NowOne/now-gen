/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermSubjectQueryGqlController")
@SchemaMapping(typeName = "AmPermSubjectQuery")
public class AmPermSubjectQueryGqlController extends AbstractBaseQueryGqlController<AmPermSubject.DTO, String> {

    public AmPermSubjectQueryGqlController(
            GqlService<AmPermSubject.DTO, String> amPermSubjectGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermSubjectGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amPermSubject")
    public AmPermSubjectQueryGate gateQuery() {
        return AmPermSubjectQueryGate.INSTANCE;
    }

    public static final class AmPermSubjectQueryGate {
        private static final AmPermSubjectQueryGate INSTANCE = new AmPermSubjectQueryGate();

        private AmPermSubjectQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
