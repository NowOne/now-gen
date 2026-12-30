/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFileItem;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileItemQueryGqlController")
@SchemaMapping(typeName = "FlmFileItemQuery")
public class FlmFileItemQueryGqlController extends AbstractBaseQueryGqlController<FlmFileItem.DTO, String> {

    public FlmFileItemQueryGqlController(
            GqlService<FlmFileItem.DTO, String> flmFileItemGqlService, LoggedInfoService loggedInfoInterService) {
        super(flmFileItemGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "flmFileItem")
    public FlmFileItemQueryGate gateQuery() {
        return FlmFileItemQueryGate.INSTANCE;
    }

    public static final class FlmFileItemQueryGate {

        private static final FlmFileItemQueryGate INSTANCE = new FlmFileItemQueryGate();

        private FlmFileItemQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
