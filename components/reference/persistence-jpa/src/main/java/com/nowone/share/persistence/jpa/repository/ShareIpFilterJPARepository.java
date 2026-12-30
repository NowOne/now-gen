/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-04 18:27:07
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.share.persistence.jpa.entity.ShareIpFilterEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareIpFilterJPARepository extends SearchableJpaRepository<ShareIpFilterEntity, String> {

    /** 변경 전 캐시 키를 결정할 때 같은 행의 다른 쓰기를 커밋 또는 롤백까지 대기시킨다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM ShareIpFilterEntity e WHERE e.oid = :oid")
    Optional<ShareIpFilterEntity> findByOidForUpdate(@Param("oid") String oid);
}
