/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-19 00:00:00
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.cmm.dto.ShareSetting;
import com.nowone.share.graphql.service.ShareSettingsGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareConfigQueryGqlController")
@SchemaMapping(typeName = "ShareConfigQuery")
public class ShareConfigQueryGqlController extends AbstractBaseQueryGqlController<ShareConfig.DTO, String> {

    private final ShareSettingsGqlService shareSettingsGqlService;

    public ShareConfigQueryGqlController(
            GqlService<ShareConfig.DTO, String> shareConfigGqlService,
            LoggedInfoService loggedInfoInterService,
            ShareSettingsGqlService shareSettingsGqlService) {
        super(shareConfigGqlService, loggedInfoInterService);
        this.shareSettingsGqlService = shareSettingsGqlService;
    }

    @QueryMapping(name = "shareConfig")
    public ShareConfigQueryGate gateQuery() {
        return ShareConfigQueryGate.INSTANCE;
    }

    public static final class ShareConfigQueryGate {

        private static final ShareConfigQueryGate INSTANCE = new ShareConfigQueryGate();

        private ShareConfigQueryGate() {}
    }

    /** 등록된 공개 설정만 반환하며 임의의 서버 시작 속성 조회는 제공하지 않는다. */
    @SchemaMapping(field = "definitions")
    public List<ShareSetting> definitions() {
        return shareSettingsGqlService.definitions();
    }
}
