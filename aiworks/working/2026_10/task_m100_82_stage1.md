# CMS 웹훅 endpoint·전달 워커 구현 단계 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#82](https://github.com/NowOne/now-msa/issues/82) `[CMS] 웹훅 endpoint·전달 워커 구현`
- 브랜치: `local/task82`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_82.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_82_impl.md`
- 단계: 1~5 완료

## 2. 구현 내용

### 단계 1: 계약·상수 및 persistence 기반

**`now-cms-cmm` — `CmsConst`에 중첩 클래스 4종 신설**

- `CmsConst.Webhook` — 길이 한계(name 100 / url 500 / secret 256 / eventTypes 500), 기본값(retry 3 / timeout 30000), timeout 범위(1000~600000), `SCHEME_HTTPS`, 헤더명 4종(`X-Cms-Signature` / `X-Cms-Timestamp` / `X-Cms-Event-Id` / `Idempotency-Key`), 응답 본문 한도 8KB
- `CmsConst.WebhookEventStatus` — `PENDING`/`DELIVERING`/`SUCCESS`/`FAILED` + `ALLOWED_TRANSITIONS` 맵 + `isAllowedTransition`/`isValid`/`isTerminal`. #77의 `PubStatus`와 동일한 형태
- `CmsConst.WebhookEventType` — 도메인 이벤트 타입 8종 + `ALL` 목록 + `isValid`
- `CmsConst.WebhookRetry` — `BASE_DELAY_MILLIS`(1분) / `MAX_DELAY_MILLIS`(1시간) / `STALE_THRESHOLD_MILLIS`(10분) + `delayMillis(retryCount)` 지수 백오프 계산(오버플로 안전)

**`now-cms-cmm` — `CmsWebhookSignature` 유틸 (신규)**

- `sign(secret, timestamp, body)` → `sha256=<hex>` (HMAC-SHA256 over `timestamp + "." + body`)
- `verify(secret, timestamp, body, signature)` → `MessageDigest.isEqual` 타이밍 안전 비교
- `javax.crypto.Mac`(JDK 내장) 사용 — `now-cms-cmm`의 의존성을 늘리지 않는다

**`now-cms-persistence` — SPI 11종 추가**

- `CmsWebhookRepository` 4종: `get`, `listByTenant`, `listEnabled`, `existsByName`
- `CmsWebhookEventRepository` 7종: `get`, `getForUpdate`, `listByWebhook`, `listByStatus`, `listDue`, `listStale`, `existsPending`

**`now-cms-persistence-jpa`**

- `CmsWebhookEntity`에 DBML 인덱스 1종 반영 (`idx_now_cms_webhook_comp_status`)
- `CmsWebhookEventEntity`에 DBML 인덱스 2종 반영 (`idx_now_cms_webhook_event_comp_delivery`, `idx_now_cms_webhook_event_comp_pending`)
- `CmsWebhookJPARepository` — 쿼리 3종 (tenant 조건 포함, 결정적 정렬)
- `CmsWebhookEventJPARepository` — 쿼리 7종
  - `findByCompOidAndOidForUpdate` — `@Lock(PESSIMISTIC_WRITE)` (row lock 선점)
  - `findAllDueByCompOid` — `status='PENDING'` AND `scheduled_time` 조건, `scheduled_time asc, insert_time asc`
  - `findAllStaleByCompOid` — `status='DELIVERING'` AND 임계 이전
  - `countPendingByCompOidAndWebhookOidAndEventTypeAndPayload` — 멱등성 사전 검사 (`PENDING`/`DELIVERING`만)
- adapter 11종 구현

### 단계 2: 서비스 도메인 규칙

**`now-cms-service` — 포트·DTO·SPI**

- `CmsWebhookDeliverer` 포트 (신규) — 전달 클라이언트 추상화
- `CmsWebhookDeliveryRequest` / `CmsWebhookDeliveryResult` DTO (신규)
- `CmsWebhookService` operation 8종, `CmsWebhookEventService` operation 11종

**`DefaultCmsWebhookService`**

- `requireHttpsUrl` — `new URI(url)`로 파싱 후 scheme이 `https`인지 검사. `http://` / `ftp://` / 스킴 없음 / `https://`(host 없음) 모두 `DATA_VALIDATE_ERROR`
- `normalizeEventTypes` — 쉼표 split → trim → 대문자 통일 → 중복 제거(순서 유지) → 길이 검사. 빈 값은 null(전체 구독)
- `resolveRetryCount` / `resolveTimeoutMs` — 기본값 적용 및 범위 검사
- `withoutSecret` — 조회 응답에서 secret 제거(마스킹이 아니라 제외)
- `edit` — `webhookSecret`이 null이면 기존 값 유지
- `disable` / `enable` — `DISABLED`/`ENABLED` 전환, `disable`은 멱등
- `listEnabled` — 내부 전달 처리용이라 secret 유지

**`DefaultCmsWebhookEventService`**

- `enqueue(compOid, eventType, payload)` — 활성 웹훅 조회 → 구독 선별 → 멱등 사전 검사 → `PENDING` 행 생성
- `processDue(compOid, limit)` — 후보 조회 → 건 단위 row lock 선점 → `PENDING→DELIVERING` → 전달 → 결과 기록
- `failWithRetry` — 실패 기록(`FAILED`) → 재시도 횟수 남았으면 백오프 적용해 `PENDING` 재예약, 소진됐으면 `FAILED` 유지
- `transition` — `ALLOWED_TRANSITIONS` 맵으로 전이 검증. 맵에 없는 전이는 `INVALID_STATUS`
- `recoverStale(compOid, staleBefore)` — 고아 `DELIVERING`을 `PENDING`으로 회수
- `isSubscribed` — `eventTypes` 빈 값이면 전체 구독
- `deliver` — 포트 미존재 시 `FAILED` 기록, 웹훅 비활성/미존재 시 `FAILED` 기록

### 단계 3: 전달 클라이언트 어댑터 + 워커

**`now-cms-webmvc-server` — `HttpWebhookDeliverer` (신규)**

- Spring `RestClient` + `JdkClientHttpRequestFactory` (connect/read timeout 적용)
- 헤더: `Content-Type: application/json`, `X-Cms-Timestamp`, `X-Cms-Event-Id`, `Idempotency-Key`, `X-Cms-Signature`(secret이 있을 때만)
- 응답: 2xx → success, 그 외 → `RestClientResponseException`으로 응답 코드/본문 기록
- 타임아웃·연결 실패 → `success=false`, `statusCode=null`, 예외 요약 메시지
- 응답 본문 8KB 제한, 타임아웃·연결 실패를 서로 구분

**`now-cms-service-default` — 워커 2종 (신규)**

- `CmsWebhookWorkerCondition` — `now.cms.webhook.worker.enabled`. `Condition` 직접 구현 (spring-boot-autoconfigure 미의존, #77 선례)
- `CmsWebhookWorker` — `now.cms.webhook.worker.comp-oids` / `limit` / `fixed-delay` / `stale-threshold`
  - 매 주기마다 먼저 `recoverStale` → `processDue`
  - **워커는 트리거만 담당** — 서비스에 위임
  - 회사별 실패 격리

### 단계 4: GraphQL·InterService·REST 계약 연결

- GraphQL service 2종 + controller 4종 — tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입, mutation `inputToDTO`가 클라이언트 `comp_oid`를 덮어씀
- `cms.graphqls`에 타입 8종 신설 (`CmsWebhook`, `CmsWebhookInput`, `CmsWebhookEvent`, `CmsWebhookEventInput`, `CmsWebhookQuery`, `CmsWebhookPageResult`, `CmsWebhookMutation`, `CmsWebhookEventQuery`, `CmsWebhookEventPageResult`, `CmsWebhookEventMutation`) — 기존에 타입 자체가 없었음
- InterService capability 2종 (`listWebhooks`, `listWebhookEvents`) — `DefaultCmsContentInterService` 생성자 12개 인자로 변경
- persistence REST endpoint 쌍 — webhook 4쌍 + webhook_event 7쌍

### 단계 5: 테스트·검증 및 문서 반영

**테스트 (신규 7개 클래스 + InterService 보강)**

| 테스트 클래스 | 건수 | 내용 |
| --- | --- | --- |
| `CmsWebhookSignatureTest` | 14 | 서명 결정성·길이 64 hex·타임스탬프/본문/secret별 차이·verify 대칭성·변조 거부·secret 부재 시 null/false |
| `DefaultCmsWebhookServiceTest` | 30 | **http://·ftp://·스킴 없음·형식 오류 URL 거부**, https 허용, 필수값·길이 4종 초과, event_types 정규화(대소문자·trim·중복 제거), retry/timeout 기본값·범위, 이름 중복, **조회 응답 secret 미노출**, edit 시 secret 유지, disable 멱등 |
| `DefaultCmsWebhookEventServiceTest` | 30 | **상태 전이 맵 5종**(PENDING→SUCCESS 금지 / DELIVERING→PENDING 금지 / DELIVERING→DELIVERING 금지 / SUCCESS 최종), enqueue 구독 선별·빈 구독=전체·중복 방지·잘못된 타입 거부, claim/completeSuccess/completeFailure/retry, **processDue 성공·전달자 미주입 FAILED·웹훅 비활성 FAILED·재시도 소진 FAILED·백오프 재예약·부분 실패 격리**, recoverStale 회수, 백오프 지수 계산 |
| `CmsWebhookWorkerTest` | 8 | compOid 파싱·기본값·빈 목록 no-op·회사별 처리·한 회사 실패 격리·stale 회수 실패 격리·위임 |
| `CmsWebhookPersistenceTest` | 13 | tenant 범위 조회·활성 분리·이름 중복·listDue(listByStatus/listByWebhook)·정렬·stale 조회·멱등 사전 검사·완료 이벤트 제외·row lock 조회 |
| `CmsWebhookGqlControllerTest` | 11 | 서버 소유 tenant 주입 8종·클라이언트 tenant 무시·미로그인 시 null |
| `HttpWebhookDelivererTest` | 11 | **실제 HTTP 서버 기동** — 2xx 성공·4xx/5xx 실패·연결 실패·서명 헤더 검증·타임스탬프·Event-Id/Idempotency-Key·secret 부재 시 미서명·응답 본문 제한·잘못된 요청 |
| `DefaultCmsContentInterServiceTest` | 25 → 27 | capability 2종 위임 추가 |

**문서 갱신** — `now-cms/GLOSSARY.md`

- §5.4 웹훅 전달 상태 보강 (5.4.1~5.4.9 신설): 상태 전이 맵, 전달 선점·중복 방지, 재시도 정책, 고아 `DELIVERING` 회수, 부분 실패, endpoint 등록 규칙, HMAC 서명 정책, 포트 추상화, 이벤트 생성 규칙
- §11.2 보안 원칙 보강 (secret 제외·타이밍 안전 비교·포트 추상화)
- §13.2 검증 표 `Webhook` 행 보강
- §15 신규 질문 26~32번 등록 (UNIQUE 부재 경쟁, 자동 브로드캐스트, secret 암호화, SSRF, 화이트리스트, payload 한도, 사용자 정의 이벤트 타입)

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsWebhookSignature.java`(신규), `CmsWebhookDeliveryRequest.java`(신규), `CmsWebhookDeliveryResult.java`(신규) |
| service | `CmsWebhookService.java`, `CmsWebhookEventService.java`, `CmsWebhookDeliverer.java`(신규) |
| service-default | `DefaultCmsWebhookService.java`, `DefaultCmsWebhookEventService.java`, `CmsWebhookWorker.java`(신규), `CmsWebhookWorkerCondition.java`(신규) |
| persistence | `CmsWebhookRepository.java`, `CmsWebhookEventRepository.java` |
| persistence-jpa | `CmsWebhookEntity.java`, `CmsWebhookEventEntity.java`, `CmsWebhookJPARepository.java`, `CmsWebhookEventJPARepository.java`, adapter 2종 |
| persistence-rest | `CmsWebhookRestRepository.java`, `CmsWebhookEventRestRepository.java` |
| persistence-rest-controller | controller 2종 |
| graphql | `CmsWebhookGqlService.java`, `CmsWebhookEventGqlService.java`, `DefaultCmsWebhookGqlService.java`, `DefaultCmsWebhookEventGqlService.java`, controller 4종, `cms.graphqls` |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| webmvc-server | `HttpWebhookDeliverer.java`(신규) |
| 테스트 | 7개 신규 클래스 + `DefaultCmsContentInterServiceTest` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

`now-cms`의 cmm, service, service-default, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공. (13개 모듈)

### 4.2 테스트

**673 tests 성공** — #81 완료 시점 554개 + #82 신규 119개.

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
| **#82 소계** | **119** |

### 4.3 회귀 검증

`#81`까지의 기존 CMS 테스트 554개가 모두 통과했다. 주요 회귀 항목:

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsPreviewTokenHashTest` (#81) | 7 |
| `DefaultCmsPreviewTokenServiceTest` (#81) | 37 |
| `CmsPreviewTokenPersistenceTest` (#81) | 11 |
| `CmsPreviewTokenGqlControllerTest` (#81) | 7 |
| `CmsPreviewTokenPublicControllerTest` (#81) | 4 |
| `DefaultCmsContentMediaRefServiceTest` (#80) | 40 |
| `CmsContentMediaRefPersistenceTest` (#80) | 11 |
| `CmsContentMediaRefGqlControllerTest` (#80) | 9 |
| `FlmMediaValidatorTest` (#80) | 8 |
| `CmsBoardPathTest` (#78) | 28 |
| `DefaultCmsBoardServiceTest` (#78) | 34 |
| `DefaultCmsContentBoardServiceTest` (#78) | 24 |
| `CmsBoardPersistenceTest` (#78) | 21 |
| `CmsBoardGqlControllerTest` (#78) | 18 |
| `CmsTaxonPathTest` (#79) | 15 |
| `DefaultCmsTaxonServiceTest` (#79) | 34 |
| `DefaultCmsContentTaxonServiceTest` (#79) | 21 |
| `CmsTaxonPersistenceTest` (#79) | 16 |
| `CmsTaxonGqlControllerTest` (#79) | 17 |
| `CmsRoutePathTest` (#76) | 18 |
| `DefaultCmsRouteServiceTest` (#76) | 34 |
| `CmsRoutePersistenceTest` (#76) | 10 |
| `CmsRouteGqlControllerTest` (#76) | 7 |
| `CmsContentPubEventWorkerTest` (#77) | 8 |
| `DefaultCmsContentPubEventServiceTest` (#77) | 29 |
| `DefaultCmsContentWorkflowTest` (#75) | 19 |

### 4.4 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- **이벤트 자동 브로드캐스트를 구현하지 않았다.** 이벤트 생성은 `enqueue` 명시 호출이다. 자동화는 outbox 패턴이 필요하고 트랜잭션 경계 문제가 생긴다. §15 질문 27번.
- **`webhook_secret`을 평문 저장한다.** 암호화는 키 관리·회전 정책 정리에 달려 있다. §15 질문 28번.
- **SSRF 방어가 없다.** HTTPS만 요구하고 사내 주소도 허용한다. 내부망 전용 endpoint 사용 케이스가 있어서 허용했다. §15 질문 29·30번.
- **`now_cms_webhook_event`에 UNIQUE 제약이 없다.** 멱등성은 서비스 사전 검사로만 방어한다. 동시 생성 경쟁이 남아 있다. §15 질문 26번.
- **`deliverer` 포트가 없을 때 매 건이 `FAILED`로 재예약된다.** 전달 시도가 반복된다. 포트가 없는 환경에서는 워커를 비활성화하는 것이 올바른 운영이다.
- **재시도 시 `error_message`가 덮어써진다.** 최신 시도 원인이 남지만 누적 실패 이력은 없다. 실패 이력을 모두 남기려면 별도 이력 테이블이 필요하다.
- **`payload` 크기 한도를 두지 않았다.** `payload`는 `TEXT`라 DB가 받지만 큰 payload는 전달 지연과 메모리 사용을 유발한다. §15 질문 31번.
- **`event_types`는 `CmsConst.WebhookEventType`의 8종만 허용한다.** 사용자 정의 타입은 거부된다. §15 질문 32번.
- **now-am 권한 문자열이 아직 확정되지 않았다**(#75~#81과 동일). 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 문자열 연동은 후속 보안 이슈에서 처리한다.
- **실제 다중 인스턴스 동시 전달 스레드 테스트는 추가하지 않았다.** row lock 선점은 검증했으나 동시성 스레드 테스트는 미구현이다.
- **`retry` 수동 재시도는 GraphQL에만 있다.** REST에는 없다.

## 6. 승인 요청

단계 1~5의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
