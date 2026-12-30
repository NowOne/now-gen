/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 16:04:52
 */

package com.nowone.corp.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.corp.persistence.jpa.entity.CorpSchemaEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface CorpSchemaJPARepository extends SearchableJpaRepository<CorpSchemaEntity, String> {}
