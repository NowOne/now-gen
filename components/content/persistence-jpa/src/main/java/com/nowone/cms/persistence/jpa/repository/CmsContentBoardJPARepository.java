/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소드의 저작권은 NowOne에게 합니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
 */
package com.nowone.cms.persistence.jpa.repository;

import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import org.springframework.stereotype.Repository;

/**
 * 콘텐츠-게시판 매핑 저장소.
 *
 * <p>조회(조합·콘텐츠별·대표 여부·게시판별 활성)는 서비스 계층에서 {@code SearchParam} 으로
 * 수행하므로 파생 쿼리 메서드를 두지 않는다.</p>
 */
@Repository
public interface CmsContentBoardJPARepository extends SearchableJpaRepository<CmsContentBoardEntity, String> {}
