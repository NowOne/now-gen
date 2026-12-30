/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */
package com.nowone.ct.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.ct.persistence.jpa.entity.CtClientEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CtClientJPARepository extends SearchableJpaRepository<CtClientEntity, String> {

    /**
     * userId를 이용해서 Oid를  가져오는 기능
     * @param userId
     * @return
     */
    @Query("select c.oid from CtClientEntity c where c.clientId = :clientId")
    Optional<String> findOidByClientId(@Param("clientId") String clientId);
}
