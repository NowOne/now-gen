/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-12 12:17:19
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.share.persistence.jpa.entity.ShareDbCacheEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareDbCacheJPARepository extends ShareCacheRows<ShareDbCacheEntity> {

    /** 원자적 소비를 위해 해시와 원본 키가 모두 일치하는 행을 쓰기 잠금한다. 만료 판정은 잠금 후 수행한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM ShareDbCacheEntity e WHERE e.keyHash = :keyHash AND e.cacheKey = :cacheKey")
    Optional<ShareDbCacheEntity> lockByKey(@Param("keyHash") Long keyHash, @Param("cacheKey") byte[] cacheKey);

    // 특정 그룹 전체 삭제 (고속 삭제)
    @Modifying
    @Query("DELETE FROM ShareDbCacheEntity e WHERE e.cacheGroup = :cacheGroup")
    void deleteByCacheGroup(@Param("cacheGroup") String cacheGroup);

    // (key_hash, cache_key)를 이용한 삭제 (단일 행)
    @Modifying
    @Query("DELETE FROM ShareDbCacheEntity e WHERE e.keyHash = :keyHash AND e.cacheKey = :cacheKey")
    void deleteByKeyHashAndCacheKey(@Param("keyHash") Long keyHash, @Param("cacheKey") byte[] cacheKey);
}
