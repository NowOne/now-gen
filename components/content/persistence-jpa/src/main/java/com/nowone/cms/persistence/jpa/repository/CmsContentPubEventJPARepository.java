/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CmsContentPubEventJPARepository extends SearchableJpaRepository<CmsContentPubEventEntity, String> {

    /**
     * 예약 시간이 도래했거나 없는 회사별 대기 후보를 페이지 크기로 제한한다.
     *
     * <p>{@code scheduled_time} 이 NULL 이면 즉시 발행 대상이므로, 도래한 예약과 즉시 발행
     * 대상을 하나의 조건 묶음으로 조회한다.</p>
     *
     * <p>조건에 OR 묶음이 있어 {@code SearchParam} 으로는 표현할 수 없다. 조건·정렬을 명시해
     * 조회 의도를 코드에 남긴다. ({@code components/content/GLOSSARY.md} §10)</p>
     *
     * @param pubStatus 발행 상태 (대기 상태)
     * @param now 기준 시각 (epoch millis)
     * @param pageable 페이지 크기 제한
     * @return 대기 후보 목록 (예약 시각 오름차순, 식별자 오름차순)
     */
    @Query("""
            select e
            from CmsContentPubEventEntity e
            where (e.pubStatus = :pubStatus or e.pubStatus = 'APPROVED')
              and e.itemStatus = 'ENABLED'
              and (e.scheduledTime <= :now or e.scheduledTime is null)
            order by e.scheduledTime asc, e.oid asc
            """)
    List<CmsContentPubEventEntity> findDueCandidates(
            @Param("pubStatus") String pubStatus, @Param("now") Long now, Pageable pageable);

    String ACTIVE =
            "e.pubStatus in ('WAITING','APPROVED','SCHEDULED','RUNNING','FAILED','APPROVED_RUNNING','APPROVED_FAILED')";

    /** 활성 예약을 정해진 순서로 하나만 읽는다. */
    @Query("""
            select e from CmsContentPubEventEntity e where e.cntOid = :cnt
            and """ + " " + ACTIVE + " " + """
            and e.itemStatus = 'ENABLED' order by e.scheduledTime, e.oid
            """)
    List<CmsContentPubEventEntity> active(@Param("cnt") String cnt, Pageable page);

    /** 구버전 중단 기록과 명시적 재게시를 구분하기 위해 해당 버전의 마지막 공개 이력을 찾는다. */
    @Query("""
            select e from CmsContentPubEventEntity e where e.cntOid = :cnt and e.revOid = :rev
            and e.pubStatus in ('PUBLISHED','UNPUBLISHED')
            order by coalesce(e.publishedTime, e.insertTime, 0) desc, e.insertTime desc, e.oid desc
            """)
    List<CmsContentPubEventEntity> latestPublication(@Param("cnt") String cnt, @Param("rev") String rev, Pageable page);

    /** 콘텐츠를 먼저 잠그기 위한 스칼라 조회다. */
    @Query("select e.cntOid from CmsContentPubEventEntity e where e.oid = :oid")
    String contentId(@Param("oid") String oid);

    /** 선점 시각이 기한 이전인 처리 중 이벤트만 제한 조회한다. */
    @Query("""
            select e.oid from CmsContentPubEventEntity e where e.pubStatus in ('RUNNING','APPROVED_RUNNING')
            and e.updateTime <= :cutoff and e.itemStatus = 'ENABLED' order by e.updateTime, e.oid
            """)
    List<String> expiredClaims(@Param("cutoff") long cutoff, Pageable page);

    /** 이벤트 행을 배타 잠금하여 동시 선점을 직렬화한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CmsContentPubEventEntity e where e.oid = :oid")
    Optional<CmsContentPubEventEntity> findByOidForUpdate(@Param("oid") String oid);
}
