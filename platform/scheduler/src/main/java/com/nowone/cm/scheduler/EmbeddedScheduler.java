package com.nowone.cm.scheduler;

import com.nowone.cm.service.JobScheduler;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

/** 내장 실행 한 곳에서 개발자가 등록한 작업만 선택한다. 외부 입력을 코드나 빈 이름으로 해석하지 않는다. */
@AutoConfiguration
@ConditionalOnProperty(name = "now.scheduler.enabled", havingValue = "true")
@EnableConfigurationProperties(EmbeddedScheduler.Settings.class)
@EnableScheduling
public class EmbeddedScheduler implements JobScheduler, SchedulingConfigurer {

    @ConfigurationProperties(prefix = "now.scheduler", ignoreUnknownFields = false)
    public record Settings(boolean enabled, String job) {
        public Settings {
            if (job == null || !job.matches("[a-z][a-z0-9.-]{0,79}"))
                throw new IllegalArgumentException("등록한 작업 이름을 지정하세요.");
        }
    }

    private record Job(Runnable task, Duration delay) {}

    private final Settings settings;
    private final Map<String, Job> jobs = new HashMap<>();

    public EmbeddedScheduler(Settings settings) {
        this.settings = settings;
    }

    @Override
    public void register(String name, Runnable task, Duration delay) {
        if (name == null || name.isBlank() || task == null || delay == null || delay.isNegative() || delay.isZero())
            throw new IllegalArgumentException("작업 이름과 실행 주기를 확인하세요.");
        if (jobs.putIfAbsent(name, new Job(task, delay)) != null) throw new IllegalStateException("중복된 예약 작업입니다.");
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        Job selected = jobs.get(settings.job());
        if (selected == null) throw new IllegalArgumentException("등록되지 않은 예약 작업입니다.");
        registrar.addFixedDelayTask(selected.task(), selected.delay());
    }
}
