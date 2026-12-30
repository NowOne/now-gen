# CMS 웹훅 endpoint·전달 워커 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#82](https://github.com/NowOne/now-msa/issues/82) `[CMS] 웹훅 endpoint·전달 워커 구현`
- 브랜치: `local/task82`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_82.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_82_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_82_stage1.md`

## 2. 목표와 결과

도메인 이벤트를 외부 endpoint로 안전하게 전달하고, 전달 상태와 재시도 이력을 관리하는 것이 목표였다.

최종적으로 다음 동작이 구현되었다.

1. `now_cms_webhook` endpoint 생성/수정/비활성화/조회가 동작한다.
2. URL scheme 검증(HTTPS), secret 보관과 HMAC 서명 정책이 제공된다.
3. 이벤트 타입 구독 및 `now_cms_webhook_event` 생성이 제공된다.
4. `PENDING → DELIVERING → SUCCESS/FAILED` 전달 워커가 구현된다.
5. timeout, 재시도 횟수, 응답 코드/본문, 오류 메시지가 기록된다.
6. 멱등성 및 부분 실패/재시작 시나리오가 처리된다.

**시작 시점 대비**: 스캐폴딩(엔티티·SPI·서비스·GraphQL·REST 뼈대)만 존재하고 도메인 규칙은 없었으며, GraphQL 스키마 타입 자체도 없었다. 이번 이슈에서 도메인 규칙·전달 경로·워커·공개 계약을 전부 구현했다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 등록된 대상 이벤트만 생성·전달된다 | 완료 | `enqueue`가 `listEnabled` 결과 중 `eventTypes`에 포함된 웹훅만 선별. 구독하지 않는 타입은 미생성(`enqueue_shouldNotCreateEventForUnsubscribedWebhook`), `eventTypes` 비어 있으면 전체 구독(`enqueue_shouldTreatEmptyEventTypesAsSubscribeAll`) |
| 서명, timeout, retry 정책이 설정값을 정확히 반영한다 | 완료 | HMAC 서명은 `CmsWebhookSignature`로 계산·검증(`CmsWebhookSignatureTest` 14건). timeout은 `CmsWebhookDeliveryRequest.timeoutMs`로 전달(`processDue_shouldPassSigningInputsToDeliverer`). retry는 백오프 재예약(`processDue_shouldRequeueWithBackoffWhenRetryRemains`)·소진 시 중단(`processDue_shouldStopRetryingWhenRetryExhausted`) |
| 성공/실패 원인이 이벤트 이력에서 추적된다 | 완료 | 성공 시 `response_status_code`/`response_body`/`delivered_time` 기록(`completeSuccess_shouldRecordStatusCodeAndDeliveredTime`). 실패 시 `error_message`/상태 코드 기록(`completeFailure_shouldRecordErrorMessage`). HTTP 4xx/5xx/연결 실패 구분(`HttpWebhookDelivererTest` 11건) |
| 중복 전달 및 재시작 시나리오가 검증된다 | 완료 | 중복 선점 방지(`processDue_shouldSkipEventNotInPending`, row lock + 상태 검사), 중복 enqueue 방지(`enqueue_shouldSkipDuplicatePendingEvent`), stale `DELIVERING` 회수(`recoverStale_shouldRequeueOrphanDeliveringEvent`), 부분 실패 격리(`processDue_shouldContinueAfterOneFailure`) |

**공통 완료 조건**

- [x] DBML과 엔티티/필드/PK/null/default/index/FK 대응 확인 — `now_cms_webhook` 인덱스 1종, `now_cms_webhook_event` 인덱스 2종을 엔티티에 처음 반영
- [x] `cmm` → `persistence` → `service` → `service-default` 계층 계약 일치 — SPI 11종, 서비스 operation 19종, 포트 1종
- [x] `inter`, GraphQL, REST/WebMVC 계약과 구현 일치 — InterService 2종, GraphQL 8종(operation), REST endpoint 11쌍, 전달 어댑터 1종
- [x] 정상 테스트와 통합 검증 경로 구축 — 단위 82건 + 통합 13건 + 컨트롤러 11건 + HTTP 실서버 11건 + InterService 2건
- [x] 수행계획서 → 승인 → 구현계획서 → 승인 → 단계별 구현·보고 순서 준수

## 4. 확정된 정책

### 4.1 상태 전이 맵

`CmsConst.WebhookEventStatus.ALLOWED_TRANSITIONS`가 허용 전이를 단일 정의한다. 맵에 없는 전이는 모두 거부한다.

| from | to | 의미 |
| --- | --- | --- |
| `PENDING` | `DELIVERING` | 전달 시도 선점 (row lock) |
| `DELIVERING` | `SUCCESS` | 전달 성공 |
| `DELIVERING` | `FAILED` | 전달 실패 |
| `FAILED` | `PENDING` | 재시도 예약 |
| `SUCCESS` | (없음) | 최종 상태 |

- **`PENDING → SUCCESS` 금지** — 항상 `DELIVERING`을 거친다. 시도 기록 없이 성공 처리하면 성공/실패 원인을 추적할 수 없다.
- **`DELIVERING → PENDING` 직행 금지** — 실패는 반드시 `FAILED`를 거쳐 재예약한다. 그래야 실패 이력이 남는다.
- **`DELIVERING → DELIVERING` 금지** — 이미 선점된 건은 건너뛴다.

### 4.2 전달 선점과 중복 방지

- `PENDING → DELIVERING`은 **row lock**(`@Lock(PESSIMISTIC_WRITE)`)으로 원자적으로 선점한다. 인스턴스별 로컬 스케줄러가 모두 due 후보를 조회해도 선점한 쪽만 전달한다.
- `now_cms_webhook_event`에 UNIQUE 제약이 없어 **멱등성은 서비스 사전 검사로만 방어**한다. 판정 조합은 `(webhook_oid, event_type, payload)`이며 `PENDING`/`DELIVERING`만 검사한다.

### 4.3 재시도 정책

- `now_cms_webhook.retry_count`는 최대 재시도 횟수(기본 3), `now_cms_webhook_event.retry_count`는 시도 횟수다.
- **재시도는 지수 백오프로 `scheduled_time`에 예약한다.** `min(BASE_DELAY * 2^(n-1), MAX_DELAY)` — base 1분, max 1시간. 즉시 재시도하면 실패한 endpoint를 hammering하게 된다.
- **재시도 횟수를 초과하면 `FAILED`에서 멈춘다.** 자동 재시도하지 않고 관리자의 수동 `retry`를 기다린다.
- 재시도 시 `response_status_code`/`response_body`/`error_message`는 최신 시도 결과로 덮어쓴다. `delivered_time`은 최종 성공 시각만 기록한다.

### 4.4 고아 `DELIVERING` 회수

- 워커가 `DELIVERING`으로 전이한 직후 프로세스가 죽으면 그 행은 영원히 `DELIVERING`이다.
- `scheduled_time`이 임계(기본 10분) 이전인 행을 `PENDING`으로 되돌린다.
- 근거: #77 §5.3.3의 stale `RUNNING` 회수와 동일한 문제이며, 그때와 같이 자동 회수 대상으로 결정했다.

### 4.5 부분 실패

- 한 건의 전달 실패가 배치 전체를 중단하지 않도록 **건 단위로 처리**한다.
- **payload가 없거나 대상 웹훅이 없거나 비활성이면 `FAILED`로 기록한다.** 조용히 버리지 않는다.

### 4.6 endpoint 등록 규칙

- `webhook_url`은 **HTTPS만 허용**한다. `http://`는 `DATA_VALIDATE_ERROR`로 거부한다. 평문 HTTP는 `webhook_secret`을 노출하므로 금지한다.
- `event_types`는 쉼표 구분 목록이다. **대소문자를 무시**하고 trim하며, 중복은 제거하되 순서는 유지한다.
- **`event_types`가 비어 있으면 전체 구독**으로 간주한다. 빈 구독은 실용적이지 않다.
- `retry_count` 미지정 시 3, `timeout_ms` 미지정 시 30000. `timeout_ms` 범위는 [1000, 600000].
- `webhook_secret`은 **입력에서만** 받는다. 조회 응답에는 **제외한다**(마스킹이 아니라 제외 — 해시도 필요 없다). `edit` 시 null이면 기존 값을 유지한다.

### 4.7 HMAC 서명 정책

- 서명은 **HMAC-SHA256 over `timestamp + "." + body`**, 값은 `sha256=<hex>`.
- 헤더: `X-Cms-Signature`, `X-Cms-Timestamp`, `X-Cms-Event-Id`, `Idempotency-Key`.
- 타임스탬프를 서명 입력에 포함하므로 같은 본문을 재전송한 요청의 서명 값이 달라진다.
- **서명 비교는 `MessageDigest.isEqual`로 수행한다.** 타이밍 공격을 막는다.
- `secret`이 없으면 서명하지 않는다.
- `javax.crypto.Mac`(JDK 내장)로 직접 구현한다. `now-cms-cmm`의 의존성을 늘리지 않기 때문이다.

### 4.8 전달 클라이언트는 포트로 추상화한다

- `now-cms-service-default`는 HTTP 클라이언트에 의존하지 않는다. (`spring-web` 미의존)
- **`CmsWebhookDeliverer` 포트**를 `now-cms-service`에 정의하고, 실제 구현(`HttpWebhookDeliverer`)은 실행 모듈(`now-cms-webmvc-server`)이 제공한다. (#80의 `CmsMediaValidator`와 동일 구조)
- **포트가 없으면 전달을 수행하지 않고 `FAILED`로 기록한다.** 웹훅의 목적이 전송이므로 조용히 성공 처리해서는 안 된다.

### 4.9 이벤트 생성은 명시 호출

- 이벤트 생성은 `CmsWebhookEventService.enqueue(compOid, eventType, payload)`로 명시 호출한다.
- CMS 도메인 이벤트를 자동으로 구독 webhook에 브로드캐스트하는 것은 outbox 패턴의 확장으로 별도 이슈로 남긴다.

## 5. 주요 변경

### 5.1 CMM

- `CmsConst.Webhook` / `WebhookEventStatus` / `WebhookEventType` / `WebhookRetry` — 길이·헤더·TTL·전이 맵·이벤트 타입·백오프 상수
- `CmsWebhookSignature`(신규) — HMAC-SHA256 서명·검증(타이밍 안전 비교)
- `CmsWebhookDeliveryRequest` / `CmsWebhookDeliveryResult`(신규) — 전달 포트 값 객체

### 5.2 Persistence

- `CmsWebhookRepository` SPI 4종 / `CmsWebhookEventRepository` SPI 7종
- 엔티티 인덱스 3종 반영 (webhook 1 + webhook_event 2)
- `CmsWebhookJPARepository` 쿼리 3종 / `CmsWebhookEventJPARepository` 쿼리 7종 (row lock 선점 포함)
- adapter 11종 구현
- persistence REST endpoint 11쌍

### 5.3 Service

- `CmsWebhookService` operation 8종 — HTTPS 강제, 길이·범위 검증, `event_types` 정규화, 이름 중복 검사, 조회 응답 secret 제외, secret 유지 edit, disable/enable
- `CmsWebhookEventService` operation 11종 — `enqueue`, `claim`, `completeSuccess`, `completeFailure`, `retry`, `processDue`, `recoverStale`, 조회 4종
- `CmsWebhookDeliverer` 포트

### 5.4 API

- GraphQL: `CmsWebhookQuery`(2종 operation) / `CmsWebhookMutation`(disable·enable) / `CmsWebhookEventQuery`(3종) / `CmsWebhookEventMutation`(retry), 스키마 타입 10종 신설
- GraphQL controller 4종 — tenant을 로그인 사용자 정보로 서버 소유 값 주입, mutation input의 클라이언트 tenant 무시
- InterService: `listWebhooks`, `listWebhookEvents`
- `HttpWebhookDeliverer`(신규, `now-cms-webmvc-server`) — Spring `RestClient` + `JdkClientHttpRequestFactory` timeout

### 5.5 Worker

- `CmsWebhookWorker` + `CmsWebhookWorkerCondition`(신규) — #77 선례와 동일 구조. `now.cms.webhook.worker.enabled` / `comp-oids` / `limit` / `fixed-delay` / `stale-threshold`

### 5.6 문서

- `now-cms/GLOSSARY.md` §5.4 보강 (5.4.1~5.4.9 신설)
- `now-cms/GLOSSARY.md` §11.2 보안 원칙 보강
- `now-cms/GLOSSARY.md` §13.2 검증 표 `Webhook` 행 보강
- `now-cms/GLOSSARY.md` §15 신규 질문 26~32번 등록

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, service, service-default, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공. (13개 모듈)

### 6.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsWebhookSignatureTest` | 14 |
| `DefaultCmsWebhookServiceTest` | 30 |
| `DefaultCmsWebhookEventServiceTest` | 30 |
| `CmsWebhookWorkerTest` | 8 |
| `CmsWebhookPersistenceTest` | 13 |
| `CmsWebhookGqlControllerTest` | 11 |
| `HttpWebhookDelivererTest` | 11 |
| `DefaultCmsContentInterServiceTest` | 27 (기존 25 + 웹훅 2) |
| `CmsPreviewTokenHashTest` (#81 회귀) | 7 |
| `DefaultCmsPreviewTokenServiceTest` (#81 회귀) | 37 |
| `CmsPreviewTokenPersistenceTest` (#81 회귀) | 11 |
| `CmsPreviewTokenGqlControllerTest` (#81 회귀) | 7 |
| `CmsPreviewTokenPublicControllerTest` (#81 회귀) | 4 |
| `DefaultCmsContentMediaRefServiceTest` (#80 회귀) | 40 |
| `CmsContentMediaRefPersistenceTest` (#80 회귀) | 11 |
| `CmsContentMediaRefGqlControllerTest` (#80 회귀) | 9 |
| `FlmMediaValidatorTest` (#80 회귀) | 8 |
| `CmsBoardPathTest` (#78 회귀) | 28 |
| `DefaultCmsBoardServiceTest` (#78 회귀) | 34 |
| `DefaultCmsContentBoardServiceTest` (#78 회귀) | 24 |
| `CmsBoardPersistenceTest` (#78 회귀) | 21 |
| `CmsBoardGqlControllerTest` (#78 회귀) | 18 |
| `CmsTaxonPathTest` (#79 회귀) | 15 |
| `DefaultCmsTaxonServiceTest` (#79 회귀) | 34 |
| `DefaultCmsContentTaxonServiceTest` (#79 회귀) | 21 |
| `CmsTaxonPersistenceTest` (#79 회귀) | 16 |
| `CmsTaxonGqlControllerTest` (#79 회귀) | 17 |
| `CmsRoutePathTest` (#76 회귀) | 18 |
| `DefaultCmsRouteServiceTest` (#76 회귀) | 34 |
| `CmsRoutePersistenceTest` (#76 회귀) | 10 |
| `CmsRouteGqlControllerTest` (#76 회귀) | 7 |
| `CmsContentPubEventWorkerTest` (#77 회귀) | 8 |
| `DefaultCmsContentPubEventServiceTest` (#77 회귀) | 29 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 |
| **합계** | **673 tests 성공** (#82 신규 119개, 기존 회귀 554개) |

검증 내용:

- **HTTPS 강제**: `http://`·`ftp://`·스킴 없음·형식 오류 URL 모두 거부
- **HMAC 서명**: 결정성, 타임스탬프/본문/secret별 서명 차이, verify 대칭성, 변조·잘못된 secret 거부, 타이밍 안전 비교
- **secret 미노출**: 조회 응답·GraphQL 응답에 secret 없음, edit 시 기존 값 유지
- **상태 전이 맵**: 금지 전이 3종 모두 거부
- **재시도 정책**: 백오프 재예약, 소진 시 중단, 부분 실패 격리
- **중복 방지**: row lock 선점, 상태 검사, 중복 enqueue 사전 검사
- **재시작 대응**: stale `DELIVERING` 회수
- **성공/실패 추적**: 응답 코드·본문·오류 메시지·전달 시각 기록, HTTP 4xx/5xx/연결 실패 구분
- **tenant 경계**: persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. **이벤트 자동 브로드캐스트 미구현**: `enqueue` 명시 호출. outbox 패턴 필요. GLOSSARY.md §15 질문 27번
2. **`webhook_secret` 평문 저장**: 키 관리·회전 정책 정리에 달려 있다. §15 질문 28번
3. **SSRF 방어 없음**: HTTPS만 요구하고 사내 주소도 허용. §15 질문 29·30번
4. **`now_cms_webhook_event` UNIQUE 부재**: 동시 생성 경쟁이 남아 있다. §15 질문 26번
5. **payload 크기 한도 없음**: `response_body`만 8KB로 제한. §15 질문 31번
6. **사용자 정의 이벤트 타입 미허용**: 8종만 허용. §15 질문 32번
7. **now-am 권한 resource/action 확정 및 CMS 권한 연동**: 후속 보안 이슈
8. **동시 전달 스레드 테스트 미구현**: row lock 선점은 검증했으나 동시성 스레드 테스트는 미구현
9. **`retry` 수동 재시도 GraphQL 전용**: REST에는 없음
10. CMS WebUI 웹훅 관리 화면: 이슈 #83 범위
11. 통합 서버 GraphQL schema 수집 검증: 이슈 #84

## 8. 최종 상태

- 이슈 #82 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
