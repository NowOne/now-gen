package com.nowone.share.persistence.jpa;

import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.cmm.dto.ShareConfig;
import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.Locale;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class EventSerializationCostMeasurementTest {
    private static final int WARMUP = 10_000;
    private static final int ITERATIONS = 10_000;

    // 워밍업·측정 양쪽에서 동일하게 결과를 외부로 노출해 미사용 객체 제거를 피한다.
    private static volatile Object sink;

    @Test
    void measuresEventCreationAndDtoSerialization() {
        ShareConfig.DTO dto = ShareConfig.DTO
                .builder()
                .oid("sample-oid")
                .configId("sample-id")
                .configTitle("테스트 설정")
                .configValue("sample-value")
                .build();
        ThreadMXBean allocationBean = ManagementFactory.getThreadMXBean() instanceof ThreadMXBean bean
                        && bean.isThreadAllocatedMemorySupported()
                        && bean.isThreadAllocatedMemoryEnabled()
                ? bean
                : null;
        // 동일하게 메타데이터가 비어 있는 ADD 이벤트를 만들고, JSON은 미리 준비한 DTO만 직렬화한다.
        measure(
                "event-builder",
                () -> ShareConfig.Event.builder().eventType("ADD").dto(dto).build(),
                allocationBean);
        measure("event-constructor", () -> new ShareConfig.Event("ADD", dto), allocationBean);
        measure("dto-json", () -> JsonUtil.objectToString(dto), allocationBean);
        sink = null;
    }

    private static void measure(String label, Supplier<?> operation, ThreadMXBean allocationBean) {
        for (int index = 0; index < WARMUP; index++) {
            sink = operation.get();
        }
        long allocatedBefore = allocatedBytes(allocationBean);
        long started = System.nanoTime();
        for (int index = 0; index < ITERATIONS; index++) {
            sink = operation.get();
        }
        long duration = System.nanoTime() - started;
        long allocatedAfter = allocatedBytes(allocationBean);
        String bytesPerOperation = allocatedBefore < 0 || allocatedAfter < 0
                ? "N/A"
                : String.format(Locale.ROOT, "%.2f", (allocatedAfter - allocatedBefore) / (double) ITERATIONS);
        System.out.printf(
                Locale.ROOT,
                "cost %s warmup=%d iterations=%d ns/op=%.2f bytes/op=%s%n",
                label,
                WARMUP,
                ITERATIONS,
                duration / (double) ITERATIONS,
                bytesPerOperation);
    }

    private static long allocatedBytes(ThreadMXBean allocationBean) {
        return allocationBean == null
                ? -1
                : allocationBean.getThreadAllocatedBytes(Thread.currentThread().threadId());
    }
}
