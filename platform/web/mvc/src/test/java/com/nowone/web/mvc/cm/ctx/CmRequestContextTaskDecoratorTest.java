package com.nowone.web.mvc.cm.ctx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

class CmRequestContextTaskDecoratorTest {

    @BeforeEach
    @AfterEach
    void clearMdc() {
        ReflectionUtils.invokeMethod(mdcMethod("clear"), null);
    }

    @ParameterizedTest(name = "작업 예외: {0}, 기존 실행 MDC: {1}")
    @CsvSource({"false, false", "false, true", "true, false", "true, true"})
    void appliesSubmissionSnapshotAndRestoresExecutionState(boolean failTask, boolean withExecutionMdc) {
        CmRequestContextTaskDecorator cmRequestContextTaskDecorator = new CmRequestContextTaskDecorator();
        CmRequestContext submittedContext = new CmRequestContext("submitted-request", "submitted-session", null);
        CmRequestContext executionContext = new CmRequestContext("execution-request", "execution-session", null);
        Map<String, String> submittedMdc = Map.of("requestId", "submitted-request", "submitterOnly", "submitted");
        Map<String, String> executionMdc = Map.of("requestId", "execution-request", "workerOnly", "before-run");
        IllegalStateException taskFailure = new IllegalStateException("합성 데코레이터 작업 예외");
        AtomicBoolean taskRan = new AtomicBoolean();

        setMdc(submittedMdc);
        Runnable decorated = ScopedValue.where(CmScopedHelper.CTX, submittedContext)
                .call(() -> cmRequestContextTaskDecorator.decorate(() -> {
                    taskRan.set(true);
                    assertThat(CmScopedHelper.CTX.get()).isSameAs(submittedContext);
                    assertThat(currentMdc()).isEqualTo(submittedMdc);
                    setMdc(Map.of("taskOnly", "written-by-task"));
                    if (failTask) {
                        throw taskFailure;
                    }
                }));
        assertThat(taskRan.get()).isFalse();
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
        assertThat(currentMdc()).isEqualTo(submittedMdc);

        // 제출 스코프 종료 후 같은 스레드에 별도의 실행 상태를 마련한다. 스케줄러나 대기는 필요 없다.
        if (withExecutionMdc) {
            setMdc(executionMdc);
        } else {
            clearMdc();
        }
        ScopedValue.where(CmScopedHelper.CTX, executionContext).run(() -> {
            if (failTask) {
                assertThatThrownBy(decorated::run).isSameAs(taskFailure);
            } else {
                decorated.run();
            }
            assertThat(taskRan.get()).isTrue();
            assertThat(CmScopedHelper.CTX.get()).isSameAs(executionContext);
            if (withExecutionMdc) {
                assertThat(currentMdc()).isEqualTo(executionMdc);
            } else {
                assertThat(currentMdc()).isNullOrEmpty();
            }
        });
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
    }

    @Test
    void clearsExecutionMdcDuringTaskWhenSubmissionHasOnlyScope() {
        CmRequestContextTaskDecorator cmRequestContextTaskDecorator = new CmRequestContextTaskDecorator();
        CmRequestContext submittedContext = new CmRequestContext("scope-only-request", "scope-only-session", null);
        Map<String, String> executionMdc = Map.of("workerOnly", "before-run");
        AtomicBoolean taskRan = new AtomicBoolean();
        assertThat(currentMdc()).isNullOrEmpty();
        Runnable decorated = ScopedValue.where(CmScopedHelper.CTX, submittedContext)
                .call(() -> cmRequestContextTaskDecorator.decorate(() -> {
                    taskRan.set(true);
                    assertThat(CmScopedHelper.CTX.get()).isSameAs(submittedContext);
                    assertThat(currentMdc()).isNullOrEmpty();
                    setMdc(Map.of("taskOnly", "written-by-task"));
                }));

        // 제출 MDC가 없는 작업에 실행측 키가 노출되지 않고, 종료 뒤에는 실행측에 복원된다.
        setMdc(executionMdc);
        decorated.run();
        assertThat(taskRan.get()).isTrue();
        assertThat(currentMdc()).isEqualTo(executionMdc);
        assertThat(CmScopedHelper.CTX.isBound()).isFalse();
    }

    private static Map<?, ?> currentMdc() {
        return (Map<?, ?>) ReflectionUtils.invokeMethod(mdcMethod("getCopyOfContextMap"), null);
    }

    private static void setMdc(Map<String, String> values) {
        ReflectionUtils.invokeMethod(mdcMethod("setContextMap", Map.class), null, values);
    }

    // 런타임 전용 provider가 연결된 SLF4J MDC를 직접 사용하고 adapter를 교체하지 않는다.
    private static Method mdcMethod(String name, Class<?>... parameterTypes) {
        Class<?> mdc = ClassUtils.resolveClassName("org.slf4j.MDC", ClassUtils.getDefaultClassLoader());
        return Objects.requireNonNull(ReflectionUtils.findMethod(mdc, name, parameterTypes));
    }
}
