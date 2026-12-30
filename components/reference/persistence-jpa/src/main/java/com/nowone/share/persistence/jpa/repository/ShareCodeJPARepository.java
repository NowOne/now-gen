/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-02 11:47:42
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.share.persistence.jpa.entity.ShareCodeEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareCodeJPARepository extends SearchableJpaRepository<ShareCodeEntity, String> {

    /** 유형 내 최대 정렬 순번을 조회한다. 순번이 있는 행이 없으면 0을 반환한다. */
    @Query("SELECT COALESCE(MAX(c.sortOrder), 0L) FROM ShareCodeEntity c WHERE c.codeType = :codeType")
    long findMaxSortOrderByCodeType(@Param("codeType") String codeType);

    /** 변경 전 캐시 키를 결정할 때 같은 행의 다른 쓰기를 커밋 또는 롤백까지 대기시킨다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM ShareCodeEntity e WHERE e.oid = :oid")
    Optional<ShareCodeEntity> findByOidForUpdate(@Param("oid") String oid);
}
