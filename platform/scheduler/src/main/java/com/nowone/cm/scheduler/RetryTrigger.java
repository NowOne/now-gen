package com.nowone.cm.scheduler;

import com.nowone.cm.service.JobRetry;
import java.time.Duration;
import java.time.Instant;
import org.springframework.scheduling.Trigger;
import org.springframework.scheduling.TriggerContext;
import org.springframework.scheduling.config.TriggerTask;

/** 고정 지연 작업 한 개의 실행 실패만 처리한다. 항목 실패를 회차 재시도로 확대하지 않는다. */
final class RetryTrigger implements Trigger, Runnable {
    private final Runnable callback;
    private final Duration interval;
    private final JobRetry retry;
    private int retries;
    private long delayMillis;

    RetryTrigger(Runnable callback, Duration interval, JobRetry retry) {
        this.callback = callback;
        this.interval = interval;
        this.retry = retry;
    }

    TriggerTask task() {
        return new TriggerTask(this, this);
    }

    @Override
    public Instant nextExecution(TriggerContext context) {
        Instant completed = context.lastCompletion();
        if (completed == null) return context.getClock().instant().plus(interval);
        return delayMillis == 0 ? completed.plus(interval) : completed.plusMillis(delayMillis);
    }

    @Override
    public void run() {
        try {
            callback.run();
            retries = 0;
            delayMillis = 0;
        } catch (RuntimeException failure) {
            delayMillis = retry.nextDelay(retries);
            // 한도를 소진하면 다음 정규 주기에서 새 회차를 시작한다.
            retries = delayMillis == 0 ? 0 : retries + 1;
            throw failure;
        }
    }
}
