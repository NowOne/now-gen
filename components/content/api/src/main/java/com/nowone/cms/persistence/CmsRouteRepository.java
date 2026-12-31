/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.cms.cmm.dto.CmsRoute;
import java.util.List;

/**
 * CmsRouteRepository
 *
 */
public interface CmsRouteRepository extends CmRepository<CmsRoute.DTO, String> {

    /**
     * 라우트를 행 잠금으로 조회한다.
     * @param oid 라우트 식별자
     * @return 라우트 또는 null
     */
    CmsRoute.DTO findByOidForUpdate(String oid);

    /**
     * 콘텐츠 잠금 이후 조합의 라우트를 식별자 오름차순으로 잠근다.
     *
     * @param cntOid 콘텐츠
     * @param cntLocale 로케일
     * @return 잠근 라우트 목록
     */
    List<CmsRoute.DTO> findByCntOidAndCntLocaleForUpdate(String cntOid, String cntLocale);

    /** 사이트 설정 없이 직접 경로를 해석할 때 사내 글을 제외한다. */
    boolean hasStaffBoard(String cntOid);

    /** 지정한 사이트의 게시판과 로케일에 속하는 활성 대표 경로 후보만 조회한다. */
    List<CmsRoute.DTO> siteRoutes(CmsRoute.Site site, String path, int offset, int size);

    /** 공개 리비전을 함께 조회한다. 경로만 제공하는 기존 구현은 서비스가 공개본을 확인하도록 본문을 비운다. */
    default List<CmsRoute.ResolveResult> siteResults(CmsRoute.Site site, String path, int offset, int size) {
        return siteRoutes(site, path, offset, size).stream()
                .map(route -> new CmsRoute.ResolveResult(route, null))
                .toList();
    }

    /** 공개 조회를 통과한 콘텐츠별로 사이트 설정 순서상 첫 활성 게시판을 구한다. */
    java.util.Map<String, String> preferredBoards(CmsRoute.Site site, List<String> ids);

    /** 현재 사이트의 공개 대표 주소를 제목 또는 요약으로 검색한다. */
    CmsRoute.Results search(CmsRoute.Site site, String keyword, int offset, int size);
}
