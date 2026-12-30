/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.graphql.service.CmsContentTaxonGqlService;
import com.nowone.cms.service.CmsContentTaxonService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentTaxonGqlService")
public class DefaultCmsContentTaxonGqlService extends AbstractGqlService<CmsContentTaxon.DTO, String>
        implements CmsContentTaxonGqlService {

    protected final CmsContentTaxonService cmsContentTaxonService;

    public DefaultCmsContentTaxonGqlService(CmsContentTaxonService cmsContentTaxonService) {
        super(cmsContentTaxonService);

        this.cmsContentTaxonService = cmsContentTaxonService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 입력을 처리해 분류 연결을 만든다.
     *
     * <p>입력에 {@code cmsContent} 가 함께 오면 새 콘텐츠와 그 분류 연결을 한 번에 만든다.
     * 콘텐츠만 오면 기존처럼 연결만 만든다.</p>
     *
     * @param dto 분류 연결 입력
     * @return 생성된 분류 연결
     */
    @Override
    public CmsContentTaxon.DTO add(CmsContentTaxon.DTO dto) {

        if (dto == null || dto.getCmsContent() == null) {
            return cmsContentTaxonService.add(dto);
        }

        return cmsContentTaxonService.addWithContent(dto.getCmsContent(), dto.getTaxonOid(), dto.getSortOrder());
    }

    /** 콘텐츠와 분류를 연결하며 정렬 값을 그대로 전달한다. */
    @Override
    public CmsContentTaxon.DTO connect(String cntOid, String revOid, String taxonOid, Long sortOrder) {
        return cmsContentTaxonService.connect(cntOid, revOid, taxonOid, sortOrder);
    }

    /** 콘텐츠-분류 연결을 비활성화한다. */
    @Override
    public CmsContentTaxon.DTO unlink(String cntOid, String revOid, String taxonOid) {
        return cmsContentTaxonService.unlink(cntOid, revOid, taxonOid);
    }

    /** 연결 한 건의 정렬 값을 변경한다. */
    @Override
    public CmsContentTaxon.DTO reorder(String cntOid, String revOid, String taxonOid, Long sortOrder) {
        return cmsContentTaxonService.reorder(cntOid, revOid, taxonOid, sortOrder);
    }

    /** 분류의 활성 매핑 목록을 업무 서비스에 위임한다. */
    @Override
    public List<CmsContentTaxon.DTO> listByTaxon(String taxonOid) {
        return cmsContentTaxonService.listByTaxon(taxonOid);
    }
}
