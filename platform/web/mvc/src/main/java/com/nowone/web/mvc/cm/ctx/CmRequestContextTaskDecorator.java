package com.nowone.web.mvc.cm.ctx;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

/**
 * ScopedValue 바인딩을 @Async 스레드로 전파하기 위한 TaskDecorator.
 */
public class CmRequestContextTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable task) {

        // Task 제출 시점의 컨텍스트 캡처
        CmRequestContext ctx = CmScopedHelper.CTX.isBound() ? CmScopedHelper.ctx() : null;

        Map<String, String> mdcMap = MDC.getCopyOfContextMap();

        // 전달할 컨텍스트가 없으면 원본 반환
        if (ctx == null && mdcMap == null) return task;
        return () -> {
            // 실행 스레드의 기존 MDC 보관
            Map<String, String> previous = MDC.getCopyOfContextMap();
            try {
                // 제출 스레드의 MDC 적용
                if (mdcMap == null) {
                    MDC.clear();
                } else {
                    MDC.setContextMap(mdcMap);
                }

                // ScopedValue 전달
                if (ctx == null) {
                    task.run();
                } else {
                    ScopedValue.where(CmScopedHelper.CTX, ctx).run(task);
                }
            } finally {
                // 실행 스레드의 MDC 복원
                if (previous == null) {
                    MDC.clear();
                } else {
                    MDC.setContextMap(previous);
                }
            }
        };
    }
}

/*
 *
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;

@Configuration
@EnableAsync // @Async 활성화
public class AsyncConfig {

@Bean
    public TaskDecorator taskDecorator() {
        return new CtxAndMdcTaskDecorator();
    }

    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 스레드 풀 설정
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("Async-Task-");

        // 🌟 ScopedValue 전파를 위해 TaskDecorator 적용
        executor.setTaskDecorator(new ScopedValueCarrierTaskDecorator());

        executor.initialize();
        return executor;
    }
}
 *
 */
