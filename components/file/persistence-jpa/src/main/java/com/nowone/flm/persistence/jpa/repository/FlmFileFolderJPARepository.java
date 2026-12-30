/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-06 10:08:56
 */

package com.nowone.flm.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.flm.persistence.jpa.entity.FlmFileFolderEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FlmFileFolderJPARepository extends SearchableJpaRepository<FlmFileFolderEntity, String> {

    /**
     * root 순서 변경
     * @param compOid
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE FlmFileFolderEntity cge SET cge.sortOrder = cge.sortOrder + :value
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
       UPDATE FlmFileFolderEntity cge SET cge.sortOrder = cge.sortOrder + :value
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
    @Query("SELECT cge from FlmFileFolderEntity cge where cge.oid = :oid")
    Optional<FlmFileFolderEntity> findByOidForUpdate(@Param("oid") String oid);
}
