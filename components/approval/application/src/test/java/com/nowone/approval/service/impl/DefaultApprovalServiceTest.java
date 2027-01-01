package com.nowone.approval.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.approval.persistence.ApprovalRepository;
import com.nowone.approval.persistence.ApprovalRepository.Entry;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DefaultApprovalServiceTest {
    interface Review extends Action<String> {}

    private final Review action = mock(Review.class);
    private final ApprovalRepository repository = mock(ApprovalRepository.class);
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final DefaultApprovalService service = new DefaultApprovalService(repository, login, () -> "id");
    private final CmUserInfo actor =
            CmUserInfo.builder().compOid("A").oid("author").build();

    /** 회사 문맥 없는 로그인과 로그인 없는 요청은 저장소 조회 전 차단한다. */
    @Test
    void requiresAuthenticatedScope() {
        when(login.loginUser()).thenReturn(actor, null);
        assertThrows(CmException.class, () -> service.request(action, "key", "value"));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("x", null, "A", "A"))
                .run(() -> assertThrows(CmException.class, () -> service.request(action, "key", "value")));
        verifyNoInteractions(repository, action);
    }
    /** 결재자가 신청자이거나 지정되지 않은 업무는 결재 원장에 추가하지 않는다. */
    @Test
    void requiresDifferentReviewer() {
        when(login.loginUser()).thenReturn(actor);
        when(action.name()).thenReturn("EXAMPLE");
        when(action.prepare(actor, "id", "value"))
                .thenReturn(new Subject("doc", "v1", "author"), new Subject("doc", "v1", null));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("x", null, "A", "A"))
                .run(() -> {
                    assertThrows(CmException.class, () -> service.request(action, "key", "value"));
                    assertThrows(CmException.class, () -> service.request(action, "key", "value"));
                });
        verify(repository, never()).add(any());
    }
    /** 업무 원문을 해석하지 않고 지정 결재자가 확인한 버전만 업무 연동부로 전달한다. */
    @Test
    void delegatesOnlyValidDecision() {
        when(login.loginUser())
                .thenReturn(
                        actor, CmUserInfo.builder().compOid("A").oid("reviewer").build());
        when(action.name()).thenReturn("EXAMPLE");
        when(action.canReview("A", "reviewer")).thenReturn(true);
        Subject target = new Subject("doc", "v1", "reviewer");
        when(action.prepare(actor, "id", "value")).thenReturn(target);
        Entry entry = new Entry("id", "EXAMPLE", "author", "key", target, null, Status.PENDING, 0);
        when(repository.get("EXAMPLE", "id", true)).thenReturn(Optional.of(entry));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("x", null, "A", "A"))
                .run(() -> {
                    assertEquals(
                            Status.PENDING,
                            service.request(action, "key", "value").status());
                    verify(repository).add(entry);
                    assertThrows(
                            CmException.class,
                            () -> service.decide(action, "id", new Decision(1, Status.APPROVED, null, "decision")));
                    Decision valid = new Decision(0, Status.APPROVED, null, "decision");
                    assertEquals(
                            Status.APPROVED, service.decide(action, "id", valid).status());
                    verify(repository).finish("id", "reviewer", valid);
                    verify(repository).applied("id", "reviewer");
                    verify(action).apply("A", "author", "id", target);
                });
    }
}
