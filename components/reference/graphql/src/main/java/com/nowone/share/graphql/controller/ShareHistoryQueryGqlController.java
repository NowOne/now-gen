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
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.graphql.service.ShareHistoryGqlService;
import com.nowone.share.service.ShareHistoryService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareHistoryQueryGqlController")
@SchemaMapping(typeName = "ShareHistoryQuery")
public class ShareHistoryQueryGqlController extends AbstractBaseQueryGqlController<ShareHistory.DTO, String> {

    private final ShareHistoryGqlService history;

    public ShareHistoryQueryGqlController(
            ShareHistoryGqlService shareHistoryGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareHistoryGqlService, loggedInfoInterService);
        this.history = shareHistoryGqlService;
    }

    @QueryMapping(name = "shareHistory")
    public ShareHistoryQueryGate gateQuery() {
        return ShareHistoryQueryGate.INSTANCE;
    }

    public static final class ShareHistoryQueryGate {

        private static final ShareHistoryQueryGate INSTANCE = new ShareHistoryQueryGate();

        private ShareHistoryQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changes")
    public ShareHistoryService.Changes changes(@Argument("oid") String oid) {
        return history.changes(oid);
    }
}
