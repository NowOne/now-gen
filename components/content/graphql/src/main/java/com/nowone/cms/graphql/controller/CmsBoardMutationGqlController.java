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

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.graphql.service.CmsBoardGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsBoardMutationGqlController")
@SchemaMapping(typeName = "CmsBoardMutation")
public class CmsBoardMutationGqlController
        extends AbstractBaseMutationGqlController<CmsBoard.DTO, CmsBoard.Input, String> {

    protected final CmsBoardGqlService cmsBoardGqlService;

    public CmsBoardMutationGqlController(CmsBoardGqlService cmsBoardGqlService, LoggedInfoService loggedInfoService) {
        super(cmsBoardGqlService, loggedInfoService);

        this.cmsBoardGqlService = cmsBoardGqlService;
    }

    @Override
    protected CmsBoard.DTO inputToDTO(CmsBoard.Input input) {
        String user = com.nowone.cms.cmm.util.CmsBoardPath.isStaff(input.getBoardType())
                ? CmsContentGraphQlInput.actor(loggedInfoService).user()
                : loginUserOid();
        return input.toDTO().toBuilder().insertUser(user).updateUser(user).build();
    }

    @Override
    protected CmsBoard.DTO idToDTO(String oid) {
        return CmsBoard.DTO
                .builder()
                .oid(oid)
                .updateUser(CmsContentGraphQlInput.actor(loggedInfoService).user())
                .build();
    }

    private void checkManager(String oid) {
        CmsBoard.DTO board = cmsBoardGqlService.get(oid);
        if (board != null
                && com.nowone.cms.cmm.util.CmsBoardPath.isStaff(board.getBoardType())
                && !CmsContentGraphQlInput.actor(loggedInfoService).user().equals(board.getOwnerUserOid()))
            throw new com.nowone.cm.exception.CmException(com.nowone.cm.exception.CmErrorCode.ACCESS_DENIED);
    }

    /** 게시판 변경 네임스페이스 진입점을 반환한다. */
    @MutationMapping(name = "cmsBoard")
    public CmsBoardMutationGate gateMutation() {
        return CmsBoardMutationGate.INSTANCE;
    }

    public static final class CmsBoardMutationGate {

        private static final CmsBoardMutationGate INSTANCE = new CmsBoardMutationGate();

        private CmsBoardMutationGate() {}
    }

    /** 기존 부모 변경 계약에 요청 회사를 주입한다. 형제 순서 변경은 수행하지 않는다. */
    @SchemaMapping(field = "changeParentOrder")
    public CmsBoard.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return cmsBoardGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    /** 기존 Y/N 상태 변경 계약에 요청 회사를 주입한다. */
    @SchemaMapping(field = "changeUseYn")
    public CmsBoard.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        checkManager(oid);
        return cmsBoardGqlService.changeUseYn(oid, useYn);
    }

    /** 게시판을 비활성화한다. */
    @SchemaMapping(field = "disable")
    public CmsBoard.DTO disable(@Argument(name = "oid") String oid) {
        checkManager(oid);
        return cmsBoardGqlService.disable(oid);
    }

    /** 게시판을 활성화한다. */
    @SchemaMapping(field = "enable")
    public CmsBoard.DTO enable(@Argument(name = "oid") String oid) {
        checkManager(oid);
        return cmsBoardGqlService.enable(oid);
    }

    /** 활성 게시판을 기본으로 지정한다. */
    @SchemaMapping(field = "setDefault")
    public CmsBoard.DTO setDefault(@Argument(name = "oid") String oid) {
        return cmsBoardGqlService.setDefault(oid);
    }

    /** 게시판을 이동한다. 부모 생략은 루트 이동이다. */
    @SchemaMapping(field = "move")
    public CmsBoard.DTO move(@Argument(name = "oid") String oid, @Argument(name = "parentOid") String parentOid) {
        return cmsBoardGqlService.move(oid, parentOid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
