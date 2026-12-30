/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.flm.cmm.dto.FlmAttach;

/**
 * FlmAttachRepository
 *
 */
public interface FlmAttachRepository extends CmRepository<FlmAttach.DTO, String> {

    /** 첨부 확정과 취소의 선후 관계를 정한다. 등록 전의 그룹이면 null을 반환한다. */
    FlmAttach.DTO getForUpdate(String oid);
}
