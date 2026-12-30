/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 14:55:09
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUserMeta;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrUserMetaQueryGqlController")
@SchemaMapping(typeName = "HrUserMetaQuery")
public class HrUserMetaQueryGqlController extends AbstractBaseQueryGqlController<HrUserMeta.DTO, String> {

    public HrUserMetaQueryGqlController(
            GqlService<HrUserMeta.DTO, String> hrUserMetaGqlService, LoggedInfoService loggedInfoInterService) {
        super(hrUserMetaGqlService, loggedInfoInterService);
    }

    @QueryMapping(name = "hrUserMeta")
    public HrUserMetaQueryGate gateQuery() {
        return HrUserMetaQueryGate.INSTANCE;
    }

    public static final class HrUserMetaQueryGate {
        private static final HrUserMetaQueryGate INSTANCE = new HrUserMetaQueryGate();

        private HrUserMetaQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
