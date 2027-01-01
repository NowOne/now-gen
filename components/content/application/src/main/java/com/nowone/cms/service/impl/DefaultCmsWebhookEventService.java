/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:59
 */

package com.nowone.cms.service.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.JobRetry;
import com.nowone.cm.service.JobRun;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.cmm.dto.CmsWebhookEvent;
import com.nowone.cms.persistence.CmsWebhookEventRepository;
import com.nowone.cms.persistence.CmsWebhookRepository;
import com.nowone.cms.service.CmsWebhookDeliverer;
import com.nowone.cms.service.CmsWebhookService;
import com.nowone.cms.service.util.CmsWebhookGuard;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsWebhookEventService")
public class DefaultCmsWebhookEventService
        extends AbstractCmService<CmsWebhookEvent.DTO, String, CmsWebhookEventRepository>
        implements CmsWebhookDelivery {

    private static final Logger log = LoggerFactory.getLogger(DefaultCmsWebhookEventService.class);
    private final CmsWebhookRepository cmsWebhookRepository;
    private final CmsWebhookService cmsWebhookService;
    private final ObjectProvider<CmsWebhookDeliverer> cmsWebhookDelivererProvider;
    private ObjectProvider<CmsWebhookDelivery> defaultCmsWebhookEventServiceProvider;

    protected final EventPublisher eventPublisher;

    /** 내부 저장 원문 조회와 선택적 전달 포트를 구성한다. */
    public DefaultCmsWebhookEventService(
            IdGenerator idGenerator,
            CmsWebhookEventRepository cmsWebhookEventRepository,
            CmsWebhookRepository cmsWebhookRepository,
            CmsWebhookService cmsWebhookService,
            ObjectProvider<CmsWebhookDeliverer> cmsWebhookDelivererProvider,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsWebhookEventRepository);

        this.cmsWebhookRepository = cmsWebhookRepository;
        this.cmsWebhookService = cmsWebhookService;
        this.cmsWebhookDelivererProvider = cmsWebhookDelivererProvider;
        this.eventPublisher = eventPublisher;
    }

    /** 순환 의존성을 만들지 않고 자기 트랜잭션 프록시를 지연 조회한다. */
    @Autowired
    void setSelfProvider(ObjectProvider<CmsWebhookDelivery> defaultCmsWebhookEventServiceProvider) {
        this.defaultCmsWebhookEventServiceProvider = defaultCmsWebhookEventServiceProvider;
    }

    /** 구독별 생성은 서비스 사전 검사만으로 멱등 방어한다. DB UNIQUE가 없어 동시 생성 경쟁은 남는다. */
    @Override
    @Transactional
    public CmsWebhookEvent.DTO enqueue(String eventType, String payload) {
        if (!CmsConst.WebhookEventType.isValid(eventType)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"eventType"});
        }
        CmsWebhookEvent.DTO first = null;
        for (CmsWebhook.DTO webhook : cmsWebhookService.listByEventType(eventType)) {
            if (hasActiveDuplicate(webhook.getOid(), eventType, payload)) {
                continue;
            }
            CmsWebhookEvent.DTO created = add(CmsWebhookEvent.DTO
                    .builder()
                    .webhookOid(webhook.getOid())
                    .eventType(eventType)
                    .payload(payload)
                    .status("PENDING")
                    .retryCount(0)
                    .scheduledTime(System.currentTimeMillis())
                    .itemStatus("ENABLED")
                    .build());
            if (first == null) {
                first = created;
            }
        }
        return first;
    }

    /** null payload도 정확히 일치시키며 compOid를 조회 필터로 사용하지 않는다. */
    private boolean hasActiveDuplicate(String webhookOid, String eventType, String payload) {
        return !list(SearchParam.builder()
                        .addColumn("webhookOid", webhookOid)
                        .addColumn("eventType", eventType)
                        .addColumn("payload", payload, payload == null ? OpType.NULL : OpType.EQUAL)
                        .addColumn("status", List.of("PENDING", "DELIVERING"), OpType.IN)
                        .addColumn("itemStatus", "ENABLED")
                        .limit(1)
                        .build())
                .isEmpty();
    }

    /** 기존 워커의 반환값은 실제 선점한 항목 수로 유지한다. */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int processDue(int limit) {
        JobRun run = processBatch(limit);
        if (run.status() != JobRun.Status.SUCCESS)
            log.warn(
                    "웹훅 회차 결과={} 성공={} 재예약={} 실패={} 선점오류={}",
                    run.status(),
                    run.succeeded(),
                    run.retrying(),
                    run.failed(),
                    run.claimErrors());
        return run.processed();
    }

    /** HTTP 중 DB 잠금을 잡지 않고 선점과 결과를 각각 별도 트랜잭션에 기록한다. */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public JobRun processBatch(int limit) {
        if (limit <= 0) return new JobRun(0, 0, 0, 0, 0);
        CmsWebhookDelivery self = defaultCmsWebhookEventServiceProvider.getObject();
        long now = System.currentTimeMillis();
        int recoveryErrors = 0;
        for (CmsWebhookEvent.DTO stale : list(SearchParam.builder()
                .addColumn("status", "DELIVERING")
                .addColumn("scheduledTime", now - CmsConst.WebhookRetry.STALE_THRESHOLD_MILLIS, OpType.LT)
                .limit(limit)
                .build())) {
            try {
                self.recoverStale(stale.getOid(), now);
            } catch (RuntimeException exception) {
                // 원문 예외에는 전달 정보가 섞일 수 있어 식별자만 기록한다.
                recoveryErrors++;
                log.warn("웹훅 고아 회수 실패: oid={}", stale.getOid());
            }
        }
        JobRun run = JobRun.process(dueCandidates(System.currentTimeMillis(), limit), candidate -> {
            CmsWebhookEvent.DTO event;
            try {
                event = self.claim(candidate.getOid());
            } catch (RuntimeException failure) {
                log.warn("웹훅 선점 실패: oid={}", candidate.getOid());
                return JobRun.Item.CLAIM_ERROR;
            }
            if (event == null) return JobRun.Item.SKIPPED;
            try {
                return deliverClaimed(self, event);
            } catch (RuntimeException failure) {
                // 결과 저장 중 장애가 발생하면 커밋 여부를 추측하지 않고 선점 만료 후 다시 확인한다.
                log.warn("웹훅 건별 처리 실패: oid={}", event.getOid());
                return JobRun.Item.FAILED;
            }
        });
        if (recoveryErrors == 0) return run;
        return new JobRun(
                run.succeeded(), run.retrying(), run.failed(), run.skipped(), run.claimErrors() + recoveryErrors);
    }

    /** NULL/기한 경과를 분리한 SearchParam 두 조회를 병합해 OR 없이 전역 처리 상한을 지킨다. */
    private List<CmsWebhookEvent.DTO> dueCandidates(long now, int limit) {
        Map<String, CmsWebhookEvent.DTO> candidates = new LinkedHashMap<>();
        for (OpType opType : List.of(OpType.NULL, OpType.LE)) {
            for (CmsWebhookEvent.DTO event : list(SearchParam.builder()
                    .addColumn("status", "PENDING")
                    .addColumn("scheduledTime", opType == OpType.NULL ? null : now, opType)
                    .addSort("scheduledTime", SortOrderType.ASC)
                    .addSort("oid", SortOrderType.ASC)
                    .limit(limit)
                    .build())) {
                candidates.put(event.getOid(), event);
            }
        }
        return candidates.values().stream()
                .sorted(Comparator.comparing(
                                CmsWebhookEvent.DTO::getScheduledTime, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(CmsWebhookEvent.DTO::getOid))
                .limit(limit)
                .toList();
    }

    /** 저장 원문은 서명 계산에만 사용하고 응답·로그·이벤트·예외 메시지에 노출하지 않는다. */
    private JobRun.Item deliverClaimed(CmsWebhookDelivery self, CmsWebhookEvent.DTO event) {
        // 조회 응답에서 secret을 제외하는 규칙(GLOSSARY §5.4.6)을 지키면서 서명을 계산하려면 저장 원문이 필요하다.
        // 전달 파이프라인은 내부 경로이므로 persistence SPI를 직접 읽되 그 값을 조회 응답·로그·이벤트·예외에 노출하지 않는다.
        CmsWebhook.DTO webhook = cmsWebhookRepository.get(event.getWebhookOid());
        if (webhook == null || !"ENABLED".equals(webhook.getItemStatus())) {
            return self.finish(event, new CmsWebhookDeliverer.Result(0, null, "웹훅이 없거나 비활성 상태입니다"), false);
        }
        if (event.getPayload() == null || event.getPayload().isBlank()) {
            return self.finish(event, new CmsWebhookDeliverer.Result(0, null, "payload가 없습니다"), false);
        }
        if (!mayDeliver(event.getPayload())) {
            return self.finish(event, new CmsWebhookDeliverer.Result(0, null, "제한된 웹훅 필드"), false);
        }
        CmsWebhookDeliverer cmsWebhookDeliverer = cmsWebhookDelivererProvider.getIfAvailable();
        if (cmsWebhookDeliverer == null) {
            return self.finish(event, new CmsWebhookDeliverer.Result(0, null, "웹훅 전달 포트가 없습니다"), false);
        }
        Map<String, String> headers = new LinkedHashMap<>(CmsWebhookGuard.buildHeaders(
                webhook.getWebhookSecret(),
                Long.toString(System.currentTimeMillis()),
                event.getOid(),
                event.getPayload()));
        headers.put("Content-Type", "application/json");
        CmsWebhookDeliverer.Result result;
        try {
            result = cmsWebhookDeliverer.deliver(new CmsWebhookDeliverer.Request(
                    webhook.getWebhookUrl(),
                    event.getPayload(),
                    Map.copyOf(headers),
                    CmsWebhookGuard.normalizeTimeoutMs(webhook.getTimeoutMs())));
            if (result == null) {
                result = new CmsWebhookDeliverer.Result(0, null, "전달 결과가 없습니다");
            }
        } catch (RuntimeException exception) {
            // 클라이언트 예외 원문은 URL/인증 정보를 포함할 수 있으므로 저장하거나 로그에 남기지 않는다.
            result = new CmsWebhookDeliverer.Result(0, null, "웹훅 전송 중 예외 발생");
        }
        if (result.statusCode() >= 200 && result.statusCode() < 300 && result.errorMessage() == null) {
            return self.finish(event, result, false);
        } else {
            String error = result.errorMessage() == null ? "HTTP 전달 실패" : result.errorMessage();
            if (webhook.getWebhookSecret() != null
                    && !webhook.getWebhookSecret().isEmpty()) {
                error = error.replace(webhook.getWebhookSecret(), "[제외]");
            }
            return self.finish(event, new CmsWebhookDeliverer.Result(result.statusCode(), result.body(), error), true);
        }
    }

    /** 선점 시 예약 시각을 갱신하여 오래 대기한 정상 전달을 고아로 오인하지 않게 한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsWebhookEvent.DTO claim(String oid) {
        CmsWebhookEvent.DTO event = repository.findByOidForUpdate(oid);
        if (event == null || !"PENDING".equals(event.getStatus())) {
            return null;
        }
        long now = System.currentTimeMillis();
        // 이전 후보 스냅샷을 읽은 워커가 이미 재예약된 미래 이벤트를 즉시 재전달하지 못하게 한다.
        if (event.getScheduledTime() != null && event.getScheduledTime() > now) {
            return null;
        }
        CmsWebhookGuard.validateTransition(event.getStatus(), "DELIVERING");
        return repository.edit(
                event.toBuilder().status("DELIVERING").scheduledTime(now).build());
    }

    /** 완료 결과는 기존 EDIT 이벤트를 발행하지 않고 행에만 기록한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsWebhookEvent.DTO completeSuccess(String oid, int statusCode, String responseBody) {
        return success(locked(oid), statusCode, responseBody);
    }

    private CmsWebhookEvent.DTO success(CmsWebhookEvent.DTO event, int statusCode, String responseBody) {
        CmsWebhookGuard.validateTransition(event.getStatus(), "SUCCESS");
        return repository.edit(event.toBuilder()
                .status("SUCCESS")
                .responseStatusCode(statusCode)
                .responseBody(CmsWebhookGuard.truncateResponseBody(responseBody))
                .errorMessage(null)
                .deliveredTime(System.currentTimeMillis())
                .build());
    }

    /** 실패 시 성공 시각은 건드리지 않고 최신 시도 결과를 덮어쓴다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsWebhookEvent.DTO completeFailure(String oid, int statusCode, String responseBody, String errorMessage) {
        return failure(locked(oid), statusCode, responseBody, errorMessage);
    }

    private CmsWebhookEvent.DTO failure(
            CmsWebhookEvent.DTO event, int statusCode, String responseBody, String errorMessage) {
        CmsWebhookGuard.validateTransition(event.getStatus(), "FAILED");
        return repository.edit(event.toBuilder()
                .status("FAILED")
                .responseStatusCode(statusCode)
                .responseBody(CmsWebhookGuard.truncateResponseBody(responseBody))
                .errorMessage(
                        errorMessage == null || errorMessage.length() <= 1000
                                ? errorMessage
                                : errorMessage.substring(0, 1000))
                .build());
    }

    /** 수동 재시도에서는 이력을 보존한다. 최신 결과 덮어쓰기는 다음 시도의 완료 시점에만 수행한다(§5.4.3). */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsWebhookEvent.DTO retry(String oid) {
        return reserve(locked(oid), System.currentTimeMillis());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public JobRun.Item finish(CmsWebhookEvent.DTO claim, CmsWebhookDeliverer.Result result, boolean retryable) {
        CmsWebhookEvent.DTO current = locked(claim.getOid());
        // 선점 시각이 같아도 회수 후 재시도 번호가 다르면 이전 워커의 응답이다.
        if (!"DELIVERING".equals(current.getStatus())
                || retries(current) != retries(claim)
                || !Objects.equals(current.getScheduledTime(), claim.getScheduledTime())) return JobRun.Item.SKIPPED;
        if (result.statusCode() >= 200 && result.statusCode() < 300 && result.errorMessage() == null) {
            success(current, result.statusCode(), result.body());
            return JobRun.Item.SUCCESS;
        }
        CmsWebhookEvent.DTO failed = failure(current, result.statusCode(), result.body(), result.errorMessage());
        return retryable
                        && "PENDING"
                                .equals(automaticRetry(failed, System.currentTimeMillis())
                                        .getStatus())
                ? JobRun.Item.RETRY
                : JobRun.Item.FAILED;
    }

    /** 선점 회수와 다음 예약 사이에 프로세스가 중단돼도 두 변경이 함께 커밋되거나 함께 취소된다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsWebhookEvent.DTO recoverStale(String oid, long now) {
        CmsWebhookEvent.DTO event = locked(oid);
        if (!"DELIVERING".equals(event.getStatus())
                || event.getScheduledTime() == null
                || event.getScheduledTime() >= now - CmsConst.WebhookRetry.STALE_THRESHOLD_MILLIS) return null;
        return automaticRetry(failure(event, 0, null, "고아 DELIVERING 회수"), now);
    }

    private CmsWebhookEvent.DTO automaticRetry(CmsWebhookEvent.DTO failed, long now) {
        CmsWebhook.DTO hook = cmsWebhookRepository.get(failed.getWebhookOid());
        if (hook == null || !"ENABLED".equals(hook.getItemStatus())) return failed;
        JobRetry retry = CmsConst.WebhookRetry.schedule(CmsWebhookGuard.normalizeRetryCount(hook.getRetryCount()));
        long delay = retry.nextDelay(retries(failed));
        return delay == 0 ? failed : reserve(failed, now + delay);
    }

    /** 모든 재예약은 허용된 FAILED→PENDING 전이를 사용하며 직전 결과를 유지한다. */
    private CmsWebhookEvent.DTO reserve(CmsWebhookEvent.DTO event, long scheduledTime) {
        CmsWebhookGuard.validateTransition(event.getStatus(), "PENDING");
        return repository.edit(event.toBuilder()
                .status("PENDING")
                .retryCount(retries(event) + 1)
                .scheduledTime(scheduledTime)
                .build());
    }

    /** 미지정 횟수는 최초 시도인 0으로 해석한다. */
    private int retries(CmsWebhookEvent.DTO event) {
        return event.getRetryCount() == null ? 0 : event.getRetryCount();
    }

    /** 상태 변경은 동일 행 잠금을 획득한 뒤 존재 여부를 검사한다. */
    private CmsWebhookEvent.DTO locked(String oid) {
        CmsWebhookEvent.DTO event = repository.findByOidForUpdate(oid);
        if (event == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        return event;
    }

    /** webhook 기준 조회에 회사 조건을 추가하지 않는다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsWebhookEvent.DTO> listByWebhook(String webhookOid) {
        return list(SearchParam.builder().addColumn("webhookOid", webhookOid).build());
    }

    /** 생성 기본 ADD 이벤트 패턴을 유지한다. */
    @Override
    @Transactional
    public CmsWebhookEvent.DTO add(CmsWebhookEvent.DTO dto) {
        if (!mayDeliver(dto.getPayload())) throw new CmException(CmErrorCode.ACCESS_DENIED);

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CmsWebhookEvent.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsWebhookEvent.Event(CmsWebhookEvent.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    /** 일반 CRUD 수정의 기존 이벤트 패턴을 유지한다. */
    @Override
    @Transactional
    public CmsWebhookEvent.DTO edit(CmsWebhookEvent.DTO dto) {
        if (!mayDeliver(dto.getPayload())) throw new CmException(CmErrorCode.ACCESS_DENIED);
        CmsWebhookEvent.DTO preDTO = get(dto.getOid());

        // 기존 CRUD 경로로도 상태 전이 맵을 우회하여 PENDING→SUCCESS 등을 저장할 수 없게 한다.
        if (preDTO != null && dto.getStatus() != null && !dto.getStatus().equals(preDTO.getStatus())) {
            CmsWebhookGuard.validateTransition(preDTO.getStatus(), dto.getStatus());
        }

        CmsWebhookEvent.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsWebhookEvent.Event(CmsWebhookEvent.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    /** 일반 CRUD 삭제의 기존 이벤트 패턴을 유지한다. */
    @Override
    @Transactional
    public CmsWebhookEvent.DTO remove(CmsWebhookEvent.DTO dto) {
        CmsWebhookEvent.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CmsWebhookEvent.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsWebhookEvent.Event(CmsWebhookEvent.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    /** 기존 구독이 직접 작성한 본문의 바이트와 서명은 유지하되 제한된 필드가 있으면 전체 전달을 거절한다. */
    private boolean mayDeliver(String body) {
        if (body == null || body.isBlank()) return true;
        try {
            return safeObject(JsonParser.parseString(body));
        } catch (JsonParseException invalid) {
            return false;
        }
    }

    private boolean safeObject(JsonElement value) {
        if (value.isJsonObject()) {
            for (var field : value.getAsJsonObject().entrySet()) {
                if (FieldGrade.of(field.getKey()).protectedStorage() || !safeObject(field.getValue())) return false;
            }
        } else if (value.isJsonArray()) {
            for (JsonElement item : value.getAsJsonArray()) if (!safeObject(item)) return false;
        }
        return true;
    }
}
