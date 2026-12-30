/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:36
 */
package com.nowone.ct.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.ct.persistence.jpa.entity.CtClientUserEntity;
import org.springframework.stereotype.Repository;

@Repository
public interface CtClientUserJPARepository extends SearchableJpaRepository<CtClientUserEntity, String> {}
