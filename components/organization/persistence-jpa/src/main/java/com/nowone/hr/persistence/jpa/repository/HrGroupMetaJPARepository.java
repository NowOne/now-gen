/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupMetaEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface HrGroupMetaJPARepository extends SearchableJpaRepository<HrGroupMetaEntity, String> {}
