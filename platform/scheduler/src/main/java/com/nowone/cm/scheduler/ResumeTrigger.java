package com.nowone.cm.scheduler;

import com.nowone.cm.service.JobRetry;
import com.nowone.cm.service.JobScheduler.Resume;
import java.time.Clock;
import java.time.Instant;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.TriggerContext;

/** 기동 시점까지의 누락분을 한 회차씩 처리한다. 과거 회차 수만큼 메모리나 대기열을 할당하지 않는다. */
final class ResumeTrigger implements Trigger {
    record Cursor(long next, long retryAt, int attempts) {
        Cursor {
            if (next < 0 || retryAt < 0 || attempts < 0 || (attempts == 0) != (retryAt == 0))
                throw new IllegalArgumentException("저장된 회차를 확인하세요.");
        }

        static Cursor read(Properties values) {
            String next = (String) values.remove("nextMillis");
            if (next == null) return null;
            String retry = (String) values.remove("retryMillis");
            if (retry == null) return new Cursor(Long.parseLong(next), 0, 0);
            return new Cursor(
                    Long.parseLong(next), Long.parseLong(retry), Integer.parseInt((String) values.remove("attempts")));
        }

        void write(Properties values) {
            values.setProperty("nextMillis", Long.toString(next));
            if (attempts > 0) {
                values.setProperty("retryMillis", Long.toString(retryAt));
                values.setProperty("attempts", Integer.toString(attempts));
            }
        }
    }

    private final Resume resume;
    private final Predicate<Instant> selector;
    private final long interval;
    private final JobRetry retry;
    private final Clock clock;
    private final long startup;
    private final Consumer<Cursor> save;
    private volatile Cursor cursor;
    private volatile long deferUntil;
    private boolean running;
    private int attempts;
    private boolean backlog;

    ResumeTrigger(
            Resume resume,
            Predicate<Instant> selector,
            long interval,
            JobRetry retry,
            Cursor saved,
            Clock clock,
            Consumer<Cursor> save) {
        this.resume = resume;
        this.selector = selector;
        this.interval = interval;
        this.retry = retry;
        this.clock = clock;
        this.save = save;
        startup = clock.millis();
        cursor = saved == null ? regular() : saved;
        if (cursor.attempts() > retry.maxRetries()) throw new IllegalArgumentException("저장된 재시도 횟수를 확인하세요.");
        if (resume == Resume.SKIP && cursor.attempts() == 0 && cursor.next() <= startup) cursor = regular();
    }

    Cursor cursor() {
        return cursor;
    }

    boolean paused() {
        return resume == Resume.MANUAL && cursor.next() <= startup && cursor.attempts() == 0;
    }

    @Override
    public Instant nextExecution(TriggerContext context) {
        return due();
    }

    private Instant due() {
        Cursor pending = cursor;
        long due = pending.attempts() == 0 ? pending.next() : pending.retryAt();
        return Instant.ofEpochMilli(Math.max(deferUntil, due));
    }

    private Cursor regular() {
        return new Cursor(Math.addExact(clock.millis(), interval), 0, 0);
    }

    private void update(Cursor next) {
        save.accept(next);
        cursor = next;
        deferUntil = 0;
    }

    boolean ready() {
        if (running || due().isAfter(clock.instant())) return false;
        // 선점 거절 또는 저장 오류가 나더라도 지난 시각으로 즉시 무한 재호출하지 않는다.
        deferUntil = Math.addExact(clock.millis(), interval);
        return true;
    }

    Instant claim() {
        long next = cursor.next();
        attempts = cursor.attempts();
        backlog = next <= startup && (resume == Resume.FIRE_ALL || resume == Resume.CUSTOM || resume == Resume.MANUAL);
        long target = next;
        if (attempts == 0 && next <= startup) {
            if (resume == Resume.FIRE_ONCE) target = startup;
            if (resume == Resume.LATEST_ONLY) target = startup - (startup - next) % interval;
        }
        Instant time = Instant.ofEpochMilli(target);
        boolean selected = !backlog || attempts > 0 || selector == null || selector.test(time);
        // 인계 전에 다음 회차를 기록한다. 콜백 도중 중단돼도 이미 인계한 회차를 자동으로 다시 보내지 않는다.
        backlog = backlog && startup - next >= interval;
        update(backlog ? new Cursor(next + interval, 0, 0) : regular());
        running = selected;
        return selected ? time : null;
    }

    void finish(Instant target, boolean success) {
        running = false;
        long delay = success ? 0 : retry.nextDelay(attempts);
        if (delay > 0) {
            update(new Cursor(target.toEpochMilli(), Math.addExact(clock.millis(), delay), attempts + 1));
        } else if (!backlog) {
            // 정상 주기는 실행 시작이 아닌 완료 기준이다.
            update(regular());
        }
    }
}
