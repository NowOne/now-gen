/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:33:50
 */

package com.nowone.flm.graphql.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.controller.AbstractBaseMutationGqlController;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.graphql.service.FlmFileGqlService;
import graphql.GraphQLContext;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

@Controller("flmFileMutationGqlController")
@SchemaMapping(typeName = "FlmFileMutation")
public class FlmFileMutationGqlController
        extends AbstractBaseMutationGqlController<FlmFile.DTO, FlmFile.Input, String> {

    protected final FlmFileGqlService flmFileGqlService;

    public FlmFileMutationGqlController(FlmFileGqlService flmFileGqlService, LoggedInfoService loggedInfoService) {
        super(flmFileGqlService, loggedInfoService);

        this.flmFileGqlService = flmFileGqlService;
    }

    @Override
    protected FlmFile.DTO inputToDTO(FlmFile.Input input) {
        applyAuditUser(input);
        return input.toDTO();
    }

    @Override
    protected FlmFile.DTO idToDTO(String oid) {

        CmUserInfo userInfo = loggedInfoService.loginUser();

        String userOid = null;
        if (userInfo != null) {
            userOid = userInfo.getOid();
        }

        return FlmFile.DTO.builder().oid(oid).deleteUser(userOid).build();
    }

    @MutationMapping(name = "flmFile")
    public FlmFileMutationGate gateMutation() {
        return FlmFileMutationGate.INSTANCE;
    }

    public static final class FlmFileMutationGate {

        private static final FlmFileMutationGate INSTANCE = new FlmFileMutationGate();

        private FlmFileMutationGate() {}
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @SchemaMapping(field = "changeFolder")
    public List<String> changeFolder(
            @Argument(name = "type") String type,
            @Argument(name = "folderOid") String folderOid,
            @Argument(name = "fileIdList") List<String> fileIdList,
            GraphQLContext context) {

        flmFileGqlService.changeFolder(type, folderOid, fileIdList);

        return fileIdList;
    }
}
