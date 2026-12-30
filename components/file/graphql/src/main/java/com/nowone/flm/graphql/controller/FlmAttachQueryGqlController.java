/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmAttach;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmAttachQueryGqlController")
@SchemaMapping(typeName = "FlmAttachQuery")
public class FlmAttachQueryGqlController extends AbstractBaseQueryGqlController<FlmAttach.DTO, String> {

    public FlmAttachQueryGqlController(
            GqlService<FlmAttach.DTO, String> flmAttachGqlService, LoggedInfoService loggedInfoInterService) {
        super(flmAttachGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "flmAttach")
    public FlmAttachQueryGate gateQuery() {
        return FlmAttachQueryGate.INSTANCE;
    }

    public static final class FlmAttachQueryGate {

        private static final FlmAttachQueryGate INSTANCE = new FlmAttachQueryGate();

        private FlmAttachQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
