/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-10-13 17:58:01
 */

package com.nowone.login.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.login.persistence.jpa.entity.LoginConfigEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginConfigJPARepository extends SearchableJpaRepository<LoginConfigEntity, String> {}
