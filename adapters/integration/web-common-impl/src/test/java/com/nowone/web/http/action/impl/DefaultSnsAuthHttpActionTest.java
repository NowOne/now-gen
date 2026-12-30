package com.nowone.web.http.action.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.OauthSnsAuthService;
import com.nowone.cm.sns.service.SnsServiceFactory;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.mvc.cm.http.service.impl.DefaultHttpParamService;
import com.nowone.web.service.impl.PersistHttpParamService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;

/** public perform 경계에서 로그인 상태별 분기와 서버 발급 인증 값을 확인한다. */
class DefaultSnsAuthHttpActionTest {
    /** SNS 콜백이 다른 경로로 돌아와도 인증 시작 경로에서 매핑된 미등록 앱을 잃지 않는다. */
    @Test
    void remembersMappedClientForCallback() {
        Fixture fixture = new Fixture();
        MockHttpServletRequest request = fixture.request();
        request.setRequestURI("/cm/sns/auth/test");
        fixture.perform(request);
        assertEquals("unregistered", fixture.httpParamService.getParamMapValue(request, CmParam.CLIENT_OID));
    }

    /** 명시한 앱이 공백이면 기본 앱으로 바뀌지 않도록 인증 요청을 거부한다. */
    @Test
    void rejectsBlankExplicitClient() {
        Fixture fixture = new Fixture();
        MockHttpServletRequest request = fixture.request();
        request.addParameter(CmParam.CLIENT_OID, " ");
        CmException failure = assertThrows(CmException.class, () -> fixture.perform(request));
        assertEquals(CmErrorCode.CLIENT_INVALID.getErrorId(), failure.getErrorId());
    }

    /** cooldown 이내 재시작도 state·nonce·공급자 client를 최신 요청으로 교체한다. */
    @Test
    void secondStartReplacesSnapshotEvenWithinGenericParamCooldown() {
        Fixture fixture = new Fixture();
        MockHttpServletRequest first = fixture.request();
        first.addParameter(CmParam.CLIENT_ID, "local-client");
        first.addParameter(CmParam.CLIENT_OID, "local-oid");
        first.setQueryString("client_id=local-client&client_oid=local-oid");
        assertEquals("redirect:https://provider.test/authorize", fixture.perform(first));
        assertEquals("local-oid", fixture.httpParamService.getParamMapValue(first, CmParam.CLIENT_OID));
        MockHttpServletRequest second = fixture.request();
        second.setSession(first.getSession());
        second.addParameter(CmParam.CLIENT_ID, "latest-client");
        second.addParameter(CmParam.CLIENT_OID, "latest-oid");
        fixture.perform(second);
        assertEquals("latest-oid", fixture.httpParamService.getParamMapValue(second, CmParam.CLIENT_OID));
        ArgumentCaptor<String> states = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> nonces = ArgumentCaptor.forClass(String.class);
        verify(fixture.provider, times(2)).getAuthUrl(states.capture(), nonces.capture());
        assertNotEquals(states.getAllValues().get(0), states.getAllValues().get(1));
        assertNotEquals(nonces.getAllValues().get(0), nonces.getAllValues().get(1));
        String state = states.getAllValues().get(1);
        assertEquals(state, second.getSession().getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID));
        assertNotNull(fixture.httpParamService.getParamMapValue(second, state, CmParam.STATE + ":" + state));
        assertEquals(
                nonces.getAllValues().get(1), fixture.httpParamService.getParamMapValue(second, state, CmParam.NONCE));
        assertNull(fixture.httpParamService.getParamMapValue(
                second, state, CmParam.STATE + ":" + states.getAllValues().get(0)));
        assertEquals("oauth-client", fixture.httpParamService.getParamMapValue(second, state, CmParam.CLIENT_ID));
    }

    /** 직전 요청의 client OID는 값이 없는 다음 로그인에 전달하지 않는다. */
    @Test
    void restartClearsPreviousLocalClientDespiteCooldown() {
        Fixture fixture = new Fixture();
        MockHttpServletRequest first = fixture.request();
        first.addParameter(CmParam.CLIENT_OID, "previous-oid");
        first.setQueryString("client_oid=previous-oid");
        fixture.perform(first);
        assertEquals("previous-oid", fixture.httpParamService.getParamMapValue(first, CmParam.CLIENT_OID));
        MockHttpServletRequest second = fixture.request();
        second.setSession(first.getSession());
        fixture.perform(second);
        assertNull(fixture.httpParamService.getParamMapValue(second, CmParam.CLIENT_OID));
    }

    /** 로그인 상태에서는 link 파라미터로 추가 계정 연결을 시작할 수 없다. */
    @Test
    void loggedInRedirectsEvenWithLinkParameter() {
        Fixture fixture = new Fixture();
        when(fixture.httpModelService.isLogin(any())).thenReturn(true);
        MockHttpServletRequest request = fixture.request();
        assertEquals("redirect:/adm", fixture.perform(request));
        request.addParameter("link", "true");
        assertEquals("redirect:/adm", fixture.perform(request));
        verify(fixture.provider, never()).getAuthUrl(any(), any());
        assertNull(request.getSession(false));
    }

    @Test
    void loggedOutCannotStartLinkFlow() {
        // 인증되지 않은 사용자의 연결 요청은 세션 생성·공급자 URL 요청 이전에 거부한다.
        Fixture fixture = new Fixture();
        MockHttpServletRequest request = fixture.request();
        request.addParameter("link", "true");
        CmException failure = assertThrows(CmException.class, () -> fixture.perform(request));
        assertEquals(CmErrorCode.INVALID_STATE.getErrorId(), failure.getErrorId());
        verify(fixture.provider, never()).getAuthUrl(any(), any());
        assertNull(request.getSession(false));
    }

    @Test
    void failedAuthorizationUrlDoesNotPublishOrChangeExistingContext() {
        // discovery/URL 구성 실패는 새 스냅샷을 게시하지 않고 기존 현재 흐름을 그대로 보존한다.
        Fixture fixture = new Fixture();
        MockHttpServletRequest request = fixture.request();
        fixture.perform(request);
        ArgumentCaptor<String> otherState = ArgumentCaptor.forClass(String.class);
        verify(fixture.provider).getAuthUrl(otherState.capture(), anyString());
        clearInvocations(fixture.provider);
        when(fixture.provider.getAuthUrl(anyString(), anyString())).thenThrow(new CmException(CmErrorCode.SNS_FAILED));
        assertThrows(CmException.class, () -> fixture.perform(request));
        ArgumentCaptor<String> failedState = ArgumentCaptor.forClass(String.class);
        verify(fixture.provider).getAuthUrl(failedState.capture(), anyString());
        assertNotEquals(failedState.getValue(), otherState.getValue());
        assertEquals(otherState.getValue(), request.getSession().getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID));
    }

    @Test
    void constructorAcceptsInjectedAdaptersAndRejectsNull() {
        for (HttpParamService service :
                new HttpParamService[] {mock(PersistHttpParamService.class), mock(HttpParamService.class)}) {
            assertNotNull(new DefaultSnsAuthHttpAction(
                    null, null, null, null, null, null, service, (host, path) -> null, "/adm"));
        }
        assertNotNull(new DefaultSnsAuthHttpAction(
                null, null, null, null, null, null, new DefaultHttpParamService(), (host, path) -> null, "/adm"));
        assertThrows(
                NullPointerException.class,
                () -> new DefaultSnsAuthHttpAction(
                        null, null, null, null, null, null, null, (host, path) -> null, "/adm"));
    }

    /** 세션을 만들기 전에 인증용 예약 키를 거부한다. */
    @Test
    void rejectsUntrustedMetadataBeforeSavingAnyParameters() {
        for (String key : java.util.List.of(
                CmParam.PARAM_CM_CACHE_GROUP_ID, CmParam.STATE, CmParam.STATE + ":fake", CmParam.NONCE, "userOid")) {
            Fixture fixture = new Fixture();
            MockHttpServletRequest request = fixture.request();
            request.addParameter(key, "untrusted");
            request.setQueryString(key + "=untrusted");
            CmException failure = assertThrows(CmException.class, () -> fixture.perform(request));
            assertEquals(CmErrorCode.INVALID_STATE.getErrorId(), failure.getErrorId());
            assertNull(request.getSession(false));
            verify(fixture.provider, never()).getAuthUrl(any(), any());
        }
    }

    /** 재시작해도 세션 속성 개수를 늘리지 않는다. */
    @Test
    void repeatedStartsUseOnlyGenericSessionAttributes() {
        Fixture fixture = new Fixture();
        MockHttpServletRequest request = fixture.request();
        for (int i = 0; i < 12; i++) {
            fixture.perform(request);
        }
        assertEquals(
                java.util.Set.of(CmParam.PARAM_CM_CACHE_GROUP_ID, CmParam.SESSION_HTTP_PARAM_MAP),
                new java.util.HashSet<>(
                        java.util.Collections.list(request.getSession().getAttributeNames())));
    }

    /** 라우터의 site 속성과 실제 Servlet 요청을 public perform에 공급하는 최소 경계 fixture. */
    private static final class Fixture {
        private final HttpModelService httpModelService = mock(HttpModelService.class);
        private final HttpParamService httpParamService = new DefaultHttpParamService();
        private final OauthSnsAuthService provider = mock(OauthSnsAuthService.class);
        private final DefaultSnsAuthHttpAction action;

        private Fixture() {
            SnsServiceFactory snsServiceFactory = new SnsServiceFactory();
            when(provider.getSnsSite()).thenReturn("google");
            when(provider.getClientId()).thenReturn("oauth-client");
            when(provider.getAuthUrl(anyString(), anyString())).thenReturn("https://provider.test/authorize");
            snsServiceFactory.put(provider);
            action = new DefaultSnsAuthHttpAction(
                    httpModelService,
                    null,
                    null,
                    null,
                    null,
                    snsServiceFactory,
                    httpParamService,
                    (host, path) -> path.equals("/cm/sns/auth/test") ? "unregistered" : null,
                    "/adm");
        }

        private MockHttpServletRequest request() {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/cm/sns/auth/google");
            request.setAttribute("site", "google");
            return request;
        }

        private String perform(MockHttpServletRequest request) {
            HttpParam httpParam = mock(HttpParam.class);
            when(httpParam.getRequest()).thenReturn(request);
            when(httpParam.getResponse()).thenReturn(new MockHttpServletResponse());
            when(httpParam.getMethod()).thenReturn(request.getMethod());
            when(httpParam.getModel()).thenReturn(new ExtendedModelMap());
            return action.perform(httpParam);
        }
    }
}
