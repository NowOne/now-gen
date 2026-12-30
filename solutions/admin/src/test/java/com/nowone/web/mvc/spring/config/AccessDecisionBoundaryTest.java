package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmAccessRestriction;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.graphql.exception.CmGraphQLException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import com.nowone.web.mvc.controller.AdminAccessPreviewController;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

class AccessDecisionBoundaryTest {
    /** 거부 직후 감사 DB 저장이 실패해도 동일 요청을 허용하지 않고 허용 동작에는 거부 이력을 남기지 않는다. */
    @Test
    void deniesWhenMandatoryAuditFails() {
        ShareEventHistoryInterService history = mock(ShareEventHistoryInterService.class);
        doThrow(new IllegalStateException("secret-input")).when(history).addEvent(any());
        CmAccessChecker checked = SecurityConfig.auditDenied((user, path) -> path.endsWith(".get"), history);
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "sid", "company"))
                .run(() -> {
                    assertTrue(checked.check("user", "GQL:ShareHistoryQuery.get"));
                    assertFalse(checked.check("user", "GQL:ShareHistoryMutation.rollback"));
                });
        ArgumentCaptor<ShareHistory.DTO> captured = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history).addEvent(captured.capture());
        ShareHistory.DTO event = captured.getValue();
        assertEquals("req", event.getRequestId());
        assertEquals("sid", event.getSessionId());
        assertEquals("user", event.getActorUserOid());
        assertEquals("ACCESS_DENIED", event.getActionType());
        assertNull(event.getHistAfter());
    }

    /** 모의 판정은 같은 회사의 대상에게만 실제 화면과 API 판정기를 그대로 호출한다. */
    @Test
    void restrictsPreviewToAuthorizedCompany() {
        LoggedInfoService login = mock(LoggedInfoService.class);
        LoginUserInterService accounts = mock(LoginUserInterService.class);
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder().oid("admin").compOid("A").build());
        when(accounts.getUserInfo("user"))
                .thenReturn(LoginUserInfo.DTO.builder().oid("user").compOid("A").build());
        when(accounts.getUserInfo("foreign"))
                .thenReturn(
                        LoginUserInfo.DTO.builder().oid("foreign").compOid("B").build());
        CmAccessChecker screen =
                (user, path) -> path.equals("/adm/am-resource") || (user.equals("user") && path.equals("/adm/test"));
        CmAccessChecker graph = (user, path) -> path.equals("GQL:Probe.read");
        AdminAccessPreviewController controller = new AdminAccessPreviewController(login, accounts, screen, graph);
        MockHttpServletRequest request = new MockHttpServletRequest();
        AdminAccessPreviewController.Input first = new AdminAccessPreviewController.Input("user", "/adm/test");
        assertThrows(ResponseStatusException.class, () -> controller.preview(request, first));
        request.addUserRole("ADMIN");
        for (String path : List.of("/adm/test", "/adm/unknown", "GQL:Probe.read", "GQL:Probe.edit")) {
            boolean actual = (path.startsWith("/") ? screen : graph).check("user", path);
            assertEquals(
                    actual,
                    controller
                            .preview(request, new AdminAccessPreviewController.Input("user", path))
                            .getBody());
        }
        assertThrows(
                ResponseStatusException.class,
                () -> controller.preview(request, new AdminAccessPreviewController.Input("foreign", "/adm/test")));
    }

    /** 관리자는 모의 판정만 수행하고 실제 호출과 확장 차단은 같은 규칙으로 재평가한다. */
    @Test
    void comparesPreviewWithRealMappings() {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                    context,
                    "ssx.default.client.oid=sample",
                    "ssx.gql.access.require-mapping=true",
                    "ssx.gql.access.Probe.restore.resource=/adm/test");
            context.register(AmAuthorizationWiringTest.ProbeConfiguration.class);
            AdminSecurityTestContext.register(context);
            context.refresh();

            when(context.getBean(CtModelInterService.class).getClient("sample"))
                    .thenReturn(CtClient.DTO
                            .builder()
                            .oid("sample")
                            .itemStatus("ENABLED")
                            .build());
            AmModelInterService model = context.getBean(AmModelInterService.class);
            when(model.listRoles("user")).thenReturn(List.of("roleoid0001"));
            when(model.listPerms("user")).thenReturn(List.of("allowed"));
            for (String path : List.of("/adm/am-resource", "/adm/test")) {
                when(context.getBean(AmResourceService.class).getByResUrl("sample", path))
                        .thenReturn(AmResource.DTO
                                .builder()
                                .itemStatus("ENABLED")
                                .permHashOid("hash")
                                .build());
            }
            when(context.getBean(AmPermHashService.class).listPerms("hash")).thenReturn(List.of("allowed"));
            LoggedInfoService logged = context.getBean(LoggedInfoService.class);
            when(logged.isLogin()).thenReturn(true);
            when(logged.loginUser())
                    .thenReturn(CmUserInfo.builder().oid("user").compOid("A").build());
            LoginUserInterService accounts = mock(LoginUserInterService.class);
            when(accounts.getUserInfo("user"))
                    .thenReturn(
                            LoginUserInfo.DTO.builder().oid("user").compOid("A").build());
            CmAccessChecker screen = context.getBean(CmAccessChecker.class);
            CmAccessChecker graph = context.getBean("gqlAmAccessChecker", CmAccessChecker.class);
            var preview = new AdminAccessPreviewController(logged, accounts, screen, graph);
            var request = new MockHttpServletRequest();
            request.addUserRole("ADMIN");
            var mapping = context.getBean(AmAuthorizationWiringTest.ProbeMapping.class);
            assertFalse(preview.preview(request, new AdminAccessPreviewController.Input("user", "GQL:Probe.read"))
                    .getBody());
            assertThrows(CmGraphQLException.class, mapping::read);
            for (boolean deny : List.of(false, true)) {
                when(context.getBean("restriction", AmAccessRestriction.class).denies("user", "/adm/test"))
                        .thenReturn(deny);
                assertEquals(!deny, screen.check("user", "/adm/test"));
                for (String path : List.of("/adm/test", "GQL:Probe.restore")) {
                    assertEquals(
                            !deny,
                            preview.preview(request, new AdminAccessPreviewController.Input("user", path))
                                    .getBody());
                }
                if (deny) assertThrows(CmGraphQLException.class, mapping::restore);
                else mapping.restore();
            }
            verify(context.getBean(Runnable.class), times(1)).run();
        }
    }
}
