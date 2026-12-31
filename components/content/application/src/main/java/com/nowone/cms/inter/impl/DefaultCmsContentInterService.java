/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06
 */
package com.nowone.cms.inter.impl;

import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.inter.CmsContentInterService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * CMS 콘텐츠의 도메인 간 공개 계약 구현.
 *
 * <p>업무 서비스에 위임하며 소유권 검증은 {@code CmsContentService} 가 담당한다. JPA Entity 나
 * Repository 를 직접 참조하지 않는다.</p>
 */
@Service("defaultCmsContentInterService")
public class DefaultCmsContentInterService implements CmsContentInterService {

    protected final CmsContentService cmsContentService;

    protected final CmsContentRevisionService cmsContentRevisionService;

    public DefaultCmsContentInterService(
            CmsContentService cmsContentService, CmsContentRevisionService cmsContentRevisionService) {
        this.cmsContentService = cmsContentService;
        this.cmsContentRevisionService = cmsContentRevisionService;
    }

    /**
     * 콘텐츠를 조회한다.
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    @Override
    public CmsContent.DTO getContent(String oid) {
        return cmsContentService.getContent(oid);
    }

    /**
     * 서비스중 리비전의 본문이 담긴 콘텐츠를 조회한다.
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    @Override
    public CmsContent.DTO getLiveContent(String oid) {
        return cmsContentService.getLiveContent(oid);
    }

    /**
     * 서비스중 리비전을 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 서비스중 리비전. 아직 게시되지 않았으면 null
     */
    @Override
    public CmsContentRevision.DTO getLiveRevision(String cntOid) {
        CmsContent.DTO content = cmsContentService.getLiveContent(cntOid);

        if (content == null || content.getLiveRevOid() == null) {
            return null;
        }

        return cmsContentRevisionService.get(content.getLiveRevOid());
    }

    /**
     * 작업중 리비전을 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 작업중 리비전. 아직 저장된 리비전이 없으면 null
     */
    @Override
    public CmsContentRevision.DTO getDraftRevision(String cntOid) {
        CmsContent.DTO content = cmsContentService.getContent(cntOid);

        if (content == null || content.getDraftRevOid() == null) {
            return null;
        }

        return cmsContentRevisionService.get(content.getDraftRevOid());
    }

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
}
