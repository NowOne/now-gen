package com.nowone.cm.service;

import java.util.function.Function;

/** 항목을 선점한 뒤의 실행 결과다. 후보 조회 등 회차 전체의 예외는 호출자에게 전파한다. */
public record JobRun(int succeeded, int retrying, int failed, int skipped, int claimErrors) {
    public enum Item {
        SUCCESS,
        RETRY,
        FAILED,
        SKIPPED,
        CLAIM_ERROR
    }

    public enum Status {
        SUCCESS,
        PARTIAL,
        FAILED
    }

    /** 선점 실패와 다른 실행자가 처리한 건을 제외한 실제 시도 수다. */
    public int processed() {
        return succeeded + retrying + failed;
    }

    public Status status() {
        if (retrying == 0 && failed == 0 && claimErrors == 0) return Status.SUCCESS;
        return succeeded == 0 ? Status.FAILED : Status.PARTIAL;
    }

    /** 업무가 항목별로 결과와 다음 실행 시각을 커밋한다. 다른 실행자가 선점한 항목은 처리 수에서 제외한다. */
    public static <T> JobRun process(Iterable<T> candidates, Function<T, Item> task) {
        int succeeded = 0, retrying = 0, failed = 0, skipped = 0, claimErrors = 0;
        for (T candidate : candidates) {
            Item outcome;
            try {
                outcome = task.apply(candidate);
            } catch (RuntimeException itemFailure) {
                // 반복자에서 발생한 후보 조회 오류는 이 경계 밖에서 회차 실패로 전달한다.
                failed++;
                continue;
            }
            switch (outcome) {
                case SUCCESS -> succeeded++;
                case RETRY -> retrying++;
                case FAILED -> failed++;
                case SKIPPED -> skipped++;
                case CLAIM_ERROR -> claimErrors++;
            }
        }
        return new JobRun(succeeded, retrying, failed, skipped, claimErrors);
    }
}
