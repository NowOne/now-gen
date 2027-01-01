/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:31:42
 */

package com.nowone.flm.service;

import com.nowone.cm.service.CmService;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import java.util.List;

/**
 * FlmFileService
 *
 */
public interface FlmFileService extends CmService<FlmFile.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 파일을 저장한다.
     * @param folderOid
     * @param itemDTO
     * @param isParsing  block, chunk 여부
     * @return
     */
    FlmFile.DTO saveFile(String folderOid, FlmFileItem.DTO itemDTO, boolean isParsing);

    /**
     * 폴더를 변경 하거나 복사한다.
     * @param type  copy or move
     * @param folderOid
     * @param fileIdList
     * @return
     */
    int changeFolder(String type, String folderOid, List<String> fileIdList);

    /** 접근이 확인된 논리 파일의 고정 버전 또는 등록 시각까지의 마지막 항목을 조회한다. */
    FlmFileItem.DTO revision(String fileOid, Integer version, Long at);
}
