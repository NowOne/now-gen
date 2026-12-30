/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermSubjectMutationGqlController")
@SchemaMapping(typeName = "AmPermSubjectMutation")
public class AmPermSubjectMutationGqlController
        extends AbstractBaseMutationGqlController<AmPermSubject.DTO, AmPermSubject.Input, String> {

    public AmPermSubjectMutationGqlController(
            GqlService<AmPermSubject.DTO, String> amPermSubjectGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermSubjectGqlService, loggedInfoInterService);
    }

    @Override
    protected AmPermSubject.DTO inputToDTO(AmPermSubject.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmPermSubject.DTO idToDTO(String oid) {
        return AmPermSubject.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amPermSubject")
    public AmPermSubjectMutationGate gateMutation() {
        return AmPermSubjectMutationGate.INSTANCE;
    }

    public static final class AmPermSubjectMutationGate {
        private static final AmPermSubjectMutationGate INSTANCE = new AmPermSubjectMutationGate();

        private AmPermSubjectMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
