/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:33:50
 */

package com.nowone.flm.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.flm.cmm.dto.FlmFile;
import java.util.List;

/**
 * FlmFileGqlService
 *
 */
public interface FlmFileGqlService extends GqlService<FlmFile.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 폴더를 변경 하거나 복사한다.
     * @param type  copy or move
     * @param folderOid
     * @param fileIdList
     * @return
     */
    int changeFolder(String type, String folderOid, List<String> fileIdList);
}
