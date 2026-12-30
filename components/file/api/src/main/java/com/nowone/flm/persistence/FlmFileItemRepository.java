/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.flm.cmm.dto.FlmFileItem;
import java.util.List;

/**
 * FlmFileItemRepository
 *
 */
public interface FlmFileItemRepository extends CmRepository<FlmFileItem.DTO, String> {

    /** 현재 회사의 정리 대상 임시 로컬 업로드 후보를 반환한다. */
    List<FlmFileItem.DTO> expiredTemporary(long cutoff, int limit);
}
