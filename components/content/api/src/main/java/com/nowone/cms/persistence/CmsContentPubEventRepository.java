/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import java.util.List;

/**
 * CmsContentPubEventRepository
 *
 */
public interface CmsContentPubEventRepository extends CmRepository<CmsContentPubEvent.DTO, String> {

    /** 현재 스키마에서 회사의 처리 시각이 도래한 대기 후보를 제한 조회한다. */
    List<CmsContentPubEvent.DTO> findDue(long now, int limit);

    /** 호출자 트랜잭션이 종료될 때까지 이벤트 행을 잠근다. */
    CmsContentPubEvent.DTO getForUpdate(String oid);

    // 소스 생성후 추가된 메소드  =========================================================

}
