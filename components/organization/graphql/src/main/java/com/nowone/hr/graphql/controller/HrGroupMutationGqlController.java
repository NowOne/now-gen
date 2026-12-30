/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.graphql.service.HrGroupGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("hrGroupMutationGqlController")
@SchemaMapping(typeName = "HrGroupMutation")
public class HrGroupMutationGqlController
        extends AbstractBaseMutationGqlController<HrGroup.DTO, HrGroup.Input, String> {

    protected final HrGroupGqlService hrGroupGqlService;

    public HrGroupMutationGqlController(HrGroupGqlService hrGroupGqlService, LoggedInfoService loggedInfoInterService) {
        super(hrGroupGqlService, loggedInfoInterService);
        this.hrGroupGqlService = hrGroupGqlService;
    }

    /** 그룹 OID가 입력된 등록도 있으므로 등록 명령에서만 최초 등록자를 지정한다. */
    @Override
    @SchemaMapping(field = "add")
    public HrGroup.DTO add(@Argument(name = "input") HrGroup.Input input, GraphQLContext context) {
        processInput(input);
        HrGroup.DTO dto = inputToDTO(input);
        return service.add(dto.toBuilder().insertUser(dto.getUpdateUser()).build());
    }

    @Override
    protected HrGroup.DTO inputToDTO(HrGroup.Input input) {
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null || actor.getOid() == null || actor.getOid().isBlank()) {
            throw new CmException("actorUserOid", CmErrorCode.ACCESS_DENIED);
        }

        // 수정 시 최초 등록 정보는 보존하고, 두 명령 모두 처리자와 시각은 서버에서 결정한다.
        return input.toDTO().toBuilder()
                .insertUser(null)
                .insertTime(null)
                .updateUser(actor.getOid())
                .updateTime(null)
                .build();
    }

    @Override
    protected HrGroup.DTO idToDTO(String oid) {
        return HrGroup.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "hrGroup")
    public HrGroupMutationGate gateMutation() {
        return HrGroupMutationGate.INSTANCE;
    }

    public static final class HrGroupMutationGate {
        private static final HrGroupMutationGate INSTANCE = new HrGroupMutationGate();

        private HrGroupMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changeParentOrder")
    public HrGroup.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return hrGroupGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    @SchemaMapping(field = "changeUseYn")
    public HrGroup.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        return hrGroupGqlService.changeUseYn(oid, useYn);
    }
}
