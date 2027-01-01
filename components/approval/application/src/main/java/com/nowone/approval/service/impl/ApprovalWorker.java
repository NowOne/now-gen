package com.nowone.approval.service.impl;

import com.nowone.approval.inter.ApprovalJobs;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cm.service.NoticeCenter;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Component;

/** 서버 설정의 회사와 스키마만 사용한다. 관리자 예약과 기본 트리거는 동시에 실행하지 않는다. */
@Component
public class ApprovalWorker implements SchedulingConfigurer {
    private final ApprovalJobs approvalJobs;
    private final Optional<NoticeCenter> noticeCenter;
    private final Map<String, String> tenants = new LinkedHashMap<>();
    private final int limit;
    private final Duration delay;
    private final boolean delegated;

    public ApprovalWorker(
            ApprovalJobs approvalJobs,
            Optional<NoticeCenter> noticeCenter,
            Optional<JobScheduler.Managed> managed,
            @Value("${now.approval.worker.enabled:false}") boolean enabled,
            @Value("${now.approval.worker.tenants:}") String mapping,
            @Value("${now.approval.worker.limit:100}") int limit,
            @Value("${now.approval.worker.delay-ms:60000}") long delayMillis,
            @Value("${now.approval.worker.managed:false}") boolean delegate) {
        this.approvalJobs = approvalJobs;
        this.noticeCenter = noticeCenter;
        this.limit = limit;
        this.delay = Duration.ofMillis(delayMillis);
        this.delegated = delegate;
        if (!enabled) return;
        if (limit < 1 || limit > 500 || delayMillis < 1000 || delayMillis > 86400000)
            throw new IllegalArgumentException("결재 작업 처리량과 주기를 확인하세요.");
        Set<String> schemas = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String pair : mapping.split(",", -1)) {
            String[] parts = pair.trim().split("=", -1);
            if (parts.length != 2
                    || !parts[0].matches("[a-zA-Z0-9_.-]{1,50}")
                    || !parts[1].matches("[a-zA-Z0-9_-]{1,80}")
                    || CmConst.Tenant.isNoSchema(parts[1])
                    || !schemas.add(parts[1])
                    || tenants.putIfAbsent(parts[0], parts[1]) != null)
                throw new IllegalArgumentException("회사별 결재 스키마를 중복 없이 지정하세요.");
        }
        if (delegate
                && (tenants.size() != 1
                        || managed.isEmpty()
                        || !managed.get()
                                .register(
                                        new JobScheduler.Definition(
                                                "approval.process", JobScheduler.Kind.WORKFLOW, Map.of("limit", limit)),
                                        (company, args) -> process(company, args.get("limit")))))
            throw new IllegalStateException("관리자 예약을 사용하려면 회사 한 곳과 예약 관리자를 설정하세요.");
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar registrar) {
        if (!tenants.isEmpty() && !delegated) registrar.addFixedDelayTask(this::run, delay);
    }

    void run() {
        if (delegated) return;
        for (String company : tenants.keySet()) {
            try {
                process(company, limit);
            } catch (RuntimeException failure) {
                System.getLogger(ApprovalWorker.class.getName())
                        .log(
                                System.Logger.Level.WARNING,
                                "결재 작업 실패 회사 {0}, 오류 유형 {1}",
                                company,
                                failure.getClass().getSimpleName());
            }
        }
    }

    private void process(String company, int size) {
        String schema = tenants.get(company);
        if (schema == null || size < 1 || size > limit) throw new IllegalArgumentException("결재 작업의 회사 또는 처리량을 확인하세요.");
        CmRequestContext context = new CmRequestContext("approval-" + UUID.randomUUID(), null, company, schema);
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            RuntimeException jobFailure = null;
            try {
                approvalJobs.run(size);
            } catch (RuntimeException failure) {
                jobFailure = failure;
            }
            if (noticeCenter.isPresent()) {
                try {
                    // 결재 조회가 회사 검증 단계에서 실패했을 수도 있다.
                    if (jobFailure != null) approvalJobs.verifyScope();
                    noticeCenter.get().deliverDue(company, System.currentTimeMillis(), size);
                } catch (RuntimeException deliveryFailure) {
                    if (jobFailure == null) throw deliveryFailure;
                    if (jobFailure != deliveryFailure) jobFailure.addSuppressed(deliveryFailure);
                }
            }
            if (jobFailure != null) throw jobFailure;
        });
    }
}
