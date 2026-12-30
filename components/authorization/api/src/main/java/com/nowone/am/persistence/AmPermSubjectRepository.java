/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.persistence;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.cm.persistence.CmRepository;

/**
 * Interface
 * @Resource(name="${bean.am.permsubject.repository:amPermSubjectJPAdapterRepository}")
 */
public interface AmPermSubjectRepository extends CmRepository<AmPermSubject.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

}
