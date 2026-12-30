package com.nowone.login.graphql.service;

import com.nowone.cm.graphql.service.CrudGqlService;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginConfig;
import com.nowone.login.cmm.dto.LoginHistory;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.service.LoginAlkService;
import com.nowone.login.service.LoginConfigService;
import com.nowone.login.service.LoginHistoryService;
import com.nowone.login.service.LoginInUserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

/** 별도 응답 조합이 없는 업무만 등록한다. 같은 DTO의 솔루션 구현이 있으면 그 구현이 우선한다. */
@Configuration(proxyBeanMethods = false)
class LoginCrudConfiguration {
    @Bean
    @Fallback
    GqlService<LoginAlk.DTO, String> defaultLoginAlkGqlService(LoginAlkService loginAlkService) {
        return new CrudGqlService<>(loginAlkService);
    }

    @Bean
    @Fallback
    GqlService<LoginConfig.DTO, String> defaultLoginConfigGqlService(LoginConfigService loginConfigService) {
        return new CrudGqlService<>(loginConfigService);
    }

    @Bean
    @Fallback
    GqlService<LoginHistory.DTO, String> defaultLoginHistoryGqlService(LoginHistoryService loginHistoryService) {
        return new CrudGqlService<>(loginHistoryService);
    }

    @Bean
    @Fallback
    GqlService<LoginInUser.DTO, String> defaultLoginInUserGqlService(LoginInUserService loginInUserService) {
        return new CrudGqlService<>(loginInUserService);
    }
}
