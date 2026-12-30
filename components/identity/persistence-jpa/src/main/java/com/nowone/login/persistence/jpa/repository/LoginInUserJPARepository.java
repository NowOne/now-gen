/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.login.persistence.jpa.entity.LoginInUserEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginInUserJPARepository extends SearchableJpaRepository<LoginInUserEntity, String> {

    /** 만료 전환에 성공한 최초 요청만 갱신 행을 돌려준다. */
    @Modifying(flushAutomatically = true)
    @Query("update LoginInUserEntity s set s.expiredYn = 'Y', s.itemStatus = 'DISABLED', "
            + "s.expiredCause = :cause, s.expiredTime = :now, s.lastConnTime = :now, s.updateTime = :now, s.updateUser = :actor "
            + "where s.compOid = :compOid and s.userOid = :userOid "
            + "and (s.expiredYn is null or upper(s.expiredYn) <> 'Y') "
            + "and (:allSessions = true or s.oid = :oid)")
    int expireActive(
            @Param("compOid") String compOid,
            @Param("userOid") String userOid,
            @Param("oid") String oid,
            @Param("allSessions") boolean allSessions,
            @Param("cause") String cause,
            @Param("actor") String actor,
            @Param("now") long now);
}
