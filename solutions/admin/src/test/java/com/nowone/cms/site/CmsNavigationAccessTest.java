package com.nowone.cms.site;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsRouteService;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class CmsNavigationAccessTest {
    /** 미리보기 뒤 회사와 관리자 권한을 다시 확인하며 오래된 메뉴나 재사용한 요청으로 덮어쓰지 않는다. */
    @Test
    void applyOnlyCurrentPreview(@TempDir Path directory) throws Exception {
        CmsSiteController.Settings settings = new CmsSiteController.Settings("company", null, null, null);
        CmsRouteService routes = mock(CmsRouteService.class);
        SiteNavigation navigation =
                new DefaultSiteNavigation(new ObjectMapper(), directory, settings, mock(CmsBoardService.class), routes);
        LoggedInfoService login = mock(LoggedInfoService.class);
        when(login.loginUser())
                .thenReturn(
                        CmUserInfo.builder().oid("editor").compOid("company").build());
        AtomicBoolean writable = new AtomicBoolean(true);
        CmsNavigationController controller = new CmsNavigationController(
                navigation,
                settings,
                login,
                (user, path) -> path.equals("/adm/cms-route"),
                (user, path) -> writable.get() || !path.endsWith(".edit"),
                routes);
        CmRequestContext context = new CmRequestContext("site", "editor", "company");
        ScopedValue.where(CmScopedHelper.CTX, context).call(() -> {
            MockHttpSession session = new MockHttpSession();
            SiteNavigation.Menu menu = new SiteNavigation.Menu(
                    0,
                    List.of(
                            new SiteNavigation.Item("root", "", "상위", "pages", false),
                            new SiteNavigation.Item("child", "root", "하위", "pages", true)));
            CmsNavigationController.Preview preview = controller.preview(menu, session);
            assertTrue(preview.links().isEmpty());
            CmsNavigationController.Apply apply = new CmsNavigationController.Apply(preview.token());
            context.setCompOid("other");
            assertNull(controller
                    .address(new CmsNavigationController.Address(null, "/about"))
                    .section());
            assertEquals(
                    403,
                    assertThrows(ResponseStatusException.class, () -> controller.apply(apply, session))
                            .getStatusCode()
                            .value());
            context.setCompOid("company");
            writable.set(false);
            assertEquals(
                    403,
                    assertThrows(ResponseStatusException.class, () -> controller.apply(apply, session))
                            .getStatusCode()
                            .value());
            writable.set(true);
            assertEquals(0, navigation.read().revision());
            assertEquals(
                    409,
                    assertThrows(ResponseStatusException.class, () -> controller.apply(apply, new MockHttpSession()))
                            .getStatusCode()
                            .value());
            controller.apply(apply, session);
            assertEquals(
                    409,
                    assertThrows(ResponseStatusException.class, () -> controller.apply(apply, session))
                            .getStatusCode()
                            .value());
            CmsNavigationController.Apply stale = new CmsNavigationController.Apply(
                    controller.preview(menu, session).token());
            assertEquals(
                    409,
                    assertThrows(ResponseStatusException.class, () -> controller.apply(stale, session))
                            .getStatusCode()
                            .value());
            assertEquals(1, navigation.read().revision());
            assertEquals(menu.items(), navigation.read().items());
            return null;
        });
    }
}
