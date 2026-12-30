/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:53
 */

package com.nowone.am.graphql.controller;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.graphql.service.AmPermSubjectCondGqlService;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("amPermSubjectCondMutationGqlController")
@SchemaMapping(typeName = "AmPermSubjectCondMutation")
public class AmPermSubjectCondMutationGqlController
        extends AbstractBaseMutationGqlController<AmPermSubjectCond.DTO, AmPermSubjectCond.Input, String> {

    public AmPermSubjectCondMutationGqlController(
            AmPermSubjectCondGqlService amPermSubjectCondGqlService, LoggedInfoService loggedInfoInterService) {
        super(amPermSubjectCondGqlService, loggedInfoInterService);
    }

    @Override
    protected AmPermSubjectCond.DTO inputToDTO(AmPermSubjectCond.Input input) {
        return input.toDTO();
    }

    @Override
    protected AmPermSubjectCond.DTO idToDTO(String oid) {
        return AmPermSubjectCond.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "amPermSubjectCond")
    public AmPermSubjectCondMutationGate gateMutation() {
        return AmPermSubjectCondMutationGate.INSTANCE;
    }

    public static final class AmPermSubjectCondMutationGate {
        private static final AmPermSubjectCondMutationGate INSTANCE = new AmPermSubjectCondMutationGate();

        private AmPermSubjectCondMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
