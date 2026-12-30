package com.nowone.web.mvc.spring.config;

import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.spring.security.SecurityAccessDeniedHandler;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationEntryPoint;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationFailureHandler;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationSuccessHandler;
import com.nowone.web.mvc.spring.security.SecurityLogoutSuccessHandler;
import com.nowone.web.mvc.spring.security.SecuritySessionInformationExpiredStrategy;
import com.nowone.web.mvc.spring.security.SecurityWebAuthenticationDetailsSource;
import jakarta.servlet.Filter;
import java.util.Arrays;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.session.SessionInformationExpiredStrategy;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.LocaleResolver;

public abstract class AbstractSecurityConfig {

    protected final MessageSource messageSource;

    protected final LocaleResolver localeResolver;

    protected final LogDataService logDataService;

    protected final SchemaInterService schemaInterService;

    protected final ErrorMsgService errorMsgService;

    protected final CmMessages cmMessageService;

    protected final String activeProfiles;

    protected final String defaultCompOid;

    protected final String serverName;

    protected final String adminLoginUrl;

    protected final String adminLoginSuccessUrl;

    protected final String adminLoginProcessUrl;

    protected final String adminLogoutUrl;

    protected final String changePasswordUrl;

    public AbstractSecurityConfig(
            LogDataService logDataService,
            SchemaInterService schemaInterService,
            ErrorMsgService errorMsgService,
            CmMessages cmMessageService,
            MessageSource messageSource,
            LocaleResolver localeResolver,
            String activeProfiles,
            String defaultCompOid,
            String serverName,
            String adminLoginUrl,
            String adminLoginSuccessUrl,
            String adminLoginProcessUrl,
            String adminLogoutUrl,
            String changePasswordUrl) {
        this.logDataService = logDataService;
        this.schemaInterService = schemaInterService;
        this.errorMsgService = errorMsgService;
        this.cmMessageService = cmMessageService;
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;

        this.activeProfiles = activeProfiles;
        this.defaultCompOid = defaultCompOid;
        this.serverName = serverName;
        this.adminLoginUrl = adminLoginUrl;
        this.adminLoginSuccessUrl = adminLoginSuccessUrl;
        this.adminLoginProcessUrl = adminLoginProcessUrl;
        this.adminLogoutUrl = adminLogoutUrl;
        this.changePasswordUrl = changePasswordUrl;
    }

    protected String[] concatArray(String[] addArray, String[] defaultArray) {

        if (addArray == null && defaultArray == null) {
            return new String[] {};
        }

        if (addArray == null || addArray.length < 1) {
            return defaultArray;
        }

        if (defaultArray == null || defaultArray.length < 1) {
            return addArray;
        }

        if (addArray.length < 1 && defaultArray.length < 1) {
            return addArray;
        }

        int addLength = addArray.length;
        int defaultLength = defaultArray.length;

        String[] resultArray = new String[addLength + defaultLength];
        System.arraycopy(addArray, 0, resultArray, 0, addLength);
        System.arraycopy(defaultArray, 0, resultArray, addLength, defaultLength);

        return resultArray;
    }

    protected String[] addIgnoringUrlArray() {
        return new String[] {};
    }

    protected String[] getIgnoringUrlArray() {

        String[] addArray = addIgnoringUrlArray();

        String[] defaultArray = new String[] {
            "/resources/**",
            "/favicon.ico",
            "/icon/**",
            "/base/**",
            "/css/**",
            "/js/**",
            "/webjars/**",
            "/img/**",
            "/lib/**",
            "/vendor/**",
            "/server/alive",
            "/error",
            "/error/**",
            "/error.html",
            "/error.jsp"
        };

        return concatArray(addArray, defaultArray);
    }

    /*
    @Override
    public void configure(WebSecurity web) throws Exception {
        // static 디렉터리의 하위 파일 목록은 인증 무시 ( = 항상통과 )
        web.ignoring().antMatchers(getIgnoringUrlArray());
    }
    */

    /**
     * static 디렉터리의 하위 파일 목록은 인증 무시 (항상통과)
     * @return
     */
    @Bean
    WebSecurityCustomizer configureIgnoring() {
        return (webSecurity) -> webSecurity.ignoring().requestMatchers(getIgnoringUrlArray());
    }

    protected String getAccessDeniedPage() {
        return "/error/denied";
    }

    /**
     * 성공시 기본적으로 redirect 하는 url
     * @return
     */
    protected String getLoginSuccessUrl() {
        return adminLoginSuccessUrl;
    }

    /**
     * 비밀번호 변경 url
     * @return
     */
    protected String getChangePasswordUrl() {
        return changePasswordUrl;
    }

    protected int getMaximumSessions() {
        return 1;
    }

    protected String getLoginUrl() {
        return adminLoginUrl;
    }

    protected String getLoginProcessingUrl() {
        return adminLoginProcessUrl; // "/login/process";
    }

    protected String getErrorUrl() {
        return "/error";
    }

    protected String getUsernameParameter() {
        return "user_id";
    }

    protected String getPasswordParameter() {
        return "pw";
    }

    protected String getLogoutUrl() {
        return adminLogoutUrl;
    }

    protected String getLogoutSuccessUrl() {
        return getLoginUrl();
    }

    protected String getGraphQlUrl() {
        return "/graphql";
    }

    protected boolean isInvalidateHttpSession() {
        return true;
    }

    protected boolean isMaxSessionsPreventsLogin() {
        return false;
    }

    protected String getExpiredUrl() {
        return adminLoginUrl + "?error=LOGOUT_BY_FORCED_EXPIRED";
    }

    protected String[] getRoles() {
        return new String[] {"USER", "ADMIN"};
    }

    /*
       // 페이지 권한 설정
       .antMatchers("/").hasAnyRole(getRoles()) //.hasRole("ADMIN")
       .antMatchers("/graphql").permitAll()
       .antMatchers("/graphiql").permitAll()
       .antMatchers("/h2").permitAll()
       .anyRequest().permitAll();
    */

    /**
     * active profile 이 테스트 여부
     * @return
     */
    protected boolean isActiveProfileTest() {
        // return false;
        return activeProfiles.contains("test") || activeProfiles.contains("local");
    }

    /**
     * 권한이 필요한 url 추가
     * @return
     */
    protected String[] addRolesUrls() {
        return new String[] {};
    }

    /**
     * 권한이 필요한 url
     * @return
     */
    protected String[] getRolesUrls() {
        String[] addArray = addRolesUrls();
        String[] defaultArray = null;
        if (isActiveProfileTest()) {
            defaultArray = new String[] {"/", "/adm/**"};
        } else {
            defaultArray = new String[] {"/", "/adm/**", "/graphql", "/gpiq"};
        }

        return concatArray(addArray, defaultArray);
    }

    /**
     * 모두 허용하는 url 추가
     * @return
     */
    protected String[] addPermitAllUrls() {
        return new String[] {};
    }

    /**
     * 모두 허용하는 url
     * @return
     */
    protected String[] getPermitAllUrls() {

        String[] addArray = addPermitAllUrls();
        String[] defaultArray = null;
        if (isActiveProfileTest()) {
            defaultArray = new String[] {"/graphql", "/graphiql", "/h2", "/server/alive", "/api/server/alive"};
        } else {
            defaultArray = new String[] {"/server/alive", "/api/server/alive"};
        }

        return concatArray(addArray, defaultArray);
    }

    /**
     * 모두 허용하는 url 추가
     * @return
     */
    protected String[] addCsrfIgnoringUrls() {
        return new String[] {};
    }

    /**
     * csrf 무시 하는 url
     * @return
     */
    protected String[] getCsrfIgnoringUrls() {
        String[] addArray = addCsrfIgnoringUrls();
        String[] defaultArray = null;
        if (isActiveProfileTest()) {
            defaultArray = new String[] {"/api/server/alive", "/graphql/**", "/graphiql/**", "/h2/**"};
        } else {
            defaultArray = new String[] {"/api/server/alive"};
        }

        return concatArray(addArray, defaultArray);
    }

    protected RequestMatcher getLogoutRequestMatcher() {
        return PathPatternRequestMatcher.withDefaults().matcher(null, getLogoutUrl());
    }

    /**
     * 실행부가 HTTP 메서드까지 제한한 CSRF 예외를 추가하는 확장 지점이다.
     * 기존 문자열 경로 정책은 유지하며 기본값은 추가 예외 없음이다.
     */
    protected RequestMatcher[] getAdditionalCsrfIgnoringRequestMatchers() {
        return new RequestMatcher[] {};
    }

    protected WebAuthenticationDetailsSource getWebAuthenticationDetailsSource() {
        return new SecurityWebAuthenticationDetailsSource();
    }

    protected AuthenticationFailureHandler getAuthenticationFailureHandler() {
        SecurityAuthenticationFailureHandler failureHandler = new SecurityAuthenticationFailureHandler(
                logDataService,
                getLoginUrl(),
                getErrorUrl(),
                cmMessageService,
                serverName,
                defaultCompOid,
                errorMsgService);

        return failureHandler;
    }

    protected AuthenticationSuccessHandler getAuthenticationSuccessHandler() {
        return new SecurityAuthenticationSuccessHandler(getLoginSuccessUrl(), getChangePasswordUrl(), getLoginUrl());
    }

    protected LogoutSuccessHandler getLogoutSuccessHandler() {
        return new SecurityLogoutSuccessHandler(logDataService, getLogoutSuccessUrl());
    }

    /**
     * 중복 로그인 후 처리
     * @return
     */
    protected SessionInformationExpiredStrategy getExpiredSessionStrategy() {

        return new SecuritySessionInformationExpiredStrategy(
                messageSource, localeResolver, null, logDataService, this.getExpiredUrl(), getGraphQlUrl());
    }

    /**
     * url 로그인 검사 실패시 처리
     * @return
     */
    protected AuthenticationEntryPoint getAuthenticationEntryPoint() {
        return new SecurityAuthenticationEntryPoint(getLoginUrl());
    }

    @Bean
    protected AccessDeniedHandler accessDeniedHandler() {
        return new SecurityAccessDeniedHandler(messageSource, localeResolver, getAccessDeniedPage());
    }

    /* ********** Cross Domina ************************** */

    protected String getCorsMapping() {
        // cross domain 사용 하지 않음
        // 사용하려면 url mapping 설정 추가

        if (isActiveProfileTest()) {
            return "/**";
        } else {
            return null;
        }
    }

    protected String[] getCorsMappingArray() {

        if (isActiveProfileTest()) {

            return new String[] {"/**"};
        } else {
            return null;
        }
    }

    protected String[] getCorsAllowedOrigins() {

        if (isActiveProfileTest()) {
            return new String[] {
                "http://localhost:9092", "http://localhost:9090", "http://localhost:8081", "http://localhost:8080"
            };
        } else {
            return null;
        }
    }

    protected String[] getCorsAllowedMethods() {

        return new String[] {
            HttpMethod.GET.name(),
            HttpMethod.POST.name(),
            HttpMethod.PUT.name(),
            HttpMethod.OPTIONS.name(),
            HttpMethod.DELETE.name()
        };
    }

    protected long getCorsMaxAge() {
        return 1800L;
    }

    protected String[] getCorsAllowedHeaders() {
        return new String[] {
            HttpHeaders.AUTHORIZATION,
            HttpHeaders.CONTENT_TYPE,
            HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
            HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS,
            "X-Requested-With",
            "X-AUTH-TOKEN",
            "X-CSRF-TOKEN"
        };
    }

    protected String[] getCorsExposedHeaders() {
        return getCorsAllowedHeaders();
    }

    protected CorsConfigurationSource corsConfigurationSource() {
        String corsMapping = getCorsMapping();
        String[] corsMappingArray = getCorsMappingArray();

        String[] corsMappingUrls =
                concatArray(StringCheck.isEmpty(corsMapping) ? null : new String[] {corsMapping}, corsMappingArray);

        String[] allowedOrigins = getCorsAllowedOrigins();

        if (corsMappingUrls != null
                && corsMappingUrls.length > 0
                && allowedOrigins != null
                && allowedOrigins.length > 0) {

            CorsConfiguration configuration = new CorsConfiguration();
            configuration.setAllowedOrigins(Arrays.asList(allowedOrigins));
            configuration.setAllowedMethods(Arrays.asList(getCorsAllowedMethods()));
            configuration.setAllowedHeaders(Arrays.asList(getCorsAllowedHeaders()));
            configuration.setExposedHeaders(Arrays.asList(getCorsExposedHeaders()));
            configuration.setAllowCredentials(true);

            UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

            for (String corsMappingUrl : corsMappingUrls) {
                source.registerCorsConfiguration(corsMappingUrl, configuration);
            }

            return source;
        }

        return null;
    }

    protected boolean isCors() {
        if (isActiveProfileTest()) {
            return true;
        }

        return false;
    }

    protected CsrfTokenRepository getCsrfTokenRepository() {
        return null;
    }

    protected void configureHttpSecurity(HttpSecurity http) throws Exception {
        if (isCors()) {

            CorsConfigurationSource corsConfigurationSource = corsConfigurationSource();

            if (corsConfigurationSource != null) {
                http.cors(corsCustomizer -> corsCustomizer.configurationSource(corsConfigurationSource()));
                // http.cors().configurationSource(corsConfigurationSource());
            }
        }

        if (isActiveProfileTest()) {

            // test or local
            http.csrf(csrf -> {
                        // 핸들러는 CSRF 토큰을 요청 속성(attribute)으로 설정하는 역할
                        // CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
                        // CSRF 토큰의 이름을 "_csrf"로 설정. 즉, 요청이 들어올 때 "_csrf"라는 이름의 요청 속성(attribute)에 CSRF 토큰 값이 저장
                        // requestHandler.setCsrfRequestAttributeName("_csrf");
                        // csrf.csrfTokenRequestHandler(requestHandler);
                        csrf.ignoringRequestMatchers(getCsrfIgnoringUrls());
                        csrf.ignoringRequestMatchers(getAdditionalCsrfIgnoringRequestMatchers());
                        csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse());
                    })
                    .authorizeHttpRequests(request -> {
                        request.requestMatchers(getPermitAllUrls()).permitAll();
                        request.requestMatchers(getRolesUrls()).hasAnyRole(getRoles());
                        request.anyRequest().permitAll();
                    })
                    .headers(headers -> {
                        headers.frameOptions(FrameOptionsConfig::sameOrigin);
                    });

        } else {
            // 운영
            http.csrf(csrf -> {
                        csrf.ignoringRequestMatchers(getCsrfIgnoringUrls());
                        csrf.ignoringRequestMatchers(getAdditionalCsrfIgnoringRequestMatchers());

                        if (getCsrfTokenRepository() != null) {
                            csrf.csrfTokenRepository(getCsrfTokenRepository());
                        }
                    })
                    .authorizeHttpRequests(request -> {
                        request.requestMatchers(getRolesUrls()).hasAnyRole(getRoles());
                        request.requestMatchers(getPermitAllUrls()).permitAll();
                        request.anyRequest().permitAll();
                    });
        }
    }

    /* 사용하지 않는다. 필요하면 bean으로 등록 시킨다.
       protected SessionRegistry customSessionRegistry() {
       	return null;
    }

    @Bean
    SessionRegistry sessionRegistry() {
       	return new SessionRegistryImpl();
    }
    */

    /**
     * sso 검사 필터 설정
     * @return
     */
    Filter ssoCheckFilter() {
        return null;
    }

    /**
     * filter 설정
     * @param http
     */
    protected void configureHttpSecurityFilter(HttpSecurity http) {
        if (ssoCheckFilter() != null) {
            http.addFilterBefore(ssoCheckFilter(), BasicAuthenticationFilter.class);
        }
    }

    /**
     * 로그인 시 새로운 아이디 생성 여부
     * @return
     */
    protected boolean isSessionFixationNewSessionId() {
        return true;
    }

    /**
     * 로그인 가능 사용자 수 설정
     * @return
     */
    @Bean
    protected HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    protected void configure(HttpSecurity http) throws Exception {

        configureHttpSecurity(http);

        configureHttpSecurityFilter(http);

        http.formLogin((formLogin) -> {

            // .loginPage(getLoginPage())  //AuthenticationEntryPoint에서 처리

            if (getWebAuthenticationDetailsSource() != null) {
                formLogin.authenticationDetailsSource(getWebAuthenticationDetailsSource());
            }

            formLogin.loginProcessingUrl(getLoginProcessingUrl());
            formLogin.usernameParameter(getUsernameParameter());
            formLogin.passwordParameter(getPasswordParameter());

            // .failureUrl("/login?error")
            if (getAuthenticationFailureHandler() != null) {
                formLogin.failureHandler(getAuthenticationFailureHandler());
            }

            // .defaultSuccessUrl("/login/success", true)
            if (getAuthenticationSuccessHandler() != null) {
                formLogin.successHandler(getAuthenticationSuccessHandler());
            }

            formLogin.permitAll();
        });

        http.exceptionHandling((exception) -> {
            exception.accessDeniedPage(getAccessDeniedPage());

            if (getAuthenticationEntryPoint() != null) {
                exception.authenticationEntryPoint(getAuthenticationEntryPoint());
            }

            exception.accessDeniedHandler(accessDeniedHandler());
        });

        http.logout((logout) -> {
            if (getLogoutRequestMatcher() != null) {
                logout.logoutRequestMatcher(getLogoutRequestMatcher());
            }

            if (getLogoutSuccessHandler() != null) {
                logout.logoutSuccessHandler(getLogoutSuccessHandler());
            }

            logout.invalidateHttpSession(isInvalidateHttpSession());

            // logout.deleteCookies("KEY명");
        });

        http.sessionManagement((session) -> {
            if (isSessionFixationNewSessionId()) {
                // 로그인 후 세로운 세션 아이디 생성
                session.sessionFixation((fixation) -> {
                    fixation.changeSessionId();
                });
            }

            // 동일 사용자 중복 로그인 회수 제한
            session.sessionConcurrency((concurrency) -> {
                concurrency.maximumSessions(getMaximumSessions());
                concurrency.expiredUrl(getExpiredUrl());
                concurrency.maxSessionsPreventsLogin(isMaxSessionsPreventsLogin());

                if (getExpiredSessionStrategy() != null) {
                    concurrency.expiredSessionStrategy(getExpiredSessionStrategy());
                }
            });
        });
    }

    // ======= 하위에서 구현
    /*
    @Bean
    PasswordEncoder passwordEncoder() {
        return new SecurityPasswordEncoder();
    }
    */

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        // @Bean으로 AuthenticationProvider 등록되면 자동으로 등록됨
        // 아래처럼 수동으로 넣어주면 2개가 등록되어 2번 실행됨

        // http.authenticationProvider(authenticationProvider());

        configure(http);

        return http.build();
    }
}
