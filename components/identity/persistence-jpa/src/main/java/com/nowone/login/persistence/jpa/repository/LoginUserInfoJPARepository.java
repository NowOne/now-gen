/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.login.persistence.jpa.entity.LoginUserInfoEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginUserInfoJPARepository extends SearchableJpaRepository<LoginUserInfoEntity, String> {

    /**
     * userId를 이용해서 Oid를  가져오는 기능
     * @param userId
     * @return
     */
    @Query("select u.oid from LoginUserInfoEntity u where u.userId = :userId")
    Optional<String> findOidByUserId(@Param("userId") String userId);

    /** 기존 로그인 계정의 OID와 다른 연관 정보를 보존한다. */
    @Modifying(flushAutomatically = true)
    @Query("update LoginUserInfoEntity u set u.userId = :archivedId, u.loginStatus = 'OUT', "
            + "u.hrAccessYn = 'N', u.updateTime = :now "
            + "where u.oid = :oid and u.compOid = :compOid and u.userId = :expectedId")
    int releaseRetiredLoginId(
            @Param("oid") String oid,
            @Param("compOid") String compOid,
            @Param("expectedId") String expectedId,
            @Param("archivedId") String archivedId,
            @Param("now") long now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update LoginUserInfoEntity u set u.loggedCount = "
            + "case when coalesce(u.loggedCount, 0) + :delta < 0 then 0 else coalesce(u.loggedCount, 0) + :delta end, "
            + "u.updateTime = :now "
            + "where u.oid = :oid")
    int updateLoggedCount(@Param("oid") String oid, @Param("delta") int delta, @Param("now") long now);

    /** 계정의 현재 값과 행 잠금을 함께 조회한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from LoginUserInfoEntity u where u.oid = :oid")
    Optional<LoginUserInfoEntity> lockAccount(@Param("oid") String oid);
}
