/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import java.util.List;

/**
 * CmsPreviewTokenGqlService
 *
 * <p>미리보기 토큰의 도메인 조작 계약이다. 생성된 범용 CRUD 와 나란히 도메인 조작을
 * 노출한다. ({@code components/content/GLOSSARY.md} §9.2)</p>
 *
 * <p>회사와 사용자처럼 서버가 결정해야 하는 값은 호출자가 신뢰된 컨텍스트에서 구해
 * 전달한다. 요청 값으로 받지 않는다.</p>
 */
public interface CmsPreviewTokenGqlService extends GqlService<CmsPreviewToken.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 미리보기 토큰을 발급한다. 토큰 원문은 이 반환값에서만 노출된다.
     *
     * @param cntOid 대상 콘텐츠
     * @param cntLocale 미리보기 로케일
     * @param cntPath 미리보기 경로
     * @param expireTime 만료 시각 (epoch millis). null 이면 기본 TTL 적용
     * @return 발급 결과 (원문 포함)
     */
    CmsPreviewToken.Issued issue(String cntOid, String cntLocale, String cntPath, Long expireTime);

    /**
     * 미리보기 토큰을 폐기한다.
     *
     * @param oid 토큰 식별자
     * @param userOid 폐기 처리자
     * @return 폐기된 토큰
     */
    CmsPreviewToken.DTO revoke(String oid, String userOid);

    /**
     * 아직 만료되지 않은 활성 토큰 목록을 조회한다.
     *
     * @return 활성 토큰 목록
     */
    List<CmsPreviewToken.DTO> listActive();

    /**
     * 만료된 토큰 목록을 조회한다.
     *
     * @return 만료된 토큰 목록
     */
    List<CmsPreviewToken.DTO> listExpired();
}
