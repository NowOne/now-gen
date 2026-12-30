package com.nowone.cms.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.service.CmsContentReviewService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class CmsCrudConfiguration {
    @Bean
    @Fallback
    GqlService<CmsContentReview.DTO, String> defaultCmsContentReviewGqlService(
            CmsContentReviewService cmsContentReviewService) {
        return new CrudGqlService<>(cmsContentReviewService);
    }
}
