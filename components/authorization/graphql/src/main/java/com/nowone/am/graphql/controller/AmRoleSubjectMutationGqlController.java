/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 16:18:10
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amRoleSubjectMutationGqlController")
@SchemaMapping(typeName = "AmRoleSubjectMutation")
public class AmRoleSubjectMutationGqlController
        extends AbstractBaseMutationGqlController<AmRoleSubject.DTO, AmRoleSubject.Input, String> {

    public AmRoleSubjectMutationGqlController(
            GqlService<AmRoleSubject.DTO, String> amRoleSubjectGqlService, LoggedInfoService loggedInfoInterService) {
        super(amRoleSubjectGqlService, loggedInfoInterService);
    }

    @Override
    protected AmRoleSubject.DTO inputToDTO(AmRoleSubject.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmRoleSubject.DTO idToDTO(String oid) {
        return AmRoleSubject.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amRoleSubject")
    public AmRoleSubjectMutationGate gateMutation() {
        return AmRoleSubjectMutationGate.INSTANCE;
    }

    public static final class AmRoleSubjectMutationGate {
        private static final AmRoleSubjectMutationGate INSTANCE = new AmRoleSubjectMutationGate();

        private AmRoleSubjectMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
