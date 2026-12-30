/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermQueryGqlController")
@SchemaMapping(typeName = "AmPermQuery")
public class AmPermQueryGqlController extends AbstractBaseQueryGqlController<AmPerm.DTO, String> {

    public AmPermQueryGqlController(
            GqlService<AmPerm.DTO, String> amPermGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "amPerm")
    public AmPermQueryGate gateQuery() {
        return AmPermQueryGate.INSTANCE;
    }

    public static final class AmPermQueryGate {
        private static final AmPermQueryGate INSTANCE = new AmPermQueryGate();

        private AmPermQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
