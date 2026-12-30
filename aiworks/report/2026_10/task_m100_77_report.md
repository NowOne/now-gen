# CMS 예약 발행·발행 이벤트 워커 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#77](https://github.com/NowOne/now-msa/issues/77) `[CMS] 예약 발행·발행 이벤트 워커 구현`
- 브랜치: `local/task77`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_77.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_77_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_77_stage1.md`

## 2. 목표와 결과

즉시/예약 발행을 `now_cms_cnt_pub_evt`의 단일 상태 축(`pub_status`)으로 관리하고, 중복 실행 없이 안정적으로 발행 이력을 남기는 것이 목표였다.

최종적으로 다음 동작이 구현되었다.

1. 발행 이벤트의 예약·즉시 발행 등록이 제공되고, `sched_key` 중복이 DB UNIQUE로 차단된다.
2. `SCHEDULED → RUNNING → PUBLISHED/FAILED` 전이와 `UNPUBLISHED`/`CANCELED` 처리가 단일 상태 축에서 이루어진다.
3. 만료된 예약 이벤트를 처리하는 워커가 중복 실행 없이 발행한다.
4. 발행 성공 시 `live_rev_oid`와 `cnt_status`가 같은 트랜잭션 경계에서 원자적으로 갱신된다.
5. 실패 시 `error_code`, `error_message`, `failed_time`, `retry_count`가 기록되고, 수동 재큐잉으로 `SCHEDULED`에 복귀한다.
6. 워커 재시작·다중 인스턴스 환경에서도 중복 실행이 억제된다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 같은 예약 이벤트가 중복 발행되지 않는다 | 완료 | `getForUpdate`(PESSIMISTIC_WRITE)로 `SCHEDULED → RUNNING` 원자적 선점. 이미 선점된 이벤트는 건너뛴다. 서비스 테스트 `processDue_shouldSkipAlreadyClaimedEvent`, `publishNow_shouldRejectWhenAlreadyClaimed` |
| 예약/실패/취소/재시도 이력이 상태와 일치한다 | 완료 | `CmsConst.PubStatus.ALLOWED_TRANSITIONS` 단일 전이 맵으로 서비스 계층에서 검증. 상태 전이 매트릭스 테스트 29건 통과 |
| 워커 재시작과 다중 인스턴스 환경에서도 중복 실행이 억제된다 | 완료 | row lock(DB 잠금)은 인스턴스 구분 없이 직렬화. DB UNIQUE `(cnt_oid, sched_key)` 이중 방어. persistence 테스트로 UNIQUE 위반·row lock·due 조회 검증 |
| 발행 성공 시 서비스중 리비전과 콘텐츠 상태가 함께 반영된다 | 완료 | `contentRepository.publishLiveRevision(compOid, cntOid, revOid, PUBLISHED)`가 같은 트랜잭션에서 `live_rev_oid`와 `cnt_status`를 갱신. 서비스 테스트 `publishNow_shouldUpdateLiveRevisionAndStatusAtomically` |

**공통 완료 조건**

- [x] DBML과 엔티티/필드/PK/null/default/index/FK 대응 확인 — `uq_now_cms_cnt_pub_evt_cnt_oid_sched_key` UNIQUE와 INDEX 2종을 `CmsContentPubEventEntity`에 반영
- [x] `cmm` → `persistence` → `service` → `service-default` 계층 계약 일치 — `CmsContentPubEventRepository` SPI 6종, `CmsContentPubEventService` operation 7종
- [x] `inter`, GraphQL, REST/WebMVC 계약과 구현 일치 — InterService capability 4종, GraphQL operation 8종, REST endpoint 6쌍 + content 1쌍
- [x] 정상 테스트와 통합 검증 경로 구축 — 단위 54건 + 통합 10건 + 컨트롤러 9건 + 워커 8건
- [x] 수행계획서 → 승인 → 구현계획서 → 승인 → 단계별 구현·보고 순서 준수

## 4. 확정된 정책

### 4.1 발행 상태 단일 축

DBML v1.4에 따라 `pub_status` 단일 컬럼으로 6개 상태를 관리한다.

| 상태 | 의미 | 허용 전이 |
| --- | --- | --- |
| `SCHEDULED` | 즉시 또는 예약 발행 대기 | `RUNNING`, `CANCELED` |
| `RUNNING` | 워커가 발행 작업을 점유 | `PUBLISHED`, `FAILED` |
| `PUBLISHED` | 발행 성공 | `UNPUBLISHED` |
| `UNPUBLISHED` | 서비스중 리비전의 공개가 해제됨 | 최종 상태 |
| `CANCELED` | 예약 또는 대기 발행 취소 | 최종 상태 |
| `FAILED` | 발행 실패 | 수동 재큐잉으로 `SCHEDULED` 복귀 |

- `retry_count`는 **수동 재큐잉 누적 횟수**다. 워커의 자동 재시도에서 증가하지 않는다.

### 4.2 스케줄 키 `sched_key`

- 기본 형식 `cntOid:scheduledTime`. 예약 시각이 없는 즉시 발행은 `cntOid:immediate`.
- DB UNIQUE `(cnt_oid, sched_key)`가 최종 방어선. 서비스 사전 검사와 DB 제약 위반을 `ALREADY_REGISTERED_VALUE`로 수렴시킨다.
- UNIQUE가 `comp_oid`를 포함하지 않으므로 이벤트 tenant와 대상 콘텐츠 tenant의 일치를 서비스 계층에서 검증한다.

### 4.3 중복 발행 방지 (선점)

1. `pub_status='SCHEDULED'` + `scheduled_time <= now` (또는 `scheduled_time is null`) 이벤트 후보 조회.
2. row lock으로 `SCHEDULED → RUNNING` 원자적 선점.
3. 선점 실패(이미 `RUNNING`/최종 상태)면 건너뜀.
4. 성공 → `PUBLISHED`, 실패 → `FAILED`.

- row lock은 DB 잠금이므로 인스턴스 구분 없이 중복 실행을 억제한다.
- 한 건의 실패가 배치 전체를 중단하지 않도록 건 단위로 처리한다.

### 4.4 발행 성공 시 원자적 갱신

- `live_rev_oid = rev_oid`, `cnt_status = PUBLISHED` 갱신과 이벤트 `PUBLISHED` 전이는 **같은 트랜잭션 경계**에 있다.
- 워커는 이전 `live_rev_oid` 값을 모르기 때문에 일반 `edit` 경로의 불일치 가드를 적용하지 않는 `publishLiveRevision`를 사용한다.

### 4.5 수동 operation

| operation | 허용 시작 상태 | 결과 상태 |
| --- | --- | --- |
| `schedule` | (신규) | `SCHEDULED` |
| `publishNow` | `SCHEDULED`, `FAILED` | `PUBLISHED` |
| `cancel` | `SCHEDULED` | `CANCELED` |
| `unpublish` | `PUBLISHED` | `UNPUBLISHED` |
| `requeue` | `FAILED` | `SCHEDULED` |

- `PUBLISHED`에서 `publishNow` → `INVALID_STATUS`. 재발행은 새 리비전 발행이므로 `SCHEDULED`/`FAILED` 이벤트에 대해 수행한다.
- `cancel`은 `RUNNING`에 적용 불가. 워커가 선점한 이벤트는 취소할 수 없다.
- `requeue`는 `FAILED`에서만 가능하며 `retry_count` 증가 + 실패 정보 초기화를 수행한다.

### 4.6 워커 구조

- `CmsContentPubEventWorker`는 **스케줄 트리거만** 담당하고 `CmsContentPubEventService.processDue(compOid, limit)`에 위임한다.
- `now.cms.pub-event.worker.enabled=true`일 때만 활성화(기본 비활성).
- 설정: `comp-oids`(대상 회사 목록), `fixed-delay`(기본 60000ms), `limit`(기본 100).
- `@ConditionalOnProperty`를 쓰지 않고 `CmsPubEventWorkerCondition`을 직접 구현했다. `now-cms-service-default` 모듈이 `spring-boot-autoconfigure`에 의존하지 않기 때문이다.

## 5. 주요 변경

### 5.1 CMM

- `CmsConst.PubStatus` — 6상태 상수 + `ALLOWED_TRANSITIONS` + `isValid`/`isAllowedTransition`/`isTerminal`
- `CmsConst.PubEventError` — 실패 사유 코드
- `CmsPubEventKey`(신규) — `sched_key` 생성 규칙

### 5.2 Persistence

- `CmsContentPubEventRepository` — tenant 범위 조회/선점 SPI 6종
- `CmsContentRepository` — `publishLiveRevision` 추가
- `CmsContentPubEventEntity` — DBML UNIQUE + INDEX 2종 반영
- `CmsContentPubEventJPARepository` — row lock·due 조회·중복 검사 쿼리 5종
- `CmsContentPubEventJPAdapterRepository` / `CmsContentJPAdapterRepository` — SPI 구현
- `CmsContentPubEventRestRepository` / Controller — endpoint 6쌍
- `CmsContentRestRepository` / Controller — `publishLiveRevision` endpoint 1쌍

### 5.3 Service

- `CmsContentPubEventService` — operation 7종
- `DefaultCmsContentPubEventService` — 상태 전이·중복 방지·원자적 발행·실패 기록·재큐잉
- `CmsContentPubEventWorker`(신규) / `CmsPubEventWorkerCondition`(신규) — 스케줄 트리거

### 5.4 API

- GraphQL: `CmsContentPubEventQuery`(getByTenant/listByContent/due), `CmsContentPubEventMutation`(schedule/publishNow/cancel/unpublish/requeue), 스키마 타입 5종, `Query`/`Mutation` 연결
- GraphQL controller: tenant을 로그인 사용자 정보로 서버 소유 값 주입(클라이언트 입력 무시)
- InterService: `schedulePublish`, `publishNow`, `cancelPublish`, `listPublishEvents`
- `CmsSchedulingConfig`(신규) — `@EnableScheduling`

### 5.5 문서

- `now-cms/GLOSSARY.md` §5.3.1~5.3.5 신설
- `now-cms/GLOSSARY.md` §15 질문 3번 일부 해결, 9번 신규

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, service, service-default, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공.

### 6.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsPubEventKeyTest` | 8 tests 성공 |
| `DefaultCmsContentPubEventServiceTest` | 29 tests 성공 |
| `CmsContentPubEventWorkerTest` | 8 tests 성공 |
| `CmsContentPubEventPersistenceTest` | 10 tests 성공 |
| `CmsContentPubEventGqlControllerTest` | 9 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 6 tests 성공 |
| `CmsRoutePathTest` (#76 회귀) | 18 tests 성공 |
| `DefaultCmsRouteServiceTest` (#76 회귀) | 34 tests 성공 |
| `CmsRoutePersistenceTest` (#76 회귀) | 10 tests 성공 |
| `CmsRouteGqlControllerTest` (#76 회귀) | 7 tests 성공 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 tests 성공 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 tests 성공 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 tests 성공 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 tests 성공 |
| **합계** | **164 tests 성공** (#77 신규 70개, 기존 회귀 94개) |

검증 내용:

- **스케줄 키**: `cntOid:scheduledTime` 생성, 즉시 발행 `:immediate`, null 처리, 길이 제한
- **상태 전이**: `SCHEDULED→CANCELED`, `PUBLISHED→UNPUBLISHED`, `FAILED→SCHEDULED` 허용, `RUNNING→CANCELED`·`PUBLISHED→PUBLISHED`·`SCHEDULED→PUBLISHED` 거부
- **중복 방지**: 동일 `sched_key` 등록 거부, DB UNIQUE 위반, 이미 선점된 이벤트 건너뜀
- **발행 성공**: `RUNNING` 경유 후 `PUBLISHED`, `live_rev_oid`·`cnt_status` 동시 갱신, `published_time`·`published_user` 기록
- **발행 실패**: 콘텐츠 미존재·리비전 미존재·콘텐츠 갱신 실패 → `FAILED` + `error_code` + `failed_time` 기록, 배치 중단 없음
- **재큐잉**: `retry_count` 증가, `error_code`/`error_message`/`failed_time` 초기화
- **tenant 경계**: 이벤트·콘텐츠 tenant 검증, persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입
- **워커**: tenant 미설정 시 미호출, tenant 복수 지원, tenant별 격리, limit 기본값
- **persistence**: `(cnt_oid, sched_key)` UNIQUE, due 조회(예약 시각·즉시 발행·다른 tenant 제외), row lock

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. **stale `RUNNING` 자동 회수**: 워커가 `RUNNING`에서 크래시하면 이벤트가 그 상태로 남는다. 자동 회수 정책은 정책화하지 않고 수동 재큐잉으로만 복구한다. GLOSSARY.md §15 질문 9번으로 등록.
2. now-am 권한 resource/action 문자열 확정 및 CMS 권한 연동: 후속 보안 이슈. 현재는 서버 소유 tenant 주입 + tenant 경계 검증으로 대응
3. 실제 다중 인스턴스 동시 요청 스레드 테스트: row lock + DB UNIQUE 메커니즘 검증과 단위 테스트 수준까지만 검증
4. 웹훅 전달의 트랜잭션 경계와 outbox 필요성: §15 질문 3번의 잔여 범위
5. `PUBLISHED → DRAFT` 전환 시 live revision 유지 여부: §15 질문 2번의 범위. `unpublish`는 `live_rev_oid`를 해제하지 않는다.
6. CMS WebUI 발행 관리 화면: 이슈 #83
7. 통합 서버 GraphQL schema 수집 및 스케줄링 설정 검증: 이슈 #84
8. `retry_count` 최대값 정책 및 자동 재시도 도입 여부: 별도 이슈

## 8. 최종 상태

- 이슈 #77 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
