/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.graphql.service.HrGroupUserGqlService;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrGroupUserQueryGqlController")
@SchemaMapping(typeName = "HrGroupUserQuery")
public class HrGroupUserQueryGqlController extends AbstractBaseQueryGqlController<HrGroupUser.DTO, String> {

    public HrGroupUserQueryGqlController(
            HrGroupUserGqlService hrGroupUserGqlService, LoggedInfoService loggedInfoInterService) {
        super(hrGroupUserGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "hrGroupUser")
    public HrGroupUserQueryGate gateQuery() {
        return HrGroupUserQueryGate.INSTANCE;
    }

    public static final class HrGroupUserQueryGate {
        private static final HrGroupUserQueryGate INSTANCE = new HrGroupUserQueryGate();

        private HrGroupUserQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
