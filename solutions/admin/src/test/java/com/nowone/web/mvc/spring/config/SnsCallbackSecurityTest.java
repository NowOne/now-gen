package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.sns.service.OauthSnsAuthService;
import com.nowone.cm.sns.service.SnsServiceFactory;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.share.inter.SharePersistCacheInterService;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.http.action.impl.DefaultSnsAuthHttpAction;
import com.nowone.web.http.action.impl.DefaultSnsResultHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.mvc.cm.http.service.impl.DefaultHttpParamService;
import com.nowone.web.service.impl.PersistHttpParamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSessionEvent;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.util.HttpSessionMutexListener;

/**
 * 전체 admin 서버나 DB를 기동하지 않는 보안 조립 계약 테스트다.
 *
 * <p>실제 AbstractSecurityConfig.configureHttpSecurity와 admin의 추가 matcher를 연결한 최소
 * SecurityFilterChain/CSRF 필터를 실행한다. 콜백 컨트롤러는 테스트 전용 진입점이며 실제 SNS 액션을
 * 연결하며 state 검증/소비는 실제 SNS 액션과 DefaultHttpParamService를 사용한다.
 */
class SnsCallbackSecurityTest {
    /** 시작 경로에만 매핑된 미등록 앱은 정상 state로 콜백을 받아도 기본 앱에 로그인할 수 없다. */
    @Test
    void callbackRejectsUnknownClientMappedOnlyAtStart() throws Exception {
        try (SecurityFixture fixture = new SecurityFixture("production")) {
            MockHttpServletRequest start = new MockHttpServletRequest(fixture.context.getServletContext());
            start.setRequestURI("/cm/sns/auth/apple");
            String state = fixture.controller.start(start);
            MockHttpSession session = (MockHttpSession) start.getSession(false);
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param("state", state))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string("state-rejected"));
            verify(fixture.controller.clients).getClient("unregistered");
            verifyNoInteractions(fixture.controller.login);
        }
    }

    /** 이전 요청의 취소는 현재 인증에 영향을 주지 않고, 유효한 취소는 코드가 함께 와도 교환 없이 한 번만 소비한다. */
    @Test
    void cancelsOnlyMatchingStateAndNeverExchangesCode() throws Exception {
        try (SecurityFixture fixture = new SecurityFixture("production")) {
            MockHttpServletRequest request = new MockHttpServletRequest(fixture.context.getServletContext());
            String previous = fixture.controller.start(request);
            String current = fixture.controller.start(request);
            MockHttpSession session = (MockHttpSession) request.getSession(false);
            for (String state : List.of(previous, current)) {
                fixture.mockMvc
                        .perform(post("/cm/sns/result/apple")
                                .session(session)
                                .param(CmParam.ERROR, "access_denied")
                                .param(CmParam.STATE, state))
                        .andExpect(status().isBadRequest());
                assertEquals(
                        state.equals(previous) ? current : null, session.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID));
            }
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param(CmParam.STATE, current))
                    .andExpect(status().isBadRequest());
            verify(fixture.controller.provider, never()).snsUserInfo(any(), any(), any());
            verifyNoInteractions(fixture.controller.login);
        }
    }

    @Test
    void appleRestartReplacesCurrentSessionFlowWithoutChangingCsrfRoute() throws Exception {
        // 같은 세션에서 재시작하면 이전 POST는 거부하고 최신 POST만 한 번 처리한다.
        try (SecurityFixture fixture = new SecurityFixture("production")) {
            MockHttpServletRequest initialRequest = new MockHttpServletRequest(fixture.context.getServletContext());
            String previous = fixture.controller.start(initialRequest);
            String current = fixture.controller.start(initialRequest);
            MockHttpSession session = (MockHttpSession) initialRequest.getSession(false);
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param("state", previous))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string("state-rejected"));
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param("state", current))
                    .andExpect(status().isOk())
                    .andExpect(content().string("state-consumed"));
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param("state", current))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string("state-rejected"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"test", "production"})
    void exactApplePostReachesRealStateValidationAndConsumesOnlyOnce(String profile) throws Exception {
        // 두 base 분기에 실제 CSRF 필터가 포함되고, CSRF 예외 뒤에도 state가 필수인지 확인한다.
        try (SecurityFixture fixture = new SecurityFixture(profile)) {
            SecurityFilterChain chain = fixture.context.getBean(SecurityFilterChain.class);
            assertTrue(chain.getFilters().stream().anyMatch(CsrfFilter.class::isInstance));
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string("state-rejected"));
            assertEquals(1, fixture.controller.appleInvocations.get());

            MockHttpServletRequest initialRequest = new MockHttpServletRequest(fixture.context.getServletContext());
            String state = fixture.controller.start(initialRequest);
            MockHttpSession session = (MockHttpSession) initialRequest.getSession(false);
            // 유효 state 문자열만 전달하고 세션 쿠키를 잃은 요청도 거부되어야 한다.
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").param("state", state))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string("state-rejected"));
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param("state", state))
                    .andExpect(status().isOk())
                    .andExpect(content().string("state-consumed"));
            fixture.mockMvc
                    .perform(post("/cm/sns/result/apple").session(session).param("state", state))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().string("state-rejected"));
            assertEquals(4, fixture.controller.appleInvocations.get());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"test", "production"})
    void otherPostsRemainCsrfProtectedAndValidCsrfStillWorks(String profile) throws Exception {
        // 공급자 변경, 다른 경로, 접미/하위 경로에는 예외가 넓어지지 않아야 한다.
        try (SecurityFixture fixture = new SecurityFixture(profile)) {
            List<String> protectedPaths = List.of(
                    "/cm/sns/result/naver",
                    "/cm/sns/result/google",
                    "/cm/sns/result/apple/extra",
                    "/cm/sns/result/appleSuffix",
                    "/cm/sns/result/apple/",
                    "/other");
            for (String path : protectedPaths) {
                fixture.mockMvc.perform(post(path)).andExpect(status().isForbidden());
                fixture.mockMvc
                        .perform(post(path).with(csrf()))
                        .andExpect(status().isOk())
                        .andExpect(content().string("protected-post"));
            }
            assertEquals(0, fixture.controller.appleInvocations.get());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"test", "production"})
    void contextPathIsExcludedFromExactAppleMatcher(String profile) throws Exception {
        // 애플리케이션 contextPath는 matcher 패턴에 넣지 않아도 실제 요청에서 올바르게 제외된다.
        try (SecurityFixture fixture = new SecurityFixture(profile)) {
            MockHttpServletRequest initialRequest = new MockHttpServletRequest(fixture.context.getServletContext());
            String state = fixture.controller.start(initialRequest);
            MockHttpSession session = (MockHttpSession) initialRequest.getSession(false);
            fixture.mockMvc
                    .perform(post("/admin/cm/sns/result/apple")
                            .contextPath("/admin")
                            .session(session)
                            .param("state", state))
                    .andExpect(status().isOk())
                    .andExpect(content().string("state-consumed"));
            fixture.mockMvc
                    .perform(post("/admin/cm/sns/result/google").contextPath("/admin"))
                    .andExpect(status().isForbidden());
            fixture.mockMvc
                    .perform(post("/admin/cm/sns/result/apple/extra").contextPath("/admin"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void additionalMatcherIsPostOnlyAndSafeGetUsesDefaultCsrfPolicy() throws Exception {
        // GET 성공은 새 예외가 아니라 Spring Security의 안전 메서드 기본 정책에 따른다.
        RequestMatcher[] matchers = adminSecurityConfig().getAdditionalCsrfIgnoringRequestMatchers();
        assertEquals(1, matchers.length);
        for (String method : List.of("GET", "HEAD", "OPTIONS", "PUT", "PATCH", "DELETE")) {
            MockHttpServletRequest request = new MockHttpServletRequest(method, "/cm/sns/result/apple");
            assertFalse(matchers[0].matches(request));
        }
        assertTrue(matchers[0].matches(new MockHttpServletRequest("POST", "/cm/sns/result/apple")));
        try (SecurityFixture fixture = new SecurityFixture("production")) {
            fixture.mockMvc.perform(get("/probe")).andExpect(status().isOk());
        }
    }

    @Test
    void defaultConfigurationRegistersMutexListenerAndOnlyGoogle() {
        // SnsConfig만 등록하여 @Value 기본 true와 실제 @Bean 조립을 검사하며 외부 discovery는 호출하지 않는다.
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(SnsConfig.class, LocalParamConfiguration.class);
            context.refresh();
            ServletListenerRegistrationBean<?> registration = context.getBean(ServletListenerRegistrationBean.class);
            assertInstanceOf(HttpSessionMutexListener.class, registration.getListener());
            SnsServiceFactory factory = context.getBean(SnsServiceFactory.class);
            assertEquals(List.of("google"), factory.getInfo());
        }
    }

    @Test
    void actualLocalAndPersistAdaptersAreAcceptedButNullIsRejected() {
        // 저장소 종류로 조립을 막지 않고 주입된 실제 어댑터를 사용한다.
        for (HttpParamService service : List.of(
                new DefaultHttpParamService(),
                new PersistHttpParamService(mock(SharePersistCacheInterService.class), 600))) {
            assertNotNull(new DefaultSnsAuthHttpAction(
                    null, null, null, null, null, null, service, (host, path) -> null, "/adm"));
            assertNotNull(new DefaultSnsResultHttpAction(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    service,
                    null,
                    null,
                    (user, explicit) -> "oid",
                    mock(LoginSessionInterService.class),
                    "id",
                    "form",
                    "/adm"));
        }
        assertThrows(
                NullPointerException.class,
                () -> new DefaultSnsAuthHttpAction(
                        null, null, null, null, null, null, null, (host, path) -> null, "/adm"));
        assertThrows(
                NullPointerException.class,
                () -> new DefaultSnsResultHttpAction(
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        (user, explicit) -> "oid",
                        mock(LoginSessionInterService.class),
                        "id",
                        "form",
                        "/adm"));
    }

    /** 기존 public 4인자 생성자를 그대로 사용하며 실제 토큰이나 앱 비밀값은 전달하지 않는다. */
    private static SnsConfig snsConfig() {
        return new SnsConfig("https://fixture.example.test", "/cm/sns/result/", "fixture-client", "fixture-secret");
    }

    /** admin의 실제 matcher 구현만 사용하며 인증 공급자와 도메인 서비스 bean은 생성하지 않는다. */
    private static SecurityConfig adminSecurityConfig() {
        return new SecurityConfig(
                (auth, route) -> null,
                null,
                null,
                null,
                null,
                null,
                null,
                "production",
                "company",
                "fixture",
                "/login",
                "/login/process",
                "/success",
                "/logout",
                "/password");
    }

    @Configuration(proxyBeanMethods = false)
    static class LocalParamConfiguration {
        @Bean
        HttpParamService httpParamService() {
            return new DefaultHttpParamService();
        }
    }

    /** 컴포넌트 스캔 없이 최소 MVC/보안 설정과 테스트 전용 컨트롤러만 등록한다. */
    @Configuration(proxyBeanMethods = false)
    @EnableWebSecurity
    @EnableWebMvc
    static class MinimalWebConfiguration {
        @Bean
        HttpParamService httpParamService() {
            return new DefaultHttpParamService();
        }

        @Bean
        CallbackController callbackController(HttpParamService httpParamService) {
            return new CallbackController(httpParamService);
        }

        @Bean
        SecurityFilterChain fixtureSecurityFilterChain(
                HttpSecurity httpSecurity, @Value("${fixture.profile}") String activeProfiles) throws Exception {
            new MinimalSecurityConfig(activeProfiles).configureHttpSecurity(httpSecurity);
            return httpSecurity.build();
        }
    }

    /** base의 실제 두 configureHttpSecurity 분기에 admin의 실제 추가 matcher를 이어 붙인다. */
    static class MinimalSecurityConfig extends AbstractSecurityConfig {
        MinimalSecurityConfig(String activeProfiles) {
            super(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    activeProfiles,
                    "company",
                    "fixture",
                    "/login",
                    "/success",
                    "/login/process",
                    "/logout",
                    "/password");
        }

        @Override
        protected RequestMatcher[] getAdditionalCsrfIgnoringRequestMatchers() {
            return adminSecurityConfig().getAdditionalCsrfIgnoringRequestMatchers();
        }

        @Override
        protected boolean isCors() {
            // CORS는 이 계약 검증의 대상이 아니며 운영 설정은 변경하지 않는다.
            return false;
        }
    }

    /** 테스트용 MVC 진입점이다. 실제 SNS 액션 테스트와 구별하며 state 소비만 실제 저장소에 위임한다. */
    @RestController
    static class CallbackController {
        private final CtModelInterService clients = mock(CtModelInterService.class);
        private final LoginInterService login = mock(LoginInterService.class);
        private final DefaultSnsAuthHttpAction startAction;
        private final DefaultSnsResultHttpAction resultAction;
        private final OauthSnsAuthService provider = mock(OauthSnsAuthService.class);
        private final AtomicInteger appleInvocations = new AtomicInteger();

        CallbackController(HttpParamService httpParamService) {
            SnsServiceFactory factory = new SnsServiceFactory();
            when(provider.getSnsSite()).thenReturn("apple");
            when(provider.getClientId()).thenReturn("fixture-client");
            when(provider.getAuthUrl(anyString(), anyString())).thenReturn("https://fixture.test/auth");
            when(provider.snsUserInfo(anyString(), anyString(), anyString()))
                    .thenReturn(new SnsUserInfo("apple", null, "subject"));
            factory.put(provider);
            HttpModelService modelService = mock(HttpModelService.class);
            ClientConfig.Routes routes = new ClientConfig.Routes(
                    List.of(new ClientConfig.Mapping(null, "/cm/sns/auth/apple", "unregistered")));
            when(clients.getClient("client0001"))
                    .thenReturn(CtClient.DTO
                            .builder()
                            .oid("client0001")
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .build());
            CmClientResolver resolver =
                    new RequestClientResolver("client0001", routes, clients, mock(CtInterService.class));
            startAction = new DefaultSnsAuthHttpAction(
                    modelService, null, null, null, null, factory, httpParamService, routes, "/adm");
            resultAction =
                    new DefaultSnsResultHttpAction(
                            modelService,
                            null,
                            null,
                            null,
                            null,
                            factory,
                            mock(com.nowone.cm.sns.service.SnsInterService.class),
                            login,
                            null,
                            httpParamService,
                            null,
                            null,
                            resolver,
                            mock(LoginSessionInterService.class),
                            "id",
                            "form",
                            "/adm") {
                        @Override
                        protected String processLogin(
                                SnsUserInfo info,
                                Model model,
                                HttpServletRequest request,
                                HttpServletResponse response) {
                            afterAuth(
                                    AuthCheck.Response.builder()
                                            .userOid("user1")
                                            .build(),
                                    request,
                                    response);
                            return "state-consumed";
                        }
                    };
        }

        String start(MockHttpServletRequest request) {
            request.setMethod("GET");
            request.setAttribute("site", "apple");
            if (request.getSession(false) == null) {
                new HttpSessionMutexListener().sessionCreated(new HttpSessionEvent(request.getSession()));
            }
            startAction.perform(param(request));
            ArgumentCaptor<String> states = ArgumentCaptor.forClass(String.class);
            verify(provider, atLeastOnce()).getAuthUrl(states.capture(), anyString());
            @SuppressWarnings("unchecked")
            Map<String, String> current =
                    (Map<String, String>) request.getSession().getAttribute(CmParam.SESSION_HTTP_PARAM_MAP);
            assertEquals(states.getValue(), request.getSession().getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID));
            assertNotNull(current.get(CmParam.STATE + ":" + states.getValue()));
            assertNotNull(current.get(CmParam.NONCE));
            return states.getValue();
        }

        private HttpParam param(HttpServletRequest request) {
            HttpParam param = mock(HttpParam.class);
            when(param.getRequest()).thenReturn(request);
            when(param.getResponse()).thenReturn(new MockHttpServletResponse());
            when(param.getMethod()).thenReturn(request.getMethod());
            when(param.getModel()).thenReturn(new ExtendedModelMap());
            return param;
        }

        @PostMapping("/cm/sns/result/apple")
        ResponseEntity<String> apple(
                HttpServletRequest request, @RequestParam(value = "state", required = false) String state) {
            appleInvocations.incrementAndGet();
            try {
                request.setAttribute("site", "apple");
                HttpServletRequest callback = new jakarta.servlet.http.HttpServletRequestWrapper(request) {
                    @Override
                    public String getParameter(String name) {
                        return CmParam.AUTH_CODE.equals(name) ? "fixture-code" : super.getParameter(name);
                    }
                };
                resultAction.perform(param(callback));
                return ResponseEntity.ok("state-consumed");
            } catch (CmException exception) {
                return ResponseEntity.badRequest().body("state-rejected");
            }
        }

        @PostMapping("/**")
        String protectedPost() {
            return "protected-post";
        }

        @GetMapping("/probe")
        String safeGet() {
            return "safe-get";
        }
    }

    /** 각 검증에 독립 세션 저장소와 실제 필터 체인을 가진 작은 웹 컨텍스트를 만든다. */
    static class SecurityFixture implements AutoCloseable {
        private final AnnotationConfigWebApplicationContext context;
        private final MockMvc mockMvc;
        private final CallbackController controller;

        SecurityFixture(String profile) {
            context = new AnnotationConfigWebApplicationContext();
            context.setServletContext(new MockServletContext());
            context.getEnvironment()
                    .getPropertySources()
                    .addFirst(new MapPropertySource("fixture", Map.of("fixture.profile", profile)));
            context.register(MinimalWebConfiguration.class);
            context.refresh();
            controller = context.getBean(CallbackController.class);
            mockMvc = MockMvcBuilders.webAppContextSetup(context)
                    .apply(springSecurity())
                    .build();
        }

        @Override
        public void close() {
            context.close();
        }
    }
}
