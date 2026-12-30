# CMS 예약 발행·발행 이벤트 워커 구현 단계 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#77](https://github.com/NowOne/now-msa/issues/77) `[CMS] 예약 발행·발행 이벤트 워커 구현`
- 브랜치: `local/task77`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_77.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_77_impl.md`
- 단계: 1~5 완료

## 2. 구현 내용

### 단계 1: 발행 상태·`sched_key` 계약 및 persistence 기반

**`now-cms-cmm`**

- `CmsConst`에 `PubStatus` 중첩 클래스 추가.
  - 상수: `SCHEDULED`, `RUNNING`, `PUBLISHED`, `UNPUBLISHED`, `CANCELED`, `FAILED`
  - `ALLOWED_TRANSITIONS` 맵: `SCHEDULED→{RUNNING,CANCELED}`, `RUNNING→{PUBLISHED,FAILED}`, `PUBLISHED→{UNPUBLISHED}`, `UNPUBLISHED→{}`, `CANCELED→{}`, `FAILED→{SCHEDULED}`
  - `isValid(String)`, `isAllowedTransition(from, to)`, `isTerminal(String)`
- `CmsConst`에 `PubEventError` 중첩 클래스 추가.
  - `PUBLISH_FAILED`, `CONTENT_NOT_FOUND`, `REVISION_NOT_FOUND`, `CONTENT_STATUS_INVALID`, `DUPLICATE_SCHEDULE`
- `CmsPubEventKey` 유틸 신규 (순수 함수).
  - `build(cntOid, scheduledTime)` → `cntOid:scheduledTime` / `cntOid:immediate`
  - `isValidLength(String)` — DBML `sched_key VARCHAR(100)` 기준

**`now-cms-persistence` (SPI)**

`CmsContentPubEventRepository`에 6종 추가:

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | tenant·콘텐츠 범위 목록(등록 순서) |
| `listDue(compOid, scheduledBefore, limit)` | due 후보 조회 |
| `getForUpdate(compOid, oid)` | row lock 조회(상태 선점용) |
| `existsBySchedKey(cntOid, schedKey)` | 예약 중복 사전 검사 |
| `countDue(compOid, scheduledBefore)` | due 건수 조회 |

`CmsContentRepository`에 `publishLiveRevision(compOid, oid, liveRevOid, cntStatus)` 추가.
- 워커는 이전 `live_rev_oid` 값을 모르기 때문에 일반 `edit` 경로의 불일치 가드를 적용하지 않는 원시 갱신이 필요하다.

**`now-cms-persistence-jpa`**

- `CmsContentPubEventEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_cnt_pub_evt_cnt_oid_sched_key", columnNames={"cnt_oid","sched_key"})`
  - `@Index(name="idx_now_cms_cnt_pub_evt_comp_status_scheduled_time", columnList="comp_oid,pub_status,scheduled_time")`
  - `@Index(name="idx_now_cms_cnt_pub_evt_comp_cnt_status_scheduled_time", columnList="comp_oid,cnt_oid,pub_status,scheduled_time")`
- `CmsContentPubEventJPARepository`에 5종 쿼리 추가.
  - `findByCompOidAndOidForUpdate` — `@Lock(PESSIMISTIC_WRITE)`
  - `findAllByCompOidAndCntOidOrderByInsertTimeAsc`
  - `findAllDueByCompOid` — `pub_status='SCHEDULED'` + `item_status='ENABLED'` + `(scheduled_time is null or <= 기준)`
  - `countDueByCompOid`
  - `countByCntOidAndSchedKey`
- `CmsContentPubEventJPAdapterRepository`에 SPI 구현 6종 추가.
- `CmsContentJPAdapterRepository`에 `publishLiveRevision` 구현 추가.

**`now-cms-persistence-rest` / `-rest-controller`**

- `CmsContentPubEventRestRepository`에 SPI 구현 6종 추가.
- `CmsContentPubEventRestRepositoryController`에 대응 endpoint 6쌍 추가
  (`getByTenant`, `listByContent`, `listDue`, `getForUpdate`, `existsBySchedKey`, `countDue`).
- `CmsContentRestRepository(Controller)`에 `publishLiveRevision` endpoint 쌍 추가.

### 단계 2: 서비스 도메인 규칙

**`now-cms-service`**

`CmsContentPubEventService`에 7종 operation 추가:
`get`, `listByContent`, `schedule`, `publishNow`, `cancel`, `unpublish`, `requeue`, `processDue`.

**`now-cms-service-default`**

`DefaultCmsContentPubEventService` 전면 재작성. 생성자 시그니처가 5개 인자로 변경되었다
(`IdGenerator`, `CmsContentPubEventRepository`, `CmsContentRepository`, `CmsContentRevisionRepository`, `EventPublisher`).

- **`schedule`**: 필수값 검증 → 대상 콘텐츠 조회(tenant 일치 확인) → 대상 리비전 존재 확인 → `sched_key` 생성 → 길이 검증 → 중복 사전 검사(`ALREADY_REGISTERED_VALUE`) → `pub_status=SCHEDULED`, `retry_count=0` 저장.
- **`executePublish`** (내부 공통 로직, `publishNow`와 `processDue`가 공유):
  1. `getForUpdate`로 row lock 조회.
  2. `pub_status`가 `SCHEDULED`가 아니면 이미 선점되었거나 최종 상태 → 건너뛴다(strict 모드에서는 `INVALID_STATUS`).
  3. `RUNNING`으로 전이·저장.
  4. 대상 콘텐츠/리비전 조회. 없으면 `FAILED`(`CONTENT_NOT_FOUND`/`REVISION_NOT_FOUND`)로 기록.
  5. `contentRepository.publishLiveRevision(...)`로 `live_rev_oid` + `cnt_status=PUBLISHED` 갱신.
  6. 성공 → `PUBLISHED` + `published_time` + `published_user` 기록.
  7. 예외 → `FAILED` + `error_code` + `error_message`(500자 절단) + `failed_time` 기록 후 트랜잭션 정상 커밋(재throw하지 않음).
- **`processDue`**: `listDue`로 후보 조회 → 건 단위 `executePublish` 적용. 한 건의 예외가 배치를 중단하지 않는다.
- **`cancel`**: `SCHEDULED → CANCELED`.
- **`unpublish`**: `PUBLISHED → UNPUBLISHED`.
- **`requeue`**: `FAILED → SCHEDULED`, `retry_count` 증가, `error_code`/`error_message`/`failed_time` 초기화, `scheduled_time` 재설정.
- 모든 상태 전이는 `CmsConst.PubStatus.isAllowedTransition`으로 검증하고 위반 시 `INVALID_STATUS`.

### 단계 3: GraphQL·InterService·REST 계약 연결

**GraphQL**

- `CmsContentPubEventGqlService`에 8종 operation 추가 (`get`, `listByContent`, `due`, `schedule`, `publishNow`, `cancel`, `unpublish`, `requeue`).
- `DefaultCmsContentPubEventGqlService`에 서비스 위임 구현.
- `CmsContentPubEventQueryGqlController`에 `getByTenant`, `listByContent`, `due` 추가.
- `CmsContentPubEventMutationGqlController`에 `schedule`, `publishNow`, `cancel`, `unpublish`, `requeue` 추가.
  - `inputToDTO`가 클라이언트가 보낸 `comp_oid`를 로그인 사용자의 tenant OID로 **덮어쓴다**.
  - `currentCompOid()`가 로그인 사용자의 tenant OID를 반환한다.
- `cms.graphqls`에 `CmsContentPubEvent` 타입, `CmsContentPubEventInput`, `CmsContentPubEventPageResult`, `CmsContentPubEventQuery`, `CmsContentPubEventMutation` 타입과 `Query.cmsContentPubEvent`/`Mutation.cmsContentPubEvent` 연결 추가.

**InterService**

- `CmsContentInterService`에 발행 capability 4종 추가.
  - `schedulePublish(compOid, cntOid, revOid, scheduledTime)`
  - `publishNow(compOid, cntOid, revOid)`
  - `cancelPublish(compOid, cntOid, oid)`
  - `listPublishEvents(compOid, cntOid)`
- `DefaultCmsContentInterService` 생성자 시그니처가 5개 인자로 변경되었다(`CmsContentPubEventService` 추가).

### 단계 4: 워커 구현

- `CmsContentPubEventWorker` 신규 (`now-cms-service-default/service/worker`).
  - `@Scheduled(fixedDelayString = "${now.cms.pub-event.worker.fixed-delay:60000}")`
  - `@Conditional(CmsPubEventWorkerCondition.class)` — `now.cms.pub-event.worker.enabled=true`일 때만 활성화(기본 비활성).
  - `CmsPubEventWorkerCondition` — `@ConditionalOnProperty`를 쓰지 않는 이유: `now-cms-service-default` 모듈이 `spring-boot-autoconfigure`에 의존하지 않기 때문.
  - 처리 대상 회사(tenant) 목록: `now.cms.pub-event.worker.comp-oids`
  - 한 번에 처리할 최대 건수: `now.cms.pub-event.worker.limit` (기본 100)
  - 도메인 로직은 `CmsContentPubEventService.processDue(compOid, limit)`에 위임.
  - 한 회사의 처리 실패가 다른 회사를 중단하지 않도록 건 단위 예외 처리.
- `CmsSchedulingConfig` 신규 (`now-cms-webmvc-server`) — `@EnableScheduling`으로 `@Scheduled` 활성화.
  - 저장소에 `@EnableScheduling`이 없었으므로 CMS 통합 서버에 처음으로 추가했다.

### 단계 5: 테스트 및 검증

- `CmsPubEventKeyTest` 신규. 8개 테스트 — 스케줄 키 생성 규칙.
- `DefaultCmsContentPubEventServiceTest` 신규. 29개 테스트.
  - 예약 등록: `SCHEDULED` 생성, 즉시 발행 키, 중복 `sched_key` 거부, 필수값 누락, 콘텐츠/리비전 미존재 거부.
  - 발행 성공: `live_rev_oid`·`cnt_status` 동시 갱신, `RUNNING` 경유 전이, 이벤트 미존재/이미 선점 거부.
  - 발행 실패: 콘텐츠 미존재, 리비전 미존재, 콘텐츠 갱신 실패 → `FAILED` + `error_code` + `failed_time` 기록.
  - 워커 중복 억제: 이미 선점된 이벤트 건너뜀, due 이벤트 처리, 한 건 실패해도 배치 계속, 잘못된 범위 빈 결과.
  - 취소/공개 해제: 허용 시작 상태, 거부 상태, 미존재.
  - 재큐잉: `retry_count` 증가, 실패 정보 초기화, `FAILED` 외 상태 거부.
  - tenant 경계: `get`/`listByContent` 스코프 전달.
- `CmsContentPubEventPersistenceTest` 신규. 10개 테스트.
  - `(cnt_oid, sched_key)` UNIQUE 위반, 다른 키/다른 콘텐츠 허용.
  - tenant 범위 조회, `getForUpdate` tenant 검증.
  - `listDue`: due 대상만, 즉시 발행(null) 포함, 다른 tenant 제외, `countDue`.
- `CmsContentPubEventGqlControllerTest` 신규. 9개 테스트 — query 3종·mutation 5종의 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시.
- `CmsContentPubEventWorkerTest` 신규. 8개 테스트 — 워커의 서비스 위임, tenant 미설정 시 미호출, tenant별 격리, tenant 복수 지원, limit 기본값.
- `DefaultCmsContentInterServiceTest` 수정 — 생성자 변경 반영, 발행 capability 4종 위임 검증 추가. 6개 테스트.

### 문서 갱신

- `now-cms/GLOSSARY.md`에 §5.3 하위 절 신설.
  - 5.3.1 스케줄 키 `sched_key`
  - 5.3.2 발행 시도(선점) 규칙
  - 5.3.3 발행 성공 시 원자적 갱신
  - 5.3.4 수동 발행·취소·공개 해제·재큐잉
  - 5.3.5 워커 구조
- §15 미결정 질문 3번을 "일부 해결(§5.3.3)"로 갱신, 9번(stale `RUNNING` 자동 회수) 신규 추가.

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsPubEventKey.java`(신규) |
| persistence | `CmsContentPubEventRepository.java`, `CmsContentRepository.java` |
| persistence-jpa | `CmsContentPubEventEntity.java`, `CmsContentPubEventJPARepository.java`, `CmsContentPubEventJPAdapterRepository.java`, `CmsContentJPAdapterRepository.java` |
| persistence-rest | `CmsContentPubEventRestRepository.java`, `CmsContentRestRepository.java` |
| persistence-rest-controller | `CmsContentPubEventRestRepositoryController.java`, `CmsContentRestRepositoryController.java` |
| service | `CmsContentPubEventService.java` |
| service-default | `DefaultCmsContentPubEventService.java`, `CmsContentPubEventWorker.java`(신규), `CmsPubEventWorkerCondition.java`(신규) |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| graphql | `CmsContentPubEventGqlService.java`, `DefaultCmsContentPubEventGqlService.java`, query/mutation controller, `cms.graphqls` |
| webmvc-server | `CmsSchedulingConfig.java`(신규) |
| 테스트 | `CmsPubEventKeyTest`, `DefaultCmsContentPubEventServiceTest`, `CmsContentPubEventPersistenceTest`, `CmsContentPubEventGqlControllerTest`, `CmsContentPubEventWorkerTest`, `DefaultCmsContentInterServiceTest` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 13개 모듈 `compileJava` 성공:

`now-cms-cmm`, `now-cms-persistence`, `now-cms-persistence-jpa`, `now-cms-persistence-rest`, `now-cms-persistence-rest-controller`, `now-cms-service`, `now-cms-service-default`, `now-cms-inter`, `now-cms-inter-default`, `now-cms-graphql-service`, `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller`, `now-cms-webmvc-server`

### 4.2 테스트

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

### 4.3 기타

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- now-am 권한 resource/action 문자열이 아직 확정되지 않았다(#75·#76과 동일). 이번 이슈는 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 리소스 문자열 연동은 후속 보안 이슈에서 처리한다.
- **워커가 `RUNNING` 상태에서 프로세스 크래시로 중단되면 이벤트가 `RUNNING`에 남는다.** stale `RUNNING` 자동 회수 정책은 이번 이슈에서 정책화하지 않고 수동 재큐잉으로만 복구한다. GLOSSARY.md §15 질문 9번으로 등록했다.
- 실제 다중 인스턴스 동시 요청 스레드 테스트는 추가하지 않았다. 중복 억제는 row lock + DB UNIQUE의 메커니즘 검증과 단위 테스트 수준까지만 검증했다(#75·#76과 동일한 제약).
- `@EnableScheduling`을 CMS 통합 서버(`now-cms-webmvc-server`)에 처음 추가했다. 통합 서버의 스케줄링 설정 검증은 이슈 #84 범위다.
- 웹훅 전달의 트랜잭션 경계와 outbox 필요성은 §15 질문 3번의 잔여 범위로 남는다.
- `unpublish`는 `live_rev_oid`를 해제하지 않는다. 실제 서비스중 리비전 제거 정책은 §15 질문 2번의 범위다.
- CMS WebUI 발행 관리 화면은 이슈 #83 범위다.

## 6. 승인 요청

단계 1~5의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
