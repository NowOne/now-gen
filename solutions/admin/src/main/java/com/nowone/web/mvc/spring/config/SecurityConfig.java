package com.nowone.web.mvc.spring.config;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.controller.GqlSchemaMappingAspect;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.MfaInterService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.TwoFactorInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.spring.security.ClientNavigation;
import com.nowone.web.mvc.spring.security.PageRequestCache;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationFailureHandler;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationProvider;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationSuccessHandler;
import com.nowone.web.mvc.spring.security.SecurityLogoutSuccessHandler;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.logout.LogoutFilter;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.handler.MappedInterceptor;

@Configuration("securityConfig")
@EnableWebSecurity
public class SecurityConfig extends AbstractSecurityConfig {

    private final ClientNavigation clientNavigation;

    public SecurityConfig(
            ClientNavigation clientNavigation,
            LogDataService logDataService,
            SchemaInterService schemaInterService,
            ErrorMsgService errorMsgService,
            CmMessages cmMessageService,
            MessageSource messageSource,
            LocaleResolver localeResolver,
            @Value("${spring.profiles.active:test}") String activeProfiles,
            @Value("${ssx.defalut.compoid:no_company}") String defaultCompOid,
            @Value("${ssx.server.name:nowone server}") String serverName,
            @Value("${url.admin.login:/mng/login}") String adminLoginUrl,
            @Value("${url.admin.login.process:/mng/login/process}") String adminLoginProcessUrl,
            @Value("${url.admin.login.success:/adm}") String adminLoginSuccessUrl,
            @Value("${url.admin.logout:/adm/logout}") String adminLogoutUrl,
            @Value("${url.admin.change.password:/adm/change/pw}") String changePasswordUrl) {
        super(
                logDataService,
                schemaInterService,
                errorMsgService,
                cmMessageService,
                messageSource,
                localeResolver,
                activeProfiles,
                defaultCompOid,
                serverName,
                adminLoginUrl,
                adminLoginSuccessUrl,
                adminLoginProcessUrl,
                adminLogoutUrl,
                changePasswordUrl);
        this.clientNavigation = clientNavigation;
    }

    @Override
    protected SecurityAuthenticationSuccessHandler getAuthenticationSuccessHandler() {
        return new SecurityAuthenticationSuccessHandler(
                getLoginSuccessUrl(), getChangePasswordUrl(), getLoginUrl(), clientNavigation);
    }

    @Override
    protected SecurityLogoutSuccessHandler getLogoutSuccessHandler() {
        return new SecurityLogoutSuccessHandler(logDataService, getLogoutSuccessUrl(), clientNavigation);
    }

    /**
     * @TODO 자식으로 이동 필요
     *
     * @param webScriptCrypto
     * @param keyPairService
     * @param loginService
     * @param passwordService
     * @param twoFactorService
     * @param userInfoService
     * @param httpLoginSuccessService
     * @return
     */
    @Bean
    protected AuthenticationProvider authenticationProvider(
            WebScriptCrypto webScriptCrypto,
            KeyPairService keyPairService,
            LoginInterService loginService,
            LoginSessionInterService loginSessionInterService,
            PasswordInterService passwordService,
            TwoFactorInterService twoFactorService,
            UserInfoInterService userInfoService,
            HttpLoginSuccessService httpLoginSuccessService,
            HttpLoginFailService httpLoginFailService,
            ObjectProvider<MfaInterService> mfaInterService,
            CmClientResolver cmClientResolver) {
        return new SecurityAuthenticationProvider(
                webScriptCrypto,
                keyPairService,
                loginService,
                loginSessionInterService,
                passwordService,
                twoFactorService,
                userInfoService,
                httpLoginSuccessService,
                httpLoginFailService,
                schemaInterService,
                cmClientResolver,
                mfaInterService.getIfAvailable());
    }

    @Override
    protected int getMaximumSessions() {
        return -1;
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        super.configure(http);
        http.requestCache(cache -> cache.requestCache(new PageRequestCache()));
        LoginSessionInterService loginSessionInterService =
                http.getSharedObject(ApplicationContext.class).getBean(LoginSessionInterService.class);
        AuthenticationFailureHandler failureHandler = super.getAuthenticationFailureHandler();
        http.formLogin(login -> login.failureHandler((request, response, failure) -> {
            SecurityAuthenticationFailureHandler.closeSession(request, response, loginSessionInterService);
            failureHandler.onAuthenticationFailure(request, response, failure);
        }));
        http.logout(logout -> logout.addLogoutHandler((request, response, authentication) -> {
            CmUserInfo user = userInfo(authentication);
            if (user == null) {
                return;
            }
            try {
                if ("POST".equals(request.getMethod()) && "all".equals(request.getParameter("scope"))) {
                    loginSessionInterService.closeAll(user);
                } else {
                    loginSessionInterService.close(sessionSid(request));
                }
            } catch (RuntimeException failure) {
                new SecurityContextLogoutHandler().logout(request, response, authentication);
                throw failure;
            }
        }));
        http.addFilterBefore(loginSessionFilter(loginSessionInterService), LogoutFilter.class);
    }

    OncePerRequestFilter loginSessionFilter(LoginSessionInterService loginSessionInterService) {
        SecurityContextLogoutHandler sessionLogout = new SecurityContextLogoutHandler();
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                Authentication authentication =
                        SecurityContextHolder.getContext().getAuthentication();
                CmUserInfo user = userInfo(authentication);
                if (user != null) {
                    try {
                        loginSessionInterService.verify(user, sessionSid(request));
                    } catch (RuntimeException failure) {
                        sessionLogout.logout(request, response, authentication);
                    }
                }
                chain.doFilter(request, response);
            }
        };
    }

    private String sessionSid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (String) session.getAttribute(CmParam.SID);
    }

    private CmUserInfo userInfo(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof SecurityUserDetails principal) {
            return principal.getUserInfo();
        }
        return null;
    }

    @Override
    protected String[] addPermitAllUrls() {
        return new String[] {"/hi/**", "/api/hi/**"};
    }

    /**
     * Apple form_post 콜백 한 경로의 POST만 CSRF 검사에서 제외한다.
     * GET 등 안전 메서드의 기본 CSRF 면제와 별개이며 state 검증을 대체하지 않는다.
     */
    @Override
    protected RequestMatcher[] getAdditionalCsrfIgnoringRequestMatchers() {
        return new RequestMatcher[] {
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/cm/sns/result/apple")
        };
    }

    @Override
    protected String[] addRolesUrls() {
        return new String[] {"/api/upload", "/api/upload/**", "/api/files/**", "/api/attach", "/api/attach/**"};
    }

    @Override
    protected String[] getRoles() {
        return new String[] {"ADMIN"};
    }

    /** 로그인 방식과 무관하게 관리자 API에서 현재 앱의 진입 조건을 다시 확인한다. */
    @Bean
    MappedInterceptor adminApiClientAccess(LoggedInfoService loggedInfoService, CmClientResolver cmClientResolver) {
        return new MappedInterceptor(new String[] {"/adm/api/**"}, new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                CmUserInfo user = loggedInfoService.loginUser();
                if (user != null
                        && StringUtils.hasText(user.getOid())
                        && StringUtils.hasText(cmClientResolver.resolve(user.getOid(), null))) return true;

                // 현재 앱에서만 거부하고 같은 계정의 다른 앱과 로그아웃 경로는 유지한다.
                response.setHeader("Cache-Control", "no-store");
                response.setStatus(
                        user == null ? HttpServletResponse.SC_UNAUTHORIZED : HttpServletResponse.SC_FORBIDDEN);
                return false;
            }
        });
    }

    /**
     * 기본으로 사용할 accessChecker를 선택한다"
     * @param accessChecker
     * @return
     */
    @Primary
    @Bean(name = "cmAccessChecker")
    protected CmAccessChecker cmAccessChecker(@Qualifier("defaultAmAccessChecker") CmAccessChecker accessChecker) {
        return accessChecker;
    }

    @Bean
    protected GqlSchemaMappingAspect gqlSchemaMappingAspect(
            @Qualifier("gqlAmAccessChecker") CmAccessChecker accessChecker,
            LoggedInfoService loggedInfoInterService,
            @Value("${now.audit.access-denial.enabled:false}") boolean audit,
            ObjectProvider<ShareEventHistoryInterService> shareEventHistoryInterService) {
        CmAccessChecker checker =
                audit ? auditDenied(accessChecker, shareEventHistoryInterService.getObject()) : accessChecker;
        return new GqlSchemaMappingAspect(checker, loggedInfoInterService);
    }

    /** 접근 거부는 이미 확정된 판정이다. 감사 저장 장애가 나도 업무를 실행하도록 바꾸지 않는다. */
    static CmAccessChecker auditDenied(CmAccessChecker checker, ShareEventHistoryInterService history) {
        return (account, path) -> {
            if (checker.check(account, path)) return true;
            CmRequestContext context = CmScopedHelper.ctxOrSystem();
            try {
                history.addEvent(ShareHistory.DTO
                        .builder()
                        .compOid(context.getCompOid())
                        .sessionId(context.getSessionId())
                        .requestId(context.getRequestId())
                        .requestSeq(context.nextRequestSeq())
                        .actorUserOid(account)
                        .targetType("GraphQL")
                        .targetOid(account)
                        .targetKey1(path)
                        .actionType("ACCESS_DENIED")
                        .histSystem("ACCESS")
                        .eventTime(System.currentTimeMillis())
                        .build());
            } catch (RuntimeException failure) {
                org.slf4j.LoggerFactory.getLogger(SecurityConfig.class)
                        .warn("접근 거부 감사 저장 실패 exception={}", failure.getClass().getName());
            }
            return false;
        };
    }

    /*
     * admin api 호출시

    @Override
       protected String[] addPermitAllUrls() {
    	return new String[] {"/api/**"};
       }

       @Override
       protected String[] addCsrfIgnoringUrls() {
    	return new String[] {"/api/**"};
       }
       */

    /**
     * 모두 허용하는 url
     * @return
     *
     * protected String[] getPermitAllUrls() {
     *
     * String[] addArray =  addPermitAllUrls();
     * String[] defaultArray = new String[] {"/server/alive", "/api/server/alive","/api/sec/init" };
     *
     *
     * return concatArray(addArray, defaultArray);
     * }
     *
     * protected String[] addCsrfIgnoringUrls() {
     * return new String[] {"/api/public/jwks"};
     * }
     */

    /**
     * csrf 무시 하는 url
     * @return
     *
     * protected String[] getCsrfIgnoringUrls() {
     * String[] addArray =  addCsrfIgnoringUrls();
     * String[] defaultArray = new String[] {"/api/server/alive", "/api/sec/init" };
     *
     * //if( isActiveProfileTest()) {
     * //	defaultArray = new String[] {"/api/server/alive", "/graphql/**", "/graphiql/**", "/h2/**"};
     * //} else {
     * //	defaultArray = new String[] {"/api/server/alive" };
     * //}
     *
     *
     * //return concatArray(addArray, defaultArray);
     *
     * }
     *
     * protected String[] getCorsAllowedHeaders() {
     * return new String[] {
     * HttpHeaders.AUTHORIZATION,
     * HttpHeaders.CONTENT_TYPE,
     * HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
     * HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS,
     * //HttpHeaders.COOKIE,
     * //HttpHeaders.SET_COOKIE,
     * "X-Requested-With",
     * "X-AUTH-TOKEN",
     * "X-CSRF-TOKEN",
     * "X-XSRF-TOKEN"
     * };
     * }
     *
     * @Override
     * protected String getCorsMapping() {
     *
     * // cross domain 사용 하지 않음
     * // 사용하려면 url mapping 설정 추가
     * return null;
     * //return "/**";
     * }
     *
     * @Override
     * protected String[] getCorsMappingArray() {
     * // cross domain 사용 하지 않음
     *
     * //return null;
     * //return new String[] {"/api/server/alive", "/api/public/jwks"};
     * return new String[] {"/**"};
     * }
     *
     *
     * protected String[] getCorsAllowedOrigins() {
     *
     * //return null;
     * return new String[] { "http://localhost:7070", "http://sso.bds.com:9092"};
     * //return new String[] { "*"};
     *
     * }
     */
}
