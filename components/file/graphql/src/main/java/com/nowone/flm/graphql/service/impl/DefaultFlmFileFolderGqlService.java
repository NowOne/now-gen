/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.graphql.service.FlmFileFolderGqlService;
import com.nowone.flm.service.FlmFileFolderService;
import org.springframework.stereotype.Service;

@Service("defaultFlmFileFolderGqlService")
public class DefaultFlmFileFolderGqlService extends AbstractGqlService<FlmFileFolder.DTO, String>
        implements FlmFileFolderGqlService {

    protected final FlmFileFolderService flmFileFolderService;

    public DefaultFlmFileFolderGqlService(FlmFileFolderService flmFileFolderService) {
        super(flmFileFolderService);

        this.flmFileFolderService = flmFileFolderService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public FlmFileFolder.DTO add(FlmFileFolder.DTO dto) {

        if (dto.getOwnerOid() == null) {
            dto = dto.toBuilder().ownerOid(dto.getLoginOid()).build();
        }

        return service.add(dto);
    }

    @Override
    public FlmFileFolder.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        return flmFileFolderService.changeParentOrder(oid, parentOid, preOid);
    }

    @Override
    public FlmFileFolder.DTO changeUseYn(String oid, String useYn) {
        return flmFileFolderService.changeUseYn(oid, useYn);
    }
}
