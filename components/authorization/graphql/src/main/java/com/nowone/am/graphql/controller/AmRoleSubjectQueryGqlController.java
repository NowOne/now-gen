/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 16:18:10
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amRoleSubjectQueryGqlController")
@SchemaMapping(typeName = "AmRoleSubjectQuery")
public class AmRoleSubjectQueryGqlController extends AbstractBaseQueryGqlController<AmRoleSubject.DTO, String> {

    public AmRoleSubjectQueryGqlController(
            GqlService<AmRoleSubject.DTO, String> amRoleSubjectGqlService, LoggedInfoService loggedInfoInterService) {
        super(amRoleSubjectGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amRoleSubject")
    public AmRoleSubjectQueryGate gateQuery() {
        return AmRoleSubjectQueryGate.INSTANCE;
    }

    public static final class AmRoleSubjectQueryGate {
        private static final AmRoleSubjectQueryGate INSTANCE = new AmRoleSubjectQueryGate();

        private AmRoleSubjectQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
