package com.nowone.cm.scheduler;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.batch.ChunkBatch;
import com.nowone.cm.service.BatchRunner;
import com.nowone.cm.service.BatchTransactions.Outcome;
import com.nowone.cm.service.JobRetry;
import com.nowone.cm.service.JobScheduler.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@Timeout(15)
class JobConcurrencyTest {
    @TempDir
    Path directory;

    private Runnable trigger(String company, Definition definition, int value, Runnable work) {
        EmbeddedScheduler scheduler = new EmbeddedScheduler(
                new EmbeddedScheduler.Settings(true, null, company, directory.resolve("key-" + value)));
        scheduler.register(definition, (tenant, args) -> {
            assertEquals(company, tenant);
            assertEquals(value, args.get("id"));
            work.run();
        });
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();
        scheduler.configureTasks(registrar);
        if (scheduler.list(company).getFirst().schedule() == null)
            scheduler.schedule(company, definition.name(), new Schedule(1000, Map.of("id", value)));
        return registrar.getFixedDelayTaskList().getFirst().getRunnable();
    }

    /** 한 묶음이 두 번 실패해도 병렬로 성공한 다른 묶음은 다음 예약에서 재실행하지 않는다. */
    @Test
    void scheduledBatchResumes() {
        AtomicInteger failed = new AtomicInteger();
        AtomicInteger success = new AtomicInteger();
        BatchRunner.Run run = new ChunkBatch(1, 2, new JobRetry(1, 1, 1)).start(2, () -> {}, (from, to) -> {
            if (from == 0 && failed.incrementAndGet() <= 2) throw new IllegalStateException("일시 오류");
            if (from == 1) success.incrementAndGet();
            return List.of(Outcome.SAVED);
        });
        Definition job = new Definition("batch", Kind.BATCH, Map.of("id", 1));
        Runnable tick = trigger("A", job, 1, () -> run.advance(2));
        assertThrows(IllegalStateException.class, tick::run);
        assertEquals(2, failed.get());
        assertEquals(1, success.get());
        tick.run();
        assertEquals(3, failed.get());
        assertEquals(1, success.get());
        assertEquals(2, run.advance(1).saved());
    }

    /** 한 회사에서 두 실행자가 겹쳐도 같은 작업은 한 번만 실행하고 다른 회사의 작업은 막지 않는다. */
    @Test
    void skipsSameCompanyJobOnly() throws Exception {
        Definition job = new Definition("send", Kind.EVENT, Map.of("id", 9));
        AtomicInteger calls = new AtomicInteger();
        Runnable same = trigger("A", job, 1, calls::incrementAndGet);
        Runnable other = trigger("B", job, 1, calls::incrementAndGet);
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            trigger("A", job, 1, () -> {
                        calls.incrementAndGet();
                        assertDoesNotThrow(() -> {
                            executor.submit(same).get(2, TimeUnit.SECONDS);
                        });
                        other.run();
                    })
                    .run();
        }
        assertEquals(2, calls.get());
        same.run();
        assertEquals(3, calls.get());
    }

    private Definition job(String name, Scope scope, Overlap overlap, int limit, long timeout) {
        return new Definition(
                name,
                Kind.EVENT,
                Map.of("id", 9),
                new Concurrency(scope, overlap, scope == Scope.BUSINESS_KEY ? "id" : null, limit, timeout));
    }

    /** 같은 작업·다른 회사, 다른 작업·같은 회사 및 다른 업무 키를 각각 겹쳐 선점 경계를 확인한다. */
    @ParameterizedTest
    @EnumSource(Scope.class)
    void scopes(Scope scope) {
        Definition send = job("send", scope, Overlap.SKIP, 0, 0);
        Definition other = job("other", scope, Overlap.SKIP, 0, 0);
        List<String> ran = new ArrayList<>();
        Runnable company = trigger("B", send, 1, () -> ran.add("B"));
        Runnable name = trigger("A", other, 1, () -> ran.add("other"));
        Runnable key = trigger("A", send, 2, () -> ran.add("key"));
        trigger("A", send, 1, () -> {
                    company.run();
                    name.run();
                    key.run();
                })
                .run();
        assertEquals(
                switch (scope) {
                    case GLOBAL -> List.of();
                    case COMPANY -> List.of("B");
                    case JOB -> List.of("other");
                    case COMPANY_JOB -> List.of("B", "other");
                    case BUSINESS_KEY -> List.of("B", "key");
                },
                ran);
    }

    /** 병렬을 선택하면 같은 회사·작업·인수라도 앞선 실행 완료 전에 두 번째 실행을 허용한다. */
    @Test
    void parallel() {
        Definition job = job("send", Scope.COMPANY_JOB, Overlap.PARALLEL, 0, 0);
        AtomicInteger calls = new AtomicInteger();
        Runnable second = trigger("A", job, 1, calls::incrementAndGet);
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            trigger("A", job, 1, () -> {
                        calls.incrementAndGet();
                        assertDoesNotThrow(() -> {
                            pool.submit(second).get(2, TimeUnit.SECONDS);
                        });
                        assertEquals(2, calls.get());
                    })
                    .run();
        }
    }

    private static FutureTask<Void> waiting(Runnable action) throws Exception {
        FutureTask<Void> future = new FutureTask<>(action, null);
        Thread thread = Thread.ofPlatform().daemon(true).start(future);
        long start = System.nanoTime();
        while (thread.getState() != Thread.State.TIMED_WAITING) {
            if (future.isDone() || System.nanoTime() - start > TimeUnit.SECONDS.toNanos(3)) fail("대기열 진입 실패");
            Thread.sleep(1);
        }
        return future;
    }

    /** 전역 병합에서도 회사·작업·인수가 같은 대기 건만 합친다. 대기는 중복을 보존하고 한도 초과는 버린다. */
    @ParameterizedTest
    @EnumSource(
            value = Overlap.class,
            names = {"MERGE", "WAIT"})
    void queue(Overlap overlap) throws Exception {
        Definition job = job("send", Scope.GLOBAL, overlap, 5, 8000);
        Definition other = job("other", Scope.GLOBAL, overlap, 5, 8000);
        List<String> ran = new CopyOnWriteArrayList<>();
        CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1);
        Runnable first = trigger("A", job, 1, () -> {
            ran.add("first");
            started.countDown();
            assertDoesNotThrow(() -> {
                assertTrue(release.await(10, TimeUnit.SECONDS));
            });
        });
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<?> active = pool.submit(first);
            List<Future<?>> pending = new ArrayList<>();
            try {
                assertTrue(started.await(3, TimeUnit.SECONDS));
                Runnable next = trigger("A", job, 1, () -> ran.add("A"));
                pending.add(waiting(next));
                if (overlap == Overlap.MERGE) pool.submit(next).get(2, TimeUnit.SECONDS);
                else pending.add(waiting(next));
                pending.add(waiting(trigger("B", job, 1, () -> ran.add("B"))));
                pending.add(waiting(trigger("A", other, 1, () -> ran.add("other"))));
                pending.add(waiting(trigger("A", job, 2, () -> ran.add("id2"))));
                if (overlap == Overlap.MERGE) pending.add(waiting(trigger("A", job, 3, () -> ran.add("id3"))));
                pool.submit(trigger("A", job, 4, () -> ran.add("overflow"))).get(2, TimeUnit.SECONDS);
                assertEquals(List.of("first"), ran);
            } finally {
                release.countDown();
            }
            active.get();
            for (Future<?> f : pending) f.get(2, TimeUnit.SECONDS);
        }
        assertEquals(
                overlap == Overlap.MERGE
                        ? List.of("first", "A", "B", "other", "id2", "id3")
                        : List.of("first", "A", "A", "B", "other", "id2"),
                ran);
    }

    /** 대기 종료 시각을 넘긴 요청은 뒤늦게 실행되지 않고 다음 회차는 새로 선점할 수 있다. */
    @Test
    void timeout() {
        Definition job = job("send", Scope.JOB, Overlap.WAIT, 1, 30);
        AtomicInteger calls = new AtomicInteger();
        Runnable next = trigger("A", job, 1, calls::incrementAndGet);
        trigger("B", job, 1, next).run();
        assertEquals(0, calls.get());
        next.run();
        assertEquals(1, calls.get());
    }

    /** 선점 후 업무가 실패해도 재시작 시 선점을 복원하지 않고 누락 회차를 임의로 추가 실행하지 않는다. */
    @Test
    void failureAndRestart() throws Exception {
        Definition job = job("send", Scope.COMPANY_JOB, Overlap.SKIP, 0, 0);
        AtomicInteger items = new AtomicInteger();
        Runnable first = trigger("A", job, 1, () -> {
            items.incrementAndGet();
            throw new IllegalStateException("두 번째 항목 실패");
        });
        assertThrows(IllegalStateException.class, first::run);
        // 저장 시점보다 여러 주기가 지난 상태에서 새 실행자를 기동한다.
        Path files = directory.resolve("key-1");
        java.nio.file.Files.setLastModifiedTime(
                files.resolve("A/send.properties"),
                java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis() - 60000));
        EmbeddedScheduler restarted = new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, null, "A", files));
        restarted.register(job, (company, args) -> items.incrementAndGet());
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();
        restarted.configureTasks(registrar);
        assertEquals(1, items.get());
        assertEquals(1, registrar.getFixedDelayTaskList().size());
        org.springframework.scheduling.config.IntervalTask restored =
                registrar.getFixedDelayTaskList().getFirst();
        assertEquals(java.time.Duration.ofSeconds(1), restored.getInitialDelayDuration());
        restored.getRunnable().run();
        assertEquals(2, items.get());
    }

    /** 등록한 인수 외의 업무 키, 무제한 대기와 병렬 실행의 대기열 설정은 허용하지 않는다. */
    @Test
    void rejectsInvalidSettings() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Definition(
                        "send", Kind.API, Map.of(), new Concurrency(Scope.BUSINESS_KEY, Overlap.SKIP, "id", 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> job("send", Scope.JOB, Overlap.WAIT, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> job("send", Scope.JOB, Overlap.MERGE, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> job("send", Scope.JOB, Overlap.PARALLEL, 1, 1));
    }
    /** 선택된 시작 작업도 회사별로 선점하므로 A 처리 중 다른 실행자의 A만 건너뛰고 B는 진행한다. */
    @Test
    void startupJobsClaimPerCompany() {
        EmbeddedScheduler.Settings settings = new EmbeddedScheduler.Settings(true, "publish", null, null);
        EmbeddedScheduler first = new EmbeddedScheduler(settings);
        EmbeddedScheduler second = new EmbeddedScheduler(settings);
        List<String> ran = new ArrayList<>();
        ScheduledTaskRegistrar one = new ScheduledTaskRegistrar();
        ScheduledTaskRegistrar two = new ScheduledTaskRegistrar();
        second.register("publish", List.of("A", "B"), ran::add, java.time.Duration.ofSeconds(1));
        second.configureTasks(two);
        first.register(
                "publish",
                List.of("A"),
                company -> {
                    ran.add(company);
                    two.getFixedDelayTaskList().getFirst().getRunnable().run();
                },
                java.time.Duration.ofSeconds(1));
        first.configureTasks(one);
        one.getFixedDelayTaskList().getFirst().getRunnable().run();
        assertEquals(List.of("A", "B"), ran);
    }

    /** 대기 중 취소한 호출은 자리를 비우고 교체된 예약은 선점 후에도 옛 인수로 실행되지 않는다. */
    @Test
    void interruptAndReplace() throws Exception {
        Definition job = job("send", Scope.JOB, Overlap.WAIT, 1, 8000);
        EmbeddedScheduler scheduler = new EmbeddedScheduler(new EmbeddedScheduler.Settings(true, null, "A", directory));
        List<Integer> values = new CopyOnWriteArrayList<>();
        scheduler.register(job, (tenant, args) -> values.add(args.get("id")));
        ScheduledTaskRegistrar registrar = new ScheduledTaskRegistrar();
        scheduler.configureTasks(registrar);
        scheduler.schedule("A", "send", new Schedule(1000, Map.of("id", 1)));
        Runnable old = registrar.getFixedDelayTaskList().getFirst().getRunnable();
        CountDownLatch stopped = new CountDownLatch(1);
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<?> first = pool.submit(trigger("B", job, 1, () -> {
                started.countDown();
                assertDoesNotThrow(() -> {
                    assertTrue(release.await(10, TimeUnit.SECONDS));
                });
            }));
            FutureTask<Void> pending;
            try {
                assertTrue(started.await(2, TimeUnit.SECONDS));
                FutureTask<Void> interrupted = waiting(() -> {
                    old.run();
                    if (Thread.currentThread().isInterrupted()) stopped.countDown();
                });
                assertTrue(interrupted.cancel(true));
                assertTrue(stopped.await(2, TimeUnit.SECONDS));
                pending = waiting(old);
                scheduler.schedule("A", "send", new Schedule(1000, Map.of("id", 2)));
            } finally {
                release.countDown();
            }
            first.get();
            pending.get(2, TimeUnit.SECONDS);
        }
        assertTrue(values.isEmpty());
        registrar.getFixedDelayTaskList().getLast().getRunnable().run();
        assertEquals(List.of(2), values);
    }
}
