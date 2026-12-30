/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.graphql.service.HrGroupUserGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrGroupUserMutationGqlController")
@SchemaMapping(typeName = "HrGroupUserMutation")
public class HrGroupUserMutationGqlController
        extends AbstractBaseMutationGqlController<HrGroupUser.DTO, HrGroupUser.Input, String> {

    public HrGroupUserMutationGqlController(
            HrGroupUserGqlService hrGroupUserGqlService, LoggedInfoService loggedInfoService) {
        super(hrGroupUserGqlService, loggedInfoService);
    }

    /** 신규 소속만 등록자를 채운다. 수정 요청으로 기존 등록자가 교체되지 않도록 분리한다. */
    @Override
    @SchemaMapping(field = "add")
    public HrGroupUser.DTO add(@Argument(name = "input") HrGroupUser.Input input, GraphQLContext context) {
        processInput(input);
        HrGroupUser.DTO dto = inputToDTO(input);
        return service.add(dto.toBuilder().insertUser(dto.getUpdateUser()).build());
    }

    @Override
    protected HrGroupUser.DTO inputToDTO(HrGroupUser.Input input) {
        // 소속 대상은 입력값이지만 이력의 처리자는 로그인한 관리자다.
        return input.toDTO().toBuilder()
                .insertUser(null)
                .insertTime(null)
                .updateUser(actorOid())
                .updateTime(null)
                .deleteUser(null)
                .deleteTime(null)
                .build();
    }

    @Override
    protected HrGroupUser.DTO idToDTO(String oid) {
        // 대표 관계 해제는 OID만 입력되므로 삭제 요청에도 동일한 처리자 기준을 적용한다.
        return HrGroupUser.DTO.builder().oid(oid).updateUser(actorOid()).build();
    }

    private String actorOid() {
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null || actor.getOid() == null || actor.getOid().isBlank()) {
            throw new CmException("actorUserOid", CmErrorCode.ACCESS_DENIED);
        }
        return actor.getOid();
    }

    @MutationMapping(name = "hrGroupUser")
    public HrGroupUserMutationGate gateMutation() {
        return HrGroupUserMutationGate.INSTANCE;
    }

    public static final class HrGroupUserMutationGate {
        private static final HrGroupUserMutationGate INSTANCE = new HrGroupUserMutationGate();

        private HrGroupUserMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
