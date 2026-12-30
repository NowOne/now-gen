/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소드의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentTaxonEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * 콘텐츠-분류 매핑 저장소.
 *
 * <p>조회(조합·리비전 범위·분류별 활성)는 서비스 계층에서 {@code SearchParam} 으로
 * 수행하므로 파생 쿼리 메서드를 두지 않는다.</p>
 *
 * <p>단, 콘텐츠가 수정되어 작업중 리비전이 이동하면 매핑의 {@code rev_oid} 도 함께
 * 이동해야 하므로, 이 경우만 일괄 갱신 쿼리를 사용한다.</p>
 */
@Repository
public interface CmsContentTaxonJPARepository extends SearchableJpaRepository<CmsContentTaxonEntity, String> {

    /**
     * 특정 콘텐츠의 활성 매핑이 가리키는 리비전을 일괄 갱신한다.
     *
     * <p>콘텐츠가 수정되면 작업중 리비전(draft) 포인터가 새 리비전으로 이동한다.
     * 관리자 화면의 분류별 목록은 매핑의 {@code rev_oid} 를 따라가므로, 같은 트랜잭션에서
     * 활성 매핑도 새 리비전으로 옮겨야 목록과 실제 작업 내용이 어긋나지 않는다.</p>
     *
     * @param cntOid 콘텐츠 OID
     * @param revOid 새 작업중 리비전 OID
     * @param updateTime 갱신 시각
     * @param itemStatus 갱신 대상 매핑 상태 (활성 매핑만)
     * @return 갱신된 행 수
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update CmsContentTaxonEntity e
               set e.revOid = :revOid, e.updateTime = :updateTime
             where e.cntOid = :cntOid and e.itemStatus = :itemStatus
            """)
    int updateRevOidByCntOid(
            @Param("cntOid") String cntOid,
            @Param("revOid") String revOid,
            @Param("updateTime") Long updateTime,
            @Param("itemStatus") String itemStatus);
}
