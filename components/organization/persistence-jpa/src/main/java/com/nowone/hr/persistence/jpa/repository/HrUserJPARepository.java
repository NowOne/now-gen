/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface HrUserJPARepository extends SearchableJpaRepository<HrUserEntity, String> {

    /**
     * userId를 이용해서 Oid를  가져오는 기능
     * @param userId
     * @return
     */
    @Query("select u.oid from HrUserEntity u where u.userId = :userId")
    Optional<String> findOidByUserId(@Param("userId") String userId);

    /** 소속이 없는 첫 등록도 같은 사용자 단위로 처리하도록 쓰기 트랜잭션 종료까지 사용자 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from HrUserEntity u where u.oid = :oid")
    Optional<HrUserEntity> findByOidForUpdate(@Param("oid") String oid);
}
