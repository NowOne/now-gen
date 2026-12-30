package com.nowone.hr.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.service.HrGroupMetaService;
import com.nowone.hr.service.HrUserMetaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class HrCrudConfiguration {
    @Bean
    @Fallback
    GqlService<HrGroupMeta.DTO, String> defaultHrGroupMetaGqlService(HrGroupMetaService hrGroupMetaService) {
        return new CrudGqlService<>(hrGroupMetaService);
    }

    @Bean
    @Fallback
    GqlService<HrUserMeta.DTO, String> defaultHrUserMetaGqlService(HrUserMetaService hrUserMetaService) {
        return new CrudGqlService<>(hrUserMetaService);
    }
}
