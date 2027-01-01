package com.nowone.cm.scheduler;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.service.JobScheduler.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

class EmbeddedSchedulerTest {
    private final EmbeddedScheduler scheduler =
            new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, "selected", null, null));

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

    /** 여섯 종류 모두 등록한 함수에만 연결하고 저장 오류가 나면 앞선 예약을 유지한다. */
    @Test
    void keepsApprovedCallbacks(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
        EmbeddedScheduler managed = new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, null, "A", directory));
        AtomicInteger calls = new AtomicInteger();
        for (Kind kind : Kind.values()) {
            managed.register(
                    new Definition("job" + kind.ordinal(), kind, Map.of()), (company, args) -> calls.incrementAndGet());
        }
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();
        managed.configureTasks(registrar);
        Schedule approved = new Schedule(1000, Map.of());
        for (Entry entry : managed.list("A"))
            managed.schedule("A", entry.definition().name(), approved);
        Path blocked = directory.resolve("A/job0.properties");
        Files.move(blocked, directory.resolve("backup"));
        Files.createDirectory(blocked);
        assertThrows(
                java.io.UncheckedIOException.class, () -> managed.schedule("A", "job0", new Schedule(2000, Map.of())));
        assertEquals(approved, managed.list("A").getFirst().schedule());
        registrar.getFixedDelayTaskList().forEach(task -> task.getRunnable().run());
        assertEquals(6, calls.get());
        managed.destroy();
    }

    /** 저장소를 직접 수정해 추가한 인수도 재시작 시 거절한다. */
    @Test
    void rechecksStoredArguments(@org.junit.jupiter.api.io.TempDir Path directory) throws Exception {
        EmbeddedScheduler managed = new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, null, "A", directory));
        managed.register(new Definition("hook", Kind.API, Map.of()), (company, args) -> fail());
        Files.createDirectory(directory.resolve("A"));
        Files.writeString(directory.resolve("A/hook.properties"), "delayMillis=1000\narg.script=1");
        assertThrows(IllegalArgumentException.class, () -> managed.configureTasks(new ScheduledTaskRegistrar()));
        assertNull(managed.list("A").getFirst().schedule());
    }
}
