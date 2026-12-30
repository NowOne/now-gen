/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CmsContentJPARepository extends SearchableJpaRepository<CmsContentEntity, String> {

    /**
     * 콘텐츠를 행 잠금으로 조회한다.
     *
     * <p>동일 콘텐츠에 대한 동시 저장을 직렬화할 때 사용한다. 리비전 버전 할당과 작업중 리비전
     * 포인터 이동은 이 잠금을 획득한 상태에서 수행해야 한다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 잠금된 콘텐츠. 없으면 빈 Optional
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CmsContentEntity c where c.oid = :oid")
    Optional<CmsContentEntity> findByOidForUpdate(@Param("oid") String oid);
}
