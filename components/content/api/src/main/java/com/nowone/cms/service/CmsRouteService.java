/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsRoute;

/**
 * CmsRouteService
 *
 */
public interface CmsRouteService extends CmService<CmsRoute.DTO, String> {

    /**
     * 활성 경로를 해석하여 서비스중 콘텐츠와 함께 반환한다.
     *
     * @param locale 선택 로케일
     * @param path 해석할 경로
     * @return 해석 결과 또는 해석 실패 시 null
     * @throws com.nowone.cm.exception.CmException 입력 검증 또는 콘텐츠 소유권 오류
     */
    CmsRoute.ResolveResult resolve(String locale, String path);

    /**
     * 경로 점유를 유지하면서 라우트를 비활성화한다.
     *
     * @param oid 라우트 식별자
     * @return 전환된 라우트
     * @throws com.nowone.cm.exception.CmException 미존재, 소유권 또는 상태 오류
     */
    CmsRoute.DTO disable(String oid);

    /**
     * 비활성 라우트를 재활성화한다.
     *
     * @param oid 라우트 식별자
     * @return 전환된 라우트
     * @throws com.nowone.cm.exception.CmException 미존재, 소유권 또는 상태 오류
     */
    CmsRoute.DTO enable(String oid);

    /**
     * 상태와 무관하게 점유된 exact 경로를 한 건 조회한다.
     *
     * <p>기본 경로 폴백이나 콘텐츠 해석을 하지 않는다. 경로 점유 여부 자체를 확인해야 하는
     * 호출(예: 미리보기 토큰 발급 시 경로 검증)에 사용한다.</p>
     *
     *
     * @param cntLocale 로케일
     * @param cntPath 경로
     * @return 점유된 라우트 또는 null
     */
    CmsRoute.DTO findOccupiedPath(String cntLocale, String cntPath);

    /** 공개 범위의 대표 경로를 발행순으로 조회한다. path를 지정하면 해당 주소만 확인한다. */
    java.util.List<CmsRoute.ResolveResult> site(CmsRoute.Site site, String path, int offset, int size);

    /** 공개된 글의 공유 주소를 만들 때 사용할 게시판을 구한다. */
    String preferredBoard(CmsRoute.Site site, String oid);

    /** 현재 사이트의 공개 대표 주소를 제목 또는 요약으로 검색한다. */
    CmsRoute.Results search(CmsRoute.Site site, String keyword, int offset, int size);
}
