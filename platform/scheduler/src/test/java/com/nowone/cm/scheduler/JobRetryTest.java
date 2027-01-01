package com.nowone.cm.scheduler;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.service.JobRetry;
import com.nowone.cm.service.JobRun;
import com.nowone.cm.service.JobScheduler.*;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.config.TriggerTask;
import org.springframework.scheduling.support.SimpleTriggerContext;

class JobRetryTest {
    /** 최초 실행과 한도 소진 뒤에는 정규 주기를 쓰고 회차 실패 후에만 지연을 늘린다. */
    @Test
    void retriesWholeRun(@TempDir Path directory) {
        JobRetry retry = new JobRetry(3, 1000, 3000);
        Definition job = new Definition("send", Kind.API, Map.of(), Concurrency.DEFAULT, retry);
        EmbeddedScheduler scheduler = new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, null, "A", directory));
        AtomicInteger count = new AtomicInteger();
        scheduler.register(job, (company, args) -> {
            if (count.incrementAndGet() != 6) throw new IllegalStateException("후보 조회 실패");
        });
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();
        scheduler.configureTasks(registrar);
        scheduler.schedule("A", "send", new Schedule(10000, Map.of()));
        TriggerTask task = registrar.getTriggerTaskList().getFirst();
        Instant now = Instant.parse("2027-01-01T00:00:00Z");
        SimpleTriggerContext clock = new SimpleTriggerContext(Clock.fixed(now, ZoneOffset.UTC));
        assertEquals(now.plusSeconds(10), task.getTrigger().nextExecution(clock));
        for (int seconds : new int[] {1, 2, 3, 10, 1, 10, 1}) {
            if (count.get() == 5) task.getRunnable().run();
            else assertThrows(IllegalStateException.class, task.getRunnable()::run);
            now = now.plusSeconds(30);
            clock.update(now.minusSeconds(2), now.minusSeconds(1), now);
            assertEquals(now.plusSeconds(seconds), task.getTrigger().nextExecution(clock));
        }
        assertEquals(7, count.get());
        scheduler.destroy();
        task.getRunnable().run();
        assertEquals(7, count.get());
    }

    /** 부분 성공한 회차는 정규 주기를 유지하고 재시도가 필요한 항목을 별도로 집계한다. */
    @Test
    void partialRunDoesNotReplaySuccessfulItems() {
        AtomicInteger count = new AtomicInteger();
        RetryTrigger trigger = new RetryTrigger(
                () -> {
                    JobRun run = JobRun.process(
                            List.of(JobRun.Item.SUCCESS, JobRun.Item.RETRY, JobRun.Item.FAILED, JobRun.Item.SKIPPED),
                            item -> {
                                count.incrementAndGet();
                                return item;
                            });
                    assertEquals(JobRun.Status.PARTIAL, run.status());
                    assertEquals(3, run.processed());
                    assertEquals(1, run.skipped());
                },
                java.time.Duration.ofSeconds(20),
                new JobRetry(1, 1000, 1000));
        trigger.run();
        Instant now = Instant.EPOCH;
        assertEquals(now.plusSeconds(20), trigger.nextExecution(new SimpleTriggerContext(now, now, now)));
        assertEquals(4, count.get());
    }

    /** 항목 콜백이 예외를 던져도 다음 항목을 처리하고, 조회 자체의 장애만 회차로 전파한다. */
    @Test
    void separatesFailures() {
        JobRun run = JobRun.process(List.of(1, 2), item -> {
            if (item == 1) throw new IllegalStateException("첫 항목 실패");
            return JobRun.Item.SUCCESS;
        });
        assertEquals(new JobRun(1, 0, 1, 0, 0), run);
        Iterable<Integer> unavailable = () -> {
            throw new IllegalStateException("조회 실패");
        };
        assertThrows(IllegalStateException.class, () -> JobRun.process(unavailable, item -> JobRun.Item.SUCCESS));
    }

    /** 횟수와 시간의 경곗값을 검사하고 큰 재시도 번호에서도 대기 시간이 넘치지 않는다. */
    @Test
    void capsDelay() {
        JobRetry retry = new JobRetry(Integer.MAX_VALUE, 60000, 3600000);
        assertEquals(60000, retry.nextDelay(0));
        assertEquals(120000, retry.nextDelay(1));
        assertEquals(3600000, retry.nextDelay(Integer.MAX_VALUE - 1));
        assertEquals(0, retry.nextDelay(Integer.MAX_VALUE));
        assertEquals(0, JobRetry.NONE.nextDelay(0));
        assertThrows(IllegalArgumentException.class, () -> new JobRetry(-1, 100, 200));
        assertThrows(IllegalArgumentException.class, () -> new JobRetry(1, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> new JobRetry(1, 200, 100));
        assertThrows(IllegalArgumentException.class, () -> retry.nextDelay(-1));
    }
}
