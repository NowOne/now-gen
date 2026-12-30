/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 11:09:23
 */

package com.nowone.corp.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.corp.persistence.jpa.entity.CorpCompanyEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CorpCompanyJPARepository extends SearchableJpaRepository<CorpCompanyEntity, String> {

    @Query("select cc.oid, cc.compName from CorpCompanyEntity cc where cc.oid in :oids")
    List<Object[]> findOidNames(@Param("oids") List<String> oids);

    /**
     * compId를 이용해서 Oid를  가져오는 기능
     * @param compId
     * @return
     */
    @Query("select c.oid from CorpCompanyEntity c where c.compId = :compId")
    Optional<String> findOidByCompId(@Param("compId") String compId);
}
