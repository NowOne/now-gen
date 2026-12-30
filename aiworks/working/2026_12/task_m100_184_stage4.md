# #184 Stage 4 — 실제 워커 전파와 H2 이력 저장

- **워크트리 / 시작 HEAD:** `local/task184` / `49181aff5` (Stage 3). 시작 시 작업 트리는 깨끗했다.
- **범위:** [수행계획서 D1~D6](../../plans/2026_12/task_m100_184.md), [구현계획서 §4](../../plans/2026_12/task_m100_184_impl.md). 이 단계에서는 허용된 테스트 패키지와 본 문서만 수정한다. 커밋은 수행하지 않는다.

## 1. S5 — 실제 `ThreadPoolTaskExecutor`에 제출된 워커

- `RegisteredEventListenerAsyncTest`는 선행 `ShareEventJpaConfig`를 재사용한다. 실제 `ShareBeanConfig`의 `shareGroupEventListener`, `SpringEventPublisher`, 케이스별 H2 `DataSource`, `ShareHistoryEntity`만 관리하는 Hibernate EMF(`create-drop`), `JpaTransactionManager`를 사용한다. `SynchronousAsyncConfig` 없이 관리자 서버의 `AsyncConfig.java:10–34`를 구성 클래스로 직접 등록한다. 따라서 운영 코드의 `@EnableAsync`, `taskExecutor`(코어 10, 최대 50, 큐 100, `CmAsync-`, `CallerRunsPolicy`)와 `CmRequestContextTaskDecorator`를 재구현하지 않는다.
- `ShareGroup.Event.ADD`를 `TransactionTemplate` 안에서 발행하고 콜백을 정상 반환해 커밋한다. 바인딩 케이스의 `ScopedValue.where(CmScopedHelper.CTX, requestContext)` 범위는 발행뿐 아니라 `AFTER_COMMIT` 제출까지 감싼다. 대기는 발행자 바인딩 범위를 벗어난 뒤에 한다.
- 실제 `DefaultEventHistoryService`가 만든 DTO를 저장 대역 `WorkerHistoryPort`에서 기록한다. ADD의 이력 기록 경계에서 워커의 스레드명과 `CmScopedHelper.ctx()`도 함께 수집하므로, 바인딩 객체와 합성 DTO 값은 구분된다. ADD 한 번당 이력 기록 호출 한 번을 관측한다.
- 병행 안전한 큐에 관측값을 넣은 뒤 `CountDownLatch.countDown()`한다. 테스트는 `await(5, SECONDS)`로 기다린다. 이어 추가 제출이 없는 전용 풀을 정상 종료하고 `awaitTermination(5, SECONDS)`로 이미 제출된 리스너 작업의 반환을 확인한 다음 정확히 1회인지 검사한다. 최초 콜백 직후 개수를 읽는 경쟁, 동작 시점에 대한 `sleep` 가정, 폴링 및 재시도가 없다. 래치 또는 종료 시간 초과는 성공으로 처리하지 않는다. 래치 실패 메시지에는 시나리오와 실행/대기/완료 작업 수가 찍히고, 비동기 예외가 발생하면 워커 로그에서 원인을 확인한다.

최종 JUnit XML의 `<system-out>`에서 아래 값을 확인했다. 첫 실행과 최종 실행 모두 S5 시간 초과가 없었다.

| 케이스 | 이력 호출 | 발행자 → 워커 | 워커의 실제 바인딩 | DTO `sessionId` / `requestId` / `requestSeq` |
| --- | ---: | --- | --- | --- |
| 바인딩 | 1 | `Test worker` → `CmAsync-1` | 발행자가 넘긴 것과 동일한 컨텍스트 객체 | `s5-session` / `s5-request` / `1` |
| 미바인딩 | 1 | `Test worker` → `CmAsync-1` | 없음 (`null`) | `NO-SESSION` / `NO-REQUEST` / `1` |

두 `CmAsync-1`은 서로 다른 케이스의 독립 풀에서 생성된 스레드다.

## 2. S6 — 실제 이력 체인과 JDBC 행

`RegisteredEventListenerHistoryTest`는 동일한 SHARE/H2/JPA 하네스에 **동기** `SyncTaskExecutor`를 붙인다. 저장 동작 자체를 S5의 워커 스케줄링과 분리한다. 이력 기록 대역은 등록하지 않고 다음 실제 구현을 가져온다.

| 구현체 / 구성 | 역할 및 근거 |
| --- | --- |
| `DefaultEventHistoryService` (`now-inter/common-impl`, `DefaultEventHistoryService.java:23,35–88`) | `ShareEventHistoryInterService`를 주입받아 요청 정보, 이벤트 대상/종류, 버전으로 DTO를 만들고 `addEvent(ShareHistory.DTO)`에 전달한다. |
| `DefaultShareEventHistoryInterService` (`now-share-inter-default`, `DefaultShareEventHistoryInterService.java:15–31`) | `ShareHistoryService`를 주입받아 checksum이 없으면 계산하고 `add(dto)`를 호출한다. 버전 조회도 같은 서비스에 위임한다. |
| `DefaultShareHistoryService` (`now-share-service-default`, `DefaultShareHistoryService.java:34–64`) | `IdGenerator`, `ShareHistoryRepository`, `RollbackEventInterService`를 주입받는다. `@Transactional add(ShareHistory.DTO)`에서 이력 OID를 발급하고 Repository로 저장한다. |
| `ShareHistoryJPAdapterRepository` (`now-share-persistence-jpa`, `ShareHistoryJPAdapterRepository.java:33–43,114–149,317–319`) | `ShareHistoryJPARepository`, `EntityManager`, `ModelMapper`, `IdGenerator`를 주입받아 실제 엔티티로 매핑하고 저장한다. 버전은 `ShareHistoryJPARepository.java:22–26`의 JPQL로 조회한다. |
| `historyEntityManager`, `shareHistoryJPARepository` | `SharedEntityManagerCreator`로 트랜잭션에 바인딩되는 `EntityManager` 프록시를 만들고 테스트 빈에 `@Primary`를 지정한다. `JpaRepositoryFactory`로 저장소 하나만 구성한다. `ShareHistoryEntity.java:38`에 매핑된 `PUBLIC.now_share_history`를 사용한다. |
| `modelMapper`, `idGenerator`, `rollbackEventInterService` | 실제 `ModelMapper`, 케이스별 순차 테스트 ID 발급기, 호출되면 실패하는 보상 롤백 발행 대역. 보상 이벤트 발행은 ADD 경로에 사용되지 않는다. |

바인딩 커밋, 미바인딩 커밋, 발행 트랜잭션 롤백은 각각 빈 H2에서 독립적으로 실행한다. 발행 트랜잭션이 끝나고 활성 트랜잭션이 없는 상태에서 `JdbcTemplate`로 테이블 전체를 조회한다. 서비스 반환값이나 JPA 캐시를 행 저장 증거로 쓰지 않는다. 커밋 시 행 수 1건과 `oid`, `action_type`, `target_type`, `target_oid`, `session_id`, `request_id`, `request_seq`, `target_version`, 비어 있지 않은 `hist_checksum`을 검사한다. 롤백은 행 수 0건을 검사한다.

최종 JUnit XML에서 **실제 행 저장을 확인했다**. 두 커밋 케이스의 `oid=stage4-history-1`, `action_type=ADD`, `target_type=ShareGroup`, `target_oid=stage4-history-group`, `target_version=1`이었다. 두 행 모두 checksum이 비어 있지 않았다.

| 케이스 | 행 수 | `session_id` / `request_id` / `request_seq` |
| --- | ---: | --- |
| 바인딩 커밋 | 1 | `s6-session` / `s6-request` / `1` |
| 미바인딩 커밋 | 1 | `NO-SESSION` / `NO-REQUEST` / `1` |
| 발행 트랜잭션 롤백 | 0 | 해당 없음 |

첫 실행에서는 `ShareHistoryJPAdapterRepository.java:33–37`의 생성자 `EntityManager`에 대해 Spring이 `entityManagerFactory`와 `historyEntityManager`를 둘 다 후보로 찾아 `NoUniqueBeanDefinitionException`이 발생했다. S6 세 케이스는 컨텍스트 초기화에서 실패해 그 실행에서는 행을 검사하지 못했다. 테스트용 공유 프록시만 `@Primary`로 표시한 뒤 같은 명령으로 다시 실행했다. 운영 코드와 실제 저장 체인은 변경하지 않았다.

## 3. 명령과 실행 증거

다음 명령은 워크트리 루트에서 실행했다. JUnit 집계는 전체/성공/실패/오류/건너뜀 순서이다.

| 명령 | 종료 코드 | JUnit / 비고 |
| --- | ---: | --- |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` (최초) | 1 | 해당 없음. Java 3개의 줄바꿈 포맷 위반. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessApply "-PspotlessIdeHook=<대상 Java의 쉼표 구분 절대경로>" --console=plain` | 0 | 해당 없음. 각 dry-run도 0. 첫 적용은 변경 Java 3개, 이후 두 적용은 각각 변경된 S5 파일과 S6 파일 하나만 지정했다. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` (중간) | 1 | 해당 없음. S5 주석 수정 후와 S6 빈 지정 수정 후의 두 검사에서 LF/CRLF 혼합을 발견하고 각각 수정했다. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` (최종) | 0 | 해당 없음. `spotlessJava`와 `spotlessJavaCheck` 실행. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListener*" --rerun-tasks --console=plain` (첫 실행) | 1 | **13/10/3/0/0**. S6 빈 초기화 실패, S5와 선행 8건 통과. 224 태스크 실행, 5m 29s. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListener*" --rerun-tasks --console=plain` (수정 후) | 0 | **13/13/0/0/0**. 224 태스크 실행, 4m 53s. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:compileJava --console=plain` | 0 | 해당 없음. 필터 검증에서 컴파일했고 이 명령에서는 `UP-TO-DATE`. |

최초 및 최종 실행의 `now-mvc-server/now-admin-mvc-server/build/test-results/test/TEST-*.xml`을 직접 읽었다. 최종 XML은 아래 5개이며 다른 클래스는 없었다.

| XML 클래스 접미사 | 최종 timestamp (UTC) | 전체/성공/실패/오류/건너뜀 |
| --- | --- | --- |
| `RegisteredEventListenerAsyncTest` | `2026-12-05T00:07:42.789Z` | 2/2/0/0/0 |
| `RegisteredEventListenerHistoryTest` | `2026-12-05T00:07:33.583Z` | 3/3/0/0/0 |
| `RegisteredEventListenerIsolationS0Test` | `2026-12-05T00:07:43.527Z` | 2/2/0/0/0 |
| `RegisteredEventListenerIsolationTest` | `2026-12-05T00:07:45.786Z` | 1/1/0/0/0 |
| `RegisteredEventListenerTransactionTest` | `2026-12-05T00:07:46.018Z` | 5/5/0/0/0 |

로그는 `$env:LOCALAPPDATA/Temp/opencode/`의 `task184-stage4-test.log`(첫 실행), `task184-stage4-test-final.log`, `task184-stage4-compile.log`, `task184-stage4-spotless-complete.log`에 있다.

전체 스위트, 필터 없는 관리자 서버 `test`, GenTest, 운영/개발 DB·운영 DDL, 운영 의존성/버전 변경, Graphify, 커밋, push/merge 및 Issue 조작은 수행하지 않았다.

## 4. 증명 범위와 Stage 5 진입 조건

- **동기 실행기 (S1~S4, S6):** 격리 컨텍스트에서 대표 ADD는 발행 트랜잭션 커밋 전에는 처리되지 않고 정상 커밋 후 한 번 처리된다. 발행 롤백/무트랜잭션은 S1~S4에서 이력 호출을 남기지 않는다. S6은 커밋 후 실제 이력 행, 발행 롤백 후 행 부재를 별도로 검사한다. `on()` 직접 호출은 이런 Spring 등록·전달·트랜잭션 경계를 증명할 수 없다.
- **실제 실행기 (S5):** 격리 컨텍스트에서 입력 한 건에 대한 다른 워커의 ScopedValue와 DTO 필드를 검사한다. S5의 포트는 저장 대역이고 S6은 동기이므로 **워커에서 실제 DB 저장까지 연결한 복합 경로**를 증명하지 않는다. 별도 풀 두 개를 쓰므로 워커 재사용 시 컨텍스트 잔류 여부나 MDC 복원도 이 결과로 일반화할 수 없다.
- **운영과 다른 점 및 남은 위험:** 관리자 서버 전체 시작/빈·프록시 순서, 실제 운영 부하에서의 큐 포화·거부·재시도·종료, 트래픽량과 다중 서버 환경, 운영 DB 엔진과 DDL의 유니크/파티션/테넌트 라우팅, 동시 이벤트의 버전 경합, 운영 ID 발급 및 실제 보상 이벤트 발행은 검증하지 않는다. H2는 단일 스키마이며 S5는 제한된 대기로 CI 스케줄링/리소스 지연 시 실패할 수 있다.
- **Stage 5 체크포인트:** 오케스트레이터가 지정 명령의 종료 코드 0, 신규 및 회귀 실패 0, 허용 파일만 변경, 미해결 강제 중단 사유 없음, 작업지시자의 사전 승인 범위를 확인해야 한다. [수행계획서 §6](../../plans/2026_12/task_m100_184.md)의 Stage 커밋 조건은 이 실행에 포함되지 않는다. 커밋은 하지 않았으므로 자동으로 Stage 5에 진입하지 않는다. Stage 5에서는 관측 증거와 한계/미충족 사항을 최종 보고서 및 todo에 이관한다.
