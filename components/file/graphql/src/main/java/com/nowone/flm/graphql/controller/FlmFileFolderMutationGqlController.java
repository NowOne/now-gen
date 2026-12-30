/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.graphql.service.FlmFileFolderGqlService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileFolderMutationGqlController")
@SchemaMapping(typeName = "FlmFileFolderMutation")
public class FlmFileFolderMutationGqlController
        extends AbstractBaseMutationGqlController<FlmFileFolder.DTO, FlmFileFolder.Input, String> {

    protected final FlmFileFolderGqlService flmFileFolderGqlService;

    public FlmFileFolderMutationGqlController(
            FlmFileFolderGqlService flmFileFolderGqlService, LoggedInfoService loggedInfoService) {
        super(flmFileFolderGqlService, loggedInfoService);

        this.flmFileFolderGqlService = flmFileFolderGqlService;
    }

    @Override
    protected FlmFileFolder.DTO inputToDTO(FlmFileFolder.Input input) {

        CmUserInfo userInfo = loggedInfoService.loginUser();

        if (userInfo != null) {

            if (input.getInsertUser() == null) {
                input.setInsertUser(userInfo.getOid());
            }

            if (input.getUpdateUser() == null) {
                input.setUpdateUser(userInfo.getOid());
            }

            if (input.getLoginOid() == null) {
                input.setLoginOid(userInfo.getOid());
            }
        }

        return input.toDTO();
    }

    @Override
    protected FlmFileFolder.DTO idToDTO(String oid) {
        return FlmFileFolder.DTO.builder().oid(oid).build();
    }

    @MutationMapping(name = "flmFileFolder")
    public FlmFileFolderMutationGate gateMutation() {
        return FlmFileFolderMutationGate.INSTANCE;
    }

    public static final class FlmFileFolderMutationGate {

        private static final FlmFileFolderMutationGate INSTANCE = new FlmFileFolderMutationGate();

        private FlmFileFolderMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changeParentOrder")
    public FlmFileFolder.DTO changeParentOrder(
            @Argument(name = "oid") String oid,
            @Argument(name = "parentOid") String parentOid,
            @Argument(name = "preOid") String preOid,
            GraphQLContext context) {
        return flmFileFolderGqlService.changeParentOrder(oid, parentOid, preOid);
    }

    @SchemaMapping(field = "changeUseYn")
    public FlmFileFolder.DTO changeUseYn(
            @Argument(name = "oid") String oid, @Argument(name = "useYn") String useYn, GraphQLContext context) {
        return flmFileFolderGqlService.changeUseYn(oid, useYn);
    }
}
