/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.graphql.service.CmsContentTaxonGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentTaxonMutationGqlController")
@SchemaMapping(typeName = "CmsContentTaxonMutation")
public class CmsContentTaxonMutationGqlController
        extends AbstractBaseMutationGqlController<CmsContentTaxon.DTO, CmsContentTaxon.Input, String> {

    private final CmsContentTaxonGqlService cmsContentTaxonGqlService;

    public CmsContentTaxonMutationGqlController(
            CmsContentTaxonGqlService cmsContentTaxonGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentTaxonGqlService, loggedInfoService);
        this.cmsContentTaxonGqlService = cmsContentTaxonGqlService;
    }

    @Override
    protected CmsContentTaxon.DTO inputToDTO(CmsContentTaxon.Input input) {

        applyAuditUser(input);
        CmsContentTaxon.DTO dto = input.toDTO();

        /* 입력에 콘텐츠가 함께 오면 서버 소유 값(회사·소유자)을 적용한 저장 명령으로 바꾼다.
         * 서버가 콘텐츠와 분류 연결을 한 번에 만든다. */
        if (dto.getCmsContent() != null) {
            CmsContentGraphQlInput.Actor actor = CmsContentGraphQlInput.actor(loggedInfoService);

            dto = dto.toBuilder()
                    .cmsContent(CmsContentGraphQlInput.createCommand(input.getCmsContent(), actor))
                    .build();
        }

        return dto;
    }

    @Override
    protected CmsContentTaxon.DTO idToDTO(String oid) {
        return CmsContentTaxon.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "cmsContentTaxon")
    public CmsContentTaxonMutationGate gateMutation() {
        return CmsContentTaxonMutationGate.INSTANCE;
    }

    public static final class CmsContentTaxonMutationGate {

        private static final CmsContentTaxonMutationGate INSTANCE = new CmsContentTaxonMutationGate();

        private CmsContentTaxonMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 콘텐츠와 분류를 연결하며 정렬 값을 그대로 전달한다. */
    @SchemaMapping(field = "connect")
    public CmsContentTaxon.DTO connect(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "revOid") String revOid,
            @Argument(name = "taxonOid") String taxonOid,
            @Argument(name = "sortOrder") Long sortOrder) {
        return cmsContentTaxonGqlService.connect(cntOid, revOid, taxonOid, sortOrder);
    }

    /** 콘텐츠-분류 연결을 비활성화한다. */
    @SchemaMapping(field = "unlink")
    public CmsContentTaxon.DTO unlink(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "revOid") String revOid,
            @Argument(name = "taxonOid") String taxonOid) {
        return cmsContentTaxonGqlService.unlink(cntOid, revOid, taxonOid);
    }

    /** 연결 한 건의 정렬 값을 변경한다. */
    @SchemaMapping(field = "reorder")
    public CmsContentTaxon.DTO reorder(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "revOid") String revOid,
            @Argument(name = "taxonOid") String taxonOid,
            @Argument(name = "sortOrder") Long sortOrder) {
        return cmsContentTaxonGqlService.reorder(cntOid, revOid, taxonOid, sortOrder);
    }
}
