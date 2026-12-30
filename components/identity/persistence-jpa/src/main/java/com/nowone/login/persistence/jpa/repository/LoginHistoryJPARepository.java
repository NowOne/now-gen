/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-30 11:49:21
 */

package com.nowone.login.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.login.persistence.jpa.entity.LoginHistoryEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginHistoryJPARepository extends SearchableJpaRepository<LoginHistoryEntity, String> {}
