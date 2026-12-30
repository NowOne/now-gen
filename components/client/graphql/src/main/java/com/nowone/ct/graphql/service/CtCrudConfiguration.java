package com.nowone.ct.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.cmm.dto.CtClientUri;
import com.nowone.ct.cmm.dto.CtClientUser;
import com.nowone.ct.service.CtClientService;
import com.nowone.ct.service.CtClientUriService;
import com.nowone.ct.service.CtClientUserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class CtCrudConfiguration {
    @Bean
    @Fallback
    GqlService<CtClient.DTO, String> defaultCtClientGqlService(CtClientService ctClientService) {
        return new CrudGqlService<>(ctClientService);
    }

    @Bean
    @Fallback
    GqlService<CtClientUri.DTO, String> defaultCtClientUriGqlService(CtClientUriService ctClientUriService) {
        return new CrudGqlService<>(ctClientUriService);
    }

    @Bean
    @Fallback
    GqlService<CtClientUser.DTO, String> defaultCtClientUserGqlService(CtClientUserService ctClientUserService) {
        return new CrudGqlService<>(ctClientUserService);
    }
}
