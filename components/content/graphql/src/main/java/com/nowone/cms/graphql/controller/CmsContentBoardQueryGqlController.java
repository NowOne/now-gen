/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.graphql.service.CmsContentBoardGqlService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentBoardQueryGqlController")
@SchemaMapping(typeName = "CmsContentBoardQuery")
public class CmsContentBoardQueryGqlController extends AbstractBaseQueryGqlController<CmsContentBoard.DTO, String> {

    private final CmsContentBoardGqlService cmsContentBoardGqlService;

    public CmsContentBoardQueryGqlController(
            CmsContentBoardGqlService cmsContentBoardGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentBoardGqlService, loggedInfoService);
        this.cmsContentBoardGqlService = cmsContentBoardGqlService;
    }

    /** 콘텐츠-게시판 조회 네임스페이스 진입점을 반환한다. */
    @QueryMapping(name = "cmsContentBoard")
    public CmsContentBoardQueryGate gateQuery() {
        return CmsContentBoardQueryGate.INSTANCE;
    }

    public static final class CmsContentBoardQueryGate {

        private static final CmsContentBoardQueryGate INSTANCE = new CmsContentBoardQueryGate();

        private CmsContentBoardQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 게시판의 활성 연결을 결정적인 정렬 순서로 반환한다. */
    @SchemaMapping(field = "listByBoard")
    public List<CmsContentBoard.DTO> listByBoard(@Argument(name = "boardOid") String boardOid) {
        return cmsContentBoardGqlService.listByBoard(boardOid);
    }
}
