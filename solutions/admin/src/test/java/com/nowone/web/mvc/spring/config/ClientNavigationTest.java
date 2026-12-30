package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LogDataService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.web.mvc.spring.security.ClientNavigation;
import com.nowone.web.mvc.spring.security.PageRequestCache;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationSuccessHandler;
import com.nowone.web.mvc.spring.security.SecurityLogoutSuccessHandler;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

class ClientNavigationTest {
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final UsernamePasswordAuthenticationToken signedIn = new UsernamePasswordAuthenticationToken(
            new SecurityUserDetails(
                    CmUserInfo.builder().userId("editor").oid("u1").build(), "", List.of()),
            null,
            List.of());

    /** REQ-097.1 요청과 세션의 임의 주소를 무시하고 로그아웃 기본 경로로 이동한다. */
    @Test
    void logoutIgnoresUserDestination() throws Exception {
        request.setParameter(CmParam.REDIRECT_URL, "/custom");
        request.getSession().setAttribute(CmParam.REDIRECT_URL, "/stale");
        new SecurityLogoutSuccessHandler(mock(LogDataService.class), "/mng/login")
                .onLogoutSuccess(request, response, signedIn);
        assertThat(response.getRedirectedUrl()).isEqualTo("/mng/login");
    }

    /** REQ-092 시작 경로는 현재 Client에서만 선택하고 없을 때는 시스템 기본값을 쓴다. */
    @Test
    void currentClientOrDefault() throws Exception {
        CtModelInterService model = mock(CtModelInterService.class);
        when(model.getUriMap("a")).thenReturn(Map.of("START", "/adm/hr-dept-user"));
        for (String client : List.of("a", "b", "a")) {
            ClientNavigation nav =
                    new ClientConfig().clientNavigation((user, explicit) -> client, model, (user, path) -> true);
            MockHttpServletResponse next = new MockHttpServletResponse();
            new SecurityAuthenticationSuccessHandler("/adm", "/password", "/login", nav)
                    .onAuthenticationSuccess(request, next, signedIn);
            assertThat(next.getRedirectedUrl()).isEqualTo(client.equals("a") ? "/adm/hr-dept-user" : "/adm");
        }
    }

    /** REQ-097 로그아웃은 등록된 내부 주소만 허용하고 AJAX에는 이동 정보만 보낸다. */
    @Test
    void registeredLogoutForBrowserAndAjax() throws Exception {
        CtModelInterService model = mock(CtModelInterService.class);
        when(model.getUriMap("a")).thenReturn(Map.of("START", "/home", "LOGOUT", "/farewell"));
        ClientNavigation nav =
                new ClientConfig().clientNavigation((user, explicit) -> "a", model, (user, path) -> true);
        SecurityLogoutSuccessHandler logout =
                new SecurityLogoutSuccessHandler(mock(LogDataService.class), "/login", nav);
        logout.onLogoutSuccess(request, response, signedIn);
        assertThat(response.getRedirectedUrl()).isEqualTo("/farewell");
        request.addHeader("X-Requested-With", "XMLHttpRequest");
        MockHttpServletResponse ajax = new MockHttpServletResponse();
        logout.onLogoutSuccess(request, ajax, signedIn);
        assertThat(ajax.getRedirectedUrl()).isNull();
        assertThat(ajax.getContentAsString()).contains("/farewell").doesNotContain("/home", "editor");
    }

    /** REQ-097 등록된 주소라도 다른 사이트 또는 잘못된 경로면 로그인 화면으로 이동한다. */
    @Test
    void invalidPathFallsBackToLogin() throws Exception {
        for (String path : List.of("https://example.org", "//example.org", "/a/../b", "invalid")) {
            MockHttpServletResponse next = new MockHttpServletResponse();
            new SecurityLogoutSuccessHandler(mock(LogDataService.class), "/login", (auth, route) -> path)
                    .onLogoutSuccess(request, next, signedIn);
            assertThat(next.getRedirectedUrl()).isEqualTo("/login");
        }
    }

    @Test
    void originalThenResumeThenStartChecksAccessAndConsumesOnce() throws Exception {
        CtModelInterService model = mock(CtModelInterService.class);
        when(model.getUriMap("a")).thenReturn(Map.of("START", "/adm/start"));
        CmAccessChecker access = mock(CmAccessChecker.class);
        for (String page : List.of("/adm/original", "/adm/resume", "/adm/start")) {
            when(access.check("u1", page)).thenReturn(true);
        }
        ClientNavigation navigation = new ClientConfig().clientNavigation((user, explicit) -> "a", model, access);
        var handler = new SecurityAuthenticationSuccessHandler("/adm", "/password", "/login", navigation);
        request.setMethod("GET");
        request.setRequestURI("/adm/original");
        PageRequestCache cache = new PageRequestCache();
        cache.saveRequest(request, response);
        request.getSession().setAttribute(CmParam.REDIRECT_URL, "/adm/resume");
        request.setAttribute(CmParam.CHANGE_PW, CmConst.YES);
        assertTarget(handler, "/password");
        request.removeAttribute(CmParam.CHANGE_PW);
        assertTarget(handler, "/adm/original");
        assertTarget(handler, "/adm/start");
        cache.saveRequest(request, response);
        when(access.check("u1", "/adm/original")).thenReturn(false);
        request.getSession().setAttribute(CmParam.REDIRECT_URL, "/adm/resume");
        assertTarget(handler, "/adm/resume");
        when(access.check("u1", "/adm/original")).thenReturn(true);
        new PageRequestCache(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)).saveRequest(request, response);
        assertTarget(handler, "/adm/start");
        request.setMethod("POST");
        cache.saveRequest(request, response);
        when(access.check("u1", "/adm/start")).thenReturn(false);
        assertTarget(handler, "/adm");
    }

    private void assertTarget(SecurityAuthenticationSuccessHandler handler, String target) throws Exception {
        var next = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(request, next, signedIn);
        assertThat(next.getRedirectedUrl()).isEqualTo(target);
    }
}
