package com.nowone.corp.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.cmm.dto.CorpSchema;
import com.nowone.corp.service.CorpCompanyService;
import com.nowone.corp.service.CorpSchemaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class CorpCrudConfiguration {
    @Bean
    @Fallback
    GqlService<CorpCompany.DTO, String> defaultCorpCompanyGqlService(CorpCompanyService corpCompanyService) {
        return new CrudGqlService<>(corpCompanyService);
    }

    @Bean
    @Fallback
    GqlService<CorpSchema.DTO, String> defaultCorpSchemaGqlService(CorpSchemaService corpSchemaService) {
        return new CrudGqlService<>(corpSchemaService);
    }
}
