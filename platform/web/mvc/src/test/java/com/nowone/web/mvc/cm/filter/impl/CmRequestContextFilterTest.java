package com.nowone.web.mvc.cm.filter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

class CmRequestContextFilterTest {

    @BeforeEach
    @AfterEach
    void clearMdc() {
        invokeMdc("clear");
    }

    @ParameterizedTest(name = "첫 요청에서 예외 발생: {0}")
    @ValueSource(booleans = {false, true})
    void clearsRequestContextBeforeNextRequestOnSameThread(boolean failFirstRequest) throws Exception {
        CmRequestContextFilter cmRequestContextFilter = new CmRequestContextFilter();
        MockHttpServletRequest firstRequest = new MockHttpServletRequest("GET", "/first");
        HttpSession firstSession = new MockHttpSession(null, "first-test-session");
        firstRequest.setSession(firstSession);
        ServletException chainFailure = new ServletException("합성 필터 체인 예외");
        AtomicReference<String> firstRequestId = new AtomicReference<>();
        FilterChain firstChain = (request, response) -> {
            assertThat(firstRequest.getSession(false)).isSameAs(firstSession);
            firstRequestId.set(assertBoundContext(firstSession));
            if (failFirstRequest) {
                throw chainFailure;
            }
        };
        assertNoRequestContext();

        if (failFirstRequest) {
            assertThatThrownBy(() ->
                            cmRequestContextFilter.doFilter(firstRequest, new MockHttpServletResponse(), firstChain))
                    .isSameAs(chainFailure);
        } else {
            cmRequestContextFilter.doFilter(firstRequest, new MockHttpServletResponse(), firstChain);
        }
        assertThat(firstRequestId.get()).isNotNull();
        assertNoRequestContext();

        // 정상·예외 반환 직후 같은 스레드에서 세션 없는 요청을 보내 현재 세션 획득과 요청 격리를 확인한다.
        MockHttpServletRequest nextRequest = new MockHttpServletRequest("GET", "/next");
        assertThat(nextRequest.getSession(false)).isNull();
        AtomicReference<String> nextRequestId = new AtomicReference<>();
        cmRequestContextFilter.doFilter(nextRequest, new MockHttpServletResponse(), (request, response) -> {
            HttpSession nextSession = nextRequest.getSession(false);
            assertThat(nextSession).isNotNull();
            assertThat(nextSession.getId()).isNotEqualTo(firstSession.getId());
            nextRequestId.set(assertBoundContext(nextSession));
        });
        assertThat(nextRequestId.get()).isNotNull().isNotEqualTo(firstRequestId.get());
        assertNoRequestContext();
    }

    private static String assertBoundContext(HttpSession session) {
        assertThat(CmScopedHelper.CTX.isBound()).isTrue();
        CmRequestContext context = CmScopedHelper.CTX.get();
        String requestId = context.getRequestId();
        assertThat(requestId).isNotBlank();
        assertThat(context.getSessionId()).isEqualTo(session.getId());
        assertThat(currentMdc()).isEqualTo(Map.of("requestId", requestId, "sessionId", session.getId()));
        return requestId;
    }

    private static void assertNoRequestContext() {
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
        assertThat(currentMdc()).isNullOrEmpty();
    }

    private static Map<?, ?> currentMdc() {
        return (Map<?, ?>) invokeMdc("getCopyOfContextMap");
    }

    // 테스트 컴파일 의존성을 늘리지 않고 런타임의 실제 SLF4J MDC 공개 API를 호출한다.
    private static Object invokeMdc(String methodName) {
        Class<?> mdc = ClassUtils.resolveClassName("org.slf4j.MDC", ClassUtils.getDefaultClassLoader());
        Method method = Objects.requireNonNull(ReflectionUtils.findMethod(mdc, methodName));
        return ReflectionUtils.invokeMethod(method, null);
    }
}
