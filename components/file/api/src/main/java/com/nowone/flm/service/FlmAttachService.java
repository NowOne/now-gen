/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.service;

import com.nowone.cm.service.CmService;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import java.util.List;

/**
 * FlmAttachService
 *
 */
public interface FlmAttachService extends CmService<FlmAttach.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 파일 추가
     * @param itemDTO
     * @return
     */
    FlmFileItem.DTO saveItem(FlmFileItem.DTO itemDTO);

    /**
     * 아이템 삭제
     * @param dto
     * @return
     */
    FlmFileItem.DTO removeItem(FlmFileItem.DTO dto);

    /** 지정한 첨부 그룹의 활성 항목만 반환한다. */
    List<FlmFileItem.DTO> activeItems(String groupOid);

    FlmFileItem.DTO getItem(String itemOid);
}
