/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-14 11:56:33
 */

package com.nowone.share.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.share.persistence.jpa.entity.ShareAuthCodeEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareAuthCodeJPARepository extends SearchableJpaRepository<ShareAuthCodeEntity, String> {}
