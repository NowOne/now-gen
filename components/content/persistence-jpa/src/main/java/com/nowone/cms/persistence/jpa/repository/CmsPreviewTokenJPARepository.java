/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsPreviewTokenEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface CmsPreviewTokenJPARepository extends SearchableJpaRepository<CmsPreviewTokenEntity, String> {}
