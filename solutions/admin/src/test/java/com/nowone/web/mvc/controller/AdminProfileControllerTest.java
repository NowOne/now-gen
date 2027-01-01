package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.service.HrContactPolicy.Channel;
import com.nowone.hr.service.HrContactVerification;
import com.nowone.hr.service.HrProfileService;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;

class AdminProfileControllerTest {
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final HrContactVerification provider = mock(HrContactVerification.class);
    private final HrProfileService profiles = mock(HrProfileService.class);
    private final Clock clock = mock(Clock.class);
    private final MockHttpSession session = new MockHttpSession();
    private final AdminProfileController controller =
            new AdminProfileController(login, profiles, Optional.of(provider), clock);
    private final AdminProfileController.Start start =
            new AdminProfileController.Start(Channel.EMAIL, "new@example.org");
    private final AdminProfileController.Code code = new AdminProfileController.Code("code");
    private final CmUserInfo actor = CmUserInfo.builder().oid("u1").compOid("A").build();

    @BeforeEach
    void setUp() {
        when(login.loginUser()).thenReturn(actor);
        when(profiles.current(actor))
                .thenReturn(new HrProfileService.View(
                        "user",
                        null,
                        null,
                        null,
                        "old",
                        null,
                        List.of("userEmail"),
                        List.of("userEmail"),
                        true,
                        false));
        when(provider.start("A", "u1", Channel.EMAIL, "new@example.org")).thenReturn("ticket");
    }

    /** 인증을 시작한 후 취소하면 기존 값이 유지되며 취소한 코드도 다시 제출할 수 없다. */
    @Test
    void cancelsBeforeChangingContact() {
        controller.start(session, start);
        controller.cancel(session);
        assertThrows(ResponseStatusException.class, () -> controller.confirm(session, code));
        verify(provider).cancel("A", "u1", "ticket");
        verify(profiles, never()).confirm(any(), any(), any(), any(), any());
        verify(profiles, never()).change(any(), any(), anyBoolean());
    }

    /** 만료 경계 및 다른 회사 세션에서는 인증과 저장을 실행하지 않는다. */
    @Test
    void rejectsExpiredOrForeignRequest() {
        controller.start(session, start);
        when(clock.millis()).thenReturn(300000L);
        assertThrows(ResponseStatusException.class, () -> controller.confirm(session, code));
        controller.start(session, start);
        when(login.loginUser()).thenReturn(actor.toBuilder().compOid("B").build());
        assertThrows(ResponseStatusException.class, () -> controller.confirm(session, code));
        verify(profiles, never()).confirm(any(), any(), any(), any(), any());
        verify(profiles, never()).change(any(), any(), anyBoolean());
    }

    /** 발송 모듈이 없으면 인증 필수 변경을 시작할 수 없다. */
    @Test
    void rejectsMissingProvider() {
        AdminProfileController basic = new AdminProfileController(login, profiles, Optional.empty(), clock);
        assertThrows(ResponseStatusException.class, () -> basic.start(session, start));
        verify(profiles, never()).confirm(any(), any(), any(), any(), any());
        verify(profiles, never()).change(any(), any(), anyBoolean());
    }

    /** 서버가 보관한 신규 값과 사용자만 인증에 쓰고 동일 요청을 다시 처리하지 않는다. */
    @Test
    void consumesContactRequestOnce() {
        controller.start(session, start);
        controller.confirm(session, code);
        verify(profiles).confirm(actor, Channel.EMAIL, "new@example.org", "ticket", "code");
        assertThrows(ResponseStatusException.class, () -> controller.confirm(session, code));
        verify(profiles, times(1)).confirm(any(), any(), any(), any(), any());
    }
}
