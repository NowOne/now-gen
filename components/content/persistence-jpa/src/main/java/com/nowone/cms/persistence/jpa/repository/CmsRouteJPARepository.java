/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CmsRouteJPARepository extends SearchableJpaRepository<CmsRouteEntity, String> {
    /**
     * 라우트를 잠근다.
     * @param oid 식별자
     * @return 일치 행
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CmsRouteEntity r where r.oid = :oid")
    Optional<CmsRouteEntity> findByOidForUpdate(@Param("oid") String oid);

    /**
     * 조합의 모든 행을 고정 순서로 잠근다.
     * @param cntOid 콘텐츠
     * @param cntLocale 로케일
     * @return 식별자 오름차순 행 목록
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CmsRouteEntity r where r.cntOid = :cntOid"
            + " and r.cntLocale = :cntLocale order by r.oid asc")
    List<CmsRouteEntity> findByCntOidAndCntLocaleForUpdate(
            @Param("cntOid") String cntOid, @Param("cntLocale") String cntLocale);
}
