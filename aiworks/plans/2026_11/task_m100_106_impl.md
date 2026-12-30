# CMS 웹훅 endpoint·전달 워커 구현 구현계획서

> 본 문서는 `aiworks/plans/2026_11/task_m100_106.md`(수행계획서 v1)의 **구현계획서**다.
> 모드: **BATCH** — front matter `mode: BATCH`, `batch.approved_stages: 1-6`.
> **사용자 승인("승인. BATCH 모드 변경해서 끝까지 작업", 2026-11-09)에 따라 Stage 1~6 이 자동 진행된다.**

## 1. 단계 개요

| Stage | 제목 | 산출물 | 검증 | 커밋 메시지 |
| --- | --- | --- | --- | --- |
| 1 | 전달 규칙 계층 + 상태 축·제약 확인 | `CmsWebhookGuard` 신규 · 엔티티 index 반영 · 테스트 3종 | cmm·service-default·persistence-jpa 신규 테스트 | `feat(cms): #106 Stage 1 웹훅 전달 규칙 계층과 제약 반영` |
| 2 | endpoint 관리 서비스 | `CmsWebhookService` 확장 · `DefaultCmsWebhookService` 규칙 구현 · 테스트 | 서비스 단위 테스트 | `feat(cms): #106 Stage 2 웹훅 endpoint 관리 서비스 구현` |
| 3 | 이벤트 생성·선점·전달 파이프라인 | `CmsWebhookEventService` 확장 · `DefaultCmsWebhookEventService` · `CmsWebhookDeliverer` 포트 · 테스트 | 서비스 단위 + H2 통합 | `feat(cms): #106 Stage 3 웹훅 이벤트 생성·선점·전달 파이프라인 구현` |
| 4 | 전달 워커 + 실행 모듈 전달 클라이언트 | `CmsWebhookWorker` · `HttpWebhookDeliverer` · 워커 프로퍼티 · 통합 테스트 | 워커 통합 테스트 | `feat(cms): #106 Stage 4 웹훅 전달 워커와 실행 모듈 전달 클라이언트` |
| 5 | 공개 계약(GraphQL) + UI 등록 | SDL operation(`retry` 등) · GraphQL 서비스·컨트롤러 · UI gql 등록 · 테스트 | 컨트롤러 테스트 + 관리자 서버 스키마(조건부) | `feat(cms): #106 Stage 5 웹훅 GraphQL 공개 계약과 UI 등록` |
| 6 | 회귀 · GLOSSARY 현행화 · 최종 결과보고서 | `GLOSSARY.md` §5.4 현행화 · 회귀 · `graphify update .` · 최종 보고서 · todos | `:now-cms:test` 기준선 비교 | `docs(cms): #106 Stage 6 회귀 검증과 GLOSSARY 현행화` |

- 각 Stage 1 커밋. 검증 실패 시 **그 Stage 커밋을 만들지 않고** 해당 Stage 에서 수정·재검증한다.
- Stage 간 파일 스코프는 겹치지 않는다. Stage 3·4 는 서비스 계층을 공유하므로 **순차 실행**한다.

## 2. Stage 상세

### Stage 1 — 전달 규칙 계층 + 상태 축·제약 확인

**작업**
1. `CmsWebhookSignature`(cmm) 확인 — `sign`/`verify`/`signingInput` 이 GLOSSARY §5.4.7 을 충족하는지(입력 `timestamp + "." + body`, 값 `sha256=<hex>`, `MessageDigest.isEqual` 비교) 확인하고, 필요한 최소 보강만 한다.
2. `CmsConst.Webhook`·`WebhookEventStatus`·`WebhookEventType`·`WebhookRetry` 는 **값을 변경하지 않는다**. 필요한 상수 추가만 최소로 한다.
3. `CmsWebhookGuard`(신규, `now-cms-service-default/.../service/util/`):
   - endpoint 등록 규칙: URL 스킴(HTTPS만), URL·이름·secret·구독목록 길이, `timeout_ms` 범위, `retry_count` 음수 방지.
   - 구독 목록 정규화: CSV → trim → 대소문자 무시 중복 제거(순서 유지). 빈 값은 전체 구독.
   - 상태 전이 검증: `CmsConst.WebhookEventStatus.isAllowedTransition` 래퍼 + `PENDING`/`DELIVERING`/`SUCCESS`/`FAILED` 값 검증.
   - 응답 본문 길이 자르기(8192).
   - 순수 검증 유틸(I/O 없음), 예외는 `CmException(CmErrorCode.X, new String[]{...})`.
4. `CmsWebhookEntity` 에 `@Index(name="idx_now_cms_webhook_comp_status", columnList="comp_oid,item_status")`, `CmsWebhookEventEntity` 에 `@Index` 2건(`idx_now_cms_webhook_event_comp_delivery` = `comp_oid,webhook_oid,status,scheduled_time`, `idx_now_cms_webhook_event_comp_pending` = `comp_oid,status,scheduled_time`) 반영. **UNIQUE 는 추가하지 않는다**(DBML 에 없음).
5. 테스트 3종(T1~T3).

### Stage 2 — endpoint 관리 서비스

**작업**
1. `CmsWebhookService`(SPI) 확장: `disable(oid)` · `enable(oid)` · `listByEventType(String eventType)` — 각각 한국어 javadoc.
2. `DefaultCmsWebhookService`:
   - `add`/`edit` 는 base 계약을 유지하되 규칙 적용: URL HTTPS 검증·길이·이름·구독 목록 정규화·`retry_count`/`timeout_ms` 기본값·범위.
   - `edit` 시 `webhookSecret` 이 null 이면 **기존 값 유지**.
   - **조회 응답에서 secret 제외**: 조회/목록 DTO 변환 시 `webhookSecret` 을 null 로 만든다(마스킹이 아니라 제외).
   - `disable`/`enable` : `item_status` 전환. `listByEventType` : `ENABLED` + 구독 일치(구독이 비어 있으면 전체 구독).
3. 테스트(T4).

### Stage 3 — 이벤트 생성·선점·전달 파이프라인

**작업**
1. `CmsWebhookDeliverer`(신규, `now-cms-service`): 전달 요청/응답을 표현하는 **포트**. 요청에는 url·body·headers·timeoutMs, 응답에는 statusCode·body·errorMessage 를 담는다. HTTP 라이브러리 타입을 노출하지 않는다.
2. `CmsWebhookEventService`(SPI) 확장: `enqueue(compOid, eventType, payload)` · `processDue(limit)` · `claim(oid)` · `completeSuccess(oid, statusCode, body)` · `completeFailure(oid, statusCode, body, errorMessage)` · `retry(oid)` · `listByWebhook(webhookOid)`.
3. `DefaultCmsWebhookEventService`:
   - `enqueue`: 구독 대상 조회 → 없으면 이벤트 생성 없이 종료. 동일 `(webhook_oid, event_type, payload)` 가 `PENDING`/`DELIVERING` 이면 생성 금지. 생성 시 `status=PENDING`, `scheduled_time`=현재 시각(즉시), `retry_count=0`.
   - `processDue(limit)`: due 후보(`status=PENDING` 이고 `scheduled_time` 이 null 또는 현재 이하) 조회 → **건별** 선점·전달·기록. 한 건 실패가 배치 전체를 중단시키지 않는다.
   - `claim`: row lock(`@Lock(PESSIMISTIC_WRITE)`)으로 `PENDING→DELIVERING` 원자 전이. 이미 선점된 건은 건너뛴다.
   - 전달 시 HMAC 헤더 구성(`X-Cms-Signature`/`X-Cms-Timestamp`/`X-Cms-Event-Id`/`Idempotency-Key`), POST + `Content-Type: application/json`.
   - 2xx → `SUCCESS` + `delivered_time` 기록. 그 외 → `FAILED` + `response_status_code`·`response_body`(8192 잘림)·`error_message` 기록.
   - 실패 시 `webhook.retry_count` 이내면 `CmsConst.WebhookRetry.delayMillis(n)` 로 `scheduled_time` 재예약하고 `FAILED→PENDING` 전이(상태 이력 유지). 횟수 초과 시 `FAILED` 유지.
   - payload 없음·웹훅 없음·비활성 웹훅 → `FAILED` 기록.
   - **포트가 없으면 전달을 수행하지 않고 `FAILED` 로 기록**한다.
   - 고아 `DELIVERING` 회수: `scheduled_time` 이 임계(10분) 이전인 `DELIVERING` 행을 `PENDING` 으로 되돌린다.
   - `retry`(수동): `FAILED` 만 대상. `scheduled_time`=현재, `retry_count` +1.
4. 영속 계층: 조회는 **SearchParam 우선**(AGENTS.md §5 규칙 7). 선점 row lock 과 `scheduled_time IS NULL OR <= now` + LIMIT 은 `@Query` JPQL 사용(발행 이벤트 JPQL 선례). 파생 쿼리 메서드는 만들지 않는다.
5. 테스트(T5·T6).

### Stage 4 — 전달 워커 + 실행 모듈 전달 클라이언트

**작업**
1. `CmsWebhookWorker`(신규, `now-cms-service-default/.../service/worker/`): `@Scheduled` + `now.cms.webhook.worker.enabled`(기본 false) 게이트 + `fixed-delay`(기본 60000) + `limit`(기본 100). **트리거만** 담당하고 `processDue` 에 위임. tenant 루프 없음.
2. `HttpWebhookDeliverer`(신규, `now-cms-webmvc-server`): JDK `java.net.http.HttpClient` 로 POST 전송, `timeout_ms` 적용, 상태 코드·본문·예외 메시지를 반환. `now-cms-webmvc-server` 가 이미 web 스택을 보유하므로 별도 의존성은 추가하지 않는다.
3. `now-cms-webmvc-server/application.yml` 에 `now.cms.webhook.worker.*` 3종 추가(기본값 명시).
4. 테스트(T7): 워커가 중복 전달하지 않는지(2개 워커 동시 실행), 건별 실패 격리, `enabled=false` 에서 실행되지 않는지, 고아 `DELIVERING` 회수.

### Stage 5 — 공개 계약(GraphQL) + UI 등록

**작업**
1. SDL 추가:
   - `cms.webhook.graphqls` : `CmsWebhookMutation` 에 `disable(oid: String!): CmsWebhook` · `enable(oid: String!): CmsWebhook`
   - `cms.webhookevent.graphqls` : `CmsWebhookEventMutation` 에 `retry(oid: String!): CmsWebhookEvent`, `CmsWebhookEventQuery` 에 `listByWebhook(webhookOid: String!): [CmsWebhookEvent]`
   - **기존 필드는 삭제하지 않는다.** 관리자 서버 `CmsGraphqlSchemaTest` 가 요구하는 `retry` operation 을 선언해 baseline 잔존 실패를 해소한다.
2. GraphQL 서비스 SPI·구현·컨트롤러 매핑(각각 한국어 javadoc).
3. WebUI gql 등록 2개 파일(`innerJS.gql.setQuery`). **등록만** 하고 `dist/` 는 건드리지 않는다.
4. 테스트(T8·T9).

### Stage 6 — 회귀 · GLOSSARY 현행화 · 최종 결과보고서

**작업**
1. 회귀: **5개 테스트 보유 모듈**을 명시해 실행한다(`:now-cms:test` 는 NO-SOURCE 이므로 사용하지 않는다) — 기준선 392건 대비 초과 실패 0건.
2. `now-cms/GLOSSARY.md` §5.4 현행화 — 구현된 실제 동작(상태 전이·선점·재시도·고아 회수·HMAC·포트·enqueue·공개 operation)과 문서 차이를 갱신. **GLOSSARY 를 구현에 뒤집어쓰지 않는다.**
3. `graphify update .` 실행(사용 가능 시). 실패 시 보고하고 일반 탐색으로 대체.
4. `aiworks/working/2026_11/task_m100_106_stage6.md` · `aiworks/report/2026_11/task_m100_106_report.md` 작성(자동 승인 Stage 목록과 직접 승인 Stage 목록 구분 — `references/batch-mode.md` §7) · `aiworks/todos/2026_11/todo_20261109.md` #106 행 갱신.

## 3. 허용 파일 목록

수행계획서 `aiworks/plans/2026_11/task_m100_106.md` §5 의 **허용 파일 목록이 그대로 적용**된다. 목록 밖 파일 변경이 필요해지면 **Stage 커밋을 만들지 않고** Batch 강제 중단 조건 2 로 처리한다.

## 4. 검증 환경 확정 (2026-11-09)

```powershell
$env:JAVA_HOME='C:\dev\jdk\jdk25'; $env:GRADLE_USER_HOME='C:\gh2'
$env:Path="C:\dev\jdk\jdk25\bin;$env:Path"
./gradlew -I C:\Users\이원준\AppData\Local\Temp\opencode\mem-only.init.gradle --offline --no-daemon "-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8" <TASK>
```

- `spotlessCheck` 만은 **기본 GRADLE_USER_HOME**(한글 경로) + `--offline` 으로 실행한다.
- 내부 Nexus(`192.168.11.9:8888`)는 도달 불가 → **항상 `--offline`**.
- `now-cm-webui` `dist/` 재생성 태스크는 **제외**하고, 필요 시 `-x` 로 개별 제외한다.

## 5. 커밋 규칙

- Stage 별 1개 커밋. 허용 파일만 `git add` 한다.
- 커밋 메시지: `feat(cms): #106 Stage N <설명>` / `docs(cms): #106 Stage N <설명>`.
- 통합(`local/task106` → `local/devel` → `devel`)과 `origin/devel` push, Issue 종료는 **사용자 승인 후** 수행한다.
