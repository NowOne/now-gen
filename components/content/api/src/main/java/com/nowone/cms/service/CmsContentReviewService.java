/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:57
 */

package com.nowone.cms.service;

import com.nowone.cm.service.CmService;
import com.nowone.cms.cmm.dto.CmsContentReview;
import java.util.List;

/**
 * CmsContentReviewService
 *
 * <p>리뷰 이력은 insert-only 다. {@code add} · {@code edit} · {@code remove} 는 콘텐츠의 리뷰
 * operation 을 통해서만 이루어지므로 직접 호출은 차단된다.</p>
 */
public interface CmsContentReviewService extends CmService<CmsContentReview.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    List<CmsContentReview.DTO> listByContent(String cntOid);
}
