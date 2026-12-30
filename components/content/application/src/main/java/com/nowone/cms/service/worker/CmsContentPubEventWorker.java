package com.nowone.cms.service.worker;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cms.service.CmsContentPubEventService;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 명시된 회사의 스키마 컨텍스트에서 발행 업무 계약만 호출하는 기본 비활성 트리거. */
@Component
public class CmsContentPubEventWorker {
    private static final Logger log = LoggerFactory.getLogger(CmsContentPubEventWorker.class);

    private final CmsContentPubEventService cmsContentPubEventService;
    private final List<String> compOids;
    private final int limit;

    @Value("${now.cms.pub-event.worker.enabled:false}")
    private boolean enabled;

    /** 허용 회사 목록만 구성하며 빈 목록은 전체 스키마 순회로 해석하지 않는다. */
    public CmsContentPubEventWorker(
            CmsContentPubEventService cmsContentPubEventService,
            @Value("${now.cms.pub-event.worker.comp-oids:}") String compOids,
            @Value("${now.cms.pub-event.worker.limit:100}") int limit) {
        this.cmsContentPubEventService = cmsContentPubEventService;
        this.compOids = Arrays.stream(compOids.split(","))
                .map(String::trim)
                .filter(compOid -> !compOid.isEmpty())
                .distinct()
                .toList();
        this.limit = limit;
    }

    /** 회사별 컨텍스트를 바인딩하고 실패한 회사만 건너뛴다. 기본 스키마 폴백은 없다. */
    @Scheduled(fixedDelayString = "${now.cms.pub-event.worker.fixed-delay:60000}")
    public void run() {
        if (!enabled || compOids.isEmpty()) {
            return;
        }
        for (String compOid : compOids) {
            CmRequestContext context =
                    new CmRequestContext("cms-pub-event-" + UUID.randomUUID(), null, compOid, compOid);
            try {
                ScopedValue.where(CmScopedHelper.CTX, context).run(() -> cmsContentPubEventService.processDue(limit));
            } catch (RuntimeException exception) {
                log.warn("CMS 발행 회사 건너뜀: compOid={}", compOid, exception);
            }
        }
    }
}
