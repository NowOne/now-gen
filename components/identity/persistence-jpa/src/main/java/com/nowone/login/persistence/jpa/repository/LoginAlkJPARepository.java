/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.login.persistence.jpa.entity.LoginAlkEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface LoginAlkJPARepository extends SearchableJpaRepository<LoginAlkEntity, String> {}
