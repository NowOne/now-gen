# CMS 예약 발행·발행 이벤트 워커 구현 계획서

- GitHub 이슈: [#77](https://github.com/NowOne/now-msa/issues/77)
- 브랜치: `local/task77`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_77.md` (승인 완료)
- 단계 수: 6단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | 발행 상태·`sched_key` 계약 및 persistence 기반 | `CmsConst.PubStatus`, `CmsPubEventKey`, SPI/Entity/Repository/Adapter |
| 2 | 서비스 도메인 규칙(상태 전이·중복 방지·발행 처리) | `CmsContentPubEventService`, `DefaultCmsContentPubEventService` |
| 3 | GraphQL·InterService·REST 계약 연결 | graphql service/controller, inter, persistence-rest, `cms.graphqls` |
| 4 | 워커 구현 | `CmsContentPubEventWorker` |
| 5 | 테스트 및 검증 | 단위·통합·컨트롤러 테스트 |
| 6 | 단계별·최종 보고서 및 문서 반영 | `GLOSSARY.md`, 보고서, todo 갱신 |

---

## 단계 1: 발행 상태·`sched_key` 계약 및 persistence 기반

### 1.1 `now-cms-cmm`

- `CmsConst`에 `PubStatus` 중첩 클래스 추가.
  - 상수: `SCHEDULED`, `RUNNING`, `PUBLISHED`, `UNPUBLISHED`, `CANCELED`, `FAILED`
  - `ALLOWED_TRANSITIONS` 맵 (§5.1 표 그대로)
  - `isValid(String)`, `isAllowedTransition(String from, String to)`, `isTerminal(String)`
- `CmsConst`에 `PubEventError` 중첩 클래스 추가 (실패 사유 코드).
  - `PUBLISH_FAILED`, `CONTENT_NOT_FOUND`, `REVISION_NOT_FOUND`, `CONTENT_STATUS_INVALID`, `DUPLICATE_SCHEDULE`
- `CmsPubEventKey` 유틸 신규 (순수 함수, 의존성 없음).
  - `build(cntOid, scheduledTime)` → `cntOid:scheduledTime` 또는 `cntOid:immediate`
  - `MAX_LENGTH = 100` (DBML `sched_key VARCHAR(100)`)

### 1.2 `now-cms-persistence` (SPI)

`CmsContentPubEventRepository`에 다음을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | tenant·콘텐츠 범위 목록 (등록 순서) |
| `listDue(compOid, scheduledBefore, limit)` | due 후보 조회 (`SCHEDULED` + `scheduled_time <= 기준`, 즉시 발행(null) 포함) |
| `getForUpdate(compOid, oid)` | row lock 조회 (상태 선점용) |
| `existsBySchedKey(cntOid, schedKey)` | 예약 중복 사전 검사 |
| `countDue(compOid, scheduledBefore)` | due 건수 조회 |

### 1.3 `now-cms-persistence-jpa`

- `CmsContentPubEventEntity`에 DBML 제약 반영.
  - `@Table(uniqueConstraints = @UniqueConstraint(name="uq_now_cms_cnt_pub_evt_cnt_oid_sched_key", columnNames={"cnt_oid","sched_key"}))`
  - `@Index(name="idx_now_cms_cnt_pub_evt_comp_status_scheduled_time", columnList="comp_oid,pub_status,scheduled_time")`
  - `@Index(name="idx_now_cms_cnt_pub_evt_comp_cnt_status_scheduled_time", columnList="comp_oid,cnt_oid,pub_status,scheduled_time")`
- `CmsContentPubEventJPARepository`에 다음을 추가한다.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllByCompOidAndCntOid` (등록 순서)
  - `findAllDueByCompOid` (`pub_status='SCHEDULED'` + `(scheduled_time is null or scheduled_time <= :before)` + `item_status='ENABLED'`, Pageable)
  - `countDueByCompOid`
  - `existsByCntOidAndSchedKey`
  - `countByCompOidAndPubStatusAndScheduledTimeLessThanEqual`
- `CmsContentPubEventJPAdapterRepository`에 SPI 구현 6종 추가.
- `CmsContentRepository`/`CmsContentJPAdapterRepository`에 워커 경로용 원시 갱신 추가.
  - `publishLiveRevision(compOid, oid, liveRevOid, cntStatus)` — `live_rev_oid`와 `cnt_status`를 한 번에 갱신하고 갱신된 DTO 반환. (#75 `edit` 가드 우회 목적)

### 1.4 검증

- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava`
- Entity 제약과 DBML 대조
- Repository 쿼리의 tenant 조건 포함 여부 검토

---

## 단계 2: 서비스 도메인 규칙

### 2.1 `now-cms-service`

`CmsContentPubEventService`에 다음 operation을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | tenant·콘텐츠 범위 목록 |
| `schedule(compOid, cntOid, revOid, scheduledTime, userOid)` | 예약(또는 즉시) 발행 등록 |
| `publishNow(compOid, oid, userOid)` | 수동 즉시 발행 |
| `cancel(compOid, oid)` | 예약 취소 |
| `unpublish(compOid, oid)` | 공개 해제 |
| `requeue(compOid, oid, scheduledTime, userOid)` | 실패 이벤트 재큐잉 |
| `processDue(compOid, limit)` | 워커 진입점 (due 이벤트 처리) |

### 2.2 `now-cms-service-default`

`DefaultCmsContentPubEventService` 구현.

**`schedule`**
1. 필수값 검증 (`compOid`, `cntOid`, `revOid`).
2. 대상 콘텐츠 조회 → 없으면 `DATA_NOT_FOUND`. tenant 불일치면 `ACCESS_DENIED`.
3. 대상 리비전 존재 확인 → 없으면 `DATA_NOT_FOUND`.
4. `sched_key` 생성 (`CmsPubEventKey.build`).
5. `existsBySchedKey` 사전 검사 → 중복이면 `ALREADY_REGISTERED_VALUE`.
6. `pub_status=SCHEDULED`, `scheduled_time` 설정 후 저장. (`retry_count=0`)

**`publishNow` / `processDue`의 발행 처리 (공통 내부 메서드 `executePublish`)**
1. 이벤트 row lock 조회 (`getForUpdate`).
2. 현재 상태 확인 → `SCHEDULED`가 아니면 `INVALID_STATUS`. (이미 선점된 경우 건너뜀)
3. `pub_status=RUNNING`으로 전이·저장.
4. 발행 처리:
   - 대상 콘텐츠 조회 → 없으면 `FAILED`(`CONTENT_NOT_FOUND`)로 기록.
   - 대상 리비전 존재 확인 → 없으면 `FAILED`(`REVISION_NOT_FOUND`).
   - `live_rev_oid=rev_oid`, `cnt_status=PUBLISHED` 원시 갱신 (같은 트랜잭션).
   - 성공 → `pub_status=PUBLISHED`, `published_time=now`, `published_user` 기록.
   - 예외 발생 → `pub_status=FAILED`, `error_code`, `error_message`(최대 500자로 절단), `failed_time=now` 기록 후 트랜잭션 정상 커밋. (재throw하지 않는다 — 워커가 1건 실패로 전체 배치가 중단되지 않도록)

**`cancel`**
- `SCHEDULED` → `CANCELED`. 그 외 상태는 `INVALID_STATUS`.

**`unpublish`**
- `PUBLISHED` → `UNPUBLISHED`. 그 외 상태는 `INVALID_STATUS`.

**`requeue`**
- `FAILED` → `SCHEDULED`. `retry_count` 1 증가, `error_code`/`error_message`/`failed_time` 초기화, `scheduled_time` 재설정(미지정 시 null=즉시).

**`processDue`**
- `listDue`로 후보 조회 → 각 후보에 `executePublish` 적용.
- 한 건의 예외가 전체를 중단하지 않도록 건 단위 try/catch. (발행 실패는 이미 `FAILED`로 기록됨)

### 2.3 검증

- `./gradlew :now-cms:now-cms-service:compileJava :now-cms:now-cms-service-default:compileJava`
- 서비스 단위 테스트:
  - 상태 전이 매트릭스 (허용/거부)
  - `sched_key` 생성 규칙, 중복 예약 거부
  - tenant 불일치(콘텐츠 vs 이벤트) 거부
  - 선점 실패(상태가 `RUNNING`) 시 건너뜀
  - 발행 성공 시 `live_rev_oid`/`cnt_status` 동시 갱신
  - 발행 실패 시 `error_code`/`error_message`/`failed_time` 기록
  - `requeue` 시 `retry_count` 증가 및 실패 정보 초기화
  - `cancel`/`unpublish` 허용 시작 상태 검증

---

## 단계 3: GraphQL·InterService·REST 계약 연결

### 3.1 GraphQL

- `CmsContentPubEventGqlService`에 operation 추가:
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `due(compOid, scheduledBefore)`
  - `schedule(compOid, cntOid, revOid, scheduledTime)`, `publishNow(compOid, oid)`, `cancel(compOid, oid)`, `unpublish(compOid, oid)`, `requeue(compOid, oid, scheduledTime)`
- `DefaultCmsContentPubEventGqlService`에 구현 (서비스 위임).
- `CmsContentPubEventQueryGqlController` / `CmsContentPubEventMutationGqlController`에 필드 매핑 추가.
  - tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입. `comp_oid` 클라이언트 입력은 무시.
- `cms.graphqls`에 `CmsContentPubEvent` 타입, `CmsContentPubEventInput`, `CmsContentPubEventQuery`, `CmsContentPubEventMutation`, `CmsContentPubEventPageResult` 타입과 `Query.cmsContentPubEvent`/`Mutation.cmsContentPubEvent` 연결 추가.

### 3.2 InterService

- `CmsContentInterService`에 다음 capability 추가:
  - `schedulePublish(compOid, cntOid, revOid, scheduledTime)`
  - `publishNow(compOid, cntOid, revOid)`
  - `cancelPublish(compOid, cntOid, oid)`
  - `listPublishEvents(compOid, cntOid)`
- `DefaultCmsContentInterService`에 구현 (서비스 위임).

### 3.3 persistence REST

- `CmsContentPubEventRestRepository`에 SPI 구현(6종) 추가.
- `CmsContentPubEventRestRepositoryController`에 대응 endpoint 쌍 추가.

### 3.4 검증

- controller/inter delegation 테스트
- `./gradlew :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-webmvc-server:compileJava`

---

## 단계 4: 워커 구현

### 4.1 `now-cms-service-default`

- `CmsContentPubEventWorker` 신규.
  - `@Component("cmsContentPubEventWorker")`
  - `@ConditionalOnProperty(name = "now.cms.pub-event.worker.enabled", havingValue = "true")` — 기본 비활성.
  - `@Scheduled(fixedDelayString = "${now.cms.pub-event.worker.fixed-delay:60000}")`
  - `processDue()` → `CmsContentPubEventService.processDue(compOid, limit)` 호출.
  - tenant 범위는 워커가 처리할 회사 목록을 설정으로 받거나 전체 tenant를 순회한다. **결정**: CMS는 멀티테넌트 저장소 구조이므로 워커는 `now.cms.pub-event.worker.comp-oids` 설정 목록(비어 있으면 비활성)으로 대상 회사를 한정한다. 이렇게 하지 않으면 워커가 모든 tenant의 이벤트를 처리해 다중 인스턴스 간 상호 배제 의존도가 커진다.
  - limit도 설정(`now.cms.pub-event.worker.limit`, 기본 100)으로 한정한다.

### 4.2 검증

- 워커 → 서비스 위임 테스트 (설정 미지정 시 비활성, 활성 시 서비스 호출)
- `./gradlew :now-cms:now-cms-service-default:compileJava`

---

## 단계 5: 테스트 및 검증

### 5.1 테스트 작성

- `CmsPubEventKeyTest` (`now-cms-cmm`) — `sched_key` 생성 규칙.
- `DefaultCmsContentPubEventServiceTest` (`now-cms-service-default`) — 상태 전이 매트릭스, 중복 방지, 발행 성공/실패, 재큐잉, tenant 경계.
- `CmsContentPubEventPersistenceTest` (`now-cms-persistence-jpa`) — UNIQUE `(cnt_oid, sched_key)` 위반, tenant 범위 조회, due 조회, row lock.
- `CmsContentPubEventGqlControllerTest` (`now-cms-graphql-service-default-controller`) — 서버 소유 tenant 주입.
- `DefaultCmsContentInterServiceTest` (`now-cms-inter-default`) — 발행 capability 위임.
- `CmsContentPubEventWorkerTest` (`now-cms-service-default`) — 워커 위임.

### 5.2 회귀 검증

- 기존 CMS 테스트 전체 수행(#74·#75·#76 회귀 확인).
- `git diff --check`
- `graphify update .`

### 5.3 명령

- 13개 모듈 `compileJava`
- `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test`

`:now-cm:now-cm-gen:test` 전체 실행 금지.

---

## 단계 6: 보고서 및 문서 반영

- `now-cms/GLOSSARY.md`에 확정된 발행 상태·워커 정책 반영 (§5.3 발행 상태 보강, §13.2 검증 항목).
- `aiworks/working/2026_10/task_m100_77_stage{N}.md` 단계별 완료보고서 작성 → 승인 요청.
- `aiworks/report/2026_10/task_m100_77_report.md` 최종 결과보고서 작성.
- `aiworks/todos/2026_10/todo_20261026.md` #77 상태 갱신.
- `git commit`과 `gh issue close 77`은 각각 작업지시자 승인 후 수행한다.
