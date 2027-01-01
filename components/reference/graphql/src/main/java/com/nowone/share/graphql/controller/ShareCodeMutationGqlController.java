/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 22:53:28
 */

package com.nowone.share.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.util.ShareCodeRules;
import com.nowone.share.cmm.util.ShareCodeRules.Issue;
import graphql.GraphQLContext;
import java.util.ArrayList;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("shareCodeMutationGqlController")
@SchemaMapping(typeName = "ShareCodeMutation")
public class ShareCodeMutationGqlController
        extends AbstractBaseMutationGqlController<ShareCode.DTO, ShareCode.Input, String> {

    public ShareCodeMutationGqlController(
            GqlService<ShareCode.DTO, String> shareCodeGqlService, LoggedInfoService loggedInfoInterService) {
        super(shareCodeGqlService, loggedInfoInterService);
    }

    @Override
    protected ShareCode.DTO inputToDTO(ShareCode.Input input) {
        return input.toDTO();
    }

    @Override
    protected ShareCode.DTO idToDTO(String oid) {
        return ShareCode.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "shareCode")
    public ShareCodeMutationGate gateMutation() {
        return ShareCodeMutationGate.INSTANCE;
    }

    public static final class ShareCodeMutationGate {

        private static final ShareCodeMutationGate INSTANCE = new ShareCodeMutationGate();

        private ShareCodeMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /** 등록과 공유하는 입력에서 수정 요청에만 읽었던 원본 버전을 필수로 요구한다. */
    @Override
    @SchemaMapping(field = "edit")
    public ShareCode.DTO edit(@Argument(name = "input") ShareCode.Input input, GraphQLContext context) {
        if (input == null || input.getUpdateTime() == null) {
            throw CmException.builder()
                    .errorCode(CmErrorCode.DATA_VALIDATE_ERROR)
                    .msgNameId("updateTime")
                    .msgId("error.edit.reload")
                    .build();
        }
        CmUserInfo actor = loggedInfoService.loginUser();
        String company = currentCompOid();
        if (actor == null
                || actor.getOid() == null
                || actor.getOid().isBlank()
                || !company.equals(actor.getCompOid())
                || (input.getCompOid() != null && !company.equals(input.getCompOid()))) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        input.setUpdateUser(actor.getOid());
        return super.edit(input, context);
    }

    private static final int MAX_ROWS = 100;

    /** 공통 코드 입력의 오류를 저장 없이 한 번에 반환한다. */
    @SchemaMapping(field = "validateRows")
    public List<Issue> validateRows(@Argument("rows") List<ShareCode.Input> rows) {
        if (rows == null || rows.isEmpty() || rows.size() > MAX_ROWS)
            throw new CmException("rows", CmErrorCode.DATA_VALIDATE_ERROR);
        List<Issue> result = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            ShareCode.DTO dto = rows.get(index).toDTO();
            boolean creating = dto.getOid() == null || dto.getOid().isBlank();
            result.addAll(ShareCodeRules.issues(dto, creating, index + 1));
        }
        return result;
    }
}
