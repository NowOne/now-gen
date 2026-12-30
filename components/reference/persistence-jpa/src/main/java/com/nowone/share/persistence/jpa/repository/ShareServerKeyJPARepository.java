/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.share.persistence.jpa.entity.ShareServerKeyEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareServerKeyJPARepository extends SearchableJpaRepository<ShareServerKeyEntity, String> {

    /** 해당 유형의 최대 버전을 조회한다. 발급 이력이 없거나 버전이 모두 null이면 0이다. */
    @Query("SELECT COALESCE(MAX(s.keyVersion), 0) FROM ShareServerKeyEntity s WHERE s.keyType = :keyType")
    int findMaxVersionByKeyType(@Param("keyType") String keyType);

    // @Modifying(clearAutomatically = true)
    @Modifying
    @Query("UPDATE ShareServerKeyEntity ssk SET ssk.itemStatus = 'DISABLED' WHERE ssk.keyType = :keyType")
    int updateDisable(@Param("keyType") String keyType);
}
