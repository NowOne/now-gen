package com.nowone.cms.inter.impl;

import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.inter.CmsRouteInterService;
import com.nowone.cms.service.CmsRouteService;
import org.springframework.stereotype.Service;

/** 업무 서비스에 해석을 위임하며 영속성 구현은 노출하지 않는다. */
@Service("defaultCmsRouteInterService")
public class DefaultCmsRouteInterService implements CmsRouteInterService {
    private final CmsRouteService cmsRouteService;

    /**
     * 라우트 업무 서비스 위임을 구성한다.
     * @param cmsRouteService 라우트 업무 서비스
     */
    public DefaultCmsRouteInterService(CmsRouteService cmsRouteService) {
        this.cmsRouteService = cmsRouteService;
    }

    /**
     * 입력과 결과를 변경하지 않고 업무 서비스에 위임한다.
     *
     * @param locale 선택 로케일
     * @param path 경로
     * @return 경로와 콘텐츠 또는 null
     * @throws com.nowone.cm.exception.CmException 입력 검증 또는 콘텐츠 소유권 오류
     */
    @Override
    public CmsRoute.ResolveResult resolve(String locale, String path) {
        return cmsRouteService.resolve(locale, path);
    }
}
