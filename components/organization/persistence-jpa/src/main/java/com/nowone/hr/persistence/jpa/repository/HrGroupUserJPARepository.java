/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.hr.persistence.jpa.entity.HrGroupUserEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface HrGroupUserJPARepository extends SearchableJpaRepository<HrGroupUserEntity, String> {

    /** 활성 그룹의 현재 대표와 유효한 일반 소속을 합쳐 그룹별로 사용자를 한 번씩 센다. */
    @Query("""
            select new com.nowone.cm.dto.KeyValueDTO(r.groupOid, count(distinct r.userOid))
            from HrGroupUserEntity r
            where r.hrGroup.groupType = :groupType and r.hrGroup.itemStatus = 'ENABLED'
              and r.itemStatus = 'ENABLED'
              and (r.orgYn = 'Y' or (r.orgYn = 'N' and r.startTime <= :atTime
                   and coalesce(nullif(r.endTime, 0L), :openEnd) > :atTime))
            group by r.groupOid
            """)
    List<KeyValueDTO<Long>> findUserCount(
            @Param("groupType") String groupType, @Param("atTime") long atTime, @Param("openEnd") long openEnd);

    /** 잠금 순서를 정하기 위해 소속 엔티티를 미리 읽지 않고 현재 소유자 OID만 조회한다. */
    @Query("select r.userOid from HrGroupUserEntity r where r.oid = :oid")
    Optional<String> findUserOidByOid(@Param("oid") String oid);

    /** 같은 쓰기 트랜잭션에서 사용자를 먼저 잠근 뒤 퇴사 정리 대상인 활성 일반 소속을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select r from HrGroupUserEntity r where r.userOid = :userOid and r.orgYn = 'N' and r.itemStatus = 'ENABLED'")
    List<HrGroupUserEntity> findActiveAdditionalForUpdate(@Param("userOid") String userOid);

    /** 사용자 잠금 후 활성 대표를 잠근다. 중복을 판별할 수 있도록 첫 두 행까지 요청한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select r from HrGroupUserEntity r where r.userOid = :userOid and r.orgYn = 'Y' and r.itemStatus = 'ENABLED'")
    List<HrGroupUserEntity> findRepresentativesForUpdate(@Param("userOid") String userOid, Pageable pageable);

    /** 검증한 대표 소속만 해제하고 실제로 변경된 행 수를 돌려준다. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE HrGroupUserEntity u " + "SET u.orgYn = 'N', u.itemStatus = 'ENABLED' "
            + "WHERE u.oid = :oid AND u.userOid = :userOid AND u.orgYn = 'Y' AND u.itemStatus = 'ENABLED'")
    int invalidateCurrentRepresentativeDeptByUserOid(@Param("userOid") String userOid, @Param("oid") String oid);

    /** 사용자 잠금 후 반열림 구간과 교차하는 활성 행을 읽는다. 집계 쿼리에 잠금을 걸지 않는다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM HrGroupUserEntity c " + "WHERE c.userOid = :userOid AND c.groupOid = :groupOid "
            + "AND c.orgYn = 'N' AND c.itemStatus = 'ENABLED' "
            + "AND (:excludeOid is null or c.oid <> :excludeOid) "
            + "AND c.startTime < :endTime AND COALESCE(NULLIF(c.endTime, 0L), :openEnd) > :startTime")
    List<HrGroupUserEntity> findOverlappingAdditionalGroup(
            @Param("userOid") String userOid,
            @Param("groupOid") String groupOid,
            @Param("startTime") Long startTime,
            @Param("endTime") Long endTime,
            @Param("excludeOid") String excludeOid,
            @Param("openEnd") Long openEnd);
}
