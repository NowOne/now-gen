/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-21 14:34:57
 */

package com.nowone.flm.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.flm.persistence.jpa.entity.FlmAttachEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface FlmAttachJPARepository extends SearchableJpaRepository<FlmAttachEntity, String> {}
