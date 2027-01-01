package com.nowone.cm.scheduler;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class EmbeddedSchedulerTest {
    private final EmbeddedScheduler scheduler = new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, "selected"));

    /** 복수 작업 중 선택한 함수 하나만 등록하고 개발자가 정한 완료 후 대기 시간을 그대로 사용한다. */
    @Test
    void schedulesOnlySelectedCallback() {
        AtomicInteger calls = new AtomicInteger();
        Duration delay = Duration.ofSeconds(23);
        scheduler.register("other", () -> fail("선택하지 않은 작업"), Duration.ofSeconds(1));
        scheduler.register("selected", calls::incrementAndGet, delay);
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();
        scheduler.configureTasks(registrar);
        assertEquals(1, registrar.getFixedDelayTaskList().size());
        IntervalTask task = registrar.getFixedDelayTaskList().getFirst();
        assertEquals(delay, task.getIntervalDuration());
        assertEquals(0, calls.get());
        task.getRunnable().run();
        assertEquals(1, calls.get());
    }

    /** 중복 이름으로 기존 실행 함수를 바꾸거나 대기 시간이 없는 작업을 등록할 수 없다. */
    @Test
    void rejectsDuplicateAndInvalidDelay() {
        scheduler.register("selected", () -> {}, Duration.ofSeconds(1));
        assertThrows(
                IllegalStateException.class, () -> scheduler.register("selected", () -> {}, Duration.ofSeconds(2)));
        assertThrows(IllegalArgumentException.class, () -> scheduler.register("other", () -> {}, Duration.ZERO));
    }
}
