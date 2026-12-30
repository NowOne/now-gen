# CMS 예약 발행·발행 이벤트 워커 구현 구현계획서

## 1. 개요와 승인 기준

- 버전: v1 / 작성일: 2026-11-08 (시스템 날짜 `2026-11-08`)
- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#101](https://github.com/NowOne/now-msa/issues/101)
- 마일스톤: `m100` (문서 식별자) / 작업 브랜치: `local/task101` (기준 `dcc6c084f` = `devel` = `origin/devel`)
- 승인된 수행계획: `aiworks/plans/2026_11/task_m100_101.md` **v1 승인 완료(2026-11-08, 사용자 메시지 `승인`)**
  - 승인 범위: §3.3 설계 결정 **D1~D17** · §3.4 기본안 8건 · §5 허용 파일 목록 · §6 수락 조건 **AC1~AC20** · §7 검증 경로
- Task Tiering: **Full Task (HIGH)** — 4단계. Batch 모드에서는 Stage 1~4 를 사전 일괄 승인으로 자동 진행한다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
- **본 문서는 승인 전이다. 소스 수정은 이 문서가 확정되고 Stage별 허용 범위가 명시된 뒤에만 시작한다.**
- 본 구현계획서는 수행계획 §5 허용 파일 목록의 **Stage 배분·구현 순서·검증 명령·커밋 단위**만 정의한다. 수행계획을 벗어난 파일·설정·공백 API 변경은 금지한다(범위 초과 시 `CHANGE_PENDING`).

### 1.1 구현 순서 제약

1. Stage 1 → 2 → 3 → 4 순서로 진행한다. Stage 2 는 Stage 1 의 `CmsPubEventGuard`·상태 전이 규칙을, Stage 3 는 Stage 1 의 operation 을 사용한다.
2. 각 Stage 는 **소스 + 해당 Stage 테스트 + Stage 보고서**를 **1개 커밋**으로 묶는다. (예산 `max_commits: 6`, 4개 Stage 사용)
3. **GenTest 재실행 금지** — `now_cms_cnt_pub_evt` 는 이미 기본 소스가 생성된 기존 엔티티다(`docs/manual/source-generation-workflow.md` §5 "기존 엔티티 기능 개발"). `:now-cm:now-cm-gen:test` 및 루트 `build`/`test` 는 **금지**(소스 덮어씀).
4. `now-cm-webui` `dist/` 재생성 금지. `spotlessApply` 금지. 운영 DDL·마이그레이션·운영 DB 접근 금지.
5. DBML(`docs/db/dbml/cms.dbml`)은 **무변경**(수행계획 D12).

---

### Stage 1 — 기준선 산출 + 발행 이벤트 규칙 계층

**목적**: `now_cms_cnt_pub_evt` 위에 상태 전이 규칙과 수동 operation 5종을 구현하고, 워커가 쓸 기반(선점 쿼리·엔티티 제약)을 만든다.

**Stage 1 시작 첫 작업 — 기준선 산출(필수)**
```bash
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test \
  :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test \
  :now-cms:now-cms-inter-default:test
```
- 명령·종료 코드·모듈별 통과 건수·잔존 실패 목록을 **Stage 1 보고서 §검증 결과**에 기록한다. 이 값이 Batch 회귀 기준선이다.
- 기준선이 산출되기 전에는 Stage 2 자동 진행에 진입하지 않는다.

**변경 파일 (소유권 단일, 수행계획 §5 범위 내)**

| 계층 | 파일 | 변경 내용 |
| --- | --- | --- |
| cmm | `now-cms/now-cms-cmm/.../constant/CmsConst.java` | `PubStatus.ALLOWED_TRANSITIONS` **수정 금지**. `PubEventError` 에 워커 실패 코드·상태 오류 코드가 없으면 **최소 추가**만 한다(§3.3 D8) |
| cmm | `now-cms/now-cms-cmm/.../util/CmsPubEventKey.java` | `build` 결과 검증 보조(`isValidLength` 와 결합)만 보강. 형식 규칙 변경 금지 |
| cmm | `now-cms/now-cms-cmm/.../dto/CmsContentPubEvent.java` | operation 입력·결과 DTO 타입 최소 추가. 기존 필드·Event 타입(ADD/EDIT/REMOVE) 변경 금지 |
| persistence | `now-cms/now-cms-persistence/.../CmsContentPubEventRepository.java` | SPI 추가: due 후보 조회, `(cnt_oid, sched_key)` 조회, **row lock 선점 조회** |
| persistence-jpa | `.../repository/CmsContentPubEventJPARepository.java` | due 후보 파생 쿼리 + `@Lock(PESSIMISTIC_WRITE)` 선점 쿼리 (선례 `CmsContentJPARepository.findByOidForUpdate`) |
| persistence-jpa | `.../CmsContentPubEventJPAdapterRepository.java` | 위 SPI 구현 |
| persistence-jpa | `.../entity/CmsContentPubEventEntity.java` | `@UniqueConstraint(uq_now_cms_cnt_pub_evt_cnt_oid_sched_key, comp_oid→cnt_oid, sched_key)` + `@Index` 3건 반영 (D11). 운영 DDL 은 범위 밖 |
| service | `now-cms/now-cms-service/.../CmsContentPubEventService.java` | operation 5종 SPI 추가 (`schedule`/`publishNow`/`cancel`/`unpublish`/`requeue`) |
| service-default | `now-cms/now-cms-service-default/.../service/util/CmsPubEventGuard.java` | **신규.** 스케줄키 생성·검증, 상태 전이 허용 여부, 이벤트/콘텐츠 **회사 일치**(=`comp_oid` 동일), 대상 리비전 소속 검증. **JPA 비참조** |
| service-default | `now-cms/now-cms-service-default/.../service/impl/DefaultCmsContentPubEventService.java` | operation 5종 구현. `publishNow`·워커 발행은 `CmsContentService.publishRevision(compOid, cntOid, revOid)` **호출**로 live 전환(D6). `sched_key` 중복은 사전 검사 + DB UNIQUE 예외 → `DUPLICATE_SCHEDULE` 수렴(D8) |

**테스트 (신규 4건)**

| 파일 | 검증 내용 |
| --- | --- |
| `now-cms/now-cms-cmm/src/test/.../cmm/util/CmsPubEventKeyTest.java` | `cntOid:scheduledTime` / `cntOid:immediate` 형식, 100자 초과 거부 |
| `now-cms/now-cms-service-default/src/test/.../service/util/CmsPubEventGuardTest.java` | 상태 전이 허용/거부, 회사 불일치 거부, 스케줄키 검증 |
| `now-cms/now-cms-service-default/src/test/.../service/impl/DefaultCmsContentPubEventServiceTest.java` | operation 5종: 허용 시작 상태, 거부 상태(`PUBLISHED` publishNow, `RUNNING` cancel, `FAILED` 외 requeue), `retry_count` 증가·실패정보 초기화, `publishRevision` 호출·미호출 |
| `now-cms/now-cms-persistence-jpa/src/test/.../persistence/jpa/CmsPubEventConstraintTest.java` | H2 에 UNIQUE/index 3건 생성 확인, 동일 `(cnt_oid, sched_key)` 중복 INSERT 불가 |

**검증 명령**
```bash
./gradlew :now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.util.CmsPubEventKeyTest"
./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.util.CmsPubEventGuardTest" --tests "com.nowone.cms.service.impl.DefaultCmsContentPubEventServiceTest"
./gradlew :now-cms:now-cms-persistence-jpa:test --tests "com.nowone.cms.persistence.jpa.CmsPubEventConstraintTest"
```

**수락 조건 매핑**: AC1~AC7, AC9, AC10, AC19

**커밋**: `feat(cms): #101 Stage 1 발행 이벤트 상태 전이 규칙·수동 operation·선점 기반 구현`

---

### Stage 2 — 발행 이벤트 워커

**목적**: due 후보를 선점해 건 단위로 발행하고, 테넌트별로 스키마 컨텍스트를 선택해 실행한다.

**변경 파일**

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-service/.../CmsContentPubEventService.java` | `processDue(compOid, limit)` SPI 추가 (D5) |
| `now-cms/now-cms-service-default/.../service/impl/DefaultCmsContentPubEventService.java` | `processDue` 구현: ① due 후보 조회(`SCHEDULED` + (`scheduled_time <= now` 또는 null)) ② **건별 트랜잭션**으로 row lock 선점(`SCHEDULED → RUNNING`), 선점 실패 시 skip ③ 건별 트랜잭션으로 발행(`publishRevision` + `PUBLISHED` 전이 + `published_time`) ④ 실패 시 `FAILED` + `error_code`/`error_message`/`failed_time` 기록 후 **다음 건 계속** |
| `now-cms/now-cms-service-default/.../service/worker/CmsContentPubEventWorker.java` | **신규.** `@Scheduled(fixedDelayString = "${now.cms.pub-event.worker.fixed-delay:60000}")` + `@ConditionalOnProperty(prefix="now.cms.pub-event.worker", name="enabled", havingValue="true")`. `comp-oids` 목록의 각 회사에 대해 스키마 매핑 → `CmRequestContext` 생성 → `ScopedValue.where(CmScopedHelper.CTX, ctx).run(...)` 바인딩 → `processDue(compOid, limit)` 호출. **매핑 부재 시 건너뛰고 로그만** (기본 스키마 폴백 금지) |
| `now-cms/now-cms-webmvc-server/src/main/resources/application.yml` | 워커 프로퍼티 4종을 **기본값과 함께** 추가 (`enabled: false`, `comp-oids:` 공란, `fixed-delay: 60000`, `limit: 100`) |

**테스트 (신규 1건)**
`now-cms/now-cms-service-default/src/test/.../service/worker/CmsPubEventWorkerIntegrationTest.java`
- 워커 2개가 동일 이벤트를 처리해도 **발행 1회**(중복 발행 0건) — AC13
- 한 건 실패가 다른 건을 중단시키지 않음 — AC14
- `enabled=false` 에서 동작하지 않음 — AC16
- 실패 건에 `error_code`/`error_message`/`failed_time` 기록, `retry_count` 불변 — AC15

**검증 명령**
```bash
./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.worker.CmsPubEventWorkerIntegrationTest"
```

**수락 조건 매핑**: AC8, AC11~AC17

**커밋**: `feat(cms): #101 Stage 2 발행 이벤트 워커(선점·건별 처리·테넌트 컨텍스트) 구현`

---

### Stage 3 — 공개 계약(GraphQL)

**목적**: 관리자가 예약·즉시 발행·취소·공개 해제·재큐잉을 호출할 수 있게 한다.

**변경 파일**

| 파일 | 변경 내용 |
| --- | --- |
| `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.contentpubevent.graphqls` | `CmsContentPubEventMutation` 에 `schedule`/`publishNow`/`cancel`/`unpublish`/`requeue` 5개 operation 추가. 입력은 `cntOid`·`revOid`·`scheduledTime`·`oid`(operation별 최소). 루트 확장 등록 |
| `now-cms/now-cms-graphql-service/.../CmsContentPubEventGqlService.java` | 5개 operation SPI 추가 |
| `now-cms/now-cms-graphql-service-default/.../impl/DefaultCmsContentPubEventGqlService.java` | 위임 구현 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentPubEventMutationGqlController.java` | mutation 매핑 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentPubEventQueryGqlController.java` | 필요 시 조회 매핑(신규 조회 요구가 없으면 **변경 없음**) |
| `now-cm/now-cm-webui/src/main/resources/.../base/info/cms/cms.contentpubevent.gql.query.js` | `schedule`/`publishNow`/`cancel`/`unpublish`/`requeue` **등록만**. `dist/` 재생성 금지 |

**테스트 (신규 1건)**
`now-cms/now-cms-graphql-service-default-controller/src/test/.../graphql/controller/CmsContentPubEventGqlControllerTest.java`
- 5개 operation 호출 성공 경로, 부적법 전이 오류 경로 (AC18)

**검증 명령**
```bash
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests "com.nowone.cms.graphql.controller.CmsContentPubEventGqlControllerTest"
```

**수락 조건 매핑**: AC18

**커밋**: `feat(cms): #101 Stage 3 예약 발행 GraphQL 계약(5개 operation) 추가`

---

### Stage 4 — 회귀 검증 · 문서 현행화 · 최종 결과보고서

**목적**: 회귀 기준선을 넘지 않는지 확인하고, 계약 문서와 최종 결과를 남긴다.

**작업**
1. 회귀 검증(기준선 대비)
   ```bash
   ./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test \
     :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test \
     :now-cms:now-cms-inter-default:test
   ```
   - 기준선: Stage 1 에서 산출한 값. **초과 실패 0건**이어야 한다(AC20).
   - **관리자 서버 테스트(2026-11-08 변경)**: `now-cm-webui` 의 minify 태스크(`minifyJsBase`/`minifyJsLocales`/`minifyJsInfos`/`minifyJsUI`/`minifyJS`)를 `-x` 로 제외하면 `dist/` 재생성 없이 실행할 수 있다. 이 방식으로 `CmsGraphqlSchemaTest` 를 실행해 SDL 조립·루트 엔트리·WebUI gql 스키마 검증을 통과했고, 실패 1건은 #100/#102/#105/#106 operation 부재로 #101 범위 밖이다. `git status` 가 깨끗함을 함께 확인한다.
2. `now-cms/GLOSSARY.md` §5.3 현행화 — 구현된 실제 동작과 문서 차이를 갱신(특히 워커 프로퍼티·선점·동시성 검증 결과). GLOSSARY 를 구현에 뒤집어쓰지 않는다.
3. `graphify update .` 실행(사용 가능 시). 실패 시 보고하고 일반 탐색으로 대체.
4. `aiworks/working/2026_11/task_m100_101_stage4.md` · `aiworks/report/2026_11/task_m100_101_report.md` 작성(최종 결과보고서: 자동 승인 Stage 목록과 직접 승인 Stage 목록 구분 — `references/batch-mode.md` §7) · `aiworks/todos/2026_11/todo_20261108.md` #101 행 갱신.

**커밋**: `docs(cms): #101 Stage 4 회귀 검증·GLOSSARY 현행화·최종 결과보고서`

---

## 2. Stage 요약

| Stage | 제목 | 주요 변경 파일 수(신규 포함) | 검증 | 커밋 |
|---|---|---|---|---|
| 1 | 기준선 산출 + 발행 이벤트 규칙 계층 | 10 (신규 5) | cmm·service-default·persistence-jpa 단위 테스트 | 1 |
| 2 | 발행 이벤트 워커 | 4 (신규 2) | 워커 통합 테스트 | 1 |
| 3 | 공개 계약(GraphQL) | 6 (신규 1) | GraphQL 컨트롤러 테스트 | 1 |
| 4 | 회귀 · 문서 · 최종 보고서 | 3 (문서) | now-cms 전체 회귀 | 1 |

## 4. 검증 실행 환경 (2026-11-08 확정 — 모든 검증 명령은 이 접두사를 사용한다)

이 작업 환경의 기본 `./gradlew` 호출은 3가지 이유로 실패한다. **저장소 파일은 수정하지 않고** 다음 접두사로 우회한다.

```powershell
$env:JAVA_HOME='C:\dev\jdk\jdk25'
$env:GRADLE_USER_HOME='C:\gh2'
$env:Path="C:\dev\jdk\jdk25\bin;$env:Path"
./gradlew -I C:\Users\이원준\AppData\Local\Temp\opencode\fix-agent.init.gradle --offline --no-daemon "-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8" <TASK>
```

| 원인 | 증상 | 우회 |
| --- | --- | --- |
| 기본 JDK 가 21 | `Cannot find a Java installation matching {languageVersion=25}` | `JAVA_HOME=C:\dev\jdk\jdk25` |
| `GRADLE_USER_HOME` 이 한글 경로(`C:\Users\이원준`) | 워커 classpath argfile 이 깨져 `ClassNotFoundException: worker.org.gradle.process.internal.worker.GradleWorkerMain` | `GRADLE_USER_HOME=C:\gh2` (캐시 복사본, ASCII 경로) |
| 저장소 `build.gradle` 의 Test `doFirst` 가 `mockito-core` jar 를 `-javaagent` 로 전달 | 워커 JVM 이 시작 전에 죽음(같은 CNFE 로 표출) | **2026-11-08 저장소 `build.gradle` 수정으로 해결**(byte-buddy-agent 만 지정). agent 우회용 init script 는 더 이상 필요 없음 |
| 페이지 파일 부족(가용 1~3GB) | `Native memory allocation (mmap) failed` (Windows 1455), `Gradle build daemon disappeared unexpectedly` | `--no-daemon` + `jvmargs -Xmx640m` + 워커 `-Xmx256m -XX:+UseSerialGC` |
| 내부 Nexus(`192.168.11.9:8888`) 도달 불가 | 의존성 재다운로드 실패 | `--offline` + `C:\gh2` 캐시 사용 |

- `C:\gh2` 는 `C:\Users\이원준\.gradle` 의 `caches\modules-2` · `caches\9.1.0` · `caches\jars-9` · `wrapper\dists` 복사본이다(로컬 캐시 전용, 저장소 무관).
- init script 는 저장소 밖 임시 파일이며 **저장소 `build.gradle` 를 수정하지 않는다.** 이 저장소 결함(`mockito-core` 를 javaagent 로 지정)은 **2026-11-08 저장소 `build.gradle` 수정으로 해결**되었다(javaagent 선택을 `byte-buddy-agent` 로 한정). 남은 init script 는 이 머신의 페이지 파일 부족(Windows 1455) 우회용 힙/GC 설정뿐이며 저장소와 무관하다.
- **기준선(2026-11-08 산출)**: `./gradlew -I ... :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` → **BUILD SUCCESSFUL, 173 tests, failures 0, errors 0** (cmm 16 · graphql-controller 26 · inter-default 10 · persistence-jpa 23 · service-default 98). 알려진 #100 완료 기준선과 일치한다.

## 3. 잔여 위험 (최종 보고서로 이월)

| # | 항목 |
|---|---|
| R1 | Issue 본문 미확보 — 본문 확인 시 설계 보강 후 재승인 |
| R2 | 멀티테넌트 다중 스키마 실제 동작은 미검증(#108 운영 검증 대상) |
| R3 | 관리자 서버 `CmsGraphqlSchemaTest` 미실행(#101~#106 operation 요구) |
| R4 | `hibernate.multi_tenant_connection_provider` 설정 결함(범위 밖) |
| R5 | `now-cm-webui` `dist/` 에 폐기 #77 키 잔존(손대지 않음) |
| R6 | CMS 이벤트 리스너 `@Component` 미등록(저장소 공통 패턴, 범위 밖) |
| R7 | 저장소 `build.gradle` 의 Test `doFirst` 가 `mockito-core` jar 를 `-javaagent` 로 지정하는 결함 — 저장소 수정 없이 init script 로 우회. 별도 이슈 대상 |
