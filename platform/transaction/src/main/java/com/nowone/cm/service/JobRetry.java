package com.nowone.cm.service;

/** 최초 시도는 한도에서 제외한다. 대기 시간은 실패한 회차가 끝난 시점부터 계산한다. */
public record JobRetry(int maxRetries, long initialMillis, long maxMillis) {
    public static final JobRetry NONE = new JobRetry(0, 1, 1);

    public JobRetry {
        if (maxRetries < 0 || initialMillis < 1 || maxMillis < initialMillis)
            throw new IllegalArgumentException("재시도 횟수와 대기 시간 범위를 확인하세요.");
    }

    /** 이미 예약한 재시도 횟수를 받는다. 한도를 소진한 경우 0으로 자동 예약을 종료한다. */
    public long nextDelay(int retries) {
        if (retries < 0) throw new IllegalArgumentException("재시도 횟수는 음수일 수 없습니다.");
        if (retries >= maxRetries) return 0;
        long delay = initialMillis;
        for (int i = 0; i < retries; i++) {
            if (delay >= maxMillis - delay) return maxMillis;
            delay *= 2;
        }
        return delay;
    }
}
