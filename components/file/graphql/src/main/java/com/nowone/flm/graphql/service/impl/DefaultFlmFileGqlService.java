/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.graphql.service.FlmFileGqlService;
import com.nowone.flm.service.FlmFileService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultFlmFileGqlService")
public class DefaultFlmFileGqlService extends AbstractGqlService<FlmFile.DTO, String> implements FlmFileGqlService {

    protected final FlmFileService flmFileService;

    public DefaultFlmFileGqlService(FlmFileService flmFileService) {
        super(flmFileService);

        this.flmFileService = flmFileService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public int changeFolder(String type, String folderOid, List<String> fileIdList) {
        return flmFileService.changeFolder(type, folderOid, fileIdList);
    }
}
