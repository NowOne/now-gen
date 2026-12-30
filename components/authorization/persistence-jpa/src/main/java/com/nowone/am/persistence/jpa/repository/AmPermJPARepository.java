/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
 */

package com.nowone.am.persistence.jpa.repository;

import com.nowone.am.persistence.jpa.entity.AmPermEntity;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AmPermJPARepository extends SearchableJpaRepository<AmPermEntity, String> {}
