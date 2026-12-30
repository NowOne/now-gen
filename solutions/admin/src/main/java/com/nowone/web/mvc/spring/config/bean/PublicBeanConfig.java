package com.nowone.web.mvc.spring.config.bean;

import com.nowone.cm.context.BeanSelector;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
public class PublicBeanConfig {

    @Bean("httpLoggedInfoService")
    protected HttpLoggedInfoService httpLoggedInfoService(
            @Qualifier("defaultHttpLoggedInfoService") HttpLoggedInfoService httpLoggedInfoService) {
        return httpLoggedInfoService;
    }

    @Primary
    @Bean("adminHttpLoggedInfoService")
    protected HttpLoggedInfoService adminHttpLoggedInfoService(
            @Qualifier("securityHttpLoggedInfoService") HttpLoggedInfoService httpLoggedInfoService) {
        return httpLoggedInfoService;
    }

    @Bean
    @Primary
    HttpParamService paramHttpService(
            Map<String, HttpParamService> beanRepos,
            @Value("${bean.http.param.service:defaultHttpParamService}") String name) {
        return BeanSelector.select(beanRepos, name, HttpParamService.class);
    }
}
