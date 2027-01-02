package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LoggedInfoService;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AdminStateControllerTest {
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final CmClientResolver clients = mock(CmClientResolver.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private final Clock clock = mock(Clock.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final AdminStateController controller = new AdminStateController(login, clients, access, clock);
    private final CmUserInfo user = CmUserInfo.builder().oid("u").compOid("co").build();

    @BeforeEach
    void setup() {
        request.addUserRole("ADMIN");
        request.getSession().setAttribute(CmParam.SID, "sid");
        when(login.loginUser()).thenReturn(user);
        when(clients.resolve(anyString(), isNull())).thenReturn("client");
        when(access.check(anyString(), anyString())).thenReturn(true);
    }

    /** 회사와 Client가 일치하는 사용자만 등록하고 철회 직후 다시 숨긴다. */
    @Test
    void favorites(@org.junit.jupiter.api.io.TempDir java.nio.file.Path root) throws Exception {
        com.nowone.cm.a2ui.A2uiPageCatalog catalog = mock();
        when(catalog.sourcePath("share-code")).thenReturn("/adm/share-code");
        com.nowone.web.mvc.controller.a2ui.FavoritesController api =
                new com.nowone.web.mvc.controller.a2ui.FavoritesController(
                        login,
                        clients,
                        access,
                        catalog,
                        new com.nowone.cm.a2ui.impl.DefaultA2uiFavorites(
                                new tools.jackson.databind.ObjectMapper(), root));
        com.nowone.web.mvc.controller.a2ui.FavoritesController.Command add =
                new com.nowone.web.mvc.controller.a2ui.FavoritesController.Command(
                        com.nowone.cm.a2ui.A2uiFavorites.Action.ADD, "share-code");
        com.nowone.web.mvc.controller.a2ui.FavoritesController.Command list =
                new com.nowone.web.mvc.controller.a2ui.FavoritesController.Command(
                        com.nowone.cm.a2ui.A2uiFavorites.Action.LIST, null);
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "sid", "co"))
                .call(() -> {
                    assertEquals(
                            1, api.apply(request, add).getBody().favorites().size());
                    when(clients.resolve("u", null)).thenReturn("other", "client");
                    assertTrue(api.apply(request, list).getBody().favorites().isEmpty());
                    when(access.check("u", "/adm/share-code")).thenReturn(false);
                    assertTrue(api.apply(request, list).getBody().favorites().isEmpty());
                    assertThrows(
                            org.springframework.web.server.ResponseStatusException.class,
                            () -> api.apply(request, add));
                    when(access.check("u", "/adm/share-code")).thenReturn(true);
                    assertEquals(
                            1, api.apply(request, list).getBody().favorites().size());
                    when(login.loginUser())
                            .thenReturn(user.toBuilder().compOid("another").build());
                    assertThrows(
                            org.springframework.web.server.ResponseStatusException.class,
                            () -> api.apply(request, list));
                    return null;
                });
    }

    private AdminStateController.Read save() {
        var result = controller.save(request, new AdminStateController.Write("hr", "confidential"));
        assertEquals("no-store", result.getHeaders().getCacheControl());
        assertFalse(result.getBody().reference().contains("confidential"));
        return new AdminStateController.Read("hr", result.getBody().reference());
    }

    @Test
    void bindsOnceToOriginalScopeAndRechecksAccess() {
        var read = save();
        for (var other : new CmUserInfo[] {
            user.toBuilder().compOid("other").build(),
            user.toBuilder().oid("other").build()
        }) {
            when(login.loginUser()).thenReturn(other);
            assertEquals(404, controller.consume(request, read).getStatusCode().value());
        }
        when(login.loginUser()).thenReturn(user);
        when(clients.resolve("u", null)).thenReturn("other", "client");
        assertEquals(404, controller.consume(request, read).getStatusCode().value());
        assertEquals(
                404,
                controller
                        .consume(request, new AdminStateController.Read("other", read.reference()))
                        .getStatusCode()
                        .value());
        when(access.check("u", "/adm/hr")).thenReturn(false, true);
        assertEquals(403, controller.consume(request, read).getStatusCode().value());
        assertEquals("confidential", controller.consume(request, read).getBody().value());
        assertEquals(404, controller.consume(request, read).getStatusCode().value());
    }

    @Test
    void expiresOnTimeoutLogoutAndNewLogin() {
        var read = save();
        when(clock.millis()).thenReturn(300000L);
        assertEquals(404, controller.consume(request, read).getStatusCode().value());
        var fresh = save();
        request.getSession().setAttribute(CmParam.SID, "other");
        assertEquals(404, controller.consume(request, fresh).getStatusCode().value());
        request.getSession().invalidate();
        assertEquals(403, controller.consume(request, fresh).getStatusCode().value());
    }

    @Test
    void rejectsOversizedAndUnboundedState() {
        assertEquals(
                413,
                controller
                        .save(request, new AdminStateController.Write("hr", "가".repeat(22000)))
                        .getStatusCode()
                        .value());
        for (int i = 0; i < 8; i++) save();
        assertEquals(
                429,
                controller
                        .save(request, new AdminStateController.Write("hr", "more"))
                        .getStatusCode()
                        .value());
    }
}
