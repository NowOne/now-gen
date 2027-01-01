package com.nowone.cms.service.worker;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cms.service.CmsContentPubEventService;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.datetime.standard.DurationFormatterUtils;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/** 명시된 회사의 스키마 컨텍스트에서 발행 업무 계약만 호출하는 기본 비활성 트리거. */
@Component
public class CmsContentPubEventWorker implements SchedulingConfigurer {
    private final Optional<JobScheduler> jobScheduler;
    private final Duration delay;
    private static final Logger log = LoggerFactory.getLogger(CmsContentPubEventWorker.class);

    private final CmsContentPubEventService cmsContentPubEventService;
    private final List<String> compOids;
    private final int limit;

    @Value("${now.cms.pub-event.worker.enabled:false}")
    private boolean enabled;

    public CmsContentPubEventWorker(CmsContentPubEventService cmsContentPubEventService, String compOids, int limit) {
        this(cmsContentPubEventService, compOids, limit, "60000", Optional.empty());
    }

    /** 허용 회사 목록만 구성하며 빈 목록은 전체 스키마 순회로 해석하지 않는다. */
    @Autowired
    public CmsContentPubEventWorker(
            CmsContentPubEventService cmsContentPubEventService,
            @Value("${now.cms.pub-event.worker.comp-oids:}") String compOids,
            @Value("${now.cms.pub-event.worker.limit:100}") int limit,
            @Value("${now.cms.pub-event.worker.fixed-delay:60000}") String fixedDelay,
            Optional<JobScheduler> jobScheduler) {
        this.jobScheduler = jobScheduler.filter(scheduler -> scheduler.selects("cms.publish"));
        this.delay = DurationFormatterUtils.detectAndParse(fixedDelay);
        this.cmsContentPubEventService = cmsContentPubEventService;
        this.compOids = Arrays.stream(compOids.split(","))
                .map(String::trim)
                .filter(compOid -> !compOid.isEmpty())
                .distinct()
                .toList();
        this.limit = limit;
    }

    @jakarta.annotation.PostConstruct
    void registerJob() {
        if (enabled && !compOids.isEmpty() && limit > 0) {
            jobScheduler.ifPresent(scheduler -> scheduler.register("cms.publish", compOids, this::publish, delay));
        }
    }

    /** 설치·활성화한 스케줄러가 있으면 기존 트리거는 등록하지 않는다. */
    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        if (jobScheduler.isEmpty()) registrar.addFixedDelayTask(this::run, delay);
    }

    /** 회사별 컨텍스트를 바인딩하고 실패한 회사만 건너뛴다. 기본 스키마 폴백은 없다. */
    public void run() {
        if (!enabled || compOids.isEmpty()) {
            return;
        }
        compOids.forEach(this::publish);
    }

    private void publish(String compOid) {
        CmRequestContext context = new CmRequestContext("cms-pub-event-" + UUID.randomUUID(), null, compOid, compOid);
        try {
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> cmsContentPubEventService.processDue(limit));
        } catch (RuntimeException exception) {
            log.warn("CMS 발행 회사 건너뜀: compOid={}", compOid, exception);
        }
    }
}
