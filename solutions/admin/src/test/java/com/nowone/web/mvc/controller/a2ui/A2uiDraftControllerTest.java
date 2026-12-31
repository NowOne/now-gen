package com.nowone.web.mvc.controller.a2ui;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.a2ui.A2uiDraftService.Draft;
import com.nowone.cm.a2ui.A2uiDraftService.Target;
import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.web.mvc.controller.a2ui.A2uiDraftController.Command;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class A2uiDraftControllerTest {
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final CmClientResolver clients = mock(CmClientResolver.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private final A2uiPageCatalog catalog = mock(A2uiPageCatalog.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private static final String POLICY = """
        {"cms-content":{"model":"CmsContent","schema":"1","fields":["cntTitle","cntBody"],"autoSeconds":1}}
        """;
    private static final Target TARGET = new Target("cms-content", "CmsContent", "content1", "r1", "1");

    @Test
    void verifiesFieldsAccessAndScopeOnEveryRequest(@TempDir Path directory) throws Exception {
        var user = CmUserInfo.builder().oid("u").compOid("co").build();
        when(login.loginUser()).thenReturn(user);
        when(clients.resolve(anyString(), isNull())).thenReturn("client");
        when(catalog.sourcePath("cms-content")).thenReturn("/adm/cms-content");
        when(access.check(anyString(), eq("/adm/cms-content"))).thenReturn(true);
        var mapper = new ObjectMapper();
        var drafts = new A2uiPageStore().a2uiDraftService(mapper, new A2uiPageStore.Settings(directory));
        var environment = new MockEnvironment().withProperty("ssx.web.drafts", POLICY);
        var controller = new A2uiDraftController(login, clients, access, catalog, drafts, mapper, environment);
        var write = new Command(TARGET, null, 0, Map.of("cntTitle", "text"), true);
        assertThrows(ResponseStatusException.class, () -> controller.apply(request, "save", write));
        request.addUserRole("ADMIN");
        Command image = new Command(TARGET, null, 0, Map.of("cntBody", "<img src='data:image/png;base64,AA=='>"), true);
        assertThrows(ResponseStatusException.class, () -> controller.apply(request, "save", image));
        var response = controller.apply(request, "save", write);
        assertEquals("no-store", response.getHeaders().getCacheControl());
        var draft = assertInstanceOf(Draft.class, response.getBody());
        var read = new Command(TARGET, draft.id(), draft.revision(), null, false);
        assertEquals(draft, controller.apply(request, "restore", read).getBody());
        var changed = new Target("cms-content", "CmsContent", "content1", "r2", "1");
        assertEquals(
                409,
                assertThrows(
                                ResponseStatusException.class,
                                () -> controller.apply(
                                        request,
                                        "restore",
                                        new Command(changed, draft.id(), draft.revision(), null, false)))
                        .getStatusCode()
                        .value());
        var forbidden = new Command(TARGET, draft.id(), draft.revision(), Map.of("password", "secret"), false);
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> controller.apply(request, "save", forbidden))
                        .getStatusCode()
                        .value());
        for (var other : java.util.List.of(
                user.toBuilder().compOid("different").build(),
                user.toBuilder().oid("different").build())) {
            when(login.loginUser()).thenReturn(other);
            assertThrows(ResponseStatusException.class, () -> controller.apply(request, "restore", read));
        }
        when(login.loginUser()).thenReturn(user);
        when(clients.resolve("u", null)).thenReturn("other", "client");
        assertThrows(ResponseStatusException.class, () -> controller.apply(request, "restore", read));
        when(access.check("u", "/adm/cms-content")).thenReturn(false, true);
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> controller.apply(request, "restore", read))
                        .getStatusCode()
                        .value());
        environment.setProperty("ssx.web.drafts", POLICY.replace(":1}", ":0}"));
        var manual = new A2uiDraftController(login, clients, access, catalog, drafts, mapper, environment);
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> manual.apply(request, "save", write))
                        .getStatusCode()
                        .value());
        assertEquals(draft, manual.apply(request, "restore", read).getBody());
    }
}
