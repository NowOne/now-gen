/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface HrGroupJPARepository extends SearchableJpaRepository<HrGroupEntity, String> {

    /** 부모 잠금 대기 중 확정된 순번을 읽는다. 유일 키와 동일하게 상태와 유형은 제한하지 않는다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from HrGroupEntity g where g.parentOid = :parentOid and g.sortOrder = :sortOrder")
    List<HrGroupEntity> findByOrderForUpdate(@Param("parentOid") String parentOid, @Param("sortOrder") long sortOrder);

    /** 루트의 부모는 NULL이므로 일반 형제 조회와 분리한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select g from HrGroupEntity g
            where g.parentOid is null and g.sortOrder > :sortOrder
            order by g.sortOrder desc, g.oid
            """)
    List<HrGroupEntity> lockRootsAfter(@Param("sortOrder") long sortOrder);

    /** 기준 뒤의 형제만 순번 내림차순으로 잠가 한 행씩 옮기는 동안 대상 범위를 유지한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select g from HrGroupEntity g
            where g.parentOid = :parentOid and g.sortOrder > :sortOrder
            order by g.sortOrder desc, g.oid
            """)
    List<HrGroupEntity> lockSiblingsAfter(@Param("parentOid") String parentOid, @Param("sortOrder") long sortOrder);

    /** 바로 다음 행이 비워진 위치를 사용하도록 잠근 OID별로 즉시 반영하고 캐시된 순번을 비운다. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update HrGroupEntity g set g.sortOrder = g.sortOrder + :value where g.oid = :oid")
    int shiftSortOrder(@Param("oid") String oid, @Param("value") int value);

    /** 그룹 변경 전에 대상 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cge from HrGroupEntity cge where cge.oid = :oid")
    Optional<HrGroupEntity> findByOidForUpdate(@Param("oid") String oid);
}
