package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsPreviewTokenService;
import com.nowone.cms.service.CmsRouteService;
import com.nowone.cms.site.CmsPreviewController;
import com.nowone.cms.site.CmsPreviewController.Draft;
import com.nowone.cms.site.CmsPreviewController.Target;
import com.nowone.cms.site.CmsPreviewController.Ticket;
import com.nowone.cms.site.CmsSiteController;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

class CmsPreviewAccessTest {
    /** 발급 뒤 회사·편집 권한·만료 시각을 바꿔도 최초 발급만으로 원고를 볼 수 없어야 한다. */
    @Test
    void rechecksIdentityAndExpiration(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsSite(directory)) {
            AtomicBoolean editable = new AtomicBoolean(true);
            LoggedInfoService login = mock(LoggedInfoService.class);
            String company = "corpcompany0001";
            when(login.loginUser())
                    .thenReturn(CmUserInfo.builder()
                            .oid("sysuseroid")
                            .compOid(company)
                            .build());
            CmsPreviewController controller = new CmsPreviewController(
                    data.bean(CmsSiteController.Settings.class),
                    login,
                    (user, path) -> path.equals("GQL:CmsContentQuery.get")
                            || editable.get() && path.equals("GQL:CmsContentMutation.edit"),
                    data.bean(CmsBoardService.class),
                    data.bean(CmsContentBoardService.class),
                    data.bean(CmsRouteService.class),
                    data.bean(CmsContentService.class),
                    data.bean(CmsPreviewTokenService.class));
            MockHttpServletRequest request = new MockHttpServletRequest();
            Target target = new Target("e2eNotice", null);
            CmRequestContext context = new CmRequestContext("preview", "editor", company);
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
                Ticket first =
                        (Ticket) controller.issue(target, request.getSession()).getBody();
                assertNotNull(first);
                context.setCompOid("corpcompany0002");
                assertEquals(
                        HttpStatus.FORBIDDEN,
                        controller.render(draft(first), request).getStatusCode());
                context.setCompOid(company);
                Ticket second =
                        (Ticket) controller.issue(target, request.getSession()).getBody();
                assertNotNull(second);
                editable.set(false);
                assertEquals(
                        HttpStatus.FORBIDDEN,
                        controller.render(draft(second), request).getStatusCode());
                assertEquals(
                        HttpStatus.FORBIDDEN,
                        controller.issue(target, request.getSession()).getStatusCode());
                editable.set(true);
                Ticket expired =
                        (Ticket) controller.issue(target, request.getSession()).getBody();
                assertNotNull(expired);
                assertEquals(3, data.jdbc().update("update now_cms_preview_token set expire_time=1"));
                assertThrows(CmException.class, () -> controller.render(draft(expired), request));
            });
        }
    }

    private static Draft draft(Ticket ticket) {
        return new Draft(ticket, "제목", "원고", "HTML");
    }
}
