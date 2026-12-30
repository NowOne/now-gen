/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.service;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.cm.service.CmService;

/**
 * Interface
 * @Resource(name="${bean.am.permsubject.service:defaultAmPermSubjectService}")
 */
public interface AmPermSubjectService extends CmService<AmPermSubject.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 조건 COUTN를 수정한다.
     * @param oid
     * @return
     */
    public int updateCondCount(String oid);

    /**
     * condition 추가
     * @param dto
     * @return
     */
    AmPermSubjectCond.DTO addCond(AmPermSubjectCond.DTO dto);

    /**
     * condition 삭제
     * @param oid
     * @return
     */
    AmPermSubjectCond.DTO removeCond(String oid);
}
