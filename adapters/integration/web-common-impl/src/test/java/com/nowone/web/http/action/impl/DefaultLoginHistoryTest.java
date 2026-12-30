package com.nowone.web.http.action.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.dto.Logout;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import com.nowone.web.service.impl.DefaultHttpLoginSuccessService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

class LoginHistoryTest {
    private final LoginSessionInterService sessions = mock(LoginSessionInterService.class);
    private final LoginInterService login = mock(LoginInterService.class);
    private final UserInfoInterService users = mock(UserInfoInterService.class);
    private final AmModelInterService model = mock(AmModelInterService.class);
    private final LogDataService history = mock(LogDataService.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final DefaultHttpLoginSuccessService success =
            new DefaultHttpLoginSuccessService(model, history, null, mock(SchemaInterService.class), "test");
    private final CmUserInfo user = CmUserInfo.builder()
            .oid("user1")
            .userId("employee")
            .compOid("company")
            .userType(CmConst.UserType.USER)
            .build();

    /** 권한 조회 실패로 후처리가 중단되면 접속 등록이 끝났어도 성공 이력을 남기지 않는다. */
    @Test
    void skipsHistoryWhenPermissionsFail() {
        request.getSession().setAttribute(CmParam.SID, "sid");
        when(model.listRoles("user1")).thenThrow(new IllegalStateException("roles"));

        assertThrows(IllegalStateException.class, () -> success.handle(user, request, response, "issued"));
        assertEquals("sid", request.getSession().getAttribute(CmParam.SID));
        verifyNoInteractions(history);
    }

    /** Security가 응답 없이 발급 SID를 넘겨도 권한과 세션 ID 교체를 완료한 뒤 성공 기록 직전에만 저장한다. */
    @Test
    void bindsWebSidAtTheSamePointWithoutResponse() {
        request.setAttribute("USER_TYPE", user.getUserType());
        assertDelayedBinding();

        assertSame(user, success.handle(user, request, null, "sid"));

        assertEquals("sid", request.getSession().getAttribute(CmParam.SID));
        assertHistory(CmConst.AuthMethod.IDPW);
    }

    /** 일반 HTTP 재로그인은 이전 SID를 종료하고 세션 ID를 변경한 뒤 새 SID로 성공 한 건을 남긴다. */
    @Test
    void recordsHttpLoginAfterSessionChange() {
        request.getSession().setAttribute(CmParam.SID, "previous");
        assertDelayedBinding();
        DefaultLoginHttpAction action = http(mock(HttpParamService.class));
        when(users.get("user1")).thenReturn(user);
        assertEquals("redirect:/home", action.doPost(null, request, response));
        assertEquals("sid", request.getSession().getAttribute(CmParam.SID));
        verify(sessions).close("previous");
        assertHistory(CmConst.AuthMethod.IDPW);
    }

    /** SNS 로그인은 발급된 접속 SID와 연동 인증 방식을 보존하고 공통 성공 이력을 한 번 기록한다. */
    @Test
    void recordsSnsLoginWithIssuedSid() {
        request.getSession().setAttribute(CmParam.SID, "previous");
        assertDelayedBinding();
        when(users.get("user1")).thenReturn(user);
        when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.ALK));

        assertEquals("redirect:/home", sns().processLogin(null, null, request, response));
        assertEquals("sid", request.getSession().getAttribute(CmParam.SID));
        verify(sessions).close("previous");
        verify(login, never()).logout(any(Logout.Request.class));
        assertHistory(CmConst.AuthMethod.ALK);
    }

    /** HR 회사와 인증 계정 회사가 다르면 발급된 접속을 닫고 세션과 이력을 남기지 않는다. */
    @Test
    void rejectsSnsCompanyMismatchBeforeAttachingSession() {
        when(users.get("user1")).thenReturn(user);
        Login.Response issued = registered(CmConst.AuthMethod.ALK);
        when(login.login(any(Login.Request.class)))
                .thenReturn(issued.toBuilder()
                        .info(issued.getInfo().toBuilder()
                                .compOid("other-company")
                                .build())
                        .build());
        assertThrows(CmException.class, () -> sns().processLogin(null, null, request, response));
        assertNull(request.getSession(false));
        verifyClosed();
    }

    /** 유효하지 않은 접속 응답에 SID가 있어도 SNS 로그인 성공으로 기록하지 않는다. */
    @Test
    void rejectsInvalidSnsRegistration() {
        when(login.login(any(Login.Request.class)))
                .thenReturn(registered(CmConst.AuthMethod.ALK).toBuilder()
                        .valid(false)
                        .build());

        assertThrows(CmException.class, () -> sns().processLogin(null, null, request, response));
        assertNull(request.getSession(false));
        verifyNoInteractions(history);
    }

    /** SNS 권한 조회가 실패하면 방금 등록한 접속을 닫고 세션과 성공 이력에 남기지 않는다. */
    @Test
    void releasesSnsSidWhenPostProcessingFails() {
        when(users.get("user1")).thenReturn(user);
        when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.ALK));
        when(model.listRoles("user1")).thenThrow(new IllegalStateException("roles"));

        assertThrows(IllegalStateException.class, () -> sns().processLogin(null, null, request, response));
        assertNull(request.getSession().getAttribute(CmParam.SID));
        verifyClosed();
    }

    /** HTTP 매개변수 제거 중 예외가 나면 로그인 응답이 호출자에게 전달되기 전에도 SID와 접속을 정리한다. */
    @Test
    void closesHttpConnectionWhenParameterRemovalFails() {
        HttpParamService params = mock(HttpParamService.class);
        when(params.getGroupId(request)).thenReturn("group");
        IllegalStateException failure = new IllegalStateException("params");
        when(params.removeParamMap(request, "group")).thenThrow(failure);

        DefaultLoginHttpAction action = http(params);
        assertSame(
                failure,
                assertThrows(
                        IllegalStateException.class,
                        () -> action.afterAuth(
                                AuthCheck.Response.builder().userOid("user1").build(), request, response)));
        assertNull(request.getSession().getAttribute(CmParam.SID));
        verifyClosed();
    }

    /** 권한 처리 직후 SID 저장이 거부되면 HTTP·SNS 모두 성공 이력 없이 발급한 접속만 만료시킨다. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsLoginWhenSessionCannotStoreSid(boolean social) {
        IllegalStateException rejected = new IllegalStateException("session");
        request.setSession(new MockHttpSession() {
            @Override
            public void setAttribute(String name, Object value) {
                if (CmParam.SID.equals(name)) {
                    throw rejected;
                }
                super.setAttribute(name, value);
            }
        });
        when(users.get("user1")).thenReturn(user);
        if (social) {
            when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.ALK));
            assertSame(
                    rejected,
                    assertThrows(IllegalStateException.class, () -> sns().processLogin(null, null, request, response)));
        } else {
            assertEquals("form", http(mock(HttpParamService.class)).doPost(new ExtendedModelMap(), request, response));
        }

        verify(model).listRoles("user1");
        assertNull(request.getSession().getAttribute(CmParam.SID));
        verifyClosed();
    }

    /** 실패한 요청이 세션을 다시 읽지 않도록 조회 자체를 거부하고, 접속 종료 예외는 권한 예외에 첨부한다. */
    @Test
    void preservesOriginalFailureWhenCloseFails() {
        IllegalStateException roles = new IllegalStateException("roles");
        IllegalStateException cleanup = new IllegalStateException("close");
        when(users.get("user1")).thenReturn(user);
        when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.ALK));
        when(model.listRoles("user1")).thenAnswer(invocation -> {
            request.setSession(new MockHttpSession() {
                @Override
                public Object getAttribute(String name) {
                    if (CmParam.SID.equals(name)) {
                        throw new IllegalStateException("session");
                    }
                    return super.getAttribute(name);
                }
            });
            throw roles;
        });
        doThrow(cleanup).when(sessions).close("sid");

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> sns().processLogin(null, null, request, response));
        assertSame(roles, thrown);
        assertEquals(1, thrown.getSuppressed().length);
        assertSame(cleanup, thrown.getSuppressed()[0]);
        verifyClosed();
    }

    /** 로그인 실패 시 세션에 다른 요청의 SID가 있으면 새 값을 유지하고 실패한 요청의 접속만 닫는다. */
    @Test
    void keepsAnotherSidWhenPostProcessingFails() {
        when(users.get("user1")).thenReturn(user);
        when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.ALK));
        when(model.listRoles("user1")).thenAnswer(invocation -> {
            request.getSession().setAttribute(CmParam.SID, "replacement");
            throw new IllegalStateException("roles");
        });

        assertThrows(IllegalStateException.class, () -> sns().processLogin(null, null, request, response));
        assertEquals("replacement", request.getSession().getAttribute(CmParam.SID));
        verifyClosed();
    }

    /** 같은 세션의 HTTP 권한 조회가 지연된 사이 SNS가 먼저 성공하면 늦은 실패는 SNS SID와 접속을 보존한다. */
    @Test
    void lateHttpFailureKeepsConcurrentSnsLogin() throws Exception {
        MockHttpSession shared = new MockHttpSession();
        request.setSession(shared);
        MockHttpServletRequest callback = new MockHttpServletRequest();
        callback.setSession(shared);
        DefaultLoginHttpAction http = http(mock(HttpParamService.class));
        DefaultSnsResultHttpAction sns = sns();
        when(users.get("user1")).thenReturn(user);
        when(login.login(any(Login.Request.class)))
                .thenReturn(
                        registered(CmConst.AuthMethod.IDPW),
                        registered(CmConst.AuthMethod.ALK).toBuilder()
                                .sid("second")
                                .build());
        CountDownLatch checking = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        when(model.listRoles("user1"))
                .thenAnswer(invocation -> {
                    checking.countDown();
                    assertTrue(finish.await(8, TimeUnit.SECONDS));
                    throw new IllegalStateException("roles");
                })
                .thenReturn(List.of());

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<String> httpResult = pool.submit(() -> http.doPost(new ExtendedModelMap(), request, response));
            try {
                assertTrue(checking.await(8, TimeUnit.SECONDS));
                assertNull(shared.getAttribute(CmParam.SID));
                Future<String> snsResult =
                        pool.submit(() -> sns.processLogin(null, null, callback, new MockHttpServletResponse()));
                assertEquals("redirect:/home", snsResult.get(5, TimeUnit.SECONDS));
                assertEquals("second", shared.getAttribute(CmParam.SID));
            } finally {
                finish.countDown();
            }
            assertEquals("form", httpResult.get(5, TimeUnit.SECONDS));
        }
        assertEquals("second", shared.getAttribute(CmParam.SID));
        assertClosedSid();
        assertHistory(CmConst.AuthMethod.ALK);
    }

    /** 권한 조회 중 세션이 무효화되면 새로 만든 세션으로 SID가 이동하거나 성공 이력이 생기면 안 된다. */
    @Test
    void rejectsSessionReplacedDuringRoleLookup() {
        when(users.get("user1")).thenReturn(user);
        when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.ALK));
        when(model.listRoles("user1")).thenAnswer(invocation -> {
            request.getSession().invalidate();
            request.getSession();
            return List.of();
        });

        assertThrows(IllegalStateException.class, () -> sns().processLogin(null, null, request, response));
        assertNull(request.getSession().getAttribute(CmParam.SID));
        verifyClosed();
    }

    private void assertDelayedBinding() {
        HttpSession session = request.getSession();
        String originalId = session.getId();
        when(model.listRoles("user1")).thenAnswer(invocation -> {
            assertNull(session.getAttribute(CmParam.SID));
            assertFalse(
                    Collections.list(request.getAttributeNames()).stream()
                            .anyMatch(name -> name.endsWith(".pendingSid")),
                    "발급 SID는 요청 속성을 거치지 않는다");
            return List.of();
        });
        doAnswer(invocation -> {
                    assertNotEquals(originalId, request.getSession().getId());
                    assertEquals("sid", request.getSession().getAttribute(CmParam.SID));
                    return null;
                })
                .when(history)
                .addLog(eq(LogDataService.LOGIN_HISTORY), any(CmmDTO.Holder.class));
    }

    private void verifyClosed() {
        assertClosedSid();
        verifyNoInteractions(history);
    }

    private void assertClosedSid() {
        verify(sessions).close("sid");
        verify(login, never()).logout(any(Logout.Request.class));
    }

    private DefaultLoginHttpAction http(HttpParamService params) {
        CmClientResolver clients = mock(CmClientResolver.class);
        when(clients.require("user1", null)).thenReturn("client");
        when(login.login(any(Login.Request.class))).thenReturn(registered(CmConst.AuthMethod.IDPW));
        return new DefaultLoginHttpAction(
                mock(HttpModelService.class),
                null,
                null,
                null,
                null,
                login,
                sessions,
                null,
                params,
                users,
                success,
                null,
                null,
                clients,
                "form",
                "/home") {
            @Override
            protected String loginForm(Model model, HttpServletRequest request) {
                return "form";
            }

            @Override
            protected Login.Response login(HttpServletRequest request, HttpServletResponse response) {
                return afterAuth(AuthCheck.Response.builder().userOid("user1").build(), request, response);
            }
        };
    }

    private DefaultSnsResultHttpAction sns() {
        CmClientResolver clients = mock(CmClientResolver.class);
        when(clients.require("user1", null)).thenReturn("client");
        return new DefaultSnsResultHttpAction(
                mock(HttpModelService.class),
                null,
                null,
                null,
                null,
                null,
                null,
                login,
                null,
                mock(HttpParamService.class),
                users,
                success,
                clients,
                sessions,
                "id",
                "form",
                "/home") {
            @Override
            protected Login.Response login(
                    SnsUserInfo snsUserInfo, HttpServletRequest request, HttpServletResponse response) {
                return afterAuth(
                        AuthCheck.Response.builder()
                                .userOid("user1")
                                .authMethod(CmConst.AuthMethod.ALK)
                                .build(),
                        request,
                        response);
            }
        };
    }

    private Login.Response registered(String method) {
        return Login.Response.builder()
                .valid(true)
                .sid("sid")
                .info(Login.Info.builder().userOid("user1").authMethod(method).build())
                .build();
    }

    private void assertHistory(String authMethod) {
        ArgumentCaptor<CmmDTO.Holder> event = ArgumentCaptor.forClass(CmmDTO.Holder.class);
        verify(history).addLog(eq(LogDataService.LOGIN_HISTORY), event.capture());
        CmmDTO.Holder row = event.getValue();
        assertEquals(request.getSession().getId(), row.<String>get("sessionId"));
        assertEquals(CmConst.UserType.USER, row.<String>get("userType"));
        assertEquals(authMethod, row.<String>get("authType"));
        assertEquals(CmConst.YES, row.<String>get("successYn"));
    }
}
