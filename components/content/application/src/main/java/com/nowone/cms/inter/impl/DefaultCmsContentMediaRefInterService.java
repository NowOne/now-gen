/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-09
 */

package com.nowone.cms.inter.impl;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.inter.CmsContentMediaRefInterService;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 미디어 참조 공개 계약 구현.
 *
 * <p>업무 서비스에 위임하며 영속성 구현은 노출하지 않는다. 조회마다 콘텐츠의 존재를 먼저
 * 확인한다. 회사는 스키마로 구분하므로 회사 소유권은 비교하지 않는다.</p>
 */
@Service("defaultCmsContentMediaRefInterService")
public class DefaultCmsContentMediaRefInterService implements CmsContentMediaRefInterService {

    private final CmsContentMediaRefService cmsContentMediaRefService;

    private final CmsContentService cmsContentService;

    /**
     * 콘텐츠 소유권 확인과 미디어 참조 조회를 구성한다.
     *
     * @param cmsContentMediaRefService 미디어 참조 업무 서비스
     * @param cmsContentService 콘텐츠 업무 서비스
     */
    public DefaultCmsContentMediaRefInterService(
            CmsContentMediaRefService cmsContentMediaRefService, CmsContentService cmsContentService) {
        this.cmsContentMediaRefService = cmsContentMediaRefService;
        this.cmsContentService = cmsContentService;
    }

    /**
     * 콘텐츠의 존재를 확인한 뒤 활성 참조를 조회한다.
     *
     * @param cntOid 필수 콘텐츠
     * @return 활성 참조 목록
     */
    @Override
    public List<CmsContentMediaRef.DTO> listByContent(String cntOid) {
        requiredContent(cntOid);
        return cmsContentMediaRefService.listByContent(cntOid);
    }

    /**
     * 콘텐츠의 존재를 확인한 뒤 특정 리비전의 활성 참조를 조회한다.
     *
     * @param cntOid 필수 콘텐츠
     * @param revOid 필수 리비전
     * @return 활성 참조 목록
     */
    @Override
    public List<CmsContentMediaRef.DTO> listByRevision(String cntOid, String revOid) {
        requiredContent(cntOid);
        return cmsContentMediaRefService.listByRevision(cntOid, revOid);
    }

    /**
     * 회사의 소유를 확인한 뒤 특정 미디어의 활성 참조 위치를 조회한다.
     *
     * @param mediaOid 필수 미디어 OID
     * @return 소유 회사에 속하는 활성 참조 목록
     */
    @Override
    public List<CmsContentMediaRef.DTO> listByMedia(String mediaOid) {
        if (mediaOid == null || mediaOid.isBlank()) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"mediaOid"});
        }
        return cmsContentMediaRefService.listByMedia(mediaOid);
    }

    /**
     * 콘텐츠의 존재를 확인한다.
     *
     * @param cntOid 필수 콘텐츠
     */
    private void requiredContent(String cntOid) {

        if (cntOid == null || cntOid.isBlank()) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"cntOid"});
        }

        CmsContent.DTO content = cmsContentService.getContent(cntOid);
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"cntOid"});
        }
    }
}
