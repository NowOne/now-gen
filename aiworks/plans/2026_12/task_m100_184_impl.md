# 구현계획서 v1 — [now-cm-event][P1] 격리 Spring 컨텍스트 검증 (#184)

- **Issue / 마일스톤:** [NowOne/now-msa #184](https://github.com/NowOne/now-msa/issues/184) / `m100`.
- **브랜치 / 기준 커밋:** `local/task184` / `d056a6690` (`local/devel`).
- **작성일 / 승인 범위:** 2026-12-05. 작업지시자의 “batch 모드 승인”에 따른 [수행계획서 v1 §6](task_m100_184.md#6-중단-조건롤백승인-게이트)의 Stage 1~5 사전 일괄 승인. 실행 전 결정 확인은 §6을 따른다.

대상 파일 상한은 [수행계획서 §5](task_m100_184.md#5-허용-파일-목록)를 따른다. 아래 명령은 후속 구현 Stage용이며 현재 문서 작업에서는 실행하지 않는다. `test`는 `RegisteredEventListenerIsolationTest` 단일 클래스만 선택한다. Stage 보고서는 `aiworks/working/2026_12/`의 `task_m100_184_stageN.md`에 기록한다. 각 Stage 검증 전에 해당 Gradle 명령을 `--dry-run`으로 점검한다.

## 1. Stage 1 — 기준선·검증 대상 확정

| 항목 | 내용 |
| --- | --- |
| 목표 | 실제 리스너 등록 목록과 테스트 협력 빈의 기준선을 확정하고, `ShareHistoryEntity`의 H2 생성 가능성을 1회 확인한다. |
| 대상 파일 | `RegisteredEventListenerIsolationTest.java`, 필요 시 신규 `RegisteredEventListenerTestConfig.java`, `task_m100_184_stage1.md`. `build.gradle`은 기본적으로 수정하지 않는다. |
| 구체 변경 | [타당성 분석](../../tech/2026_12/task_m100_184_feasibility.md) §2.2의 15개를 `AmBeanConfig.java:55–117`, `HrBeanConfig.java:40–70`, `ShareBeanConfig.java:17–25`와 대조해 **빈 이름·클래스·등록 메서드·인자·한정자**를 보고서 표로 특정한다. AM의 실제 메서드명 `amRoleSbujectEventListener`도 이름 비교에 그대로 쓴다. 대표안은 `ShareConfigEventListener`의 실제 `@Bean shareConfigEventListener`(Share 설정 17–20행)다. 아래 stub 기준을 점검한다. 해당 단일 클래스의 첫 테스트에서 외부 접속 없이 단일 스키마 H2에 `ShareHistoryEntity`만 `hibernate.hbm2ddl.auto=create-drop`으로 매핑하고 JDBC 메타데이터 또는 테이블 조회로 생성 사실을 확인한다. 컨텍스트 기동 여부만으로 성공을 판단하지 않는다. |
| 검증 명령 | `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationTest*"` (Stage 1에는 DDL 확인만 구현하여 실제 1회 실행). |
| 완료 판정 | 15개 등록/의존 표와 stub 목록, 대표 대상 결정 근거, 실제 종료 코드·JUnit 및 테이블 생성 성공/실패 근거를 기록한다. 성공한 검증만 자동 진행 가능하다. DDL 실패 시 S6은 **미실행(사유: H2 DDL 생성 미확인)**, 증상과 원인을 기록하고 수행계획서 §6에 따라 중단한다. H2 클래스패스가 부족하면 의존성을 임의로 추가하지 않는다. |
| 롤백 단위 | Stage 1 커밋 1개; 실패한 미완료 Stage는 커밋하지 않는다. |

Stage 1에서 확정할 stub 기준(실제 설정의 `@Bean` 정의를 복제하지 않음):

| 슬라이스 | 필요한 협력 빈 |
| --- | --- |
| SHARE 최소 등록 | `EventHistoryService` 1개. 정책/DTO 관찰 시 `DefaultEventHistoryService`는 실제 구현을 쓰고 하류 `ShareEventHistoryInterService`만 기록용으로 교체한다. |
| AM 추가 | `AmCacheInvalidationService`, `AmPermHashService`, `AmPermSubjectService`, `AmResourceService`, `AmRoleSubjectService`, `AmRoleSubjectRepository` 타입의 이름 있는 `amRoleSubjectJPAdapterRepository`. 마지막 빈은 `AmBeanConfig.java:31–37`의 실제 `@Primary` 라우팅 빈이 선택하도록 한다. 공통 `EventHistoryService`는 공유한다. |
| HR 추가 | `HrUserRepository`, `CmCache<HrUser.DTO>`(`hrUserSolidCache`), `StringCmCache`(`idToOidCache`), `CmSolidCache<String>`(`stringSolidCache`), `HrGroupService`, `ShareEventHistoryInterService`. `HrBeanConfig.java:76–101`의 검증기 빈에는 `HrGroupRepository`·`HrGroupUserRepository`도 필요하다. |
| S6 실제 이력 체인 | 이력 서비스 및 저장소는 stub하지 않는다. `ModelMapper`와 테스트용 `IdGenerator`, 범위 밖 `RollbackEventInterService`의 stub만 제공한다. |

## 2. Stage 2 — 격리 Spring 컨텍스트 하네스 구축

| 항목 | 내용 |
| --- | --- |
| 목표 | 운영 전역 구성을 불러오지 않고 실제 빈 등록·이벤트 전달에 필요한 테스트 하네스를 만든다. |
| 대상 파일 | `RegisteredEventListenerIsolationTest.java`, `RegisteredEventListenerTestConfig.java`, `task_m100_184_stage2.md`. |
| 구체 변경 | `AnnotationConfigApplicationContext` 또는 `@SpringJUnitConfig`로 S0 등록 슬라이스에 `AmBeanConfig`·`HrBeanConfig`·`ShareBeanConfig` 및 Stage 1의 stub을 등록한다. 동작 슬라이스에는 `ShareBeanConfig`, 실제 `SpringEventPublisher`, `JpaTransactionManager`, 단일 스키마 H2, 클래스 기반 트랜잭션/비동기 프록시, 동기 `taskExecutor`와 `@EnableAsync`를 조립한다. 관리자 서버 Boot 진입점·운영 `JpaConfig`·`CommonSettingConfig`·`test-db` 프로필/시드는 로드하지 않는다(타당성 분석 §3.2·§5). 트랜잭션 경계는 테스트의 `TransactionTemplate`으로 제어한다. |
| 검증 명령 | `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationTest*"` |
| 완료 판정 | S0에서 실제 `EventListener` 빈의 이름과 대상 타입 목록이 Stage 1 표의 15개와 일치하고 미등록 18개가 없음을 단언한다. 동작 슬라이스에서도 대상 SHARE 리스너 빈이 로드된 사실을 확인한다. 종료 코드 0, 신규·기준선 초과 실패 0. |
| 롤백 단위 | Stage 2 커밋 1개. |

## 3. Stage 3 — 커밋·롤백 시나리오 검증

| 항목 | 내용 |
| --- | --- |
| 목표 | S1~S4에서 같은 입력의 트랜잭션 결과에 따른 호출과 컨텍스트 전달을 결정적으로 비교한다. |
| 대상 파일 | `RegisteredEventListenerIsolationTest.java`, 필요한 테스트 하네스, `task_m100_184_stage3.md`. |
| 구체 변경 | 유효한 `ShareConfig.Event`의 ADD 경로를 실제 발행기로 발행한다. 리스너 `on()`을 직접 호출하지 않는다. `SyncTaskExecutor`와 기록용 이력 포트를 사용해 테스트별 제출·포트 호출 횟수와 DTO를 관찰한다. 커밋 전 0회, 종료 후 1회(S1); `setRollbackOnly()` 종료 후 0회(S2); 활성 트랜잭션 밖에서 0회(S3, `fallbackExecution=false`). S4는 `ScopedValue.where(...)` 스코프 안에서 커밋까지 끝낸다. 같은 이벤트의 미바인딩 실행과 비교하고 실제 실행기 관찰은 S5에 남긴다. `void @Async` 예외가 호출자에게 전달되지 않으므로 예외가 없었다는 사실을 성공 근거로 사용하지 않는다. |
| 검증 명령 | `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationTest*"` |
| 완료 판정 | 커밋/롤백/무트랜잭션 1/0/0, 커밋 DTO의 `actionType`·`targetType`, S4에서 바인딩된 `session-1`·`request-1`·시퀀스 1 및 미바인딩 `NO-SESSION`·`NO-REQUEST`·시퀀스 1을 단언한다. 종료 코드 0, 신규·기준선 초과 실패 0. |
| 롤백 단위 | Stage 3 커밋 1개. |

## 4. Stage 4 — 이력 저장·전파 검증

| 항목 | 내용 |
| --- | --- |
| 목표 | 실제 실행기의 워커 전파(S5)와 실제 이력 행(S6)을 서로 다른 증거로 검증한다. |
| 대상 파일 | `RegisteredEventListenerIsolationTest.java`, `RegisteredEventListenerTestConfig.java`, `task_m100_184_stage4.md`. |
| 구체 변경 | S5에는 실제 `AsyncConfig`를 가져오고 동기 `taskExecutor`는 제거한다. 제출 시 바인딩 있음/없음을 나누어 워커 스레드와 합성 전의 바인딩 여부, 실제 서비스가 포트에 전달한 DTO를 기록한다. 케이스별 `CountDownLatch`로 `await(5, SECONDS)`하며 타임아웃·누락을 실패로 판정한다(폴링·`sleep`·Awaitility 없음). S6에는 동기 실행기와 `DefaultEventHistoryService` → `DefaultShareEventHistoryInterService` → `DefaultShareHistoryService` → `ShareHistoryJPAdapterRepository`를 둔다. 필요한 JPA 빈은 최소 엔티티·`SharedEntityManagerCreator`·`JpaRepositoryFactory` 선례를 적용한다(타당성 분석 §8 #15). 바인딩·미바인딩 커밋을 독립 실행하고 발행 트랜잭션 밖에서 행을 조회한다. 롤백은 행을 남기지 않는지 확인한다. Stage 1 DDL 실패 시에는 D4에 따라 S6 미실행이며, 승인된 재개 없이는 이 Stage를 수행하지 않는다. |
| 검증 명령 | `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListenerIsolationTest*"`<br>`./gradlew :now-mvc-server:now-admin-mvc-server:compileJava`<br>`./gradlew :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck` |
| 완료 판정 | S5는 발행 스레드와 다른 워커 및 바인딩 값과 미바인딩 합성 값의 차이를 증명한다. S6 실행 시 케이스별 커밋 행 1건, 롤백 행 0건, NOT NULL 6개와 비어 있지 않은 checksum, 바인딩 식별자 및 합성 센티넬 행을 확인한다. DDL 실패 경로는 **미실행(사유: H2 DDL 생성 미확인)**이고 저장 수락 조건은 미충족으로 남긴다. 종료 코드·JUnit 건수를 남기고 실행한 검증의 실패를 숨기지 않는다. |
| 롤백 단위 | Stage 4 커밋 1개. |

## 5. Stage 5 — 최종 결과보고서 + todo 갱신

| 항목 | 내용 |
| --- | --- |
| 목표 | #184 수락 조건별 증거와 미충족 항목을 명시하고 최종 승인을 요청한다. |
| 대상 파일 | `task_m100_184_stage5.md`, `aiworks/report/2026_12/task_m100_184_report.md`, `aiworks/todos/2026_12/todo_20261205.md`, `.scratch/workflow/state/task_github_184.md`(커밋 제외). |
| 구체 변경 | D1~D6, Stage 커밋, 실제 실행 명령·종료 코드·JUnit 건수, S0~S6 증거와 미실행 사유를 기록한다. 보고서 §8에는 직접 호출만으로 부족한 이유, H2 한계, 운영 프록시 순서·실제 운영 스레드풀/재시도 정책·트래픽 빈도·다중 서버 환경 등 수행계획서 §2.3의 한계를 축소 없이 남긴다. #183 todo를 보존하며 #184 절과 로컬 상태만 갱신한다. |
| 검증 명령 | `git status --porcelain` 및 Stage 보고서·검증 결과 대조. 새 Gradle 실행 없음. |
| 완료 판정 | 최종 보고서와 todo·상태에서 실행·미실행·미충족과 최종 승인 대기를 구분한다. 통합·push·Issue 종료는 별도 승인 전 미실행이다. |
| 롤백 단위 | Stage 5 커밋 1개(로컬 상태 파일 제외). |

## 6. 실행 전 작업지시자에게 물어야 할 결정 목록

승인된 D1~D6의 전제를 바꾸지 않는다. 아래 질문은 구현 레인 진입 전 명시적 답변/기존 승인 근거와 대조할 항목이다. 계획 승인이나 Router 후보 기록만으로 개별 결정에 답했다고 간주하지 않는다.

| 결정 | 작업지시자에게 확인할 질문 | 계획의 기준 및 미확인 시 동작 |
| --- | --- | --- |
| D3 — 대표 리스너 선택 | 실제 `ShareBeanConfig#shareConfigEventListener`의 `ShareConfigEventListener`를 대표로 확정하는가? | 타당성 분석 §2.4·§6.1의 대표안이다. 답이 없거나 다른 후보가 제시되면 추정하지 않는다. |
| D4 — H2 DDL 실패 시 축소 범위 | 실패 시 S6을 D4 미실행으로 남기고, 기존 범위의 빈·커밋·전파 등 독립 검증만 재개할 것인지, 아니면 전체를 보류할 것인지? | 저장 검증 항목이나 수락 기준의 축소는 없다. DDL 실패 시 S6 사유는 고정이며, 자동 진행하지 않는다. 대체 DDL·mock 저장으로 충족 처리하지 않는다. |
| D1 — 관리자 서버 단일 클래스 실행 승인 | `--tests "*RegisteredEventListenerIsolationTest*"`로 지정한 단일 클래스의 실행 승인 근거가 확인되는가? | 관리자 서버 전체 테스트는 금지다. 단일 클래스의 실행 승인 범위가 불명확하면 Stage 1 DDL 확인도 실행하지 않는다. |

## 7. 검증 후속 항목 및 승인 게이트

- 전체 스위트·GenTest·관리자 서버 전체 테스트·운영/공유 DB·운영 DDL·Graphify 갱신은 미실행으로 기록한다. `spotlessApply` 모듈 외 적용 및 운영 의존성·버전 변경은 금지다.
- [수행계획서 §6](task_m100_184.md#6-중단-조건롤백승인-게이트)의 자동 진행·강제 중단 조건을 따른다. 미결 결정은 추정하지 않고 기록·보고한다. 최종 결과 승인·통합(merge)·push·Issue 종료는 각각 별도 승인 대상이다.
