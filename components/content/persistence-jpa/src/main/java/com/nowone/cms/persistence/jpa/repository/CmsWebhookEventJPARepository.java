/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsWebhookEventEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CmsWebhookEventJPARepository extends SearchableJpaRepository<CmsWebhookEventEntity, String> {
    /** 선점과 완료·재시도 전이를 직렬화한다. 파생 쿼리가 아닌 명시적 잠금 조회다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CmsWebhookEventEntity e where e.oid = :oid")
    Optional<CmsWebhookEventEntity> findByOidForUpdate(@Param("oid") String oid);
}
