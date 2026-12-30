/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 16:04:52
 */

package com.nowone.corp.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.corp.cmm.dto.CorpSchema;

/**
 * Interface
 * @Resource(name="${bean.corp.schema.repository:corpSchemaJPAdapterRepository}")
 */
public interface CorpSchemaRepository extends CmRepository<CorpSchema.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
