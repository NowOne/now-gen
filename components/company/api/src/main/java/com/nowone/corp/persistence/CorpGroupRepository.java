/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-08-17 10:25:41
 */

package com.nowone.corp.persistence;

import com.nowone.cm.persistence.CmTreeRepository;
import com.nowone.corp.cmm.dto.CorpGroup;

/**
 * Interface
 * @Resource(name="${bean.corp.group.repository:corpGroupJPAdapterRepository}")
 */
public interface CorpGroupRepository extends CmTreeRepository<CorpGroup.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
