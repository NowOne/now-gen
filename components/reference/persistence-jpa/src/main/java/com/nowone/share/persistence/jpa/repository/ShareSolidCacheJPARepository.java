/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-02-15 07:56:21
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareSolidCacheJPARepository extends ShareCacheRows<ShareSolidCacheEntity> {

    // 특정 그룹 전체 삭제 (고속 삭제)
    @Transactional
    @Modifying
    @Query("DELETE FROM ShareSolidCacheEntity e WHERE e.cacheGroup = :cacheGroup")
    void deleteByCacheGroup(@Param("cacheGroup") String cacheGroup);

    // (key_hash, cache_key)를 이용한 삭제 (단일 행)
    @Modifying
    @Transactional
    @Query("DELETE FROM ShareSolidCacheEntity e WHERE e.keyHash = :keyHash AND e.cacheKey = :cacheKey")
    void deleteByKeyHashAndCacheKey(@Param("keyHash") Long keyHash, @Param("cacheKey") byte[] cacheKey);
}
