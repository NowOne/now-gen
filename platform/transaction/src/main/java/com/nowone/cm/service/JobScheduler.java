package com.nowone.cm.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 실행 앱이 선택한 스케줄러에 업무 모듈이 시작 시점에 제공하는 작업이다. */
public interface JobScheduler {
    /** 개발자가 고정한 이름과 실행 함수, 완료 후 대기 시간을 등록한다. 외부 인수는 받지 않는다. */
    void register(String name, Runnable task, Duration delay);

    /** 여러 회사를 순회하는 작업을 등록한다. 내장 실행기는 회사마다 별도로 선점한다. */
    default void register(String name, List<String> companies, Consumer<String> task, Duration delay) {
        List<String> targets = List.copyOf(companies);
        register(name, () -> targets.forEach(task), delay);
    }

    /** 설정으로 선택하지 않은 기존 작업은 자체 트리거를 유지한다. */
    default boolean selects(String name) {
        return true;
    }

    enum Kind {
        JAVA,
        EVENT,
        NOTIFICATION,
        API,
        BATCH,
        WORKFLOW
    }

    enum Scope {
        COMPANY_JOB,
        GLOBAL,
        COMPANY,
        JOB,
        BUSINESS_KEY
    }

    enum Overlap {
        SKIP,
        WAIT,
        MERGE,
        PARALLEL
    }

    /** 업무 키는 회사 내에서 공유할 필수 인수명이다. 대기 한도는 실행 중인 한 건을 제외한 선점 단위별 수치다. */
    record Concurrency(Scope scope, Overlap overlap, String keyArgument, int queueLimit, long waitMillis) {
        public static final Concurrency DEFAULT = new Concurrency(Scope.COMPANY_JOB, Overlap.SKIP, null, 0, 0);

        public Concurrency {
            if (scope == null || overlap == null || (scope == Scope.BUSINESS_KEY) != (keyArgument != null))
                throw new IllegalArgumentException("선점 범위와 업무 키를 확인하세요.");
            if (overlap == Overlap.WAIT || overlap == Overlap.MERGE) {
                if (queueLimit < 1 || waitMillis < 1 || waitMillis > 86400000)
                    throw new IllegalArgumentException("대기 건수와 제한 시간을 확인하세요.");
            } else if (queueLimit != 0 || waitMillis != 0)
                throw new IllegalArgumentException("대기하지 않는 작업에는 대기 한도를 지정할 수 없습니다.");
        }
    }

    /** 인수는 1부터 지정한 상한까지의 필수 정수다. retry는 콜백의 회차 예외에만 적용한다. */
    record Definition(String name, Kind kind, Map<String, Integer> limits, Concurrency concurrency, JobRetry retry) {
        public Definition(String name, Kind kind, Map<String, Integer> limits, Concurrency concurrency) {
            this(name, kind, limits, concurrency, JobRetry.NONE);
        }

        public Definition(String name, Kind kind, Map<String, Integer> limits) {
            this(name, kind, limits, Concurrency.DEFAULT);
        }

        public Definition {
            if (name == null || !name.matches("[a-z][a-z0-9.-]{0,79}") || kind == null)
                throw new IllegalArgumentException("작업 정의를 확인하세요.");
            limits = Map.copyOf(limits);
            if (retry == null
                    || concurrency == null
                    || concurrency.scope() == Scope.BUSINESS_KEY && !limits.containsKey(concurrency.keyArgument()))
                throw new IllegalArgumentException("등록된 필수 인수에서 업무 키를 선택하세요.");
            limits.forEach((key, max) -> {
                if (!key.matches("[a-z][a-zA-Z0-9]{0,39}") || max < 1)
                    throw new IllegalArgumentException("허용 인수를 확인하세요.");
            });
        }
    }

    record Schedule(long delayMillis, Map<String, Integer> arguments) {
        public Schedule {
            if (delayMillis < 1000 || delayMillis > 86400000)
                throw new IllegalArgumentException("실행 간격은 1초 이상 24시간 이하여야 합니다.");
            arguments = Map.copyOf(arguments);
        }
    }

    /** 실행 함수는 외부로 반환하지 않는다. 아직 예약하지 않은 작업의 schedule은 null이다. */
    record Entry(Definition definition, Schedule schedule) {}

    enum Resume {
        SKIP,
        FIRE_ONCE,
        FIRE_ALL,
        LATEST_ONLY,
        MANUAL,
        CUSTOM
    }

    @FunctionalInterface
    interface TimedJob {
        /** 누락 복구 시 대상 시각을, 정규 실행 시 예정 시각을 전달한다. */
        void run(String company, Map<String, Integer> arguments, Instant target);
    }

    interface Managed {
        /** 개발자가 지정한 재개 방식으로 등록한다. CUSTOM에서만 누락 시각을 선택할 함수를 제공한다. */
        default boolean register(Definition definition, Resume resume, Predicate<Instant> selector, TimedJob job) {
            throw new UnsupportedOperationException("누락 일정 처리를 지원하지 않습니다.");
        }

        /** 지정 회사의 보류된 MANUAL 예약을 시간순으로 재개한다. */
        default void resume(String company, String name) {
            throw new UnsupportedOperationException("수동 재개를 지원하지 않습니다.");
        }

        /** 관리 기능이 켜진 경우에만 개발자 정의와 콜백을 등록하고 기존 트리거를 대체한다. */
        boolean register(Definition definition, BiConsumer<String, Map<String, Integer>> callback);

        /** 지정 회사에 등록한 작업과 현재 예약만 조회한다. */
        List<Entry> list(String company);

        /** 회사와 작업, 허용 인수를 모두 검증한 뒤 해당 작업의 예약을 교체한다. */
        void schedule(String company, String name, Schedule schedule);
    }
}
