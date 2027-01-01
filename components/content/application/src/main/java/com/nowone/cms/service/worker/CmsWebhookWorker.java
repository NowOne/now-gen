package com.nowone.cms.service.worker;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.service.CmsWebhookEventService;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.datetime.standard.DurationFormatterUtils;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/** 단일 스키마의 웹훅 전달 업무만 호출하는 기본 비활성 트리거. */
@Component
public class CmsWebhookWorker implements SchedulingConfigurer {
    private static final Logger log = LoggerFactory.getLogger(CmsWebhookWorker.class);

    private final CmsWebhookEventService cmsWebhookEventService;
    private final int limit;
    private final Optional<JobScheduler.Managed> managed;
    private final String fixedDelay;
    private boolean delegated;

    @Value("${now.cms.webhook.worker.enabled:false}")
    private boolean enabled;

    /** 전달 서비스와 회차별 처리 상한을 구성한다. 회사 속성으로 스키마를 순회하지 않는다. */
    public CmsWebhookWorker(
            CmsWebhookEventService cmsWebhookEventService,
            @Value("${now.cms.webhook.worker.limit:100}") int limit,
            @Value("${now.cms.webhook.worker.fixed-delay:60000}") String fixedDelay,
            Optional<JobScheduler.Managed> managed) {
        this.managed = managed;
        this.fixedDelay = fixedDelay;
        this.cmsWebhookEventService = cmsWebhookEventService;
        this.limit = limit;
    }

    @jakarta.annotation.PostConstruct
    void registerJob() {
        if (!enabled || limit <= 0 || managed.isEmpty()) return;
        delegated = managed.get()
                .register(
                        new JobScheduler.Definition(
                                "cms.webhook",
                                JobScheduler.Kind.API,
                                Map.of("limit", limit),
                                JobScheduler.Concurrency.DEFAULT,
                                CmsConst.WebhookRetry.schedule(CmsConst.Webhook.DEFAULT_RETRY_COUNT)),
                        JobScheduler.Resume.FIRE_ONCE,
                        null,
                        (company, args, target) -> {
                            CmRequestContext context =
                                    new CmRequestContext("cms-webhook-" + UUID.randomUUID(), null, company, company);
                            try {
                                ScopedValue.where(CmScopedHelper.CTX, context)
                                        .run(() -> cmsWebhookEventService.processDue(args.get("limit")));
                            } catch (RuntimeException failure) {
                                throw new IllegalStateException("웹훅 워커 회차 실패");
                            }
                        });
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        if (enabled && !delegated)
            registrar.addFixedDelayTask(this::run, DurationFormatterUtils.detectAndParse(fixedDelay));
    }

    /** 런타임 게이트를 통과한 회차만 위임하고 예외 원문 없이 트리거 식별자만 기록한다. */
    public void run() {
        if (!enabled || delegated) {
            return;
        }
        deliver(limit);
    }

    private void deliver(int batchSize) {
        try {
            cmsWebhookEventService.processDue(batchSize);
        } catch (RuntimeException exception) {
            log.warn("웹훅 워커 회차 실패: worker=CmsWebhookWorker");
        }
    }
}
