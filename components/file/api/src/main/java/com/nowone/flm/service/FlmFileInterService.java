/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-07-12 10:06:56
 */

package com.nowone.flm.service;

import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;

/**
 * FlmFileInterService
 *
 */
public interface FlmFileInterService {

    FlmFile.DTO saveFile(String folderOid, FlmFileItem.DTO dto, boolean isParsing);

    FlmFile.DTO removeFile(String fileOid);

    FlmFile.DTO getFile(String fileOid);

    FlmFileItem.DTO saveAttach(FlmFileItem.DTO dto);

    FlmFileItem.DTO removeAttach(FlmFileItem.DTO dto);

    FlmFileItem.DTO getAttachItem(String itemOid);
}
