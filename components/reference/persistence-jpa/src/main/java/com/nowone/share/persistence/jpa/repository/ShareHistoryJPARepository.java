/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareHistoryJPARepository extends SearchableJpaRepository<ShareHistoryEntity, String> {

    /** 원본 참조와 대상별 버전 인덱스를 각각 사용하도록 두 조건을 독립된 존재 검사로 조회한다. */
    @Query("""
            select case when exists (
                select 1 from ShareHistoryEntity r
                where r.rollbackOid = :oid and r.actionType = :rollbackAction
            ) or exists (
                select 1 from ShareHistoryEntity h
                where h.targetType = :targetType and h.targetOid = :targetOid
                  and h.targetVersion >= :version and h.oid <> :oid
            ) then true else false end
            """)
    boolean hasRollbackConflict(
            @Param("oid") String oid,
            @Param("rollbackAction") String rollbackAction,
            @Param("targetType") String targetType,
            @Param("targetOid") String targetOid,
            @Param("version") Integer version);

    // 현재 MAX(targetVersion)를 조회하고, NULL일 경우 0을 반환한 후 1을 더하는 쿼리
    @Query(
            value = "SELECT COALESCE(MAX(a.targetVersion), 0) + 1 FROM ShareHistoryEntity a "
                    + " WHERE a.targetType = :targetType  AND a.targetOid  = :targetOid")
    Integer findNextTargetVersion(@Param("targetType") String targetType, @Param("targetOid") String targetOid);

    // null 대상 식별자 행의 버전 채번 경로로, ShareHistoryJPAdapterRepository에서 사용한다.
    @Query(
            value = "SELECT COALESCE(MAX(a.targetVersion), 0) + 1 FROM ShareHistoryEntity a "
                    + "WHERE a.targetType = :targetType AND a.targetOid IS NULL")
    Integer findNextTargetVersionWithoutOid(@Param("targetType") String targetType);
}
