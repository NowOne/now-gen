package com.nowone.solutions.desk;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** 프로세스 중단 시험에서만 호스트의 재인증을 모사한다. */
@Configuration
@ConditionalOnProperty(name = "probe.resume")
class ResumeLogin {
    @Bean
    @Order(1)
    SecurityFilterChain resume(HttpSecurity httpSecurity, Environment environment) throws Exception {
        return httpSecurity
                .securityMatcher("/**")
                .authorizeHttpRequests(a -> a.anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .rememberMe(r -> r.alwaysRemember(true).key(environment.getRequiredProperty("probe.resume")))
                .build();
    }
}
