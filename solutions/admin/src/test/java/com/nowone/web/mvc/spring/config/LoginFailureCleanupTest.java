package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.dto.Login;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.http.action.impl.DefaultLoginHttpAction;
import com.nowone.web.http.action.impl.DefaultSnsResultHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

class LoginFailureCleanupTest {
    private enum SnsFailure {
        PERMISSIONS,
        INVALIDATED_SESSION,
        SID_WRITE
    }

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final CmClientResolver clients = mock(CmClientResolver.class);
    private final UserInfoInterService users = mock(UserInfoInterService.class);
    private final IllegalStateException failure = new IllegalStateException("roles");
    private String sid;
    private String previousSid;
    private Object sidDuringProcessing;

    /** 일반 HTTP에서 사용자 조회가 실패하면 로그인 화면을 반환하고 기존 SID를 비우고 이전 접속과 새 접속을 모두 만료시킨다. */
    @Test
    void closesHttpConnectionOnUserLookupFailure(@TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            ScopedValue.where(CmScopedHelper.CTX, context()).run(() -> {
                registerPrevious(data);
                when(users.get("sysuseroid")).thenAnswer(invocation -> {
                    sidDuringProcessing = request.getSession().getAttribute(CmParam.SID);
                    throw failure;
                });
                DefaultLoginHttpAction action =
                        new DefaultLoginHttpAction(
                                mock(HttpModelService.class),
                                null,
                                null,
                                null,
                                null,
                                data.bean(LoginInterService.class),
                                data.bean(LoginSessionInterService.class),
                                null,
                                mock(HttpParamService.class),
                                users,
                                null,
                                null,
                                null,
                                clients,
                                "form",
                                "/home") {
                            @Override
                            protected Login.Response login(HttpServletRequest request, HttpServletResponse response) {
                                Login.Response issued =
                                        afterAuth(authenticated(CmConst.AuthMethod.IDPW), request, response);
                                sid = issued.getSid();
                                return issued;
                            }

                            @Override
                            protected String loginForm(Model model, HttpServletRequest request) {
                                return "form";
                            }
                        };
                assertEquals("form", action.perform(param("POST")));
                assertClosed(data);
            });
        }
    }

    /** SNS 권한 조회·세션 무효화·SID 저장 실패 시 기존 접속과 발급 접속을 정리하고 성공 이력을 남기지 않는다. */
    @ParameterizedTest
    @EnumSource(SnsFailure.class)
    void closesSnsConnectionOnFailure(SnsFailure cause, @TempDir Path directory) throws SQLException {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR)) {
            ScopedValue.where(CmScopedHelper.CTX, context()).run(() -> {
                if (cause == SnsFailure.SID_WRITE) {
                    request.setSession(new MockHttpSession() {
                        @Override
                        public void setAttribute(String name, Object value) {
                            if (sid != null && CmParam.SID.equals(name)) {
                                throw failure;
                            }
                            super.setAttribute(name, value);
                        }
                    });
                }
                registerPrevious(data);
                when(users.get("sysuseroid"))
                        .thenReturn(CmUserInfo.builder().oid("sysuseroid").build());
                HttpLoginSuccessService success = (user, req, res, issuedSid) -> {
                    assertEquals(sid, issuedSid);
                    sidDuringProcessing = req.getSession().getAttribute(CmParam.SID);
                    if (cause == SnsFailure.SID_WRITE) {
                        return data.bean(HttpLoginSuccessService.class).handle(user, req, res, issuedSid);
                    }
                    if (cause == SnsFailure.INVALIDATED_SESSION) {
                        req.getSession().invalidate();
                    }
                    throw failure;
                };
                DefaultSnsResultHttpAction action =
                        new DefaultSnsResultHttpAction(
                                mock(HttpModelService.class),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                data.bean(LoginInterService.class),
                                null,
                                mock(HttpParamService.class),
                                users,
                                success,
                                clients,
                                data.bean(LoginSessionInterService.class),
                                "client",
                                "form",
                                "/home") {
                            @Override
                            protected Login.Response login(
                                    SnsUserInfo snsUserInfo, HttpServletRequest request, HttpServletResponse response) {
                                Login.Response issued =
                                        afterAuth(authenticated(CmConst.AuthMethod.ALK), request, response);
                                sid = issued.getSid();
                                return issued;
                            }

                            @Override
                            protected String doGet(
                                    Model model, HttpServletRequest request, HttpServletResponse response) {
                                return processLogin(null, model, request, response);
                            }
                        };

                IllegalStateException thrown =
                        assertThrows(IllegalStateException.class, () -> action.perform(param("GET")));
                assertSame(failure, thrown);
                assertEquals(0, thrown.getSuppressed().length);
                assertClosed(data);
            });
        }
    }

    private void registerPrevious(E2eData data) {
        Login.Info info = Login.Info.builder()
                .userOid("sysuseroid")
                .compOid("corpcompany0001")
                .clientOid("client0001")
                .authMethod(CmConst.AuthMethod.IDPW)
                .build();
        previousSid = data.bean(LoginInterService.class)
                .login(Login.Request.builder().loginDevice("WEB").info(info).build())
                .getSid();
        request.getSession().setAttribute(CmParam.SID, previousSid);
    }

    private HttpParam param(String method) {
        HttpParam param = mock(HttpParam.class);
        when(param.getRequest()).thenReturn(request);
        when(param.getResponse()).thenReturn(response);
        when(param.getMethod()).thenReturn(method);
        when(param.getModel()).thenReturn(new ExtendedModelMap());
        return param;
    }

    private CmRequestContext context() {
        when(clients.require("sysuseroid", null)).thenReturn("client0001");
        return new CmRequestContext("login", "session", "corpcompany0001", CmConst.Tenant.NO_SCHEMA);
    }

    private AuthCheck.Response authenticated(String method) {
        return AuthCheck.Response.builder()
                .valid(true)
                .userOid("sysuseroid")
                .userId("bandisso")
                .compOid("corpcompany0001")
                .authMethod(method)
                .build();
    }

    private void assertClosed(E2eData data) {
        assertNotEquals(previousSid, sid);
        assertEquals(
                CmConst.YES,
                data.jdbc()
                        .queryForObject(
                                "select expired_yn from now_login_in_user where oid=? and expired_cause='SESSION_CLOSED'",
                                String.class,
                                previousSid));
        assertEquals(
                CmConst.YES,
                data.jdbc()
                        .queryForObject(
                                "select expired_yn from now_login_in_user where oid=? and expired_cause='SESSION_CLOSED'",
                                String.class,
                                sid));
        assertNull(sidDuringProcessing, "조회와 권한 처리 중에는 세션에 이전 SID와 새 SID가 모두 없어야 한다");
        if (request.getSession(false) != null) {
            assertNull(request.getSession(false).getAttribute(CmParam.SID));
        }
        assertEquals(
                0,
                data.jdbc()
                        .queryForObject(
                                "select count(*) from now_login_history where user_oid='sysuseroid' and success_yn='Y'",
                                Integer.class));
    }
}
