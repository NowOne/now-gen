/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 소스 생성일: 2026-11-03 13:31:50
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsTaxonEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * 분류 저장소.
 *
 * <p>조회(루트·직계 자식·자손 prefix·타입 슬러그 조합)는 서비스 계층에서
 * {@code SearchParam} 으로 수행하므로 파생 쿼리 메서드를 두지 않는다.</p>
 *
 * <p>남은 메서드는 트리 구조 유지(형제 정렬 조정)와 행 잠금에 필요하다.</p>
 */
@Repository
public interface CmsTaxonJPARepository extends SearchableJpaRepository<CmsTaxonEntity, String> {

    /**
     * root 순서 변경
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        UPDATE CmsTaxonEntity cge SET cge.sortOrder = cge.sortOrder + :value
    	      WHERE cge.parentOid IS NULL AND cge.sortOrder > :sortOrder
    		""")
    int incrementRootSortOrder(@Param("sortOrder") Long sortOrder, @Param("value") Integer value);

    /**
     * 부모의 자식중 형제 순서 변경
     *
     * @param parentOid
     * @param sortOrder
     * @param value
     * @return
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
       UPDATE CmsTaxonEntity cge SET cge.sortOrder = cge.sortOrder + :value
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
    @Query("SELECT cge from CmsTaxonEntity cge where cge.oid = :oid")
    Optional<CmsTaxonEntity> findByOidForUpdate(@Param("oid") String oid);
}
