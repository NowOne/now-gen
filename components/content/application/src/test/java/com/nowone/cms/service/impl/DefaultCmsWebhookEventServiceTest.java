package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.JobRun;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.cmm.util.CmsWebhookSignature;
import com.nowone.cms.persistence.CmsWebhookEventRepository;
import com.nowone.cms.persistence.CmsWebhookRepository;
import com.nowone.cms.service.CmsWebhookDeliverer;
import com.nowone.cms.service.CmsWebhookService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

/** 외부 HTTP 없이 저장 모형 위에서 이벤트별 상태 전이와 전달 계약을 검증한다. */
class DefaultCmsWebhookEventServiceTest {
    private final Map<String, CmsWebhookEvent.DTO> rows = new LinkedHashMap<>();
    private final List<String> transitions = new ArrayList<>();
    private CmsWebhookEventRepository cmsWebhookEventRepository;
    private CmsWebhookRepository cmsWebhookRepository;
    private CmsWebhookService cmsWebhookService;
    private CmsWebhookDeliverer cmsWebhookDeliverer;
    private ObjectProvider<CmsWebhookDeliverer> cmsWebhookDelivererProvider;
    private DefaultCmsWebhookEventService service;

    /** 모형 저장소는 SearchParam 조건을 실제로 평가하여 멱등/예약 필터를 검증한다. */
    @BeforeEach
    @SuppressWarnings("unchecked")
    void 준비한다() {
        cmsWebhookEventRepository = mock(CmsWebhookEventRepository.class);
        cmsWebhookRepository = mock(CmsWebhookRepository.class);
        cmsWebhookService = mock(CmsWebhookService.class);
        cmsWebhookDeliverer = mock(CmsWebhookDeliverer.class);
        cmsWebhookDelivererProvider = mock(ObjectProvider.class);
        when(cmsWebhookDelivererProvider.getIfAvailable()).thenReturn(cmsWebhookDeliverer);
        service = new DefaultCmsWebhookEventService(
                () -> UUID.randomUUID().toString(),
                cmsWebhookEventRepository,
                cmsWebhookRepository,
                cmsWebhookService,
                cmsWebhookDelivererProvider,
                mock(EventPublisher.class));
        ObjectProvider<CmsWebhookDelivery> self = mock(ObjectProvider.class);
        when(self.getObject()).thenReturn(service);
        service.setSelfProvider(self);
        when(cmsWebhookEventRepository.get(anyString())).thenAnswer(call -> rows.get(call.getArgument(0)));
        when(cmsWebhookEventRepository.findByOidForUpdate(anyString()))
                .thenAnswer(call -> rows.get(call.getArgument(0)));
        when(cmsWebhookEventRepository.add(any())).thenAnswer(call -> save(call.getArgument(0)));
        when(cmsWebhookEventRepository.edit(any())).thenAnswer(call -> save(call.getArgument(0)));
        when(cmsWebhookEventRepository.list(any())).thenAnswer(call -> {
            SearchParam searchParam = call.getArgument(0);
            return rows.values().stream()
                    .filter(row -> searchParam.getColumnList().stream().allMatch(column -> matches(row, column)))
                    .toList();
        });
        when(cmsWebhookService.listByEventType(anyString())).thenReturn(List.of(webhook()));
        when(cmsWebhookRepository.get("hook")).thenReturn(webhook());
        when(cmsWebhookDeliverer.deliver(any())).thenReturn(new CmsWebhookDeliverer.Result(204, null, null));
    }

    @Test
    void checksBothActiveStatesInOneBoundedQuery() {
        enqueue("{}");
        var query = ArgumentCaptor.forClass(SearchParam.class);
        verify(cmsWebhookEventRepository).list(query.capture());
        assertEquals(1, query.getValue().getLimit());
    }

    /** PENDING과 DELIVERING 모두 중복을 막으며 최종 성공 뒤에는 새 이벤트를 허용한다. */
    @Test
    void 동일_조합은_활성_전달_중에만_멱등이다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        assertNull(enqueue("{}"));
        service.claim(event.getOid());
        assertNull(enqueue("{}"));
        service.completeSuccess(event.getOid(), 200, "ok");
        assertNotNull(enqueue("{}"));
        assertEquals(2, rows.size());
    }

    /** 타입 오류와 빈 구독은 저장을 수행하지 않는다. */
    @Test
    void 잘못된_타입과_구독_없음을_처리한다() {
        assertThrows(CmException.class, () -> service.enqueue("UNKNOWN", "{}"));
        when(cmsWebhookService.listByEventType(anyString())).thenReturn(List.of());
        assertNull(enqueue("{}"));
        assertTrue(rows.isEmpty());
    }

    /** 이미 선점한 행을 재선점하지 않고 PENDING에서 완료를 직행하지 않는다. */
    @Test
    void 선점은_한번만_가능하고_건너뛰기_전이는_거부한다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        assertThrows(CmException.class, () -> service.completeSuccess(event.getOid(), 200, "ok"));
        assertThrows(
                CmException.class,
                () -> service.edit(event.toBuilder().status("SUCCESS").build()));
        assertEquals("DELIVERING", service.claim(event.getOid()).getStatus());
        assertNull(service.claim(event.getOid()));
    }

    /** 저장 원문의 secret으로 서명하며 payload·timeout·식별 헤더를 그대로 전달한다. */
    @Test
    void 성공_전달은_서명과_성공시각을_기록한다() {
        CmsWebhookEvent.DTO event = enqueue("{ \"a\": 1 }");
        assertEquals(1, service.processDue(1));
        CmsWebhookEvent.DTO result = rows.get(event.getOid());
        assertEquals("SUCCESS", result.getStatus());
        assertNotNull(result.getDeliveredTime());
        ArgumentCaptor<CmsWebhookDeliverer.Request> captor = ArgumentCaptor.forClass(CmsWebhookDeliverer.Request.class);
        verify(cmsWebhookDeliverer).deliver(captor.capture());
        CmsWebhookDeliverer.Request request = captor.getValue();
        assertEquals(event.getPayload(), request.body());
        assertEquals(12345, request.timeoutMs());
        assertEquals("application/json", request.headers().get("Content-Type"));
        assertEquals(event.getOid(), request.headers().get("Idempotency-Key"));
        assertTrue(CmsWebhookSignature.verify(
                "private-secret",
                request.headers().get("X-Cms-Timestamp"),
                request.body(),
                request.headers().get("X-Cms-Signature")));
    }

    /** 5xx는 FAILED 저장을 반드시 거친 뒤 n=1의 백오프로 예약하며 응답은 8192자로 자른다. */
    @Test
    void 실패는_이력을_남기고_백오프로_재예약한다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        when(cmsWebhookDeliverer.deliver(any()))
                .thenReturn(new CmsWebhookDeliverer.Result(503, "x".repeat(9000), null));
        long before = System.currentTimeMillis();
        assertEquals(1, service.processDue(10));
        CmsWebhookEvent.DTO result = rows.get(event.getOid());
        assertEquals("PENDING", result.getStatus());
        assertEquals(1, result.getRetryCount());
        assertEquals(503, result.getResponseStatusCode());
        assertEquals(8192, result.getResponseBody().length());
        assertTrue(result.getScheduledTime() >= before + CmsConst.WebhookRetry.delayMillis(1));
        assertEquals(List.of("PENDING", "DELIVERING", "FAILED", "PENDING"), transitions);
        assertEquals(0, service.processDue(10), "미래 예약은 즉시 처리하면 안 된다");
        assertNull(result.getDeliveredTime());
    }

    /** 한도 도달 시 자동 예약을 멈추며 수동 retry는 최신 실패 이력을 보존한다. */
    @Test
    void 횟수_초과와_수동_retry를_처리한다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        rows.put(event.getOid(), event.toBuilder().retryCount(3).build());
        when(cmsWebhookDeliverer.deliver(any())).thenReturn(new CmsWebhookDeliverer.Result(500, "failure", "error"));
        service.processDue(1);
        assertEquals("FAILED", rows.get(event.getOid()).getStatus());
        CmsWebhookEvent.DTO retried = service.retry(event.getOid());
        assertEquals("PENDING", retried.getStatus());
        assertEquals(4, retried.getRetryCount());
        assertEquals("failure", retried.getResponseBody());
        assertEquals("error", retried.getErrorMessage());
        assertThrows(CmException.class, () -> service.retry(event.getOid()));
    }

    /** 선택 포트 부재는 조용한 성공이나 자동 무한 예약이 아닌 명시적 실패다. */
    @Test
    void 포트_부재는_FAILED다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        when(cmsWebhookDelivererProvider.getIfAvailable()).thenReturn(null);
        service.processDue(1);
        assertEquals("FAILED", rows.get(event.getOid()).getStatus());
        verifyNoInteractions(cmsWebhookDeliverer);
    }

    /** 비활성 endpoint는 전달하지 않고 실패 사유를 보존한다. */
    @Test
    void 비활성_웹훅은_FAILED다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        when(cmsWebhookRepository.get("hook"))
                .thenReturn(webhook().toBuilder().itemStatus("DISABLED").build());
        service.processDue(1);
        assertEquals("FAILED", rows.get(event.getOid()).getStatus());
        verifyNoInteractions(cmsWebhookDeliverer);
    }

    /** 삭제된 endpoint 참조도 조용히 버리지 않는다. */
    @Test
    void 없는_웹훅은_FAILED다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        when(cmsWebhookRepository.get("hook")).thenReturn(null);
        service.processDue(1);
        assertEquals("FAILED", rows.get(event.getOid()).getStatus());
    }

    /** null payload는 멱등 검사에서 IS NULL로 비교하며 전달 단계에서 실패한다. */
    @Test
    void payload_없음은_FAILED다() {
        CmsWebhookEvent.DTO event = enqueue(null);
        assertNull(enqueue(null));
        service.processDue(1);
        assertEquals("FAILED", rows.get(event.getOid()).getStatus());
        verifyNoInteractions(cmsWebhookDeliverer);
    }

    /** 첫 건의 전송 예외가 다음 건의 정상 완료를 막지 않는다. 예외 원문은 저장하지 않는다. */
    @Test
    void 건별_예외는_격리한다() {
        enqueue("first");
        enqueue("second");
        when(cmsWebhookDeliverer.deliver(any()))
                .thenThrow(new IllegalStateException("private-secret"))
                .thenReturn(new CmsWebhookDeliverer.Result(200, "ok", null));
        assertEquals(2, service.processDue(2));
        assertEquals(
                1,
                rows.values().stream()
                        .filter(row -> "SUCCESS".equals(row.getStatus()))
                        .count());
        assertTrue(rows.values().stream()
                .noneMatch(row ->
                        row.getErrorMessage() != null && row.getErrorMessage().contains("private-secret")));
    }

    /** 임계 이전 DELIVERING만 FAILED를 거쳐 회수되며 최신 실패 정보가 남는다. */
    @Test
    void 고아_DELIVERING을_회수한다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        rows.put(
                event.getOid(),
                event.toBuilder()
                        .status("DELIVERING")
                        .scheduledTime(System.currentTimeMillis() - CmsConst.WebhookRetry.STALE_THRESHOLD_MILLIS - 1000)
                        .build());
        long now = System.currentTimeMillis();
        service.recoverStale(event.getOid(), now);
        assertEquals(
                now + CmsConst.WebhookRetry.delayMillis(1),
                rows.get(event.getOid()).getScheduledTime());
        assertEquals(1, rows.get(event.getOid()).getRetryCount());
        assertEquals("PENDING", rows.get(event.getOid()).getStatus());
        assertEquals("고아 DELIVERING 회수", rows.get(event.getOid()).getErrorMessage());
        assertEquals(List.of("PENDING", "FAILED", "PENDING"), transitions);
    }

    /** 아직 살아 있는 전달과 미래 예약은 다른 워커가 훔치지 못한다. */
    @Test
    void 정상_전달과_미래예약은_회수하지_않는다() {
        CmsWebhookEvent.DTO event = enqueue("{}");
        service.claim(event.getOid());
        service.recoverStale(event.getOid(), System.currentTimeMillis());
        assertEquals("DELIVERING", rows.get(event.getOid()).getStatus());
        rows.put(
                event.getOid(),
                event.toBuilder()
                        .scheduledTime(System.currentTimeMillis() + 60000)
                        .build());
        assertNull(service.claim(event.getOid()));
    }

    /** 선점 중 저장소 오류는 경합에 따른 정상 제외와 구분하며 후속 성공은 유지한다. */
    @Test
    void failedClaimIsNotSuccess() {
        CmsWebhookEvent.DTO unreachable = enqueue("first");
        CmsWebhookEvent.DTO good = enqueue("second");
        doThrow(new IllegalStateException("일시적 저장소 장애"))
                .when(cmsWebhookEventRepository)
                .findByOidForUpdate(unreachable.getOid());
        JobRun run = service.processBatch(10);
        assertEquals(JobRun.Status.PARTIAL, run.status());
        assertEquals(1, run.processed());
        assertEquals(0, run.skipped());
        assertEquals(1, run.claimErrors());
        assertEquals("PENDING", rows.get(unreachable.getOid()).getStatus());
        assertEquals("SUCCESS", rows.get(good.getOid()).getStatus());
        assertEquals(JobRun.Status.FAILED, service.processBatch(10).status());
    }

    /** 처리 상한과 webhook 조건 조회를 검증한다. 회사 속성은 조회 격리 조건이 아니다. */
    @Test
    void 처리상한과_webhook_목록을_지킨다() {
        enqueue("one");
        enqueue("two");
        assertEquals(0, service.processDue(0));
        assertEquals(1, service.processDue(1));
        assertEquals(2, service.listByWebhook("hook").size());
        assertTrue(service.listByWebhook("other").isEmpty());
    }

    /** 저장 상태 순서를 남겨 금지된 직접 전이가 없는지 관찰한다. */
    private CmsWebhookEvent.DTO save(CmsWebhookEvent.DTO event) {
        rows.put(event.getOid(), event);
        transitions.add(event.getStatus());
        return event;
    }

    /** 테스트 기본 endpoint는 공개 서비스 응답과 달리 원문 secret을 보유한다. */
    private CmsWebhook.DTO webhook() {
        return CmsWebhook.DTO
                .builder()
                .oid("hook")
                .compOid("other-company")
                .webhookUrl("https://example.com/hook")
                .webhookSecret("private-secret")
                .itemStatus("ENABLED")
                .retryCount(3)
                .timeoutMs(12345)
                .build();
    }

    /** 저장 회사와 endpoint 회사가 달라도 단일 스키마 내부의 정상 업무 참조다. */
    private CmsWebhookEvent.DTO enqueue(String payload) {
        return service.enqueue("CONTENT_PUBLISHED", payload);
    }

    /** 테스트에서 사용한 조회 조건만 엄격히 평가하며 지원하지 않는 조건은 즉시 실패시킨다. */
    private boolean matches(CmsWebhookEvent.DTO row, SearchColumn column) {
        Object value = switch (column.getColumn()) {
            case "webhookOid" -> row.getWebhookOid();
            case "eventType" -> row.getEventType();
            case "payload" -> row.getPayload();
            case "status" -> row.getStatus();
            case "itemStatus" -> row.getItemStatus();
            case "scheduledTime" -> row.getScheduledTime();
            default -> throw new AssertionError(column.getColumn());
        };
        return switch (column.getOpType()) {
            case IN -> ((List<?>) column.getKeyword()).contains(value);
            case EQUAL -> Objects.equals(value, column.getKeyword());
            case NULL -> value == null;
            case LT -> value != null && ((Number) value).longValue() < ((Number) column.getKeyword()).longValue();
            case LE -> value != null && ((Number) value).longValue() <= ((Number) column.getKeyword()).longValue();
            default -> throw new AssertionError(column.getOpType());
        };
    }
}
