/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.graphql.service;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import java.util.List;

/**
 * CmsContentGqlService
 *
 */
public interface CmsContentGqlService extends GqlService<CmsContent.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    List<CmsContentRevision.DTO> listRevisions(String cntOid);

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    List<CmsContentReview.DTO> listReviews(String cntOid);

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO submitReview(String cntOid, String reviewerOid);

    /**
     * 리뷰를 승인한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다
     * @param feedback 승인 메모
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO approveReview(String cntOid, String reviewerOid, String feedback);

    /**
     * 리뷰를 반려한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID. 서버 소유 값이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다
     * @param feedback 반려 사유
     * @return 갱신된 콘텐츠
     */
    CmsContent.DTO rejectReview(String cntOid, String reviewerOid, String feedback);

    /**
     * Taxon과 연결된 컨텐츠 목록 및 페이지 정보
     *
     * @param searchParam
     * @return 컨텐츠 페이지 정보
     */
    PageResult<CmsContent.DTO> listWithPageByTaxon(SearchParam searchParam);

    /** 지정한 과거 버전을 새 초안으로 복원한다. 기존 공개본은 재승인 전까지 유지한다. */
    CmsContent.DTO restore(String oid, String revisionOid, String draftRevOid, String operatorOid);
}
