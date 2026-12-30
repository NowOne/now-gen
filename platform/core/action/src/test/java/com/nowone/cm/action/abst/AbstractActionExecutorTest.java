package com.nowone.cm.action.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.action.CmAction;
import com.nowone.cm.action.CmActionRegistry;
import com.nowone.cm.action.support.CmExceptionAssert;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AbstractActionExecutorTest {

    private final AbstractActionRegistry<String, String> registry = new AbstractActionRegistry<String, String>() {};
    private final AbstractActionExecutor<String, String> executor = new AbstractActionExecutor<>(registry) {};

    @Test
    void execute_registeredAction_returns_result_and_passes_param() {
        // 액션에서 실제로 받은 파라미터를 기록해 반환값과 별도로 전달 계약을 확인한다.
        List<String> receivedParams = new ArrayList<>();
        registry.register("greet", (String param) -> {
            receivedParams.add(param);
            return param + "-ok";
        });

        String result = executor.execute("greet", "p");

        assertThat(result).isEqualTo("p-ok");
        assertThat(receivedParams).containsExactly("p");
    }

    @Test
    void execute_unregistered_throws_not_found() {
        // 유효한 이름이 미등록이면 레지스트리의 NOT_FOUND가 그대로 전달된다.
        CmExceptionAssert.assertErrorId("NOT_FOUND", () -> executor.execute("missing", null));
    }

    @Test
    void execute_nullName_throws_null_error() {
        // null 이름은 레지스트리에서 조회하기 전에 거부된다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute(null, null));
    }

    @Test
    void execute_emptyName_throws_null_error() {
        // 빈 이름은 실행기의 입력 경계에서 조회 전에 거부된다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute("", null));
    }

    @Test
    void execute_blankName_throws_null_error() {
        // 공백으로만 이루어진 이름도 빈 이름과 같은 입력 오류다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute("   ", null));
    }

    @Test
    void execute_invalidName_doesNotInvokeAction() {
        class RecordingAction implements CmAction<String, String> {
            private int calls;

            /** 실패 경로에서 액션 본문에 진입했는지 호출 횟수로 기록한다. */
            @Override
            public String perform(String param) {
                calls++;
                return param;
            }
        }
        RecordingAction action = new RecordingAction();
        registry.register("greet", action);

        // 액션이 등록되어 있어도 미등록 이름이나 잘못된 이름으로는 호출되지 않는다.
        CmExceptionAssert.assertErrorId("NOT_FOUND", () -> executor.execute("missing", null));
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute(null, null));
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute("", null));
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute("   ", null));

        assertThat(action.calls).isZero();
    }

    @Test
    void register_duplicateKey_throwsAlreadyNameExistAndKeepsFirstAction() {
        registry.register("greet", (String param) -> "first");
        CmAction<String, String> secondAction = (String param) -> "second";

        // 동일한 키의 재등록은 거부되고, 실행기는 최초 등록한 액션을 계속 실행한다.
        CmExceptionAssert.assertErrorId("ALREADY_NAME_EXIST", () -> registry.register("greet", secondAction));

        assertThat(executor.execute("greet", "p")).isEqualTo("first");
    }

    @Test
    void negativeControl_detectsWrongExpectedCodeOnRealExecutorPath() {
        // 미등록 이름의 실제 실행 경로에서 기대 코드만 바꾸면 공통 오라클이 차이를 검출해야 한다.
        AssertionError error = assertThrows(
                AssertionError.class,
                () -> CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute("missing", null)));

        assertThat(error).hasMessageContaining("expected errorId=NULL_ERROR but was NOT_FOUND");

        // 같은 경로에서 올바른 기대 코드는 단언을 통과한다.
        assertDoesNotThrow(() -> {
            CmExceptionAssert.assertErrorId("NOT_FOUND", () -> executor.execute("missing", null));
        });
    }

    @Test
    void execute_nonconformingRegistryReturnsNull_throwsNotFound() {
        CmActionRegistry<String, String> cmActionRegistry = new CmActionRegistry<String, String>() {
            /** 이 조회 전용 테스트 대역은 등록을 지원하지 않는다. */
            @Override
            public void register(String name, CmAction<String, String> action) {
                throw new UnsupportedOperationException();
            }

            /** 레지스트리 계약을 위반하는 외부 구현을 재현한다. */
            @Override
            public CmAction<String, String> getAction(String name) {
                return null;
            }
        };
        AbstractActionExecutor<String, String> nullReturningExecutor =
                new AbstractActionExecutor<>(cmActionRegistry) {};

        // 계약 위반에 대한 방어 결과가 정상 레지스트리의 미등록 조회와 같아야 한다.
        CmException exception =
                CmExceptionAssert.assertErrorId("NOT_FOUND", () -> nullReturningExecutor.execute("missing", null));

        assertThat(exception.getMsgArgs()).containsExactly("missing");
    }

    @Test
    void execute_registryThrowsNotFound_propagates() {
        CmException registryException = new CmException(CmErrorCode.NOT_FOUND, new String[] {"missing"});
        CmActionRegistry<String, String> cmActionRegistry = new CmActionRegistry<String, String>() {
            /** 이 조회 전용 테스트 대역은 등록을 지원하지 않는다. */
            @Override
            public void register(String name, CmAction<String, String> action) {
                throw new UnsupportedOperationException();
            }

            /** 미등록 조회에서 실행기로 전달할 예외 인스턴스를 고정한다. */
            @Override
            public CmAction<String, String> getAction(String name) {
                throw registryException;
            }
        };
        AbstractActionExecutor<String, String> throwingExecutor = new AbstractActionExecutor<>(cmActionRegistry) {};

        // 실행기는 코드뿐 아니라 레지스트리가 던진 예외 인스턴스 자체를 보존해야 한다.
        CmException exception =
                CmExceptionAssert.assertErrorId("NOT_FOUND", () -> throwingExecutor.execute("missing", null));

        assertThat(exception).isSameAs(registryException);
    }
}
