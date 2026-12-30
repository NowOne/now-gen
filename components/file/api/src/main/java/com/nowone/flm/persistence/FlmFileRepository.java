/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.flm.cmm.dto.FlmFile;
import java.util.List;

/**
 * FlmFileRepository
 *
 */
public interface FlmFileRepository extends CmRepository<FlmFile.DTO, String> {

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
