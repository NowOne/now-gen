package com.nowone.notice.service;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.NoticeCenter;
import java.util.Map;
import java.util.UUID;

/** 서버에서 등록한 회사와 스키마만 처리한다. 회사별 오류가 다음 회사 처리를 막지 않는다. */
public final class NoticeWorker implements Runnable {
    private final NoticeCenter noticeCenter;
    private final Map<String, String> tenants;
    private final int limit;

    public NoticeWorker(NoticeCenter noticeCenter, Map<String, String> tenants, int limit) {
        if (tenants == null || tenants.isEmpty() || limit < 1 || limit > 500)
            throw new IllegalArgumentException("알림 작업 회사와 처리량을 확인하세요.");
        tenants.forEach((company, schema) -> {
            if (!company.matches("[a-zA-Z0-9_.-]{1,50}") || !schema.matches("[a-zA-Z0-9_-]{1,80}"))
                throw new IllegalArgumentException("알림 회사와 스키마를 확인하세요.");
        });
        this.tenants = Map.copyOf(tenants);
        this.noticeCenter = noticeCenter;
        this.limit = limit;
    }

    @Override
    public void run() {
        tenants.forEach((company, schema) -> {
            CmRequestContext context = new CmRequestContext("notice-" + UUID.randomUUID(), null, company, schema);
            try {
                ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
                    long now = System.currentTimeMillis();
                    noticeCenter.deliverDue(company, now, limit);
                    noticeCenter.reportOverdue(company, now, limit);
                });
            } catch (RuntimeException failure) {
                System.getLogger(NoticeWorker.class.getName())
                        .log(
                                System.Logger.Level.WARNING,
                                "알림 작업 실패 회사 {0}, 오류 유형 {1}",
                                company,
                                failure.getClass().getSimpleName());
            }
        });
    }
}
