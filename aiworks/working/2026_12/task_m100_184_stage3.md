# #184 Stage 3 — 커밋·롤백과 요청 컨텍스트 검증

- **워크트리 / 시작 기준:** `local/task184` / `a6803d554` (Stage 2), 작업 시작 시 변경 없음.
- **범위:** 사전 일괄 승인([수행계획서 §6](../../plans/2026_12/task_m100_184.md#6-중단-조건롤백승인-게이트)). 이번 지시에 따라 기존 S0·DDL 기준선과 신규 S1~S4를 `*RegisteredEventListener*` 필터로 실행한다. 커밋은 오케스트레이터 담당이다.

## 1. 하네스와 트랜잭션 제어

- Stage 2의 `ShareEventJpaConfig`와 `SynchronousAsyncConfig`를 그대로 조합한다. 실제 `ShareBeanConfig`의 `shareGroupEventListener`, 컨텍스트의 `ApplicationEventPublisher`에 연결된 실제 `SpringEventPublisher`, 테스트별 단일 스키마 인메모리 H2 `DataSource`, `ShareHistoryEntity`만 매핑한 JPA `EntityManagerFactory`(`create-drop`), `JpaTransactionManager`, 클래스 기반 트랜잭션/비동기 프록시, 동기 `SyncTaskExecutor`를 사용한다. 관리자 서버 Boot 진입점, 운영 비동기·DB 설정 및 시드는 사용하지 않는다.
- 대표 이벤트는 구현계획서의 초기 제안 `ShareConfig.Event`가 아니라 [Stage 1에서 확정한](task_m100_184_stage1.md#1-등록-기준선과-d3-대표-리스너) `ShareGroup.Event.ADD`다. `ShareGroup.Event.builder()`에 `ShareGroup.DTO`로 만든 `dto`와 `beforeDTO`를 넣고 `hasValidTarget()`으로 유효성을 확인한다(`targetType=ShareGroup`, `targetOid=stage3-group`). 리스너 `on()`을 직접 호출하지 않는다.
- `RegistrationOnlyEventHistoryService`를 확장해 S0에서는 기존대로 `add`를 거부하고, Stage 3에서는 `add`에 전달된 원본 이벤트를 기록한 뒤 실제 `DefaultEventHistoryService`로 위임한다. 현재 `ShareGroupEventListener.on`의 유효한 ADD 경로는 호출 한 번당 `add`를 한 번 호출하므로 이 기록을 호출 수의 관측 지점으로 삼는다. 하류 `ShareEventHistoryInterService` 대역은 버전 1을 반환하고 최종 `ShareHistory.DTO`를 별도로 기록한다. 대역이 요청 ID나 센티넬을 생성하지 않는다.
- 테스트에 `@Transactional`을 붙이지 않는다. `TransactionTemplate.executeWithoutResult` 안에서 활성 트랜잭션을 확인하고 발행한다. S1/S4는 콜백을 정상 반환해 커밋하고, S2는 발행 후 `status.setRollbackOnly()`를 호출해 명시적으로 롤백한다. S3는 `TransactionTemplate` 없이 활성 트랜잭션과 동기화가 모두 없음을 확인한 후 발행한다. 콜백 반환 뒤 동기 실행 결과를 즉시 검사하며 `sleep`, 폴링, 워커 대기를 쓰지 않는다.

## 2. 시나리오별 단언

| 시나리오 | 검증 방식 및 기대 결과 |
| --- | --- |
| S1 커밋 | 발행 직후 트랜잭션 안에서는 원본 이벤트와 이력 DTO 기록이 모두 0건이다. 정상 종료 후 원본 기록은 **동일 객체 1건**, 이력 DTO도 **1건**이며 `actionType=ADD`, `targetType=ShareGroup`, `targetOid=stage3-group`이어야 한다. |
| S2 롤백 | 동일한 유효 ADD를 활성 트랜잭션에서 발행한다. 발행 직후와 `setRollbackOnly()`에 따른 종료 후 모두 원본 이벤트·이력 DTO 기록이 **0건**이어야 한다. |
| S3 무트랜잭션 | 활성 트랜잭션과 동기화가 각각 `false`인 상태에서 같은 ADD를 발행한다. 발행이 반환된 즉시 두 기록이 모두 **0건**이어야 한다. |
| S4 바인딩 | `ScopedValue.where(CmScopedHelper.CTX, ctx)` 안에서 동일한 컨텍스트 객체를 확인하고 발행부터 커밋까지 완료한다. S1과 같이 커밋 후 1건을 확인하고 하류 DTO의 세션/요청 ID가 **`session-1` / `request-1`**, 요청 순번이 **1**이어야 한다. 스코프 종료 후에는 미바인딩이어야 한다. |
| S4 미바인딩 | 독립 테스트에서 발행 전과 커밋 후 모두 미바인딩임을 확인한다. S1과 같이 커밋 후 1건을 확인하고 하류 DTO의 세션/요청 ID가 **`NO-SESSION` / `NO-REQUEST`**, 요청 순번이 **1**이어야 한다. |

## 3. 실행 증거

검증은 워크트리 루트에서 실행했다. 세 검증 명령에 `--dry-run`을 붙인 사전 점검은 모두 종료 코드 0이었다. 테스트 태스크는 관리자 서버의 지정 필터 `test`만 포함했으며 다른 모듈의 테스트·GenTest는 없었다.

최초 `spotlessJavaCheck`는 종료 코드 1이었다. `> The following files had format violations:` 아래 `RegisteredEventListenerTestConfig.java`의 줄바꿈 위반이 나왔고, `Violations also present in:` 아래 `RegisteredEventListenerTransactionTest.java`가 보고되었다. 최초 원인 전체 로그는 `$env:LOCALAPPDATA/Temp/opencode/task184-stage3-spotless.log`에 보관했다. 모듈 한정 `spotlessApply`에 `-PspotlessIdeHook=<변경 Java 두 파일의 쉼표 구분 절대경로>`만 지정했으며 dry-run/실행은 모두 종료 코드 0이었다.

| 실행 명령 | 종료 코드 | JUnit(전체/성공/실패/오류/건너뜀) 및 태스크 상태 |
| --- | ---: | --- |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*RegisteredEventListener*" --rerun-tasks --console=plain` | 0 | **8/8/0/0/0**. `BUILD SUCCESSFUL in 4m 52s`, 224개 태스크 실제 실행. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:compileJava --console=plain` | 0 | 해당 없음. 테스트 실행에서 컴파일했고 별도 호출은 `UP-TO-DATE`. |
| `.\gradlew.bat :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --console=plain` (포맷 적용 후) | 0 | 해당 없음. `spotlessJava`·`spotlessJavaCheck` 실제 실행. |

최종 로그는 같은 디렉터리의 `task184-stage3-test.log`, `task184-stage3-compile.log`, `task184-stage3-spotless-final.log`다. 관리자 모듈 `build/test-results/test/`의 `TEST-com.nowone.web.mvc.spring.event.*.xml` 세 파일에서 직접 대조한 결과는 다음과 같다.

| XML 파일의 클래스명 | 타임스탬프(UTC) | 전체/성공/실패/오류/건너뜀 |
| --- | --- | --- |
| `RegisteredEventListenerIsolationS0Test` | `2026-12-04T23:41:29.225Z` | 2/2/0/0/0 |
| `RegisteredEventListenerIsolationTest` | `2026-12-04T23:41:41.127Z` | 1/1/0/0/0 |
| `RegisteredEventListenerTransactionTest` | `2026-12-04T23:41:41.396Z` | 5/5/0/0/0 |

신규 XML의 다섯 `<testcase>`가 2절의 단언을 모두 통과했다. 단언 후 `<system-out>`에 남긴 관측값은 **S1 커밋 전 0회·후 1회 (`action=ADD`, `target=ShareGroup/stage3-group`), S2 롤백 후 0회, S3 무트랜잭션 발행 후 0회, S4 바인딩 1회 (`session=session-1, request=request-1, seq=1`)·미바인딩 1회 (`session=NO-SESSION, request=NO-REQUEST, seq=1`)**다. S2/S3에서는 DTO가 없어 식별자 관측이 해당되지 않는다. 기존 XML도 S0 등록 15개 및 SHARE 배선, H2 `PUBLIC.NOW_SHARE_HISTORY` 27개 컬럼 조회와 종료 후 삭제를 다시 확인했다.

## 4. 증명 범위와 Stage 4 진입 조건

- **검증 범위:** 격리 컨텍스트에서 실제 리스너 등록, 실제 발행기의 ADD 전달과 커밋 연동, 바인딩 유무에 따른 #183 `ctxOrSystem()`의 실제 이력 DTO 결과다. 호출 수는 현재 ADD 분기의 이력 서비스 진입으로 측정하며 메서드 진입 자체나 다른 이벤트 분기를 계측하지 않는다.
- **미구현·미실행:** S5의 실제 `ThreadPoolTaskExecutor`/데코레이터와 워커 스레드 전달, S6의 실제 H2 이력 저장·조회 및 행 단언. H2 `create-drop`과 DTO 대역 기록은 이력 행 저장 증거가 아니다. 운영 프록시 순서, 서블릿 요청 스코프 수명, 운영 스레드풀 포화·거부/재시도, 운영 트래픽·다중 서버 및 운영 DB 제약은 증명하지 않는다.
- **Stage 4 진입:** 사전 일괄 승인 범위, 지정 검증 종료 코드 0, 신규/기준선 초과 실패 0, 허용 파일 준수 및 강제 중단 조건 미해당을 오케스트레이터가 확인하고 Stage 3 커밋을 생성한 뒤 진입한다. Stage 1 DDL 기준선은 성공했으므로 S6에서는 대역 없이 실제 H2 이력 행을 검증해야 한다. 이번 작업에서는 커밋하거나 Stage 4를 시작하지 않는다.
- **범위 외 미실행:** 전체 스위트, 관리자 서버의 필터 없는 `test`, GenTest, 운영/공유 DB 및 운영 DDL, Graphify 갱신, push/merge, Issue 조작.
