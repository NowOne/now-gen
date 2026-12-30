/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.persistence.jpa.repository;

import com.nowone.am.persistence.jpa.entity.AmResourceEntity;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AmResourceJPARepository extends SearchableJpaRepository<AmResourceEntity, String> {

    /**
     * root 순서 변경
     *
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE AmResourceEntity cge SET cge.sortOrder = cge.sortOrder + :value
    	      WHERE cge.parentOid IS NULL AND cge.sortOrder > :sortOrder
    		""")
    int incrementRootSortOrder(@Param("sortOrder") Long sortOrder, @Param("value") Integer value);

    /**
     * 부모의 자식중 형제 순서 변경
     * @param parentOid
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
       UPDATE AmResourceEntity cge SET cge.sortOrder = cge.sortOrder + :value
    	WHERE cge.parentOid = :parentOid AND cge.sortOrder > :sortOrder
    """)
    int incrementSiblingSortOrder(
            @Param("parentOid") String parentOid, @Param("sortOrder") Long sortOrder, @Param("value") Integer value);

    /**
     * oid에 lock을 걸기 위해서
     * @param oid
     * @return
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cge from AmResourceEntity cge where cge.oid = :oid")
    Optional<AmResourceEntity> findByOidForUpdate(@Param("oid") String oid);
}
