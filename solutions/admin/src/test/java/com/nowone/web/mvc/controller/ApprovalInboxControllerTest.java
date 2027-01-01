package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.web.mvc.controller.ApprovalInboxController.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockHttpServletRequest;

@SuppressWarnings("unchecked")
class ApprovalInboxControllerTest {
    final ApprovalService service = mock(ApprovalService.class);
    final CmAccessChecker access = mock(CmAccessChecker.class);
    final Action<String> action = mock(Action.class);
    final ObjectProvider<ApprovalService> services = mock(ObjectProvider.class);
    final ObjectProvider<Action<?>> actions = mock(ObjectProvider.class);
    final MockHttpServletRequest request = new MockHttpServletRequest();
    final ApprovalInboxController controller = new ApprovalInboxController(
            () -> CmUserInfo.builder().oid("reviewer").compOid("A").build(), access, services, actions);
    final Page page = new Page(Box.WAITING, 0, 1);

    void allow() {
        request.addUserRole("ADMIN");
        when(access.check("reviewer", "/adm/approval-inbox")).thenReturn(true);
        when(services.getIfAvailable()).thenReturn(service);
        when(action.name()).thenReturn("TEST");
        when(actions.stream()).thenAnswer(i -> java.util.stream.Stream.of(action));
    }
    /** 관리자 역할과 결재함 접근권이 모두 있어야 목록·상세·명령을 처리한다. */
    @Test
    void requiresMenu() {
        assertThrows(SecurityException.class, () -> controller.list(request, page));
        request.addUserRole("ADMIN");
        assertThrows(SecurityException.class, () -> controller.detail(request, new Target("TEST", "req")));
        assertThrows(
                SecurityException.class,
                () -> controller.command(request, new Change("TEST", "req", 0L, Command.APPROVE, null, "key")));
        verifyNoInteractions(service);
    }
    /** 허용된 행만 한 건 더 읽고 다음 페이지 유무를 제공하며 응답 캐시를 금지한다. */
    @Test
    void paged() {
        allow();
        when(service.inbox(Box.WAITING, 0, 2)).thenReturn(List.of(mock(Item.class), mock(Item.class)));
        org.springframework.http.ResponseEntity<Rows> result = controller.list(request, page);
        assertEquals(1, result.getBody().items().size());
        assertTrue(result.getBody().more());
        assertEquals("no-store", result.getHeaders().getCacheControl());
        assertThrows(SecurityException.class, () -> controller.detail(request, new Target("OTHER", "req")));
    }
    /** 확인한 버전과 현재 가능한 명령을 대조하고 같은 결정을 한 번만 전달한다. */
    @Test
    void staleAndForbidden() {
        allow();
        Detail detail = mock(Detail.class);
        when(service.detail(action, "req")).thenReturn(detail);
        when(detail.item())
                .thenReturn(
                        new Item(new Receipt("req", Status.PENDING, 1), "TEST", "author", 1, 1, Execution.NONE, null));
        when(detail.commands()).thenReturn(List.of(Command.APPROVE));
        assertEquals(
                409,
                controller
                        .command(request, new Change("TEST", "req", 0L, Command.APPROVE, null, "key"))
                        .getStatusCode()
                        .value());
        assertThrows(
                SecurityException.class,
                () -> controller.command(request, new Change("TEST", "req", 1L, Command.CANCEL, "no", "key")));
        assertEquals(
                204,
                controller
                        .command(request, new Change("TEST", "req", 1L, Command.APPROVE, null, "key"))
                        .getStatusCode()
                        .value());
        verify(service).decide(action, "req", new Decision(1, Status.APPROVED, null, "key"));
        verify(service, never()).cancel(any(), any(), anyLong(), any());
    }
}
