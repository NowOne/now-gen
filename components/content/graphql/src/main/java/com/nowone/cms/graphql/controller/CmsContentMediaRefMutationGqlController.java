/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.graphql.service.CmsContentMediaRefGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsContentMediaRefMutationGqlController")
@SchemaMapping(typeName = "CmsContentMediaRefMutation")
public class CmsContentMediaRefMutationGqlController
        extends AbstractBaseMutationGqlController<CmsContentMediaRef.DTO, CmsContentMediaRef.Input, String> {

    protected final CmsContentMediaRefGqlService cmsContentMediaRefGqlService;

    public CmsContentMediaRefMutationGqlController(
            CmsContentMediaRefGqlService cmsContentMediaRefGqlService, LoggedInfoService loggedInfoService) {
        super(cmsContentMediaRefGqlService, loggedInfoService);

        this.cmsContentMediaRefGqlService = cmsContentMediaRefGqlService;
    }

    @Override
    protected CmsContentMediaRef.DTO inputToDTO(CmsContentMediaRef.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsContentMediaRef.DTO idToDTO(String oid) {
        return CmsContentMediaRef.DTO
                .builder()
                .oid(oid)
                .updateUser(loginUserOid())
                .build();
    }

    @MutationMapping(name = "cmsContentMediaRef")
    public CmsContentMediaRefMutationGate gateMutation() {
        return CmsContentMediaRefMutationGate.INSTANCE;
    }

    public static final class CmsContentMediaRefMutationGate {

        private static final CmsContentMediaRefMutationGate INSTANCE = new CmsContentMediaRefMutationGate();

        private CmsContentMediaRefMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 미디어 참조를 연결하며 입력 값을 그대로 전달한다. */
    @SchemaMapping(field = "connect")
    public CmsContentMediaRef.DTO connect(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "revOid") String revOid,
            @Argument(name = "fieldKey") String fieldKey,
            @Argument(name = "mediaOid") String mediaOid,
            @Argument(name = "sortOrder") Long sortOrder) {
        return cmsContentMediaRefGqlService.connect(cntOid, revOid, fieldKey, mediaOid, sortOrder);
    }

    /** 미디어 참조를 물리 삭제 없이 비활성화한다. */
    @SchemaMapping(field = "unlink")
    public CmsContentMediaRef.DTO unlink(@Argument(name = "oid") String oid) {
        return cmsContentMediaRefGqlService.unlink(oid);
    }
}
