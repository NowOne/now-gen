/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsContentBoard;

/**
 * CmsContentBoardRepository
 *
 */
public interface CmsContentBoardRepository extends CmRepository<CmsContentBoard.DTO, String> {
    /** 사내 글을 해제한 뒤 다른 게시판에 재연결하는 경우까지 검사한다. */
    boolean conflictsWithStaffBoard(String cntOid, String boardOid, boolean staff);
}
