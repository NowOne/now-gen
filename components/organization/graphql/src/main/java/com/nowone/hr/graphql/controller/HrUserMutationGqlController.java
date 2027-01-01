/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.graphql.service.HrUserGqlService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrUserMutationGqlController")
@SchemaMapping(typeName = "HrUserMutation")
public class HrUserMutationGqlController extends AbstractBaseMutationGqlController<HrUser.DTO, HrUser.Input, String> {

    public HrUserMutationGqlController(HrUserGqlService hrUserGqlService, LoggedInfoService loggedInfoInterService) {
        super(hrUserGqlService, loggedInfoInterService);
    }

    @Override
    protected void processInput(HrUser.Input input) {
        if (input.getCompOid() != null && !currentCompOid().equals(input.getCompOid())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        super.processInput(input);
    }

    @Override
    protected HrUser.DTO inputToDTO(HrUser.Input input) {
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null || actor.getOid() == null || actor.getOid().isBlank()) {
            throw new CmException("actorUserOid", CmErrorCode.ACCESS_DENIED);
        }
        // 수정 시각은 원본 비교에만 사용하고 저장 시각은 서버에서 부여한다.
        return input.toDTO().toBuilder()
                .updateUser(actor.getOid())
                .insertUser(null)
                .insertTime(null)
                .deleteUser(null)
                .deleteTime(null)
                .delUserId(null)
                .build();
    }

    @Override
    protected HrUser.DTO idToDTO(String oid) {
        // 삭제 요청자는 서버에서만 확인한다. 미인증 요청도 서비스에서 동일하게 거부하고 기록한다.
        CmUserInfo actor = loggedInfoService.loginUser();
        return HrUser.DTO
                .builder()
                .oid(oid)
                .updateUser(actor == null ? null : actor.getOid())
                .build();
    }

    @MutationMapping(name = "hrUser")
    public HrUserMutationGate gateMutation() {
        return HrUserMutationGate.INSTANCE;
    }

    public static final class HrUserMutationGate {
        private static final HrUserMutationGate INSTANCE = new HrUserMutationGate();

        private HrUserMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
