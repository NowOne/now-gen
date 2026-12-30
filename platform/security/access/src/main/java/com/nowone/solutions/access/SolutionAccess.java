package com.nowone.solutions.access;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.filter.OncePerRequestFilter;

/** 관리 서버의 인사·조직 정보가 없는 독립 앱에서 명시적으로 가져오는 접근 정책이다. */
@ImportAutoConfiguration(SolutionAccounts.class)
public class SolutionAccess {
    private static final Logger log = LoggerFactory.getLogger(SolutionAccess.class);

    /** 외부 입력을 로그 식별자로 사용하지 않고 오류 응답과 로그를 연결한다. */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 10)
    OncePerRequestFilter solutionRequestId() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                String id = UUID.randomUUID().toString();
                response.setHeader("X-Request-ID", id);
                String previous = MDC.get("requestId");
                MDC.put("requestId", id);
                try {
                    chain.doFilter(request, response);
                    if (response.getStatus() >= 400) {
                        log.warn("requestId={} status={}", id, response.getStatus());
                    }
                } catch (ServletException | IOException | RuntimeException failure) {
                    log.error(
                            "requestId={} exception={}", id, failure.getClass().getSimpleName());
                    throw failure;
                } finally {
                    if (previous == null) MDC.remove("requestId");
                    else MDC.put("requestId", previous);
                }
            }
        };
    }

    @Bean
    SecurityFilterChain solutionFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .authorizeHttpRequests(requests -> requests
                        // 인증 필터보다 먼저 거절한 CSRF의 403을 내부 오류 디스패치에서 401로 바꾸지 않는다.
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers("/api/manage/**")
                        .hasRole("EDITOR")
                        .anyRequest()
                        .authenticated())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
