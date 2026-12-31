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

    /** 활성 예약을 조회한다. 콘텐츠 행을 먼저 잠근 뒤 변경한다. */
    CmsContentPubEvent.DTO active(String cntOid);

    /** 해당 버전의 가장 최근 발행 또는 게시 중단 이력을 반환한다. */
    CmsContentPubEvent.DTO latestPublication(String cntOid, String revOid);

    /** 잠금 순서가 뒤집히거나 잠금 전에 읽은 이벤트 엔티티가 캐시되지 않도록 키만 읽는다. */
    String contentId(String oid);

    /** 처리 기한이 지난 선점 후보의 키만 조회한다. */
    List<String> expiredClaims(long before, int limit);

    /** 현재 스키마에서 회사의 처리 시각이 도래한 대기 후보를 제한 조회한다. */
    List<CmsContentPubEvent.DTO> findDue(long now, int limit);

    /** 호출자 트랜잭션이 종료될 때까지 이벤트 행을 잠근다. */
    CmsContentPubEvent.DTO getForUpdate(String oid);

    // 소스 생성후 추가된 메소드  =========================================================

}
