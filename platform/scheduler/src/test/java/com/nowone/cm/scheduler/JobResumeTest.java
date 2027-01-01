package com.nowone.cm.scheduler;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.service.JobRetry;
import com.nowone.cm.service.JobScheduler.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.config.TriggerTask;
import org.springframework.scheduling.support.SimpleTriggerContext;

class JobResumeTest {
    @TempDir
    Path directory;

    private static final Definition JOB =
            new Definition("send", Kind.API, Map.of("limit", 5), Concurrency.DEFAULT, new JobRetry(2, 100, 150));
    private final List<Long> sent = new ArrayList<>();
    private ScheduledTaskRegistrar registrar;

    private EmbeddedScheduler start(long millis, Resume resume, TimedJob callback) {
        Clock clock = Clock.fixed(Instant.ofEpochMilli(millis), ZoneOffset.UTC);
        EmbeddedScheduler scheduler =
                new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, null, "A", directory), clock);
        scheduler.register(JOB, resume, resume == Resume.CUSTOM ? time -> time.toEpochMilli() != 2000 : null, callback);
        registrar = new ScheduledTaskRegistrar();
        scheduler.configureTasks(registrar);
        scheduler.schedule("A", "send", new Schedule(1000, Map.of("limit", 1)));
        return scheduler;
    }

    private EmbeddedScheduler start(long millis, Resume resume) {
        return start(millis, resume, (company, args, target) -> sent.add(target.toEpochMilli()));
    }

    private TriggerTask task() {
        return registrar.getTriggerTaskList().getFirst();
    }

    private long due() {
        return task().getTrigger().nextExecution(new SimpleTriggerContext()).toEpochMilli();
    }

    /** 1·2·3초를 놓치고 3.5초에 재개해야 마지막 예정 시각과 기동 시각을 구분할 수 있다. */
    @ParameterizedTest
    @EnumSource(Resume.class)
    void threeMissedSlots(Resume resume) {
        start(0, resume).destroy();
        EmbeddedScheduler restored = start(3500, resume);
        if (resume == Resume.MANUAL) {
            assertTrue(registrar.getTriggerTaskList().isEmpty());
            assertThrows(SecurityException.class, () -> restored.resume("B", "send"));
            restored.resume("A", "send");
        }
        assertThrows(IllegalStateException.class, () -> restored.resume("A", "send"));
        for (int i = 0; i < 4; i++) task().getRunnable().run();
        List<Long> expected = switch (resume) {
            case SKIP -> List.of();
            case FIRE_ONCE -> List.of(3500L);
            case FIRE_ALL, MANUAL -> List.of(1000L, 2000L, 3000L);
            case LATEST_ONLY -> List.of(3000L);
            case CUSTOM -> List.of(1000L, 3000L);
        };
        assertEquals(expected, sent);
        assertEquals(4500, due());
        restored.destroy();
        start(3600, resume).destroy();
        assertEquals(4500, due());
        start(4499, resume);
        task().getRunnable().run();
        assertEquals(expected, sent);
    }

    /** 첫 회차 콜백 안에서 종료해도 인계한 시각은 재실행하지 않고 둘째 회차부터 재개한다. */
    @Test
    void restartDuringHandoff() {
        start(0, Resume.FIRE_ALL).destroy();
        EmbeddedScheduler[] current = new EmbeddedScheduler[1];
        current[0] = start(3500, Resume.FIRE_ALL, (company, args, target) -> {
            sent.add(target.toEpochMilli());
            current[0].destroy();
        });
        task().getRunnable().run();
        start(3500, Resume.FIRE_ALL);
        task().getRunnable().run();
        task().getRunnable().run();
        assertEquals(List.of(1000L, 2000L, 3000L), sent);
    }

    /** 실패 직후 재기동해도 대기 100·150ms와 두 번의 한도를 유지하고 다음 누락분을 처리한다. */
    @Test
    void retriesAcrossRestart() {
        start(0, Resume.FIRE_ALL).destroy();
        for (long now : new long[] {3500, 3600, 3750}) {
            EmbeddedScheduler scheduler = start(now, Resume.FIRE_ALL, (company, args, target) -> {
                sent.add(target.toEpochMilli());
                throw new IllegalStateException();
            });
            assertThrows(IllegalStateException.class, task().getRunnable()::run);
            assertEquals(now == 3500 ? 3600 : now == 3600 ? 3750 : 2000, due());
            scheduler.destroy();
        }
        start(3750, Resume.FIRE_ALL);
        task().getRunnable().run();
        assertEquals(List.of(1000L, 1000L, 1000L, 2000L), sent);
    }

    /** 예전 예약 파일에 다음 시각이 없으면 임의로 과거 실행을 만들지 않고 한 주기 후 시작한다. */
    @Test
    void migratesLegacySchedule() throws Exception {
        Path file = Files.createDirectories(directory.resolve("A")).resolve("send.properties");
        Files.writeString(file, "delayMillis=1000\narg.limit=1\n");
        start(3500, Resume.FIRE_ALL).destroy();
        assertEquals(4500, due());
        start(3700, Resume.FIRE_ALL);
        assertEquals(4500, due());
        assertTrue(sent.isEmpty());
    }

    /** 중복 선점은 콜백을 실행하거나 진행 시각을 지우지 않고 한 주기 뒤 다시 확인한다. */
    @Test
    void busyClaimDefersWithoutSpinning() {
        start(0, Resume.FIRE_ALL).destroy();
        EmbeddedScheduler scheduler = start(3500, Resume.FIRE_ALL);
        JobClaims.run("A", "send", Map.of("limit", 1), Concurrency.DEFAULT, task().getRunnable());
        assertTrue(sent.isEmpty());
        assertEquals(4500, due());
        scheduler.destroy();
        start(3600, Resume.FIRE_ALL);
        task().getRunnable().run();
        assertEquals(List.of(1000L), sent);
    }

    /** 선택 함수가 없거나 잘못 지정된 등록은 기존 수동 보류 예약과 저장 파일에 영향을 주지 않는다. */
    @Test
    void rejectsInvalidSelectorAndReplacement() throws Exception {
        start(0, Resume.MANUAL).destroy();
        Path file = directory.resolve("A/send.properties");
        byte[] original = Files.readAllBytes(file);
        EmbeddedScheduler scheduler = start(3500, Resume.MANUAL);
        TimedJob callback = (company, args, time) -> fail();
        assertThrows(IllegalArgumentException.class, () -> scheduler.register(JOB, Resume.CUSTOM, null, callback));
        assertThrows(
                IllegalArgumentException.class, () -> scheduler.register(JOB, Resume.FIRE_ALL, t -> true, callback));
        assertThrows(
                IllegalArgumentException.class,
                () -> scheduler.schedule("A", "send", new Schedule(2000, Map.of("limit", 6))));
        assertArrayEquals(original, Files.readAllBytes(file));
        assertTrue(registrar.getTriggerTaskList().isEmpty());
        scheduler.resume("A", "send");
        task().getRunnable().run();
        assertEquals(List.of(1000L), sent);
    }
}
