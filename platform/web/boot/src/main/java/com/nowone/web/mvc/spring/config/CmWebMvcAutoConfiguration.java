/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.web.mvc.spring.config;

import com.nowone.web.mvc.cm.service.impl.CmCookieService;
import org.modelmapper.ModelMapper;
import org.modelmapper.config.Configuration.AccessLevel;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;

/** 솔루션에서 제공하지 않은 MVC 기본 서비스만 등록한다. */
@AutoConfiguration
@EnableConfigurationProperties(CmWebMvcAutoConfiguration.CookieDefaults.class)
public class CmWebMvcAutoConfiguration {

    @ConfigurationProperties("ssx.cookie.default")
    public record CookieDefaults(
            @DefaultValue("localhost") String domain,
            @DefaultValue("/") String path,
            @DefaultValue("Lax") String sameSite,
            @DefaultValue("-1") int maxAge,
            @DefaultValue("true") boolean httpOnly,
            @DefaultValue("true") boolean secure) {}

    @Bean
    @ConditionalOnMissingBean
    CmCookieService cmCookieService(CookieDefaults cookieDefaults) {
        return new CmCookieService(
                cookieDefaults.domain(),
                cookieDefaults.maxAge(),
                cookieDefaults.path(),
                cookieDefaults.sameSite(),
                cookieDefaults.httpOnly(),
                cookieDefaults.secure());
    }

    @Bean
    @ConditionalOnMissingBean
    ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();

        // matches multiple source property hierarchies 오류
        modelMapper
                .getConfiguration()
                .setMatchingStrategy(MatchingStrategies.STRICT)
                .setFieldAccessLevel(AccessLevel.PRIVATE)
                .setFieldMatchingEnabled(true);

        return modelMapper;
    }
}
