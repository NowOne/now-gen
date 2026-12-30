/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.graphql.controller;

import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.graphql.service.CmsPreviewTokenGqlService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("cmsPreviewTokenMutationGqlController")
@SchemaMapping(typeName = "CmsPreviewTokenMutation")
public class CmsPreviewTokenMutationGqlController
        extends AbstractBaseMutationGqlController<CmsPreviewToken.DTO, CmsPreviewToken.Input, String> {

    protected final CmsPreviewTokenGqlService cmsPreviewTokenGqlService;

    public CmsPreviewTokenMutationGqlController(
            CmsPreviewTokenGqlService cmsPreviewTokenGqlService, LoggedInfoService loggedInfoService) {
        super(cmsPreviewTokenGqlService, loggedInfoService);

        this.cmsPreviewTokenGqlService = cmsPreviewTokenGqlService;
    }

    @Override
    protected CmsPreviewToken.DTO inputToDTO(CmsPreviewToken.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected CmsPreviewToken.DTO idToDTO(String oid) {
        return CmsPreviewToken.DTO.builder().oid(oid).updateUser(loginUserOid()).build();
    }

    @MutationMapping(name = "cmsPreviewToken")
    public CmsPreviewTokenMutationGate gateMutation() {
        return CmsPreviewTokenMutationGate.INSTANCE;
    }

    public static final class CmsPreviewTokenMutationGate {

        private static final CmsPreviewTokenMutationGate INSTANCE = new CmsPreviewTokenMutationGate();

        private CmsPreviewTokenMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 미리보기 토큰을 발급한다.
     *
     * <p>회사·사용자는 요청이 아니라 신뢰된 컨텍스트에서 얻는다. 토큰 원문은 이 응답에서만
     * 노출된다.</p>
     *
     * @param cntOid 대상 콘텐츠
     * @param cntLocale 미리보기 로케일
     * @param cntPath 미리보기 경로
     * @param expireTime 만료 시각 (epoch millis). null 이면 기본 TTL 적용
     * @return 발급 결과 (원문 포함)
     */
    @SchemaMapping(field = "issue")
    public CmsPreviewToken.Issued issue(
            @Argument(name = "cntOid") String cntOid,
            @Argument(name = "cntLocale") String cntLocale,
            @Argument(name = "cntPath") String cntPath,
            @Argument(name = "expireTime") Long expireTime) {
        return cmsPreviewTokenGqlService.issue(cntOid, cntLocale, cntPath, expireTime);
    }

    /**
     * 미리보기 토큰을 폐기한다.
     *
     * @param oid 토큰 식별자
     * @return 폐기된 토큰
     */
    @SchemaMapping(field = "revoke")
    public CmsPreviewToken.DTO revoke(@Argument(name = "oid") String oid) {
        return cmsPreviewTokenGqlService.revoke(oid, loginUserOid());
    }
}
