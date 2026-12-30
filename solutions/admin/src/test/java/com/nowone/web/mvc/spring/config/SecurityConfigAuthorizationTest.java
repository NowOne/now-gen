package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.service.LogDataService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.web.mvc.cm.service.impl.CmMessageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.web.servlet.LocaleResolver;

/**
 * now-admin-mvc-server HTTP 요청 단위 인가 설정 회귀 테스트.
 *
 * <p>{@link SecurityConfig}의 URL-역할 매핑 설정이 정책대로 구성되어 있는지 검증한다.</p>
 *
 * <p>실제 HTTP 필터 체인 동작은 {@link AbstractSecurityConfig#configureHttpSecurity}에 의해
 * 보장되며, 본 테스트는 설정 값이 정책과 일치하는지 단위 테스트한다.</p>
 *
 * <p>검증 정책:</p>
 * <ul>
 *   <li>보호 URL: 기본 파일 경로, {@code /adm/**}, {@code /} — ADMIN 역할 필요</li>
 *   <li>공개 URL: {@code /hi/**}, {@code /api/hi/**}, {@code /server/alive}, {@code /api/server/alive}</li>
 *   <li>허용 역할: {@code ADMIN}</li>
 * </ul>
 */
class SecurityConfigAuthorizationTest {

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        LogDataService logDataService = mock(LogDataService.class);
        SchemaInterService schemaInterService = mock(SchemaInterService.class);
        ErrorMsgService errorMsgService = mock(ErrorMsgService.class);
        CmMessageService cmMessageService = mock(CmMessageService.class);
        MessageSource messageSource = mock(MessageSource.class);
        LocaleResolver localeResolver = mock(LocaleResolver.class);

        securityConfig = new SecurityConfig(
                (auth, route) -> null,
                logDataService,
                schemaInterService,
                errorMsgService,
                cmMessageService,
                messageSource,
                localeResolver,
                "test", // activeProfiles
                "no_company", // defaultCompOid
                "nowone server", // serverName
                "/mng/login", // adminLoginUrl
                "/adm", // adminLoginSuccessUrl
                "/mng/login/process", // adminLoginProcessUrl
                "/adm/logout", // adminLogoutUrl
                "/adm/change/pw" // changePasswordUrl
                );
    }

    // ====== 역할 설정 검증 ======

    /**
     * {@code getRoles()}는 ADMIN 역할만 반환해야 한다.
     *
     * <p>비관리자(USER 역할) 사용자는 보호 URL에 접근할 수 없어야 한다.</p>
     */
    @Test
    void getRoles_shouldReturnOnlyAdmin() {
        String[] roles = securityConfig.getRoles();

        assertThat(roles).containsExactly("ADMIN");
    }

    /**
     * {@code getRoles()}는 비어 있지 않아야 한다.
     */
    @Test
    void getRoles_shouldNotBeEmpty() {
        String[] roles = securityConfig.getRoles();

        assertThat(roles).isNotEmpty();
    }

    // ====== 보호 URL 설정 검증 ======

    /**
     * 파일 HTTP 경로만 보호 목록에 추가하며 기존 공개 인사 경로의 정책은 유지한다.
     */
    @Test
    void addRolesUrls_shouldProtectFileRoutesWithoutChangingHiPolicy() {
        assertThat(securityConfig.addRolesUrls())
                .containsExactlyInAnyOrder(
                        "/api/upload", "/api/upload/**", "/api/files/**", "/api/attach", "/api/attach/**");
        assertThat(securityConfig.getPermitAllUrls()).contains("/hi/**", "/api/hi/**");
    }

    /**
     * {@code getRolesUrls()}는 추가 URL과 기본 보호 URL을 모두 포함해야 한다.
     *
     * <p>test profile에서는 {@code /}, {@code /adm/**}가 기본 보호 대상이다.</p>
     */
    @Test
    void getRolesUrls_shouldIncludeAllProtectedUrls() {
        String[] urls = securityConfig.getRolesUrls();

        assertThat(urls)
                .contains(
                        "/api/upload",
                        "/api/upload/**",
                        "/api/files/**",
                        "/api/attach",
                        "/api/attach/**",
                        "/",
                        "/adm/**")
                .doesNotContain("/hi/**", "/api/hi/**");
    }

    /**
     * {@code getRolesUrls()}는 GraphQL URL을 test profile에서 제외해야 한다.
     *
     * <p>test profile에서는 {@code /graphql}, {@code /gpiq}가 permitAll 처리된다.</p>
     */
    @Test
    void getRolesUrls_shouldNotIncludeGraphQlUrlsInTestProfile() {
        String[] urls = securityConfig.getRolesUrls();

        assertThat(urls).doesNotContain("/graphql", "/gpiq");
    }

    // ====== 공개 URL 설정 검증 ======

    /**
     * {@code getPermitAllUrls()}는 서버 상태 체크 URL을 포함해야 한다.
     */
    @Test
    void getPermitAllUrls_shouldIncludeServerAliveUrls() {
        String[] urls = securityConfig.getPermitAllUrls();

        assertThat(urls).contains("/server/alive", "/api/server/alive");
    }

    /**
     * {@code getPermitAllUrls()}는 test profile에서 GraphQL 관련 URL을 포함해야 한다.
     */
    @Test
    void getPermitAllUrls_shouldIncludeGraphQlUrlsInTestProfile() {
        String[] urls = securityConfig.getPermitAllUrls();

        assertThat(urls).contains("/graphql", "/graphiql", "/h2");
    }

    /**
     * {@code getPermitAllUrls()}는 로그인/로그아웃 관련 URL을 포함하지 않아야 한다.
     *
     * <p>로그인/로그아웃은 formLogin.permitAll()에 의해 별도 처리된다.</p>
     */
    @Test
    void getPermitAllUrls_shouldNotIncludeLoginUrls() {
        String[] urls = securityConfig.getPermitAllUrls();

        assertThat(urls).doesNotContain("/mng/login", "/mng/login/process", "/adm/logout");
    }

    // ====== 무시 URL 설정 검증 ======

    /**
     * {@code getIgnoringUrlArray()}는 정적 리소스 경로를 포함해야 한다.
     */
    @Test
    void getIgnoringUrlArray_shouldIncludeStaticResources() {
        String[] urls = securityConfig.getIgnoringUrlArray();

        assertThat(urls).contains("/resources/**", "/css/**", "/js/**", "/img/**");
    }

    /**
     * {@code getCsrfIgnoringUrls()}는 test profile에서 GraphQL URL을 CSRF 무시 대상으로 포함해야 한다.
     */
    @Test
    void getCsrfIgnoringUrls_shouldIncludeGraphQlInTestProfile() {
        String[] urls = securityConfig.getCsrfIgnoringUrls();

        assertThat(urls).contains("/graphql/**", "/graphiql/**", "/h2/**");
    }

    // ====== 정책 일관성 검증 ======

    /**
     * 보호 URL과 공개 URL이 겹치지 않아야 한다.
     *
     * <p>authorizeHttpRequests에서 permitAll이 먼저 평가되므로,
     * 겹치는 URL은 permitAll에 의해 허용된다.</p>
     */
    @Test
    void protectedAndPermitAllUrls_shouldNotOverlap() {
        String[] protectedUrls = securityConfig.getRolesUrls();
        String[] permitAllUrls = securityConfig.getPermitAllUrls();

        assertThat(protectedUrls).noneMatch(p -> {
            for (String permit : permitAllUrls) {
                if (p.equals(permit) || p.startsWith(permit.replace("/**", "/"))) {
                    return true;
                }
            }
            return false;
        });
    }
}
