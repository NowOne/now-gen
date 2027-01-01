/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.graphql.service.CmsContentGqlService;
import com.nowone.cms.graphql.service.CmsWritingService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

/**
 * CMS 콘텐츠 저장·삭제 진입점.
 *
 * <p>저장 단위는 "메타 1건 + 새 리비전 1건" 이다. 리비전은 불변이므로 리비전 직접 쓰기
 * operation 은 두지 않는다. 서버 소유 값(회사·사용자·상태·서비스중 포인터·버전 번호)은 API 계층에서
 * 강제한다.</p>
 */
@Controller("cmsContentMutationGqlController")
@SchemaMapping(typeName = "CmsContentMutation")
public class CmsContentMutationGqlController {

    protected final CmsContentGqlService cmsContentGqlService;

    protected final LoggedInfoService loggedInfoService;

    private final CmsWritingService cmsWritingService;

    public CmsContentMutationGqlController(
            CmsWritingService cmsWritingService,
            CmsContentGqlService cmsContentGqlService,
            LoggedInfoService loggedInfoService) {
        this.cmsWritingService = cmsWritingService;
        this.cmsContentGqlService = cmsContentGqlService;
        this.loggedInfoService = loggedInfoService;
    }

    @SchemaMapping(field = "trash")
    public CmsContent.DTO trash(
            @Argument("oid") String oid,
            @Argument("draftRevOid") String draftRevOid,
            @Argument("updateTime") Long updateTime) {
        return cmsContentGqlService.trash(
                oid,
                draftRevOid,
                updateTime,
                CmsContentGraphQlInput.actor(loggedInfoService).user());
    }

    @SchemaMapping(field = "recover")
    public CmsContent.DTO recover(
            @Argument("oid") String oid,
            @Argument("draftRevOid") String draftRevOid,
            @Argument("updateTime") Long updateTime) {
        return cmsContentGqlService.recover(
                oid,
                draftRevOid,
                updateTime,
                CmsContentGraphQlInput.actor(loggedInfoService).user());
    }

    @SchemaMapping(field = "compose")
    public CmsContent.DTO compose(
            @Argument("input") CmsContent.Input input,
            @Argument("boardOid") String boardOid,
            @Argument("taxonOids") java.util.List<String> taxonOids,
            @Argument("intent") String intent,
            @Argument("publicFiles") Boolean publicFiles,
            @Argument("path") String path) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);
        CmsContent.DTO command =
                input == null || input.getOid() == null || input.getOid().isBlank()
                        ? CmsContentGraphQlInput.createCommand(input, actor)
                        : CmsContentGraphQlInput.updateCommand(input, actor);
        return cmsWritingService.compose(command, boardOid, taxonOids, intent, Boolean.TRUE.equals(publicFiles), path);
    }

    /**
     * 콘텐츠와 최초 리비전을 함께 저장한다.
     *
     * @param input 저장 입력
     * @param context GraphQL 컨텍스트
     * @return 저장된 콘텐츠
     */
    @SchemaMapping(field = "add")
    public CmsContent.DTO add(@Argument(name = "input") CmsContent.Input input, GraphQLContext context) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

        return cmsContentGqlService.add(CmsContentGraphQlInput.createCommand(input, actor));
    }

    /**
     * 콘텐츠와 새 리비전을 함께 저장한다.
     *
     * @param input 저장 입력
     * @param context GraphQL 컨텍스트
     * @return 저장된 콘텐츠
     */
    @SchemaMapping(field = "edit")
    public CmsContent.DTO edit(@Argument(name = "input") CmsContent.Input input, GraphQLContext context) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

        return cmsContentGqlService.edit(CmsContentGraphQlInput.updateCommand(input, actor));
    }

    /**
     * 콘텐츠를 논리 삭제한다.
     *
     * @param oid 삭제할 콘텐츠 OID
     * @param context GraphQL 컨텍스트
     * @return 삭제 처리된 콘텐츠
     */
    @SchemaMapping(field = "remove")
    public CmsContent.DTO remove(@Argument(name = "oid") String oid, GraphQLContext context) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

        return cmsContentGqlService.remove(CmsContent.DTO
                .builder()
                .oid(oid)
                .compOid(actor.company())
                .updateUser(actor.user())
                .build());
    }

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * <p>리뷰 처리자는 로그인 사용자이며 요청으로 받지 않는다. 이전·결과 상태도 서버가 계산한다.</p>
     *
     * @param request 리뷰 요청
     * @param context GraphQL 컨텍스트
     * @return 갱신된 콘텐츠
     */
    @SchemaMapping(field = "submitReview")
    public CmsContent.DTO submitReview(
            @Argument(name = "request") CmsContent.ReviewRequest request, GraphQLContext context) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);
        CmsContent.ReviewRequest reviewRequest = CmsContentGraphQlInput.requireReviewRequest(request);

        return cmsContentGqlService.submitReview(reviewRequest.getCntOid(), actor.user());
    }

    /**
     * 리뷰를 승인한다.
     *
     * @param request 리뷰 요청
     * @param context GraphQL 컨텍스트
     * @return 갱신된 콘텐츠
     */
    @SchemaMapping(field = "approveReview")
    public CmsContent.DTO approveReview(
            @Argument(name = "request") CmsContent.ReviewRequest request, GraphQLContext context) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);
        CmsContent.ReviewRequest reviewRequest = CmsContentGraphQlInput.requireReviewRequest(request);

        return cmsContentGqlService.approveReview(
                reviewRequest.getCntOid(), actor.user(), reviewRequest.getFeedback(), reviewRequest.getReviewTarget());
    }

    /**
     * 리뷰를 반려한다.
     *
     * @param request 리뷰 요청
     * @param context GraphQL 컨텍스트
     * @return 갱신된 콘텐츠
     */
    @SchemaMapping(field = "rejectReview")
    public CmsContent.DTO rejectReview(
            @Argument(name = "request") CmsContent.ReviewRequest request, GraphQLContext context) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);
        CmsContent.ReviewRequest reviewRequest = CmsContentGraphQlInput.requireReviewRequest(request);

        return cmsContentGqlService.rejectReview(
                reviewRequest.getCntOid(), actor.user(), reviewRequest.getFeedback(), reviewRequest.getReviewTarget());
    }

    /** 화면에서 확인한 게시판 글의 작업본만 로그인한 운영자로 게시한다. */
    @SchemaMapping(field = "publishImmediately")
    public CmsContent.DTO publishImmediately(
            @Argument(name = "oid") String oid, @Argument(name = "draftRevOid") String draftRevOid) {
        return cmsContentGqlService.publishImmediately(
                oid, CmsContentGraphQlInput.actor(loggedInfoService).user(), draftRevOid);
    }

    /** 확인한 공개본과 현재 공개본이 일치할 때만 게시를 중단한다. */
    @SchemaMapping(field = "stopPublication")
    public CmsContent.DTO stopPublication(
            @Argument(name = "oid") String oid, @Argument(name = "liveRevOid") String liveRevOid) {
        CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsContentGqlService.stopPublication(oid, liveRevOid);
    }

    @MutationMapping(name = "cmsContent")
    public CmsContentMutationGate gateMutation() {
        return CmsContentMutationGate.INSTANCE;
    }

    public static final class CmsContentMutationGate {

        private static final CmsContentMutationGate INSTANCE = new CmsContentMutationGate();

        private CmsContentMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 복원자와 회사는 현재 요청에서만 결정한다. */
    @SchemaMapping(field = "restore")
    public CmsContent.DTO restore(
            @Argument("oid") String oid,
            @Argument("revisionOid") String revisionOid,
            @Argument("draftRevOid") String draftRevOid) {
        CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);
        return cmsContentGqlService.restore(oid, revisionOid, draftRevOid, actor.user());
    }
}
