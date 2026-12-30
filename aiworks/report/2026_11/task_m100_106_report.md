# CMS 웹훅 endpoint·전달 워커 구현 최종 결과보고서

> Issue: [#106](https://github.com/NowOne/now-msa/issues/106) `[CMS] 웹훅 endpoint·전달 워커 구현`
> Provider/프로젝트: `github` / `NowOne/now-msa` · 마일스톤 `V1.0.0`(=`m100`) · 브랜치 `local/task106`
> 수행계획서 v1(+v1.1~v1.3 개정) · 구현계획서 v1 · 실행 모드: **BATCH**(`approved_stages: 1-6`)

## 1. 작업 개요

`now_cms_webhook`(endpoint 관리)와 `now_cms_webhook_event`(전달 이력) 위에 **endpoint 등록 규칙 계층 + 전달 파이프라인 + 전달 워커 + GraphQL 공개 계약**을 구현했다.

- 착수 시점: DBML 정의 + 생성 기본 CRUD + 상수(`CmsConst.Webhook`·`WebhookEventStatus`·`WebhookEventType`·`WebhookRetry`) + HMAC 유틸(`CmsWebhookSignature`)만 존재했고 **규칙·전달·워커·공개 계약·테스트가 전무**했다. (#82 구현은 `7cf8bac1f` 소스 초기화로 삭제된 상태)
- 종료 시점: endpoint 규칙·멱등 이벤트 생성·row lock 선점·HMAC 서명 전달·지수 백오프 재시도·고아 회수·수동 retry·GraphQL operation 4종·테스트 53건이 갖춰졌다.

## 2. 구현 내용

### 2.1 endpoint 등록 규칙
- `CmsWebhookGuard`(서비스 계층 순수 검증 유틸): **HTTPS 만 허용**, DBML 최대 길이(100/500/256/500), `timeout_ms` 범위[1000,600000]·기본 30000, `retry_count` 기본 3, 구독 목록 CSV 정규화(대소문자 무시·trim·중복 제거·**순서 유지**·빈 값=전체 구독), 상태 전이 검증, 응답 본문 8KB 절단, 서명 헤더 구성.
- `DefaultCmsWebhookService`: 부분 수정에서 미지정 값 보존(**secret 포함**), 논리 삭제(`DELETED` 마킹으로 전달 이력 FK 보존), `listByEventType` 구독 판정.

### 2.2 전달 파이프라인
- `CmsWebhookDeliverer` 포트(`now-cms-service`) — HTTP 타입 미노출. 실제 구현 `HttpWebhookDeliverer` 는 실행 모듈(`now-cms-webmvc-server`, JDK `HttpClient`).
- `CmsWebhookEventService`: `enqueue`(명시 호출·멱등 사전 검사) · `processDue` · `claim`(row lock) · `completeSuccess`/`completeFailure` · `retry`(수동) · `listByWebhook`.
- 상태 축은 `CmsConst.WebhookEventStatus.ALLOWED_TRANSITIONS` 단일 SSOT — `PENDING→SUCCESS`·`DELIVERING→PENDING` 직행·`DELIVERING→DELIVERING` 은 **전부 거부**.
- 재시도는 **지수 백오프**(base 1분·max 1시간)로 `scheduled_time` 재예약, 횟수 초과 시 `FAILED` 유지(수동 `retry` 대기).
- 고아 `DELIVERING`(임계 10분) 회수, 건별 격리, 포트 부재·비활성 웹훅·payload 누락 → `FAILED` 기록.

### 2.3 보안
- **`webhook_secret` 은 저장 경로에서만 사용**하고 조회 응답·**GraphQL 출력 타입(`CmsWebhook`)**·**관리 화면 정의**에서 **제외**했다(마스킹이 아니라 제외). 입력 타입은 유지(쓰기 전용).
- HMAC-SHA256 over `timestamp + "." + body`, 값 `sha256=<hex>`, 비교는 `MessageDigest.isEqual`. 헤더 `X-Cms-Signature`·`X-Cms-Timestamp`·`X-Cms-Event-Id`·`Idempotency-Key`.

### 2.4 공개 계약
- `cmsWebhook.disable`·`cmsWebhook.enable`, `cmsWebhookEvent.retry`·`cmsWebhookEvent.listByWebhook`.
- **관리자 서버 `CmsGraphqlSchemaTest` 의 baseline 잔존 실패(`retry` operation 부재)가 해소**되어 **4/4 통과**했다.

## 3. 설계 결정 요약

| # | 결정 | 근거 |
|---|---|---|
| D1 | 전달 상태 축 = `CmsConst.WebhookEventStatus.ALLOWED_TRANSITIONS` 단일 SSOT | GLOSSARY §5.4.1 |
| D2 | 규칙은 서비스 계층 `CmsWebhookGuard` | `CmsPreviewTokenGuard` precedent |
| D3 | endpoint SPI = `disable`/`enable`/`listByEventType` | Issue 범위 |
| D4 | 이벤트 SPI = `enqueue`/`processDue`/`claim`/`completeSuccess`/`completeFailure`/`retry`/`listByWebhook` | GLOSSARY §5.4.9 |
| D5 | 멱등 = 서비스 사전 검사 `(webhook_oid, event_type, payload)` | GLOSSARY §5.4.2 (DB UNIQUE 없음) |
| D6 | `CmsWebhookWorker` 는 `@Value` 런타임 게이트 트리거, tenant 루프 없음 | `CmsContentPubEventWorker` 선례 + 단일 스키마 |
| D7 | 선점은 row lock(`PESSIMISTIC_WRITE`) | GLOSSARY §5.4.2 |
| D8 | 전달은 포트 추상화, 실제 구현은 실행 모듈, 포트 부재 시 `FAILED` | GLOSSARY §5.4.8 |
| D9 | HMAC 서명은 `CmsWebhookSignature` 재사용 | GLOSSARY §5.4.7 |
| D10 | 재시도 = 지수 백오프 예약, 횟수 초과 시 `FAILED` 유지 | GLOSSARY §5.4.3 |
| D11 | 고아 `DELIVERING` 회수(임계 10분) | GLOSSARY §5.4.4 |
| D12 | 건 단위 격리, 실패를 조용히 버리지 않음 | GLOSSARY §5.4.5 |
| D13 | secret 은 쓰기 전용, 응답·출력 타입·화면에서 제외 | GLOSSARY §5.4.6 + 보안 규칙 |
| D14 | 구독 목록 정규화, 빈 값 = 전체 구독 | GLOSSARY §5.4.6 |
| D15 | GraphQL operation `retry` 포함 | 관리자 서버 테스트 요구 |
| D16 | 조회는 `SearchParam` 우선, 표현 불가 구간만 `@Query` JPQL | AGENTS.md §5 java 규칙 7 |
| D17 | 선언적 `@Transactional` 만 사용, 건별 독립 커밋 | AGENTS.md §5 |
| D18 | 단일 스키마, `compOid` 는 저장 속성 | AGENTS.md §5 Multi-Tenant Architecture |
| D19 | DBML 무변경, 인덱스 3건만 엔티티 반영 | §3.2 표 |
| D20 | 응답 본문 8KB 절단 | `CmsConst.Webhook` |

## 4. 커밋 이력

| 커밋 | 내용 |
|---|---|
| `301fe45c5` | 수행계획서 v1 + 구현계획서 v1 (Batch 모드) |
| `a4d3ffba0` | 수행계획서 v1.1 — secret 노출 제거 항목(SDL 출력 타입·관리 화면) 허용 목록 보강 |
| `35449ce24` | 회귀 명령 정정(`:now-cms:test` NO-SOURCE) |
| `ee8a07b6c` | Stage 1 전달 규칙 계층 + 제약 |
| `8f8c3890d` | Stage 2 endpoint 관리 서비스 |
| `6e5ba7e35` | Stage 3 이벤트 생성·선점·전달 파이프라인 |
| `be7151c4c` | Stage 4 전달 워커 + 실행 모듈 전달 클라이언트 |
| `0daa32f4d` | Stage 5 GraphQL 공개 계약 + UI 등록 |

## 5. 검증 결과

| 검증 | 종료 코드 | 결과 |
|---|---|---|
| now-cms 5모듈 회귀 | 0 | **450건 통과 / 실패 0 / 오류 0 / 스킵 0** (cmm 36 · persistence-jpa 36 · service-default 278 · graphql-controller 84 · inter-default 16) |
| 기준선 비교 | - | 착수 시점 **392건** → 종료 **450건**(신규 58건). **초과 실패 0건** |
| `:now-mvc-server:now-admin-mvc-server:test --tests CmsGraphqlSchemaTest` (minify 5종 제외) | **0** | **4/4 통과** — baseline 잔존 실패(`retry` operation 부재) 해소. `dist/` 무변경 |
| `spotlessCheck` (변경 모듈) | 0 | 통과 |
| `graphify update .` | 0 | 코드 그래프 재구축 |

- 회귀는 **오케스트레이터가 독립 재실행**해 확인했다.

## 6. 수락 조건(AC) 충족

| AC | 충족 | 근거 |
|---|---|---|
| AC1 HTTPS 만 허용 | ✅ | `CmsWebhookGuard.validateUrl` |
| AC2 DBML 길이 준수 | ✅ | 가드 최대 길이 검사 |
| AC3 구독 정규화 | ✅ | 대소문자 무시·trim·중복 제거·순서 유지·빈 값=전체 구독 |
| AC4 timeout/retry 기본값·범위 | ✅ | 30000/3 기본, [1000,600000] 범위 |
| AC5 secret 미노출·edit 유지 | ✅ | 응답·출력 타입·화면 제외, edit null → 기존 유지 |
| AC6 disable/enable | ✅ | `item_status` 전환 |
| AC7 상태 전이 맵 준수 | ✅ | `validateTransition` — 금지 전이 전부 거부 |
| AC8 row lock 선점 | ✅ | `@Lock(PESSIMISTIC_WRITE)` |
| AC9 중복 전달 0 | ✅ | 워커 통합 테스트(2 워커 동시 실행) |
| AC10 HMAC 헤더·서명 | ✅ | `CmsWebhookSignature` + `buildHeaders` |
| AC11 2xx 성공·그 외 실패 기록 | ✅ | `delivered_time`·응답 코드·본문(8KB)·오류 메시지 |
| AC12 백오프 재예약·횟수 초과 정지 | ✅ | `delayMillis` · `webhook.retry_count` |
| AC13 건별 격리·FAILED 기록 | ✅ | 통합 테스트 |
| AC14 고아 `DELIVERING` 회수 | ✅ | 임계 10분 기준 |
| AC15 멱등 사전 검사 | ✅ | `(webhook_oid, event_type, payload)` |
| AC16 워커 기본 비활성 | ✅ | `enabled:false` + 런타임 게이트 |
| AC17 수동 `retry` | ✅ | `FAILED` 전용, `retry_count` +1 |
| AC18 H2 인덱스 3건 | ✅ | `CmsWebhookConstraintTest` |
| AC19 관리자 서버 잔존 실패 해소 | ✅ | 4/4 통과 |
| AC20 회귀 기준선 초과 실패 0 | ✅ | 450건 / 실패 0 |

## 7. 승인 이력

| 종류 | 상태 | 출처 |
|---|---|---|
| 수행계획·구현계획 | APPROVED | 사용자 "승인. BATCH 모드 변경해서 끝까지 작업" (2026-11-09) |
| Batch 사전 일괄 승인 | APPROVED | 동일 문구 · `approved_stages: 1-6` |
| Stage 1~5 | APPROVED(자동) | 사전 일괄 승인(계획서 v1 §4) |
| 설계 조정(secret 접근) | APPROVED(직접) | escalate 회신 — 내부 전달 경로만 persistence 원문 조회 |
| 최종 승인 | **APPROVED** | 사용자 "승인. BATCH 모드 변경해서 끝까지 작업" (2026-11-09) | 2026-11-09 |
| 통합(merge·push) | **APPROVED** | 동일 승인 문구("끝까지 작업"에 통합 포함) | 2026-11-09 |
| Issue 종료 | **APPROVED** | 동일 승인 문구 | 2026-11-09 |

## 8. 잔여 위험·후속

1. **DB UNIQUE 부재** — 멱등은 사전 검사만이라 동시 enqueue 경쟁이 남는다(GLOSSARY §15 질문 26번).
2. **전달 직후 프로세스 중단** 시 재전달 가능성이 있다(재시도 정책이 흡수).
3. **HTTP 응답 전체 수신 후 절단** — 수신 메모리 상한은 별도 과제(질문 31번).
4. **SSRF 방어·URL 화이트리스트 미구현**(질문 29·30번) — HTTPS 강제만 적용.
5. **`webhook_secret` 평문 저장**(질문 28번) — 암호화는 별도 이슈.
6. **기존 결함**: `now-cms-webmvc-server` 의 `FlmMediaValidatorTest.java` 포맷 위반(`380ef6533` 기존). Batch 금지 동작(범위 밖 자동 재포맷)에 따라 미수정 → 해당 모듈 `spotlessCheck` 은 계속 실패한다.
7. **외부 endpoint 실호출·운영 시나리오 미검증** — 검증은 H2 + 목/로컬 서버 기준. 운영 검증은 #108.
8. **`now-cms-inter` 공개 조회 API 부재** — DBML 헤더의 `CmsWebhookInterService` 표기와 불일치(#107·#108).
9. **자동 브로드캐스트(outbox) 미구현** — `enqueue` 는 명시 호출만(질문 27번).
10. **다중 스키마 동작 미검증** — 단일 스키마 기준(AGENTS.md §5).

## 9. 통합·Issue 종료 기록

- **통합**: `local/task106` → `local/devel` 병합(`29deb843d`) → `devel` 병합(`9b299d0ef`) → `origin/devel` push 완료. `local/task106`·`local/devel` 은 로컬 전용이며 push 는 `devel` 만 수행했다.
- **Issue 종료**: `gh issue close 106` 로 구현 요약 코멘트(`issuecomment-6741698732`) 부착 후 종료(2026-11-09T13:50:39Z). Milestone `V1.0.0`(=`m100`).
- **미실행으로 남긴 검증**: `:now-mvc-server:now-admin-mvc-server:test` 전체, `:now-cm:now-cm-gen:test`, 루트 `build`/`test`, GenTest 재실행, **실제 외부 endpoint 호출**, 운영 DB 접근, 다중 스키마 동작 검증(#108).
