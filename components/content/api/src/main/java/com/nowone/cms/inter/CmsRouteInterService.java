package com.nowone.cms.inter;

import com.nowone.cms.cmm.dto.CmsRoute;

/** 다른 도메인에 공개하는 CMS 경로 해석 계약이다. */
public interface CmsRouteInterService {
    /**
     * 활성 경로와 서비스중 콘텐츠를 해석한다.
     *
     * @param locale 선택 로케일
     * @param path 해석할 경로
     * @return 경로와 콘텐츠 또는 해석 실패 시 null
     * @throws com.nowone.cm.exception.CmException 입력 검증 또는 콘텐츠 소유권 오류
     */
    CmsRoute.ResolveResult resolve(String locale, String path);
}
