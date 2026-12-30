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

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.graphql.service.CmsContentBoardGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentBoardMutationGqlController")
@SchemaMapping(typeName = "CmsContentBoardMutation")
public class CmsContentBoardMutationGqlController
        extends AbstractBaseMutationGqlController<CmsContentBoard.DTO, CmsContentBoard.Input, String> {

    private final CmsContentBoardGqlService cmsContentBoardGqlService;

    public CmsContentBoardMutationGqlController(
            CmsContentBoardGqlService cmsContentBoardGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentBoardGqlService, loggedInfoService);
        this.cmsContentBoardGqlService = cmsContentBoardGqlService;
    }

    @Override
    protected CmsContentBoard.DTO inputToDTO(CmsContentBoard.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsContentBoard.DTO idToDTO(String oid) {
        return CmsContentBoard.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    /** 콘텐츠-게시판 변경 네임스페이스 진입점을 반환한다. */
    @MutationMapping(name = "cmsContentBoard")
    public CmsContentBoardMutationGate gateMutation() {
        return CmsContentBoardMutationGate.INSTANCE;
    }

    public static final class CmsContentBoardMutationGate {

        private static final CmsContentBoardMutationGate INSTANCE = new CmsContentBoardMutationGate();

        private CmsContentBoardMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 콘텐츠와 게시판을 연결하며 대표 여부를 그대로 전달한다. */
    @SchemaMapping(field = "connect")
    public CmsContentBoard.DTO connect(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "boardOid") String boardOid,
            @Argument(name = "primaryYn") String primaryYn) {
        return cmsContentBoardGqlService.connect(cntOid, boardOid, primaryYn);
    }

    /** 콘텐츠-게시판 연결을 비활성화한다. */
    /**
     * 콘텐츠를 게시판에 연결하고 곧바로 live 로 전환한다.
     *
     * <p>작업자(로그인 사용자)는 서버 컨텍스트에서 얻는다.</p>
     */
    @SchemaMapping(field = "connectAndPublish")
    public CmsContentBoard.DTO connectAndPublish(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "boardOid") String boardOid,
            @Argument(name = "primaryYn") String primaryYn) {

        CmUserInfo userInfo = loggedInfoService.loginUser();
        String operatorOid = userInfo == null ? null : userInfo.getOid();

        return cmsContentBoardGqlService.connectAndPublish(cntOid, boardOid, primaryYn, operatorOid);
    }

    @SchemaMapping(field = "unlink")
    public CmsContentBoard.DTO unlink(
            @Argument(name = "cntOid") String cntOid, @Argument(name = "boardOid") String boardOid) {
        return cmsContentBoardGqlService.unlink(cntOid, boardOid);
    }

    /** 콘텐츠의 대표 게시판을 지정한다. */
    @SchemaMapping(field = "setPrimary")
    public CmsContentBoard.DTO setPrimary(
            @Argument(name = "cntOid") String cntOid, @Argument(name = "boardOid") String boardOid) {
        return cmsContentBoardGqlService.setPrimary(cntOid, boardOid);
    }

    /** 연결 한 건의 정렬 값을 변경한다. */
    @SchemaMapping(field = "reorder")
    public CmsContentBoard.DTO reorder(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "boardOid") String boardOid,
            @Argument(name = "sortOrder") Long sortOrder) {
        return cmsContentBoardGqlService.reorder(cntOid, boardOid, sortOrder);
    }

    /**
     * 게시판에 글을 작성하고 곧바로 live 로 공개한다.
     *
     * <p>작업자(로그인 사용자)와 회사 값은 서버 컨텍스트에서 얻는다. 콘텐츠 유형과 본문 포맷은
     * 서버가 고정하고, 요약이 없으면 서버가 본문 앞부분에서 요약을 만든다.</p>
     */
    @SchemaMapping(field = "createPost")
    public CmsContentBoard.DTO createPost(@Argument(name = "input") CmsContentBoard.PostCreateInput input) {

        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

        if (input == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"input"});
        }

        CmsContent.DTO content = CmsContent.DTO
                .builder()
                .compOid(actor.company())
                .cntTitle(input.getCntTitle())
                .cntSummary(input.getCntSummary())
                .cntBody(input.getCntBody())
                .build();

        return cmsContentBoardGqlService.createPost(content, input.getBoardOid(), input.getPrimaryYn(), actor.user());
    }

    /**
     * 게시판 글의 제목과 본문을 고치고 곧바로 live 로 공개한다.
     *
     * <p>작업자(로그인 사용자)와 회사 값은 서버 컨텍스트에서 얻는다.</p>
     */
    @SchemaMapping(field = "updatePost")
    public CmsContentBoard.DTO updatePost(@Argument(name = "input") CmsContentBoard.PostUpdateInput input) {

        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

        if (input == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"input"});
        }

        CmsContent.DTO content = CmsContent.DTO
                .builder()
                .oid(input.getCntOid())
                .compOid(actor.company())
                .cntTitle(input.getCntTitle())
                .cntSummary(input.getCntSummary())
                .cntBody(input.getCntBody())
                .build();

        return cmsContentBoardGqlService.updatePost(content, input.getBoardOid(), actor.user());
    }

    /**
     * 게시판 글을 논리 삭제한다.
     *
     * <p>작업자(로그인 사용자)와 회사 값은 서버 컨텍스트에서 얻는다.</p>
     */
    @SchemaMapping(field = "deletePost")
    public CmsContentBoard.DTO deletePost(@Argument(name = "input") CmsContentBoard.PostDeleteInput input) {

        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

        if (input == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"input"});
        }

        return cmsContentBoardGqlService.deletePost(input.getCntOid(), input.getBoardOid(), actor.user());
    }
}
