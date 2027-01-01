package com.nowone.cm.service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** 실행 앱이 선택한 스케줄러에 업무 모듈이 시작 시점에 제공하는 작업이다. */
public interface JobScheduler {
    /** 개발자가 고정한 이름과 실행 함수, 완료 후 대기 시간을 등록한다. 외부 인수는 받지 않는다. */
    void register(String name, Runnable task, Duration delay);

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

    /** 등록된 각 인수는 1부터 개발자가 지정한 상한까지의 필수 정수다. */
    record Definition(String name, Kind kind, Map<String, Integer> limits) {
        public Definition {
            if (name == null || !name.matches("[a-z][a-z0-9.-]{0,79}") || kind == null)
                throw new IllegalArgumentException("작업 정의를 확인하세요.");
            limits = Map.copyOf(limits);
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

    interface Managed {
        /** 관리 기능이 켜진 경우에만 개발자 정의와 콜백을 등록하고 기존 트리거를 대체한다. */
        boolean register(Definition definition, BiConsumer<String, Map<String, Integer>> callback);

        /** 지정 회사에 등록한 작업과 현재 예약만 조회한다. */
        List<Entry> list(String company);

        /** 회사와 작업, 허용 인수를 모두 검증한 뒤 해당 작업의 예약을 교체한다. */
        void schedule(String company, String name, Schedule schedule);
    }
}
