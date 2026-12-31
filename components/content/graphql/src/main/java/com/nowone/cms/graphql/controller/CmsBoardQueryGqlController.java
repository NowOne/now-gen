/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:21:53
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.graphql.service.CmsBoardGqlService;
import com.nowone.cms.service.CmsStaffAccess;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsBoardQueryGqlController")
@SchemaMapping(typeName = "CmsBoardQuery")
public class CmsBoardQueryGqlController extends AbstractBaseQueryGqlController<CmsBoard.DTO, String> {

    protected final CmsBoardGqlService cmsBoardGqlService;

    private final CmsStaffAccess cmsStaffAccess;

    public CmsBoardQueryGqlController(
            CmsBoardGqlService cmsBoardGqlService, LoggedInfoService loggedInfoService, CmsStaffAccess cmsStaffAccess) {
        super(cmsBoardGqlService, loggedInfoService);

        this.cmsBoardGqlService = cmsBoardGqlService;
        this.cmsStaffAccess = cmsStaffAccess;
    }

    /** 로그인한 회사의 게시판 설정에서 선택 가능한 부서만 반환한다. */
    @SchemaMapping(field = "departments")
    public List<CmsStaffAccess.Department> departments() {
        CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsStaffAccess.departments();
    }

    /** 게시판 조회 네임스페이스 진입점을 반환한다. */
    @QueryMapping(name = "cmsBoard")
    public CmsBoardQueryGate gateQuery() {
        return CmsBoardQueryGate.INSTANCE;
    }

    public static final class CmsBoardQueryGate {

        private static final CmsBoardQueryGate INSTANCE = new CmsBoardQueryGate();

        private CmsBoardQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 직계 자식을 반환한다. 부모 생략은 루트 목록이다. */
    @SchemaMapping(field = "listByParent")
    public List<CmsBoard.DTO> listByParent(@Argument(name = "parentOid") String parentOid) {
        return cmsBoardGqlService.listByParent(parentOid);
    }

    /** 트리를 DFS 전위 순회의 평탄화 목록으로 반환한다. */
    @SchemaMapping(field = "listTree")
    public List<CmsBoard.DTO> listTree(@Argument(name = "rootOid") String rootOid) {
        return cmsBoardGqlService.listTree(rootOid);
    }
}
