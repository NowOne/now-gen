# #101 Stage 1 완료보고서 — 기준선 산출 + 발행 이벤트 규칙 계층

## 1. 작업 식별

- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#101](https://github.com/NowOne/now-msa/issues/101)
- 마일스톤: `m100` / 작업 브랜치: `local/task101` (기준 `dcc6c084f`)
- 현재 Workflow 상태: `STAGE_IMPLEMENTING` → Stage 1 완료 (`STAGE_REVIEW_PENDING` → Batch 자동 승인)
- 실행 모드: **BATCH** — Stage 1~4 사전 일괄 승인(`aiworks/plans/2026_11/task_m100_101.md` front matter `approved_stages: 1-4`). Stage 1 승인 출처: **사전 일괄 승인(계획서 v1 §5)**
- 근거 문서: `aiworks/plans/2026_11/task_m100_101.md` v1(승인) · `aiworks/plans/2026_11/task_m100_101_impl.md` v1(확정)

## 2. 선택된 Skill과 이유

| Skill | 선택 이유 | 실행 여부 |
| --- | --- | --- |
| (직접 분석) `AGENTS.md` §5 코드 규칙 · `now-cms/GLOSSARY.md` §5.3 · `docs/db/dbml/cms.dbml` v1.5 | 설계가 이미 문서로 확정되어 있어 별도 분석 Skill 불필요 | - |
| `tdd` / `diagnosing-bugs` | Stage 1 의 핵심은 규칙 고정 + 회귀 검증이므로 코드 리팩토링보다 검증 비중이 높다. **Gradle 환경 결함 진단**(`GradleWorkerMain` CNFE, mmap 실패)은 수동 진단으로 충분 | 미실행(선택하지 않음) |

> Skill Router 출력은 제안이며 승인 증거가 아니다. Stage 1 승인 근거는 사용자의 `batch 모드로 승인` 응답과 계획서 v1 이다.

## 3. 분석·수정 파일 및 영향 범위

### 3.1 수정·신규 파일 (허용 목록 §5.1 #4~#10, §5.2 T1~T4)

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-persistence/.../CmsContentPubEventRepository.java` | SPI 3종 추가: `findDue(compOid, now, limit)` · `findByCntOidAndSchedKey(cntOid, schedKey)` · `getForUpdate(oid)` |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsContentPubEventJPARepository.java` | due 후보 파생 쿼리(`SCHEDULED` + (`scheduled_time <= now` 또는 null), `scheduled_time`·`oid` 오름차순, Pageable) · `findByCntOidAndSchedKey` · `@Lock(PESSIMISTIC_WRITE) findByOidForUpdate` |
| `now-cms/now-cms-persistence-jpa/.../CmsContentPubEventJPAdapterRepository.java` | 위 SPI 구현 · `add()` 에서 DB UNIQUE 위반을 `DUPLICATE_SCHEDULE` 로 변환(flush 후 검사) · `updateToEntity` 에서 `SCHEDULED` 전이 시 실패 정보(`error_code`/`error_message`/`failed_time`) null 초기화 |
| `now-cms/now-cms-persistence-jpa/.../entity/CmsContentPubEventEntity.java` | `@UniqueConstraint(uq_now_cms_cnt_pub_evt_cnt_oid_sched_key, cnt_oid+sched_key)` + index 2건 반영 (DBML 인덱스 3개 항목 중 UNIQUE 1 + index 2) |
| `now-cms/now-cms-service/.../CmsContentPubEventService.java` | operation 5종 SPI: `schedule` · `publishNow` · `cancel` · `unpublish` · `requeue` |
| `now-cms/now-cms-service-default/.../service/util/CmsPubEventGuard.java` | **신규.** `buildKey` · `assertTransition` · `assertContent` · `assertEvent` · `assertRevision` · `error`. JPA 비참조 순수 검증 |
| `now-cms/now-cms-service-default/.../service/impl/DefaultCmsContentPubEventService.java` | operation 5종 구현. `schedule` 은 콘텐츠 행 lock 후 `draft_rev_oid` 를 `rev_oid` 로 고정하고 `sched_key` 중복을 사전 검사. `publishNow` 은 콘텐츠 행 → 이벤트 행 순으로 잠그고 `CmsContentService.publishRevision` 호출 후 같은 트랜잭션에서 `PUBLISHED` 전이. `requeue` 는 `retry_count` +1 및 실패 정보 초기화 |
| `now-cms/now-cms-cmm/src/test/.../cmm/util/CmsPubEventKeyTest.java` | **신규** 2건 |
| `now-cms/now-cms-service-default/src/test/.../service/util/CmsPubEventGuardTest.java` | **신규** 3건 |
| `now-cms/now-cms-service-default/src/test/.../service/impl/DefaultCmsContentPubEventServiceTest.java` | **신규** 5건 |
| `now-cms/now-cms-persistence-jpa/src/test/.../persistence/jpa/CmsPubEventConstraintTest.java` | **신규** 4건 (H2 실제 UNIQUE·인덱스·실패 정보 초기화) |

### 3.2 무변경(재사용) — 허용 목록에 있었으나 변경 불필요

`CmsConst.java`(상태 전이 맵·`PubEventError` 충분) · `CmsPubEventKey.java`(형식 규칙 충분) · `CmsContentPubEvent.java`(DTO 필드 충분)

### 3.3 영향 범위

- 공개 API 변경: **서비스·persistence SPI 확장**(기존 시그니처 변경 없음, 추가만) · GraphQL·엔티티 제약 변경 없음
- DBML 변경: **없음**(D12)
- 운영 DDL·마이그레이션: **없음**(엔티티 제약 반영은 소스 수준이며 운영 DDL 아님)
- `now-cm` 공통 모듈 변경: **없음**

## 4. 실행한 검증

실행 환경 접두사(구현계획 §4): `JAVA_HOME=C:\dev\jdk\jdk25` · `GRADLE_USER_HOME=C:\gh2` · `-I fix-agent.init.gradle` · `--offline --no-daemon` · `jvmargs -Xmx640m`

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | 기준선: `:now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | 0 | **173 tests / failures 0 / errors 0** (cmm 16 · graphql-controller 26 · inter-default 10 · persistence-jpa 23 · service-default 98) — 알려진 #100 기준선과 일치 |
| 2 | `:now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.util.CmsPubEventKeyTest"` | 0 | 2건 통과 |
| 3 | `:now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.util.CmsPubEventGuardTest" --tests "com.nowone.cms.service.impl.DefaultCmsContentPubEventServiceTest"` | 0 | 8건 통과 |
| 4 | `:now-cms:now-cms-persistence-jpa:test --tests "com.nowone.cms.persistence.jpa.CmsPubEventConstraintTest"` | 0 | 4건 통과 |
| 5 | Stage 1 최종 회귀(5모듈 전체) | 0 | **187 tests / failures 0 / errors 0** (기준선 173 + 신규 14) — **오케스트레이터가 독립 재실행으로 확인** |

### 4.1 미실행 검증(사유 명시)

| 항목 | 사유 |
| --- | --- |
| `spotlessCheck` / `spotlessApply` (palantirJavaFormat 2.100.0) | **미실행.** 포매터 jar 가 두 Gradle 캐시 모두에 없고 내부 Nexus(`192.168.11.9:8888`) 도달 불가로 오프라인 해석 불가. CI 형식 게이트는 **미검증 상태**로 최종 보고서 잔여 위험에 이월 |
| `:now-mvc-server:now-admin-mvc-server:test` | `now-cm-webui` `dist/js/nowjs.*.min.js` 8개 재생성 부작용(AGENTS.md §3.1.3 금지 동작). Batch 검증 제외 |
| `:now-cm:now-cm-gen:test`, 루트 `build`/`test` | 소스 덮어씀 금지(`source-generation-workflow.md`) |
| `graphify update .` | Stage 4 에서 실행 |

## 5. 수락 조건 충족 확인 (AC1~AC10, AC19)

| AC | 충족 근거 |
| --- | --- |
| AC1 | `schedule` 이 `SCHEDULED` · `sched_key=cntOid:scheduledTime`(즉시 `immediate`) · `retry_count=0` 으로 저장 |
| AC2 | 사전 검사(`findByCntOidAndSchedKey`) + DB UNIQUE 위반(`add()` flush 후 `ConstraintViolationException` → `DUPLICATE_SCHEDULE`) **이중 차단** |
| AC3 | `publishNow` 은 `SCHEDULED`/`FAILED` 만 허용, 그 외 `INVALID_STATUS` |
| AC4 | `cancel` 은 `SCHEDULED → CANCELED` 만 허용(`RUNNING` 등 `INVALID_STATUS`) |
| AC5 | `unpublish` 는 `PUBLISHED → UNPUBLISHED` 만 허용, `now_cms_cnt` 미변경 |
| AC6 | `requeue` 는 `FAILED → SCHEDULED`, `retry_count` +1, 실패 정보 null 초기화 |
| AC7 | 모든 전이는 `CmsConst.PubStatus.isAllowedTransition` 통과 필수 (`assertTransition`) |
| AC8 | `publishNow`/`publishRevision` 이 같은 `@Transactional` 경계에서 실행 — 이벤트 `PUBLISHED` 전이와 `live_rev_oid`·`cnt_status` 갱신이 원자적 |
| AC9 | 발행 전이 전 `cnt_status == REVIEW` 확인, 아니면 `CONTENT_STATUS_INVALID` |
| AC10 | `assertContent` → `CONTENT_NOT_FOUND`, `assertRevision` → `REVISION_NOT_FOUND` |
| AC19 | `CmsPubEventConstraintTest` 4건이 H2 에서 UNIQUE·인덱스·중복 INSERT 불가·실패 정보 초기화를 검증 |

## 6. 위험·미해결 사항

| # | 항목 | 처리 |
| --- | --- | --- |
| S1 | **Gradle 검증 환경 결함 3건**(한글 `GRADLE_USER_HOME` 로 인한 워커 classpath argfile 손상 → `ClassNotFoundException: GradleWorkerMain` / 저장소 `build.gradle` 가 `mockito-core` jar 를 `-javaagent` 로 전달 / 페이지 파일 부족으로 인한 mmap 실패·데몬 사망) | 저장소 파일 **미수정**으로 우회(구현계획 §4). 저장소 `build.gradle` 의 javaagent 지정 결함은 **별도 이슈 대상**(범위 밖) |
| S2 | `spotless` 형식 게이트 미검증(포매터 jar 부재) | 잔여 위험으로 이월. Stage 4 에서 재확인 시도, 불가하면 최종 보고서에 명시 |
| S3 | `published_user` 를 이벤트 DTO 의 `loginOid` 로 채움 | `CmmDTO.loginOid` 경유이므로 요청 사용자 컨텍스트에 의존. Stage 2 워커 경로에서는 **로그인 컨텍스트가 없으므로** 워커 발행분은 `published_user` 가 비어갈 수 있다 → Stage 2 에서 워커 발행 사용자를 `null` 또는 시스템 값으로 두는 정책을 확정해야 한다(기본안: 시스템 발행자 표기 없이 `null` 허용, 보고서 기록) |
| S4 | `publishNow` 이 `FAILED` 에서 출발할 때 `FAILED → SCHEDULED → RUNNING → PUBLISHED` 경로로 `retry_count` 가 1 증가 | GLOSSARY §5.3.4 의 "수동 재큐잉 누적 횟수" 해석에 부합. 보고서에 기록 |
| S5 | `findDue` 가 `item_status` 를 필터하지 않음 | `SCHEDULED` 상태 이벤트는 정상적으로 `ENABLED` 이므로 실무 영향 없음. Stage 2 에서 필요 시 추가 검토 |
| S6 | `CmsPubEventGuard` 는 정적 유틸 클래스이며 파일 헤더에 NowOne 저작권 문구를 두지 않음 | 기존 `CmsRouteGuard` 관례와 동일 구조. Stage 4 문서 정리 시 헤더 정합성 확인 |

## 7. 다음 단계 진입 조건

Batch 자동 진행 조건(`AGENTS.md` §3.1.2 / `references/batch-mode.md` §4) 5개 모두 충족:

1. `batch.approved_stages` 가 Stage 1 을 포함 → 충족(1-4)
2. Stage 커밋 생성 → 본 Stage 커밋으로 충족
3. 검증 종료 코드 0 · 신규 실패 0 · 회귀 기준선 초과 실패 0 → 충족(187/0)
4. 변경 파일이 허용 목록 이내 → 충족(§5.1 #4~#10, §5.2 T1~T4 + Stage 보고서·계획서·todo)
5. 강제 중단 조건 미해당 → 충족

→ **Stage 2 자동 진행**(발행 이벤트 워커 · `processDue` 계약 · 테넌트 컨텍스트 조립). S3 정책은 Stage 2 착수 시 확정한다.
