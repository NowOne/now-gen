package com.nowone.notice.starter;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("now.notice.worker")
public record NoticeWorkerProperties(
        Map<String, String> tenants,
        @DefaultValue("100") int limit,
        @DefaultValue("60s") Duration delay) {
    public NoticeWorkerProperties {
        if (delay.compareTo(Duration.ofSeconds(1)) < 0 || delay.compareTo(Duration.ofDays(1)) > 0)
            throw new IllegalArgumentException("알림 작업 주기는 1초에서 1일 사이여야 합니다.");
    }
}
