package com.nowone.cm.http.service.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.dto.CmUserInfo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;

class AbstractHttpLoginSuccessServiceTest {

    private final Hooks hooks = mock(Hooks.class);
    private final AbstractHttpLoginSuccessService service = new HookBackedService(hooks);
    private final CmUserInfo input = new CmUserInfo();
    private final CmUserInfo processed = new CmUserInfo();
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);

    @BeforeEach
    void prepareSession() {
        HttpSession session = mock(HttpSession.class);
        when(session.getId()).thenReturn("session");
        when(request.getSession()).thenReturn(session);
        when(request.getSession(false)).thenReturn(session);
    }

    /** 필수 SID가 누락되거나 공백이면 권한 조회, 세션 변경과 성공 후크를 실행하기 전에 거부한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void rejectsMissingSidBeforeHooks(String sid) {
        assertThatThrownBy(() -> service.handle(input, request, response, sid))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(hooks);
    }

    /** 응답이 있는 HTTP와 없는 Security 입력 모두 발급 SID와 처리 결과가 마지막 훅과 호출자까지 보존돼야 한다. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void passesTheSameResultToAfterHookAndCallerInOrder(boolean omitResponse) {
        HttpServletResponse suppliedResponse = omitResponse ? null : response;
        when(hooks.process(input, request, suppliedResponse)).thenReturn(processed);

        // 응답 유무와 관계없이 인자와 처리 결과의 객체 동일성을 확인한다.
        assertThat(service.handle(input, request, suppliedResponse, "issued")).isSameAs(processed);

        InOrder order = inOrder(hooks);
        order.verify(hooks).before(input, request, suppliedResponse);
        order.verify(hooks).process(input, request, suppliedResponse);
        order.verify(hooks).after(processed, request, suppliedResponse, "issued");
        verifyNoMoreInteractions(hooks);
    }

    /** HTTP·SNS가 전달한 새 SID는 응답 객체가 없어도 처리 결과와 함께 마지막 훅에 한 번만 전달한다. */
    @Test
    void passesIssuedSidToAfterHookWithProcessedUser() {
        when(hooks.process(input, request, null)).thenReturn(processed);

        assertThat(service.handle(input, request, null, "issued")).isSameAs(processed);

        InOrder order = inOrder(hooks);
        order.verify(hooks).before(input, request, null);
        order.verify(hooks).process(input, request, null);
        order.verify(hooks).after(processed, request, null, "issued");
        verifyNoMoreInteractions(hooks);
    }

    @Test
    void rejectsNullInputBeforeAnyHook() {
        // 입력 위반은 전처리에도 전달되지 않는다.
        assertThatThrownBy(() -> service.handle(null, request, response, "issued"))
                .isInstanceOf(NullPointerException.class);
        verifyNoInteractions(hooks);
    }

    @Test
    void rejectsNullResultBeforeAfterHook() {
        when(hooks.process(input, request, response)).thenReturn(null);

        // 처리 결과 위반은 고정 메시지로 알리고 후처리는 건너뛴다.
        assertThatThrownBy(() -> service.handle(input, request, response, "issued"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("doHandle must not return null");
        InOrder order = inOrder(hooks);
        order.verify(hooks).before(input, request, response);
        order.verify(hooks).process(input, request, response);
        verifyNoMoreInteractions(hooks);
    }

    @Test
    void propagatesBeforeHookExceptionAndSkipsLaterHooks() {
        RuntimeException failure = new RuntimeException("before");
        doThrow(failure).when(hooks).before(input, request, response);

        // 전처리 훅에서 발생한 원본 예외만 전달하며 이후 훅을 호출하지 않는다.
        assertThatThrownBy(() -> service.handle(input, request, response, "issued"))
                .isSameAs(failure);
        verify(hooks).before(input, request, response);
        verifyNoMoreInteractions(hooks);
    }

    @Test
    void propagatesProcessHookExceptionAndSkipsAfterHook() {
        RuntimeException failure = new RuntimeException("process");
        when(hooks.process(input, request, response)).thenThrow(failure);

        // 처리 훅 예외도 포장하지 않으며 후처리는 호출하지 않는다.
        assertThatThrownBy(() -> service.handle(input, request, response, "issued"))
                .isSameAs(failure);
        InOrder order = inOrder(hooks);
        order.verify(hooks).before(input, request, response);
        order.verify(hooks).process(input, request, response);
        verifyNoMoreInteractions(hooks);
    }

    @Test
    void propagatesAfterHookExceptionInsteadOfReturningTheResult() {
        RuntimeException failure = new RuntimeException("after");
        when(hooks.process(input, request, response)).thenReturn(processed);
        doThrow(failure).when(hooks).after(processed, request, response, "issued");

        // 정상 처리 결과가 존재해도 후처리 예외를 삼키거나 결과로 대체하지 않는다.
        assertThatThrownBy(() -> service.handle(input, request, response, "issued"))
                .isSameAs(failure);
        InOrder order = inOrder(hooks);
        order.verify(hooks).before(input, request, response);
        order.verify(hooks).process(input, request, response);
        order.verify(hooks).after(processed, request, response, "issued");
        verifyNoMoreInteractions(hooks);
    }

    /** 실제 인증이나 요청 처리 없이 각 훅의 입력, 실행 순서 및 결과를 관찰하는 대역이다. */
    private interface Hooks {
        /** 전처리에 전달된 원본 인자를 관찰한다. */
        void before(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response);

        /** 테스트가 지정한 중간 결과를 돌려준다. */
        CmUserInfo process(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response);

        /** 후처리에 전달된 결과 객체를 관찰한다. */
        void after(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response, String sid);
    }

    private static final class HookBackedService extends AbstractHttpLoginSuccessService {
        private final Hooks hooks;

        private HookBackedService(Hooks hooks) {
            this.hooks = hooks;
        }

        @Override
        protected void beforeHandle(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response) {
            hooks.before(userInfo, request, response);
        }

        @Override
        protected CmUserInfo doHandle(CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response) {
            return hooks.process(userInfo, request, response);
        }

        @Override
        protected void afterHandle(
                CmUserInfo userInfo, HttpServletRequest request, HttpServletResponse response, String sid) {
            hooks.after(userInfo, request, response, sid);
        }
    }
}
