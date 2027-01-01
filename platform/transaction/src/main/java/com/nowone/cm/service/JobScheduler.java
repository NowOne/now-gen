package com.nowone.cm.service;

import java.time.Duration;

/** 실행 앱이 선택한 스케줄러에 업무 모듈이 시작 시점에 제공하는 작업이다. */
public interface JobScheduler {
    /** 개발자가 고정한 이름과 실행 함수, 완료 후 대기 시간을 등록한다. 외부 인수는 받지 않는다. */
    void register(String name, Runnable task, Duration delay);
}
