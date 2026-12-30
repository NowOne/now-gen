package com.nowone.web.mvc.spring.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.util.json.JsonUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.session.SessionInformationExpiredEvent;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;

class SecurityErrorResponseTest {

    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final StringWriter body = new StringWriter();

    @Test
    void onlyAnAuthenticatedNonAnonymousPrincipalCountsAsLogin() {
        var handler = new SecurityAccessDeniedHandler(new StaticMessageSource(), new FixedLocaleResolver(), "/denied");
        var context = SecurityContextHolder.createEmptyContext();
        var previous = SecurityContextHolder.getContext();
        SecurityContextHolder.setContext(context);
        try {
            assertThat(handler.isLogin()).isFalse();
            context.setAuthentication(new AnonymousAuthenticationToken(
                    "test", "guest", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
            assertThat(handler.isLogin()).isFalse();
            context.setAuthentication(UsernamePasswordAuthenticationToken.unauthenticated("user", null));
            assertThat(handler.isLogin()).isFalse();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("user", null, List.of()));
            assertThat(handler.isLogin()).isTrue();
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    /** 별도 경로를 쓰는 솔루션에서 JSON 요청이 겹쳐도 GraphQL 오류 형식과 미인증 상태가 우선한다. */
    @Test
    void graphQlTakesPrecedenceOverAjax() throws Exception {
        when(request.getContextPath()).thenReturn("/admin");
        when(request.getRequestURI()).thenReturn("/admin/query");
        when(request.getHeader("Accept")).thenReturn("application/json");
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        SecurityAccessDeniedHandler handler = new SecurityAccessDeniedHandler(
                new StaticMessageSource(), new FixedLocaleResolver(), "/denied", "/query");

        handler.handle(request, response, new AccessDeniedException("denied"));

        verify(response).setStatus(401);
        String code = CmErrorCode.NOT_LOGIN.getErrorId();
        Map<String, Object> extensions = Map.of("success", false, "errorId", code, "errorMsg", code);
        assertThat(JsonUtil.toObjectMap(body.toString()))
                .containsEntry("data", null)
                .containsEntry("errors", List.of(Map.of("message", code, "extensions", extensions)));
    }

    /** 일반 API의 세션 만료에는 GraphQL 감싸기 없이 기존 DTO의 오류 코드와 상태를 반환한다. */
    @Test
    void expiredAjaxSessionReturnsPlainError() throws IOException {
        when(request.getRequestURI()).thenReturn("/api");
        when(request.getHeader("X-Requested-With")).thenReturn("XMLHttpRequest");
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        SecuritySessionInformationExpiredStrategy strategy =
                new SecuritySessionInformationExpiredStrategy(null, null, "/expired");

        strategy.onExpiredSessionDetected(expiredSession());

        verify(response).setStatus(401);
        String code = CmErrorCode.LOGOUT_BY_FORCED_EXPIRED.getErrorId();
        assertThat(JsonUtil.toObjectMap(body.toString()))
                .containsEntry("success", false)
                .containsEntry("errorId", code)
                .containsEntry("errorMsg", code)
                .doesNotContainKey("errors");
    }

    /** HTML 요청은 솔루션이 생성자에 주입한 이동 전략으로 만료 페이지를 연다. */
    @Test
    void expiredPageUsesProvidedRedirectStrategy() throws IOException {
        when(request.getRequestURI()).thenReturn("/home");
        RedirectStrategy redirectStrategy = mock(RedirectStrategy.class);
        SecuritySessionInformationExpiredStrategy strategy =
                new SecuritySessionInformationExpiredStrategy(null, null, redirectStrategy, "/expired", null);

        strategy.onExpiredSessionDetected(expiredSession());

        verify(redirectStrategy).sendRedirect(request, response, "/expired");
    }

    private SessionInformationExpiredEvent expiredSession() {
        return new SessionInformationExpiredEvent(mock(SessionInformation.class), request, response);
    }
}
