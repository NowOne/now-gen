/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrGroupMetaQueryGqlController")
@SchemaMapping(typeName = "HrGroupMetaQuery")
public class HrGroupMetaQueryGqlController extends AbstractBaseQueryGqlController<HrGroupMeta.DTO, String> {

    public HrGroupMetaQueryGqlController(
            GqlService<HrGroupMeta.DTO, String> hrGroupMetaGqlService, LoggedInfoService loggedInfoInterService) {
        super(hrGroupMetaGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "hrGroupMeta")
    public HrGroupMetaQueryGate gateQuery() {
        return HrGroupMetaQueryGate.INSTANCE;
    }

    public static final class HrGroupMetaQueryGate {
        private static final HrGroupMetaQueryGate INSTANCE = new HrGroupMetaQueryGate();

        private HrGroupMetaQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
