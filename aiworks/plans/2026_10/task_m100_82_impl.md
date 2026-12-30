# CMS 웹훅 endpoint·전달 워커 구현 계획서

- GitHub 이슈: [#82](https://github.com/NowOne/now-msa/issues/82)
- 브랜치: `local/task82`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_82.md` (승인 완료)
- 단계 수: 5단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | 계약·상수 및 persistence 기반 | `CmsConst.Webhook`/`WebhookEventStatus`/`WebhookEventType`/`WebhookRetry`, `CmsWebhookSignature`, SPI/Entity/Repository/Adapter |
| 2 | 서비스 도메인 규칙 | `CmsWebhookService`/`CmsWebhookEventService` operation, `DefaultCmsWebhookService`, `DefaultCmsWebhookEventService` |
| 3 | 전달 클라이언트 어댑터 + 워커 | `CmsWebhookDeliverer` 포트, `HttpWebhookDeliverer`, `CmsWebhookWorker`, `CmsWebhookWorkerCondition` |
| 4 | GraphQL·InterService·REST 계약 연결 | graphql service/controller, `cms.graphqls`, inter, persistence-rest |
| 5 | 테스트·검증 및 문서 반영 | 단위·통합 테스트 + 회귀, `GLOSSARY.md`, 보고서, todo 갱신 |

---

## 단계 1: 계약·상수 및 persistence 기반

### 1.1 `now-cms-cmm` — `CmsConst.Webhook`

```java
public static final class Webhook {
    /** DBML `webhook_name VARCHAR(100)` */
    public static final int MAX_NAME_LENGTH = 100;
    /** DBML `webhook_url VARCHAR(500)` */
    public static final int MAX_URL_LENGTH = 500;
    /** DBML `webhook_secret VARCHAR(256)` */
    public static final int MAX_SECRET_LENGTH = 256;
    /** DBML `event_types VARCHAR(500)` */
    public static final int MAX_EVENT_TYPES_LENGTH = 500;

    /** DBML `retry_count INT default 3` */
    public static final int DEFAULT_RETRY_COUNT = 3;
    /** DBML `timeout_ms INT default 30000` */
    public static final int DEFAULT_TIMEOUT_MS = 30000;
    /** 최소 timeout. 1초 미만은 실용적이지 않다. */
    public static final int MIN_TIMEOUT_MS = 1000;
    /** 최대 timeout. 10분. */
    public static final int MAX_TIMEOUT_MS = 600000;

    /** 허용 스킴. 평문 HTTP는 secret을 노출하므로 금지한다. */
    public static final String SCHEME_HTTPS = "https";

    /** 서명 헤더. */
    public static final String HEADER_SIGNATURE = "X-Cms-Signature";
    /** 타임스탬프 헤더. */
    public static final String HEADER_TIMESTAMP = "X-Cms-Timestamp";
    /** 이벤트 식별 헤더. 외부 시스템의 중복 제거에 사용한다. */
    public static final String HEADER_EVENT_ID = "X-Cms-Event-Id";

    private Webhook() {}
}
```

### 1.2 `now-cms-cmm` — `CmsConst.WebhookEventStatus`

`CmsConst.PubStatus`와 동일한 형태.

```java
public static final class WebhookEventStatus {
    public static final String PENDING = "PENDING";
    public static final String DELIVERING = "DELIVERING";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";

    public static final java.util.Map<String, java.util.Set<String>> ALLOWED_TRANSITIONS;

    static {
        java.util.Map<String, java.util.Set<String>> t = new java.util.HashMap<>();
        t.put(PENDING, java.util.Set.of(DELIVERING));
        t.put(DELIVERING, java.util.Set.of(SUCCESS, FAILED));
        t.put(SUCCESS, java.util.Set.of());
        t.put(FAILED, java.util.Set.of(PENDING));
        ALLOWED_TRANSITIONS = java.util.Collections.unmodifiableMap(t);
    }

    public static boolean isAllowedTransition(String fromStatus, String toStatus);
    public static boolean isValid(String status);
    public static boolean isTerminal(String status);
}
```

- `PENDING → DELIVERING` — 전달 시도 선점
- `DELIVERING → SUCCESS` / `DELIVERING → FAILED`
- `FAILED → PENDING` — 재시도 예약
- `SUCCESS` — 최종 상태
- **`PENDING → SUCCESS` 금지** (시도 기록 없이 성공 처리하면 원인 추적 불가)
- **`DELIVERING → PENDING` 금지** (실패 이력이 남지 않음)

### 1.3 `now-cms-cmm` — `CmsConst.WebhookEventType`

```java
public static final class WebhookEventType {
    public static final String CONTENT_CREATED = "CONTENT_CREATED";
    public static final String CONTENT_UPDATED = "CONTENT_UPDATED";
    public static final String CONTENT_DELETED = "CONTENT_DELETED";
    public static final String CONTENT_SUBMITTED = "CONTENT_SUBMITTED";
    public static final String CONTENT_APPROVED = "CONTENT_APPROVED";
    public static final String CONTENT_REJECTED = "CONTENT_REJECTED";
    public static final String CONTENT_PUBLISHED = "CONTENT_PUBLISHED";
    public static final String CONTENT_UNPUBLISHED = "CONTENT_UNPUBLISHED";

    /** 알려진 이벤트 타입 목록. */
    public static final java.util.List<String> ALL = ...;

    public static boolean isValid(String eventType);
    private WebhookEventType() {}
}
```

### 1.4 `now-cms-cmm` — `CmsConst.WebhookRetry`

```java
public static final class WebhookRetry {
    /** 첫 재시도 대기. 1분. */
    public static final long BASE_DELAY_MILLIS = 60_000L;
    /** 최대 재시도 대기. 1시간. */
    public static final long MAX_DELAY_MILLIS = 3_600_000L;
    /** DELIVERING 고아 판정 임계. 10분. */
    public static final long STALE_THRESHOLD_MILLIS = 600_000L;

    /**
     * n번째 재시도의 대기 시간을 계산한다.
     * baseDelay * 2^(n-1), 상한 MAX_DELAY_MILLIS.
     */
    public static long delayMillis(int retryCount);
    private WebhookRetry() {}
}
```

### 1.5 `now-cms-cmm` — `CmsWebhookSignature` (신규)

```java
public final class CmsWebhookSignature {
    public static final String ALGORITHM = "HmacSHA256";
    public static final String PREFIX = "sha256=";

    /** HMAC-SHA256 서명값을 만든다. secret이 없으면 null. */
    public static String sign(String secret, String timestamp, String body);

    /** 서명을 검증한다. timing-safe 비교를 사용한다. */
    public static boolean verify(String secret, String timestamp, String body, String signature);
}
```

- `javax.crypto.Mac`("HmacSHA256") 사용 — JDK 내장이라 의존성 추가가 없다.
- 서명 입력: `timestamp + "." + body`
- 출력: `sha256=<hex>` (hex는 `HexUtil.toHex`)
- 검증: `MessageDigest.isEqual`로 상수 시간 비교 (타이밍 공격 방어)
- `secret`이 null/빈 값이면 `sign`은 null 반환, `verify`는 false

### 1.6 `now-cms-persistence` — `CmsWebhookRepository` SPI 추가

| method | 설명 |
| --- | --- |
| `get(String compOid, String oid)` | tenant 범위 단건 조회 |
| `listByTenant(String compOid)` | tenant 범위 목록 |
| `listEnabled(String compOid)` | 활성(`ENABLED`) 웹훅 목록 |
| `existsByName(String compOid, String webhookName)` | 이름 중복 사전 검사 |

### 1.7 `now-cms-persistence` — `CmsWebhookEventRepository` SPI 추가

| method | 설명 |
| --- | --- |
| `get(String compOid, String oid)` | tenant 범위 단건 조회 |
| `getForUpdate(String compOid, String oid)` | row lock 선점 |
| `listByWebhook(String compOid, String webhookOid)` | 웹훅별 목록 |
| `listByStatus(String compOid, String status)` | 상태별 목록 |
| `listDue(String compOid, Long nowMillis, int limit)` | 전달 대상 후보 |
| `listStale(String compOid, Long nowMillis, Long staleThreshold)` | 고아 `DELIVERING` 후보 |
| `existsPending(String compOid, String webhookOid, String eventType, String payload)` | 멱등성 사전 검사 |

- `getForUpdate`는 `Optional`을 반환하지 않고 null을 반환한다. (#81의 `getByHash`와 동일한 스타일. JPA 레이어에서 null로 변환)

### 1.8 `now-cms-persistence-jpa` — 엔티티 인덱스

**`CmsWebhookEntity`**
```java
@Table(name="now_cms_webhook",
    indexes = {
        @Index(name = "idx_now_cms_webhook_comp_status",
            columnList = "comp_oid,item_status")
    })
```

**`CmsWebhookEventEntity`**
```java
@Table(name="now_cms_webhook_event",
    indexes = {
        @Index(name = "idx_now_cms_webhook_event_comp_delivery",
            columnList = "comp_oid,webhook_oid,status,scheduled_time"),
        @Index(name = "idx_now_cms_webhook_event_comp_pending",
            columnList = "comp_oid,status,scheduled_time")
    })
```

### 1.9 `now-cms-persistence-jpa` — Repository 쿼리

**`CmsWebhookJPARepository`**
- `findAllByCompOidOrderByInsertTimeAsc(compOid)`
- `findAllEnabledByCompOid(compOid)`
- `countByCompOidAndWebhookName(compOid, webhookName)`

**`CmsWebhookEventJPARepository`**
- `@Lock(PESSIMISTIC_WRITE) findByCompOidAndOidForUpdate(compOid, oid)` — `Optional` 반환 (#77 선례)
- `findAllByCompOidAndWebhookOidOrderByInsertTimeAsc(compOid, webhookOid)`
- `findAllByCompOidAndStatusOrderByInsertTimeAsc(compOid, status)`
- `findAllDueByCompOid(compOid, nowMillis, Pageable)` — `status='PENDING'` AND `scheduled_time IS NULL OR <= now` AND `item_status='ENABLED'`, `scheduled_time asc, insert_time asc`
- `findAllStaleByCompOid(compOid, staleBefore)` — `status='DELIVERING'` AND `scheduled_time <= staleBefore`
- `countPendingByCompOidAndWebhookOidAndEventTypeAndPayload(...)` — 멱등성 사전 검사

### 1.10 검증

- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava`
- 엔티티 인덱스 ↔ DBML 대조
- 쿼리의 tenant 조건 포함 여부 검토

---

## 단계 2: 서비스 도메인 규칙

### 2.1 `now-cms-service` — `CmsWebhookService` operation

| method | 설명 |
| --- | --- |
| `get(String compOid, String oid)` | tenant 범위 단건 조회 |
| `listByTenant(String compOid)` | tenant 범위 목록 |
| `listEnabled(String compOid)` | 활성 웹훅 목록 |
| `CmsWebhook.DTO add(CmsWebhook.DTO dto)` | 등록 |
| `CmsWebhook.DTO edit(CmsWebhook.DTO dto)` | 수정 |
| `CmsWebhook.DTO remove(CmsWebhook.DTO dto)` | 삭제 |
| `CmsWebhook.DTO disable(String compOid, String oid)` | 비활성화 (`DISABLED` 전환) |
| `CmsWebhook.DTO enable(String compOid, String oid)` | 활성화 |

**`add`/`edit` 검증 체인**

1. `compOid`, `webhookName`, `webhookUrl` 필수 → `REQUIRED_ERROR`
2. `webhookName` 길이 ≤ 100 → `DATA_VALIDATE_ERROR`
3. **`webhookUrl` scheme 검증 — `https://`만 허용** → `DATA_VALIDATE_ERROR`
   - `http://`, `ftp://`, 스킴 없는 값, 잘못된 URL 모두 거부
4. `webhookUrl` 길이 ≤ 500 → `DATA_VALIDATE_ERROR`
5. `webhookSecret` 길이 ≤ 256 → `DATA_VALIDATE_ERROR`
6. `eventTypes` 정규화 — 대소문자 무시, trim, 중복 제거, 순서 유지. 결과 길이 ≤ 500 → `DATA_VALIDATE_ERROR`
7. `retryCount` 미지정 시 기본 3. 0 미만 → `DATA_VALIDATE_ERROR`
8. `timeoutMs` 미지정 시 기본 30000. 범위 `[MIN_TIMEOUT_MS, MAX_TIMEOUT_MS]` 밖 → `DATA_VALIDATE_ERROR`
9. 이름 중복 사전 검사 → `ALREADY_REGISTERED_VALUE`
10. `webhook_secret`은 입력에서만 받는다. **저장 후 응답에서 제외한다.**

**`get`/`listByTenant`/`listEnabled` — secret 제외**

- 조회 결과 DTO의 `webhookSecret`를 null로 만든다. (마스킹이 아니라 **제외** — 해시도 필요 없다)

**`edit` — 참조 안정성**
- `webhookUrl`은 수정 가능하다 (endpoint가 바뀔 수 있다).
- `edit` 시 `webhookSecret`이 null이면 **기존 값을 유지**한다. (비밀번호처럼 빈 값으로 덮어쓰지 않는다)

### 2.2 `now-cms-service` — `CmsWebhookEventService` operation

| method | 설명 |
| --- | --- |
| `get(String compOid, String oid)` | tenant 범위 단건 조회 |
| `listByWebhook(String compOid, String webhookOid)` | 웹훅별 목록 |
| `listByStatus(String compOid, String status)` | 상태별 목록 |
| `CmsWebhookEvent.DTO enqueue(String compOid, String eventType, String payload)` | 전달 이벤트 생성 |
| `CmsWebhookEvent.DTO claim(String compOid, String oid)` | `PENDING → DELIVERING` 선점 |
| `CmsWebhookEvent.DTO completeSuccess(String compOid, String oid, Integer statusCode, String body)` | `DELIVERING → SUCCESS` |
| `CmsWebhookEvent.DTO completeFailure(String compOid, String oid, Integer statusCode, String body, String errorMessage)` | `DELIVERING → FAILED` |
| `CmsWebhookEvent.DTO retry(String compOid, String oid)` | `FAILED → PENDING` 재예약 |
| `List<CmsWebhookEvent.DTO> processDue(String compOid, int limit)` | 전달 대상 처리 |
| `int recoverStale(String compOid, Long staleBefore)` | 고아 `DELIVERING` 회수 |

**`enqueue(compOid, eventType, payload)`**

1. `compOid`, `eventType` 필수 → `REQUIRED_ERROR`
2. `eventType` 유효성 → `DATA_VALIDATE_ERROR`
3. **구독 중인 활성 웹훅 조회** — `listEnabled(compOid)` 후 `eventTypes`에 포함된 것만 선별
   - `eventTypes`가 비어 있으면 전체 구독으로 간주
4. **멱등성 사전 검사** — `(webhookOid, eventType, payload)` 로 이미 `PENDING`/`DELIVERING`인 행이 있으면 새로 만들지 않음 → null 반환
5. 웹훅별로 `now_cms_webhook_event` 행 생성
   - `status='PENDING'`, `retry_count=0`, `scheduled_time=현재 시각`

**`processDue(compOid, limit)`** — #77 `processDue`와 같은 형태

1. `listDue(compOid, now, limit)` 후보 조회
2. 건 단위로 처리. 한 건의 실패가 배치 전체를 중단하지 않는다.
3. 각 건에 대해:
   - `getForUpdate`로 row lock 선점
   - 선점 실패(다른 워커가 이미 선점) → 건너뛴다
   - `status != PENDING` → 건너뛴다
   - `PENDING → DELIVERING` 전이
   - 웹훅 조회 (없거나 비활성 → FAILED 기록)
   - **전달 수행** — `CmsWebhookDeliverer` 포트 호출
   - 포트 미존재 → FAILED + "전달 클라이언트를 사용할 수 없습니다"
   - 성공 → `SUCCESS` + `response_status_code`/`response_body`/`delivered_time`
   - 실패 → `FAILED` + `response_status_code`/`response_body`/`error_message`, 재시도 가능하면 백오프로 `PENDING` 재예약

**재시도 판단**

- `webhook.retryCount` (최대 시도 횟수)와 `event.retryCount` (현재 시도 횟수)를 비교
- `event.retryCount < webhook.retryCount` → 재시도 가능 → `scheduled_time = now + backoff` 로 `PENDING` 재예약
- 그 외 → `FAILED`에서 멈춘다 (수동 `retry` 대기)

### 2.3 `now-cms-service` — `CmsWebhookDeliverer` 포트 (신규)

```java
public interface CmsWebhookDeliverer {
    /**
     * 웹훅 endpoint로 payload를 전달한다.
     */
    CmsWebhookDeliveryResult deliver(CmsWebhookDeliveryRequest request);
}
```

**`CmsWebhookDeliveryRequest`** — `url`, `secret`, `payload`, `eventId`, `eventType`, `timeoutMs`
**`CmsWebhookDeliveryResult`** — `success`(boolean), `statusCode`(Integer), `responseBody`(String), `errorMessage`(String)

- `now-cms-service` 모듈에 두 DTO도 함께 둔다.
- 포트는 `now-cms-service-default`가 `ObjectProvider<CmsWebhookDeliverer>.getIfAvailable()`로 주입받는다. (#80의 `CmsMediaValidator`와 동일한 방식)

### 2.4 검증

- `./gradlew :now-cms:now-cms-service-default:compileJava`
- 서비스 단위 테스트:
  - 필수값 3종 누락
  - **http:// URL 거부**, ftp:// 거부, 스킴 없는 URL 거부, 잘못된 URL 거부, https:// 허용
  - 이름 길이 초과, URL 길이 초과, secret 길이 초과, eventTypes 길이 초과
  - eventTypes 정규화 (대소문자, trim, 중복 제거)
  - retryCount/timeoutMs 기본값 적용 및 범위 밖 거부
  - 이름 중복 거부
  - **조회 응답에 secret 미포함**
  - edit 시 secret 미지정이면 기존 값 유지
  - enqueue: 구독하지 않는 event_type이면 미생성, 구독하면 생성, event_types 비어 있으면 전체 생성
  - enqueue: 중복 payload 사전 검사
  - claim: PENDING 아닌 건 선점 실패
  - 상태 전이 맵: PENDING→SUCCESS 거부, DELIVERING→PENDING 거부
  - 성공 기록: statusCode/body/deliveredTime
  - 실패 기록: errorMessage/statusCode/body
  - 재시도: retryCount 이내면 PENDING 재예약 + 백오프 적용, 초과면 FAILED 유지
  - **포트 미존재 → FAILED**
  - 부분 실패: 1건 실패 후 나머지 계속 처리
  - stale 회수: 오래된 DELIVERING → PENDING

---

## 단계 3: 전달 클라이언트 어댑터 + 워커

### 3.1 `now-cms-webmvc-server` — `HttpWebhookDeliverer` (신규)

`now-cms-service`의 `CmsWebhookDeliverer`를 구현한다.

- Spring `RestClient` 사용 (`spring-boot-starter-web` 이미 의존)
- `HttpComponentsClientHttpRequestFactory`로 timeout 적용 (connect + read)
- 요청:
  - `POST {webhookUrl}`
  - `Content-Type: application/json`
  - `X-Cms-Signature: sha256=<hex>` (secret이 있을 때만)
  - `X-Cms-Timestamp: <epoch millis>`
  - `X-Cms-Event-Id: <event oid>`
  - `Idempotency-Key: <event oid>`
  - body: payload
- 응답:
  - 2xx → `success=true`, `statusCode`, `responseBody`(제한 길이 초과 시 자르기)
  - 그 외 → `success=false`, `statusCode`, `responseBody`, `errorMessage`
  - 타임아웃/연결 실패 → `success=false`, `statusCode=null`, `errorMessage`에 예외 요약
- **응답 본문은 길이를 제한한다.** (DBML `response_body TEXT`지만 로그/메모리 폭주 방지. 기본 8KB)

### 3.2 `now-cms-service-default` — `CmsWebhookWorker` + `CmsWebhookWorkerCondition`

#77 선례와 동일 구조.

- `CmsWebhookWorkerCondition` — `now.cms.webhook.worker.enabled` 프로퍼티. `Condition` 직접 구현 (spring-boot-autoconfigure 미의존)
- `CmsWebhookWorker`:
  - `@Scheduled(fixedDelayString = "${now.cms.webhook.worker.fixed-delay:60000}")`
  - `now.cms.webhook.worker.comp-oids` — 대상 회사 목록
  - `now.cms.webhook.worker.limit` — 한 번에 처리할 최대 건수 (기본 100)
  - `now.cms.webhook.worker.stale-threshold` — 고아 판정 임계 (기본 10분)
  - **워커는 트리거만 담당** — 서비스에 위임
  - 회사별 처리: `recoverStale` 후 `processDue`
  - 한 회사의 실패가 다른 회사의 처리를 중단하지 않는다
- `CmsSchedulingConfig`는 이미 `@EnableScheduling`이므로 수정 불필요

### 3.3 검증

- `./gradlew :now-cms:now-cms-webmvc-server:compileJava :now-cms:now-cms-service-default:compileJava`
- 어댑터 테스트: 서명 헤더 값 검증, timeout 전달, 2xx/4xx/5xx/타임아웃 처리, 응답 본문 길이 제한
- 워커 테스트: 트리거 위임, 회사 목록 비어 있으면 no-op, stale 회수 후 전달

---

## 단계 4: GraphQL·InterService·REST 계약 연결

### 4.1 GraphQL

- `CmsWebhookGqlService`/`CmsWebhookEventGqlService`에 operation 추가
- `DefaultCmsWebhookGqlService`/`DefaultCmsWebhookEventGqlService`에 위임 구현
- controller 2종에 필드 매핑:
  - tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입
  - mutation `inputToDTO`가 클라이언트 `comp_oid`를 덮어쓴다
  - **`webhook_secret`은 조회 응답에 포함하지 않는다**
- `cms.graphqls`에 타입 신설:
  - `CmsWebhook`, `CmsWebhookInput`, `CmsWebhookEvent`, `CmsWebhookEventInput`
  - `CmsWebhookQuery`, `CmsWebhookEventQuery`, `CmsWebhookMutation`, `CmsWebhookEventMutation`
  - `Query`/`Mutation` 연결 추가
- **비밀번호 변경은 `edit`의 `webhookSecret`으로만 한다.** 별도 mutation은 두지 않는다.

### 4.2 InterService

`CmsContentInterService`에 추가:
- `listWebhooks(String compOid)`
- `listWebhookEvents(String compOid, String webhookOid)`

`DefaultCmsContentInterService`에 구현 (생성자 인자 1개 추가).

### 4.3 persistence REST

- `CmsWebhookRestRepository`/`CmsWebhookEventRestRepository`에 SPI 구현, Controller에 대응 endpoint 쌍 추가

### 4.4 검증

- controller/inter 위임 테스트
- 관련 모듈 `compileJava`

---

## 단계 5: 테스트·검증 및 문서 반영

### 5.1 테스트 작성

- `CmsWebhookSignatureTest` (`now-cms-cmm`) — 알려진 HMAC 벡터, 결정성, sign/verify 대칭성, secret 없을 때 null/false, timing-safe 비교 경로
- `DefaultCmsWebhookServiceTest` (`now-cms-service-default`) — §2.4의 전 항목
- `DefaultCmsWebhookEventServiceTest` (`now-cms-service-default`) — §2.4의 이벤트 관련 전 항목
- `CmsWebhookPersistenceTest` (`now-cms-persistence-jpa`) — tenant 범위, 선점 쿼리, due/stale 조회, 멱등성 사전 검사
- `CmsWebhookGqlControllerTest` (`now-cms-graphql-service-default-controller`) — 서버 소유 tenant, secret 미노출
- `DefaultCmsContentInterServiceTest` (`now-cms-inter-default`) — capability 2종
- `HttpWebhookDelivererTest` (`now-cms-webmvc-server`) — 서명 헤더, timeout, 상태 코드별 처리
- `CmsWebhookWorkerTest` (`now-cms-service-default`) — 위임, no-op, stale 회수

### 5.2 회귀 검증

- 기존 CMS 테스트 전체 수행 (#74~#81 회귀 확인)
- `git diff --check`
- `graphify update .`

### 5.3 명령

- 13개 모듈 `compileJava`
- `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test :now-cms:now-cms-webmvc-server:test`

`:now-cm:now-cm-gen:test` 전체 실행 금지.

### 5.4 문서 반영

- `now-cms/GLOSSARY.md` 갱신
  - §5.4 웹훅 전달 상태 보강 (전이 맵·재시도 정책·멱등성·stale 회수·구독 규칙·HMAC 정책)
  - §11.2 보안 원칙 보강 (HTTPS 강제, secret 미노출, SSRF)
  - §13.2 검증 표 `Webhook` 행 보강
  - §15 신규 질문 등록 (secret 암호화, SSRF 방어, outbox 자동 브로드캐스트, UNIQUE 부재 경쟁, payload 크기 한도, 재시도 정책의 FAILED→PENDING 수동 승격)
- `aiworks/working/2026_10/task_m100_82_stage1.md` 단계별 완료보고서 작성 → 승인 요청
- `aiworks/report/2026_10/task_m100_82_report.md` 최종 결과보고서 작성
- `aiworks/todos/2026_10/todo_20261026.md` #82 상태 갱신
- `git commit`과 `gh issue close 82`은 각각 작업지시자 승인 후 수행한다.
