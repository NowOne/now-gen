# 최종 결과보고서 — 격리 Spring 컨텍스트 검증 (#184)

## 1. 요약

- **GitHub Issue / 마일스톤:** [NowOne/now-msa #184](https://github.com/NowOne/now-msa/issues/184) (상위 [#176](https://github.com/NowOne/now-msa/issues/176), [#183 결과보고서](task_m100_183_report.md)의 미충족 수락 조건), `m100`.
- **작업 브랜치 / 기준 커밋:** `local/task184` / `d056a6690` (`local/devel`).
- **승인 범위:** 2026-12-05 작업지시자의 “batch 모드 승인”에 따른 [수행계획서 v1 §6](../../plans/2026_12/task_m100_184.md#6-중단-조건롤백승인-게이트) 및 [구현계획서 v1](../../plans/2026_12/task_m100_184_impl.md)의 Stage 1~5 사전 일괄 승인. 관리자 서버 모듈의 명시적 리스너 테스트 필터와 로컬 단일 스키마 인메모리 H2에 한정했다. 최종 승인·병합·push·Issue 종료는 일괄 승인에 포함되지 않는다.
- **결과 (2026-12-05):** S0~S6의 격리 검증을 완료했다. 대상 테스트 5개 클래스 **실행 13 / 성공 13 / 실패 0 / 오류 0 / 건너뜀 0**, 모듈 `compileJava`·`spotlessJavaCheck` 종료 코드 각 0. 운영 환경 검증은 별개다(§8). **최종 승인 대기.**

| 커밋 | 내용 |
| --- | --- |
| `8c76e3705` | 수행·구현계획서, [타당성 분석](../../tech/2026_12/task_m100_184_feasibility.md) 및 초기 todo |
| `f9e9b6d0e` | Stage 1 — 등록 기준선과 H2 `now_share_history` `create-drop` 프로브 |
| `de02bbbea` | Stage 1 프로브의 `var`를 명시적 타입으로 교체하고 포맷 정정 |
| `a6803d554` | Stage 2 — 격리 Spring 하네스와 S0 빈 목록 검증 |
| `49181aff5` | Stage 3 — 커밋·롤백·무트랜잭션 및 요청 컨텍스트(S1~S4) 검증 |
| `1f2943ab5` | Stage 4 — 실제 워커 전파(S5)와 H2 실제 이력 행(S6) 검증 |

Stage 5는 최종 보고서 초안·todo·로컬 Workflow State 작성까지이며 신규 커밋은 없다.

## 2. Issue #184 요구사항 대비 달성 현황

| 요구사항 | 달성 현황 | 실행 증거 및 한계 |
| --- | --- | --- |
| 격리 Spring 컨텍스트의 리스너 빈 목록 | 충족 — S0 | 실제 관리자 서버 `@Bean` 정의를 가져와 등록 리스너 15개(AM 9·HR 4·SHARE 2)의 빈 이름·대상 클래스 및 팩터리 메서드를 확인했다. 서버 전체 구성의 증거는 아니다. |
| 커밋·롤백 연동(`AFTER_COMMIT` + `@Async`) | 충족 — S1~S3, S5 | 대표 ADD 이벤트는 커밋 전 0회, 커밋 후 1회, 롤백 후·무트랜잭션에서는 0회다. 호출 수 대조는 동기 실행기로, 실제 비동기 커밋 경로는 별도 워커에서 확인했다. |
| 실제 이력 기록 및 합성 컨텍스트 | 충족 — S4, S6 | 실제 서비스·저장소를 연결한 H2에서 바인딩·미바인딩 커밋은 각각 1행, 발행 트랜잭션 롤백은 0행이다. 미바인딩 행에 `NO-SESSION`·`NO-REQUEST`·순번 1이 기록됐다. |
| 실제 `@Async` 실행 스레드의 요청 컨텍스트 전파 | 충족 — S5 | 실제 데코레이터와 실행기로 제출 시 바인딩 유무를 대조했다. 바인딩 객체는 워커에 전파됐고, 미바인딩 제출의 워커는 미바인딩 상태로 이력 서비스의 합성 값을 사용했다. 운영에서 유실되는 빈도나 모든 유실 경로를 측정한 것은 아니다. |
| 검증 설계와 결과 문서화 | 반영 | [타당성 분석](../../tech/2026_12/task_m100_184_feasibility.md), 단계별 기록(§3), 종료 코드·JUnit 결과(§5~6) 및 증명 범위(§7~8)를 남겼다. 직접 호출은 대체 증거가 아니다. |

## 3. Stage별 결과

Java 파일은 `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/` 기준이다. 표의 JUnit 수치는 전체/성공/실패/오류/건너뜀 순이다.

| 단계 / 커밋 | 변경 파일·구현 지점 | 그 단계의 검증 결과 |
| --- | --- | --- |
| [Stage 1](../../working/2026_12/task_m100_184_stage1.md) / `f9e9b6d0e`, `de02bbbea` | 단계 보고서, `RegisteredEventListenerIsolationTest.java`. 관리자 서버 `*BeanConfig` 6개를 대조하고 등록 15개와 필요한 테스트 대역을 확정했다. `ShareHistoryEntity` 단일 매핑으로 H2 2.4.240·Hibernate 7.4.13.Final에서 `now_share_history` 27개 컬럼을 JDBC로 조회하고 `create-drop` 종료 후 테이블 부재를 확인했다. 후속 커밋은 프로브의 타입·포맷 정정이다. | 클래스패스 조회 0, 프로브 `test` 0·**1/1/0/0/0**, `compileJava` 0(`UP-TO-DATE`). 지정 dry-run 0. |
| [Stage 2](../../working/2026_12/task_m100_184_stage2.md) / `a6803d554` | 단계 보고서, `RegisteredEventListenerTestConfig.java`, `RegisteredEventListenerIsolationS0Test.java`, `RegisteredEventListenerIsolationTest.java`. S0은 `AmBeanConfig`·`HrBeanConfig`·`ShareBeanConfig`를 가져와 15개 빈의 이름·대상 클래스와 실제 운영 설정에 선언된 팩터리 메서드를 확인했다. 별도 SHARE 하네스에 실제 발행기와 H2/JPA·동기 실행기를 연결했다. | S0 필터 `test` 0·**2/2/0/0/0**(최종 `--rerun` 실제 실행), `compileJava` 0(`UP-TO-DATE`). `spotlessJavaCheck` 최초 1, 포맷 정정 후 0. |
| [Stage 3](../../working/2026_12/task_m100_184_stage3.md) / `49181aff5` | 단계 보고서, `RegisteredEventListenerTransactionTest.java`, `RegisteredEventListenerTestConfig.java`. 실제 `SpringEventPublisher`로 `ShareGroup.Event.ADD`를 발행하고 `TransactionTemplate`·`SyncTaskExecutor`로 S1~S4를 분리했다. 실제 `DefaultEventHistoryService`가 만든 DTO는 기록용 이력 포트에서 관찰했다. | 리스너 필터 `test --rerun-tasks` 0·**8/8/0/0/0**(신규 5건), `compileJava` 0(`UP-TO-DATE`), `spotlessJavaCheck` 최초 1·정정 후 0. |
| [Stage 4](../../working/2026_12/task_m100_184_stage4.md) / `1f2943ab5` | 단계 보고서, `RegisteredEventListenerAsyncTest.java`, `RegisteredEventListenerHistoryTest.java`, `RegisteredEventListenerTestConfig.java`. S5는 운영 `AsyncConfig`의 실행기·데코레이터와 기록용 포트, S6은 동기 실행기와 실제 이력·JPA 저장소 및 JDBC 조회를 사용했다. | 리스너 필터 `test --rerun-tasks` 최초 1·**13/10/3/0/0**, 수정 후 0·**13/13/0/0/0**(신규 S5 2건·S6 3건). `compileJava` 0(`UP-TO-DATE`), `spotlessJavaCheck` 최초·중간 1, 최종 0. |
| Stage 5 / 미커밋 | 본 보고서, `todo_20261205.md`의 #184 절, Git 무시 로컬 `task_github_184.md` 갱신. | 단계 기록과 제공된 검증 결과 대조 및 `git status --porcelain` 확인. 추가 Gradle·JUnit 실행 없음. |

## 4. 결정 기록 D1~D6

| 결정 | 채택한 설계 | 채택하지 않은 대안 |
| --- | --- | --- |
| D1 — 검증 모듈 | 실제 등록 정의·실행기·이력 체인과 기존 H2 의존성이 함께 있는 `now-admin-mvc-server`. 추가 의존성 없이 지정한 테스트만 실행했다. | CMS는 실제 등록·실행기·이력 체인이 없고, HR은 실제 등록 정의를 볼 수 없으며 테스트 의존성이 부족하다. Share JPA 모듈은 저장 축만 확인할 수 있다. |
| D2 — 결정성 | S1~S4·S6은 `SyncTaskExecutor`, S5는 실제 `ThreadPoolTaskExecutor`와 `CountDownLatch`로 분리했다. | 모두 동기면 워커 전파를 볼 수 없고, 모두 비동기면 제한 시간 내 미호출과 실제 0회를 구분하기 어렵다. |
| D3 — 대표 리스너 | `ShareGroupEventListener`는 `ShareBeanConfig.java:22–25`에 등록되며 `DefaultShareGroupService.java:57,83,104`에 ADD/EDIT/REMOVE 발행 지점이 있다. 테스트는 서비스 전체를 띄우지 않고 기존과 같은 ADD 타입을 실제 발행기로 전달했다. | 계획서 예시 `ShareConfigEventListener`는 대응 발행 지점이 없어 **동작 검증**에서 제외했다. S0 등록 목록에는 포함한다. |
| D4 — 저장 검증 | 단일 스키마 인메모리 H2에 `create-drop`을 사용했다. Stage 1 DDL 프로브가 통과해 S6에서 실제 이력 행을 검증했다. | 운영 DB·DDL 및 저장 대역을 행 저장의 증거로 사용하는 방식은 배제했다. DDL 실패 시 S6 미실행으로 남기는 분기는 적용되지 않았다. |
| D5 — 범위 | 단계별 단일 클래스 또는 지정된 `*RegisteredEventListener*` 필터와 모듈 컴파일·포맷 검사로 한정했다. | 필터 없는 관리자 서버 테스트, 전체 스위트, GenTest, 운영 DB·DDL, 운영 의존성·버전 변경, 모듈 외 포맷 적용, Graphify 갱신 및 외부 상태 조작은 제외했다. |
| D6 — 증명 경계 | 실제 운영 설정에서 가져온 빈 등록과 대표 ADD의 커밋 연동·전파·이력 기록을 격리 환경에서 확인했다. | 보안·웹·GraphQL·멀티테넌시·시드를 포함한 전체 서버 부팅, 운영 프록시 순서·운영 부하 및 모든 발행 경로로 일반화하지 않는다. |

## 5. 최종 검증 결과

아래는 [Stage 4의 최종 실행 기록](../../working/2026_12/task_m100_184_stage4.md#3-명령과-실행-증거)이며 Stage 5에서 재실행하지 않았다. 명령은 워크트리 루트에서 `.\gradlew.bat`로 호출했다.

| Gradle 명령 인자 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `:now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListener*" --rerun-tasks --console=plain` | 0 | 실제 실행 13 / 성공 13 / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-mvc-server:now-admin-mvc-server:compileJava --console=plain` | 0 | 테스트 실행에서 컴파일, 별도 호출은 `UP-TO-DATE`. JUnit 해당 없음. |
| `:now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` | 0 | 최종 포맷 검사 실제 실행. JUnit 해당 없음. |

관리자 서버 모듈의 `build/test-results/test/TEST-*.xml` 5개를 직접 대조한 Stage 4 기록 기준이다.

| JUnit 클래스 | 실행 | 성공 | 실패 | 오류 | 건너뜀 |
| --- | ---: | ---: | ---: | ---: | ---: |
| `RegisteredEventListenerIsolationTest` | 1 | 1 | 0 | 0 | 0 |
| `RegisteredEventListenerIsolationS0Test` | 2 | 2 | 0 | 0 | 0 |
| `RegisteredEventListenerTransactionTest` | 5 | 5 | 0 | 0 | 0 |
| `RegisteredEventListenerAsyncTest` | 2 | 2 | 0 | 0 | 0 |
| `RegisteredEventListenerHistoryTest` | 3 | 3 | 0 | 0 | 0 |
| **합계** | **13** | **13** | **0** | **0** | **0** |

## 6. 초기 실패와 해결

S6 최초 3건은 `ShareHistoryJPAdapterRepository`가 주입받는 `EntityManager`의 후보가 EMF 프록시(`entityManagerFactory`)와 `historyEntityManager` 두 개로 모호해 컨텍스트 초기화에서 실패했다(`NoUniqueBeanDefinitionException`). 해당 실행은 종료 코드 **1**(13/10/3/0/0)이며, 이때 S6에서 이력 행을 검사하지 못했다.

테스트 전용 공유 `EntityManager` 빈인 `historyEntityManager`에만 `@Primary`를 지정했다. 운영 코드와 실제 이력 저장 구현은 바꾸지 않았다. 같은 필터 명령을 재실행해 종료 코드 **0**(13/13/0/0/0)과 S6의 실제 행 조회를 확인했다.

## 7. 증명되는 것과 증명되지 않는 것

| 시나리오 | 격리 환경에서 증명한 결과 |
| --- | --- |
| S0 — 빈 목록 | `*BeanConfig` 6개에서 확인한 실제 `@Bean` 등록 15개(AM 9·HR 4·SHARE 2)와 격리 빈 이름·대상 클래스 목록이 정확히 일치했다. 각 빈 정의의 팩터리 메서드가 실제 운영 설정에 선언된 것을 확인했다. |
| S1 — 커밋 | 커밋 전 0회 → 커밋 후 **1회**. 실제 이력 DTO의 값은 `ADD` / `ShareGroup` / `stage3-group`. |
| S2 — 롤백 | 발행 직후·롤백 후 모두 **0회**, 이력 DTO 기록 없음. |
| S3 — 무트랜잭션 | 트랜잭션 없이 발행하면 **0회**. |
| S4 — 요청 컨텍스트 | 바인딩 시 1회, `session-1` / `request-1` / `requestSeq=1`. 미바인딩 시 1회, `NO-SESSION` / `NO-REQUEST` / `requestSeq=1`. **#183의 `ctxOrSystem()` 합성 컨텍스트 계약이 격리 컨텍스트에서 동작**했다. |
| S5 — 실제 스레드풀 | 운영 `AsyncConfig`의 `ThreadPoolTaskExecutor`와 `CmRequestContextTaskDecorator`를 그대로 사용하고 `CountDownLatch`로 최대 5초 대기했다. 독립 케이스별 실제 워커 `CmAsync-1`에서 **1회** 호출됐다. 바인딩 시 동일 컨텍스트 객체와 `s5-session` / `s5-request` / 순번 1을, 미바인딩 시 실제 바인딩 부재와 `NO-SESSION` / `NO-REQUEST` / 순번 1을 관찰했다. 실행기 종료 후에도 각각 1회로 중복이 없었다. |
| S6 — 실제 이력 행 | 실제 `DefaultEventHistoryService` → `DefaultShareEventHistoryInterService`(`ShareEventHistoryInterService`) → `DefaultShareHistoryService` → `ShareHistoryJPAdapterRepository` → `now_share_history`로 바인딩·미바인딩 커밋 각각 **1건 INSERT**, 발행 후 롤백 **0건**. 발행 트랜잭션 밖에서 JDBC로 `action_type=ADD`, `target_type=ShareGroup`, `target_oid=stage4-history-group`과 비어 있지 않은 `hist_checksum`을 확인했다. 바인딩 행은 `s6-session` / `s6-request` / 순번 1, 미바인딩 행은 `NO-SESSION` / `NO-REQUEST` / 순번 1이었다. |

리스너 `on()`을 직접 호출하면 Spring 빈 등록, 실제 발행과 `AFTER_COMMIT`의 연동, `@Async` 실행기 배선 및 저장 트랜잭션을 통과하지 않는다. 직접 호출·컴파일·정적 검토만으로는 위 결과를 증명할 수 없다. S5는 워커에서 기록용 포트를 관측하고 S6은 동기 실행기로 실제 DB를 조회하므로, **워커에서 실제 DB 저장까지 연결한 복합 경로는 증명되지 않았다.** 운영 환경의 나머지 비증명 범위는 다음 절에 남긴다.

## 8. 명시적 한계와 후속 — 미실행·미충족

| 항목 | 한계 |
| --- | --- |
| 관리자 서버 전체 애플리케이션 컨텍스트 | **부팅하지 않았다.** 최소 격리 컨텍스트를 사용했으며, 운영의 전체 빈 구성·자동설정 결과는 검증하지 않았다. |
| 운영 프록시·스레드풀·재시도 | `@Async` + `@Transactional(REQUIRES_NEW)` + `@TransactionalEventListener` 조합의 **운영 프록시 실제 체인 순서**와 운영 스레드풀 설정·재시도 정책은 증명하지 않았다. 실제 코드의 실행기를 가져온 S5도 격리 환경의 제한된 제출 관측일 뿐 운영 부하의 포화·거부·종료, 워커 재사용 시 컨텍스트 잔류·MDC 복원, 비동기 예외의 운영 로그·알림을 검증하지 않았다. |
| 운영 DB 제약 | 엔티티에 없는 DBML 유니크 `(target_type, target_oid, target_version)`·파티션 등은 H2에서 재현되지 않아 검증하지 않았다. 운영 DB 방언·멀티테넌시 스키마 전환, 동시 이벤트의 버전 경합, 운영 ID 발급·실제 보상 이벤트 발행도 검증하지 않았다. 운영/공유 DB 접근·운영 DDL은 미실행이다. |
| 실제 트래픽과 발행 경로 | 운영 트래픽 빈도·동시성·실제 발행 경로의 전 구간 및 다중 서버 환경은 검증하지 않았다. 테스트가 바인딩 스코프를 직접 제어했으므로 실제 서블릿 필터 스코프와 커밋 콜백의 수명 관계도 증명하지 않는다. |
| 빈 목록과 동작 검증의 범위 | **격리 Spring 컨텍스트의 빈 목록은 등록 리스너 15개 대상이다. 미등록 18개는 [#182 결정](https://github.com/NowOne/now-msa/issues/182)(필요에 따라 등록)에 따라 검증 대상이 아니다.** S1~S6은 대표 `ShareGroupEventListener`의 ADD 동작만 검증했으며, 나머지 등록 리스너 및 공통 이력 서비스 밖의 직접 저장 경로 동작은 검증하지 않았다. |
| 전체 회귀와 기타 금지 범위 | 전체 스위트·필터 없는 관리자 서버 전체 테스트·GenTest·Graphify 갱신은 미실행이다. 따라서 저장소 전체 회귀를 입증하지 않는다. |

**후속 항목(기록만):**

- H2로 재현되지 않는 운영 DB의 유니크·파티션 제약 검증.
- 운영 프록시 순서·재시도 정책 검증.
- 미등록 리스너 18개의 등록 필요성 판단 근거는 [#176 소비 감사](../../working/2026_12/task_m100_176_consumer_audit.md)와 #182 결정에 따른다. 필요 기반 등록 원칙에서 미등록 자체는 결함이 아니며, 이번 작업에서 등록을 보완하거나 동작을 검증하지 않았다.

## 9. 승인 상태 및 다음 단계

**최종 승인 대기 (`FINAL_REPORT_DRAFTED`).** Stage 1~5의 자동 승인 근거는 `사전 일괄 승인(계획서 v1 §6 승인)`이다. **최종 승인 → `local/devel` 병합 → `devel` push → Issue #184 종료는 각각 별도 승인 대상**이다. 이번 Batch에서는 이 절차를 수행하지 않았으며 Stage 5 문서 작성에서 커밋이나 Issue 변경도 하지 않았다.
