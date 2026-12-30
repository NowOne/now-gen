/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.graphql.service.CmsContentGqlService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentGqlService")
public class DefaultCmsContentGqlService extends AbstractGqlService<CmsContent.DTO, String>
        implements CmsContentGqlService {

    protected final CmsContentService cmsContentService;

    protected final CmsContentTaxonService cmsContentTaxonService;

    public DefaultCmsContentGqlService(
            CmsContentService cmsContentService, CmsContentTaxonService cmsContentTaxonService) {
        super(cmsContentService);

        this.cmsContentService = cmsContentService;

        this.cmsContentTaxonService = cmsContentTaxonService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    @Override
    public List<CmsContentRevision.DTO> listRevisions(String cntOid) {
        return cmsContentService.listRevisions(cntOid);
    }

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    @Override
    public List<CmsContentReview.DTO> listReviews(String cntOid) {
        return cmsContentService.listReviews(cntOid);
    }

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @return 갱신된 콘텐츠
     */
    @Override
    public CmsContent.DTO submitReview(String cntOid, String reviewerOid) {
        return cmsContentService.submitReview(cntOid, reviewerOid);
    }

    /**
     * 리뷰를 승인한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 승인 메모
     * @return 갱신된 콘텐츠
     */
    @Override
    public CmsContent.DTO approveReview(String cntOid, String reviewerOid, String feedback) {
        return cmsContentService.approveReview(cntOid, reviewerOid, feedback);
    }

    /**
     * 리뷰를 반려한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 반려 사유
     * @return 갱신된 콘텐츠
     */
    @Override
    public CmsContent.DTO rejectReview(String cntOid, String reviewerOid, String feedback) {
        return cmsContentService.rejectReview(cntOid, reviewerOid, feedback);
    }

    @Override
    public PageResult<CmsContent.DTO> listWithPageByTaxon(SearchParam searchParam) {
        return cmsContentTaxonService.listContentByTaxon(searchParam);
    }

    @Override
    public CmsContent.DTO restore(String oid, String revisionOid, String draftRevOid, String operatorOid) {
        return cmsContentService.restore(oid, revisionOid, draftRevOid, operatorOid);
    }
}
