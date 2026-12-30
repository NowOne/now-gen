/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-08-17 10:25:41
 */

package com.nowone.corp.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.corp.persistence.jpa.entity.CorpGroupEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CorpGroupJPARepository extends SearchableJpaRepository<CorpGroupEntity, String> {

    /**
     * root 순서 변경
     * @param compOid
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE CorpGroupEntity cge SET cge.sortOrder = cge.sortOrder + :value
    	      WHERE cge.parentOid IS NULL AND cge.sortOrder > :sortOrder
    		""")
    int incrementRootSortOrder(@Param("sortOrder") Long sortOrder, @Param("value") Integer value);

    /**
     * 부모의 자식중 형제 순서 변경
     * @param compOid
     * @param parentOid
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
       UPDATE CorpGroupEntity cge SET cge.sortOrder = cge.sortOrder + :value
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
    @Query("SELECT cge from CorpGroupEntity cge where cge.oid = :oid")
    Optional<CorpGroupEntity> findByOidForUpdate(@Param("oid") String oid);
}
