package com.nowone.web.mvc.cm.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

class CmCookieServiceTest {

    private static final String COOKIE_NAME = "theme";
    private static final String COOKIE_VALUE = "blue";
    private static final Map<String, String> COOKIES = Map.of(COOKIE_NAME, COOKIE_VALUE);
    private static final String DEFAULT_DOMAIN = "example.test";
    private static final String EXPLICIT_DOMAIN = "app.example.test";
    private static final String DEFAULT_PATH = "/preferences";
    private static final String DEFAULT_SAME_SITE = "Strict";
    private static final int DEFAULT_MAX_AGE = 600;
    private static final int EXPLICIT_MAX_AGE = 120;

    private final CmCookieService cmCookieService = new CmCookieService();

    @Test
    void returnsOnlyExactNameMatchesInRequestOrder() {
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        // 다른 이름과 대소문자만 다른 이름은 제외하고, 이름이 같은 값은 정렬하지 않고 요청 순서대로 반환한다.
        when(httpServletRequest.getCookies()).thenReturn(new Cookie[] {
            new Cookie("Theme", "different-case"),
            new Cookie("theme", "zebra"),
            new Cookie("locale", "en"),
            new Cookie("theme", "apple")
        });

        assertThat(cmCookieService.getCookieValues("theme", httpServletRequest)).containsExactly("zebra", "apple");
    }

    @Test
    void returnsEmptyListWhenNoNameMatches() {
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        // 요청에 쿠키가 있어도 찾는 이름이 없으면 빈 목록을 반환한다.
        when(httpServletRequest.getCookies()).thenReturn(new Cookie[] {new Cookie("locale", "en")});

        assertThat(cmCookieService.getCookieValues("theme", httpServletRequest)).isEmpty();
    }

    @Test
    void returnsEmptyListWhenRequestHasNoCookies() {
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        // 쿠키가 없는 Servlet 요청에서는 getCookies()가 null을 반환하지만 서비스 결과는 빈 목록이다.
        when(httpServletRequest.getCookies()).thenReturn(null);

        assertThat(cmCookieService.getCookieValues("theme", httpServletRequest)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void inheritsBothFlagsWithExplicitMaxAge(boolean enabled) {
        CmCookieService configuredCookieService = configuredCookieService(enabled, enabled);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 만료만 지정하면 설정된 두 보안 속성과 기본 도메인이 유지된다.
        configuredCookieService.addCookies(httpServletResponse, COOKIES, EXPLICIT_MAX_AGE);

        assertCookie(httpServletResponse, enabled, enabled, EXPLICIT_MAX_AGE, DEFAULT_DOMAIN);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void inheritsBothFlagsWithExplicitMaxAgeAndDomain(boolean enabled) {
        CmCookieService configuredCookieService = configuredCookieService(enabled, enabled);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 도메인을 지정하는 오버로드도 생략된 두 속성을 설정에서 가져온다.
        configuredCookieService.addCookies(httpServletResponse, COOKIES, EXPLICIT_MAX_AGE, EXPLICIT_DOMAIN);

        assertCookie(httpServletResponse, enabled, enabled, EXPLICIT_MAX_AGE, EXPLICIT_DOMAIN);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void preservesExplicitHttpOnlyAndInheritsSecure(boolean enabled) {
        CmCookieService configuredCookieService = configuredCookieService(enabled, enabled);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 명시한 HttpOnly가 설정과 달라도 그 값을 유지하고, Secure만 설정을 따른다.
        configuredCookieService.addCookies(httpServletResponse, COOKIES, EXPLICIT_MAX_AGE, !enabled);

        assertCookie(httpServletResponse, !enabled, enabled, EXPLICIT_MAX_AGE, DEFAULT_DOMAIN);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void preservesExplicitHttpOnlyAndInheritsSecureWithDomain(boolean enabled) {
        CmCookieService configuredCookieService = configuredCookieService(enabled, enabled);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 도메인을 지정해도 HttpOnly를 false로 명시하면 헤더에 나타나지 않고, true이면 나타난다.
        configuredCookieService.addCookies(httpServletResponse, COOKIES, EXPLICIT_MAX_AGE, !enabled, EXPLICIT_DOMAIN);

        assertCookie(httpServletResponse, !enabled, enabled, EXPLICIT_MAX_AGE, EXPLICIT_DOMAIN);
    }

    @Test
    void inheritsConfiguredMaxAgeDomainAndFlagsFromShortcut() {
        CmCookieService configuredCookieService = configuredCookieService(true, false);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 만료와 도메인을 생략하면 각각의 설정값을 사용하고, 두 보안 속성도 독립적으로 상속한다.
        configuredCookieService.addCookies(httpServletResponse, COOKIES);

        assertCookie(httpServletResponse, true, false, DEFAULT_MAX_AGE, DEFAULT_DOMAIN);
    }

    @Test
    void inheritsConfiguredMaxAgeAndFlagsFromShortcutWithDomain() {
        CmCookieService configuredCookieService = configuredCookieService(false, true);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 도메인만 지정하면 도메인만 바뀌고, 만료와 두 보안 속성은 설정을 따른다.
        configuredCookieService.addCookies(httpServletResponse, COOKIES, EXPLICIT_DOMAIN);

        assertCookie(httpServletResponse, false, true, DEFAULT_MAX_AGE, EXPLICIT_DOMAIN);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void preservesBothExplicitFlags(boolean enabled) {
        CmCookieService configuredCookieService = configuredCookieService(!enabled, enabled);
        HttpServletResponse httpServletResponse = responseWithCookieHeaderAdapter();

        // 두 속성을 모두 지정하는 경로에서는 어느 속성도 설정값으로 덮어쓰지 않는다.
        configuredCookieService.addCookies(
                httpServletResponse, COOKIES, EXPLICIT_MAX_AGE, enabled, !enabled, EXPLICIT_DOMAIN);

        assertCookie(httpServletResponse, enabled, !enabled, EXPLICIT_MAX_AGE, EXPLICIT_DOMAIN);
    }

    private static CmCookieService configuredCookieService(boolean httpOnly, boolean secure) {
        return new CmCookieService(DEFAULT_DOMAIN, DEFAULT_MAX_AGE, DEFAULT_PATH, DEFAULT_SAME_SITE, httpOnly, secure);
    }

    private static HttpServletResponse responseWithCookieHeaderAdapter() {
        HttpServletResponse httpServletResponse = mock(HttpServletResponse.class);
        // 테스트 응답에서만 Servlet 쿠키를 Spring 직렬화로 연결한다. 실제 컨테이너나 브라우저를 재현하지 않는다.
        doAnswer((InvocationOnMock invocation) -> {
                    Cookie cookie = invocation.getArgument(0, Cookie.class);
                    ResponseCookie responseCookie = ResponseCookie.from(cookie.getName(), cookie.getValue())
                            .httpOnly(cookie.isHttpOnly())
                            .secure(cookie.getSecure())
                            .maxAge(cookie.getMaxAge())
                            .domain(cookie.getDomain())
                            .path(cookie.getPath())
                            .sameSite(cookie.getAttribute("SameSite"))
                            .build();
                    httpServletResponse.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());
                    return null;
                })
                .when(httpServletResponse)
                .addCookie(any(Cookie.class));
        return httpServletResponse;
    }

    private static void assertCookie(
            HttpServletResponse httpServletResponse, boolean httpOnly, boolean secure, int maxAge, String domain) {
        // 헤더 변환과 별개로 서비스가 Servlet 경계에 넘긴 쿠키의 속성을 먼저 검사한다.
        ArgumentCaptor<Cookie> cookieCaptor = ArgumentCaptor.forClass(Cookie.class);
        verify(httpServletResponse).addCookie(cookieCaptor.capture());
        Cookie cookie = cookieCaptor.getValue();
        assertThat(cookie.getName()).isEqualTo(COOKIE_NAME);
        assertThat(cookie.getValue()).isEqualTo(COOKIE_VALUE);
        assertThat(cookie.isHttpOnly()).isEqualTo(httpOnly);
        assertThat(cookie.getSecure()).isEqualTo(secure);
        assertThat(cookie.getMaxAge()).isEqualTo(maxAge);
        assertThat(cookie.getDomain()).isEqualTo(domain);
        assertThat(cookie.getPath()).isEqualTo(DEFAULT_PATH);
        assertThat(cookie.getAttribute("SameSite")).isEqualTo(DEFAULT_SAME_SITE);

        // 만료 시각 문자열과 속성 순서에 의존하지 않고, 헤더의 개별 속성과 플래그 유무를 비교한다.
        ArgumentCaptor<String> headerCaptor = ArgumentCaptor.forClass(String.class);
        verify(httpServletResponse).addHeader(eq(HttpHeaders.SET_COOKIE), headerCaptor.capture());
        List<String> attributes = List.of(headerCaptor.getValue().split("; "));
        assertThat(attributes)
                .startsWith(COOKIE_NAME + "=" + COOKIE_VALUE)
                .contains(
                        "Max-Age=" + maxAge,
                        "Domain=" + domain,
                        "Path=" + DEFAULT_PATH,
                        "SameSite=" + DEFAULT_SAME_SITE);
        assertThat(attributes.contains("HttpOnly"))
                .as("Set-Cookie의 HttpOnly 속성")
                .isEqualTo(httpOnly);
        assertThat(attributes.contains("Secure")).as("Set-Cookie의 Secure 속성").isEqualTo(secure);
    }
}
