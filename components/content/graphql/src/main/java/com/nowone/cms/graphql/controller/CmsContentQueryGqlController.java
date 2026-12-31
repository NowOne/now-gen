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

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.graphql.controller.AbstractBaseQueryGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.graphql.service.CmsContentGqlService;
import com.nowone.cms.graphql.service.CmsWritingService;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentQueryGqlController")
@SchemaMapping(typeName = "CmsContentQuery")
public class CmsContentQueryGqlController extends AbstractBaseQueryGqlController<CmsContent.DTO, String> {

    protected final CmsContentGqlService cmsContentGqlService;

    private final CmsWritingService cmsWritingService;

    public CmsContentQueryGqlController(
            CmsWritingService cmsWritingService,
            CmsContentGqlService cmsContentGqlService,
            LoggedInfoService loggedInfoService) {
        super(cmsContentGqlService, loggedInfoService);

        this.cmsWritingService = cmsWritingService;
        this.cmsContentGqlService = cmsContentGqlService;
    }

    @SchemaMapping(field = "history")
    public List<CmsContentGqlService.Version> history(@Argument("cntOid") String cntOid) {
        return cmsContentGqlService.history(
                cntOid, CmsContentGraphQlInput.actor(loggedInfoService).user());
    }

    @SchemaMapping(field = "editor")
    public CmsWritingService.Options editor(@Argument("oid") String oid) {
        return cmsWritingService.options(
                oid, CmsContentGraphQlInput.actor(loggedInfoService).user());
    }

    @SchemaMapping(field = "posts")
    public CmsContentGqlService.Page posts(
            @Argument("title") String title,
            @Argument("board") String board,
            @Argument("view") String view,
            @Argument("kind") String kind,
            @Argument("page") int page,
            @Argument("size") int size) {
        return cmsContentGqlService.posts(
                title,
                board,
                view,
                kind,
                page,
                size,
                CmsContentGraphQlInput.actor(loggedInfoService).user());
    }

    /** 글의 작업본·공개본·예약본과 로그인한 운영자가 수행할 수 있는 명령을 함께 조회한다. */
    @SchemaMapping(field = "publication")
    public CmsContentGqlService.Publication publication(@Argument(name = "cntOid") String cntOid) {
        return cmsContentGqlService.publication(
                cntOid, CmsContentGraphQlInput.actor(loggedInfoService).user());
    }

    @QueryMapping(name = "cmsContent")
    public CmsContentQueryGate gateQuery() {
        return CmsContentQueryGate.INSTANCE;
    }

    public static final class CmsContentQueryGate {

        private static final CmsContentQueryGate INSTANCE = new CmsContentQueryGate();

        private CmsContentQueryGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    @SchemaMapping(field = "revisions")
    public List<CmsContentRevision.DTO> revisions(@Argument(name = "cntOid") String cntOid) {
        return cmsContentGqlService.listRevisions(cntOid);
    }

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    @SchemaMapping(field = "reviews")
    public List<CmsContentReview.DTO> reviews(@Argument(name = "cntOid") String cntOid) {
        return cmsContentGqlService.listReviews(cntOid);
    }

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    @SchemaMapping(field = "listWithPageByTaxon")
    public PageResult<CmsContent.DTO> listWithPageByTaxon(
            @Argument(name = "searchParam") SearchInput.Param searchInput) {
        return cmsContentGqlService.listWithPageByTaxon(toSearchParam(searchInput));
    }
}
