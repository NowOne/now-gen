# #149 Stage 1 완료보고서 — 등록·조회·실행 계약 특성화

- Issue: [GitHub #149](https://github.com/NowOne/now-msa/issues/149), 상위 #137, 마일스톤 `V1.0.0`(`m100`)
- 브랜치/Worktree: `local/task149` / `../wt/task149/now-msa`, 기준 커밋 `cb6a0c630`
- 단계: Stage 1 / 3. 상태: `STAGE_REVIEW_PENDING`(hold `NONE`)
- 승인 근거: `#149 수행계획서 v1, Stage 1~3 Batch 실행, 역방향 검증 대체안을 승인합니다.`, `#149 구현계획서 v1과 Stage 1~3의 테스트 소스 수정·로컬 검증·단계 커밋을 승인합니다.`(2026-12-03 KST). 1차 실패 후 재개: 작업지시자 `승인`(첫 배열 원소 단언 교체 + 동일 명령 재실행, 2026-12-03 KST).

## 1. 목표와 결과

목표는 `now-cm/now-cm-action`의 등록·조회·실행 **현행 계약**을 JUnit 5 테스트로 고정하는 것이다. 동작 변경은 없다.

| 수락 기준 | 결과 |
|---|---|
| Stage 1 테스트 9건 작성 | 달성(`AbstractActionRegistryTest` 3 + `AbstractActionExecutorTest` 6) |
| `:now-cm:now-cm-action:test` 통과 | 달성. exit 0, XML `tests=9 failures=0 errors=0 skipped=0` |
| `:now-cm:now-cm-action:spotlessCheck` 통과 | 달성. 승인된 combined 명령에서 `test`와 함께 실행됨 |
| `src/main`·공개 API 무변경 | 달성. `git diff --stat cb6a0c630 -- now-cm/now-cm-action/src/main` 빈 출력 |
| 시나리오별 한국어 주석 | 달성. 각 테스트에 의도 주석 포함 |
| Stage 커밋 | **미생성**(상위 지시: Java/index/commit 금지). Batch 자동 진행 조건 2 미충족 |

## 2. 변경 범위 (테스트 소스 3개, 모두 신규)

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/support/CmExceptionAssert.java` | 부정 경로 공통 오라클. 실제 예외를 잡아 `errorId` 비교, 불일치·미발생 시 `AssertionError`(기대/실제 포함) |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java` | 등록·조회 3건 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` | 실행·실패 6건 |

- 운영 `src/main`, `build.gradle`, `settings.gradle`, 소비 모듈, 공개 시그니처·예외 코드·중복 정책·null 계약은 변경하지 않았다.
- 신규 파일 3개 모두 행 끝 공백 0줄, 마지막 개행 존재(읽기 전용 확인).

## 3. 테스트 명세와 결과 (9건)

`AbstractActionRegistryTest` (3건):

| 테스트 | 단언 |
|---|---|
| `register_then_getAction_returns_same_instance` | 등록한 액션과 조회 결과가 동일 인스턴스(`assertSame`) |
| `getAction_unregistered_throws_not_found` | `NOT_FOUND`, `msgArgs[0]=="missing"` |
| `getAction_emptyName_throws_not_found` | registry 단독 조회는 `NOT_FOUND`(executor의 `NULL_ERROR`와 구분) |

`AbstractActionExecutorTest` (6건):

| 테스트 | 단언 |
|---|---|
| `execute_registeredAction_returns_result_and_passes_param` | 결과 `"p-ok"`, 전달 param `"p"` |
| `execute_unregistered_throws_not_found` | `NOT_FOUND`(executor의 `NULL_ERROR`가 아님) |
| `execute_nullName_throws_null_error` | `NULL_ERROR` |
| `execute_emptyName_throws_null_error` | `NULL_ERROR` |
| `execute_blankName_throws_null_error` | `NULL_ERROR` |
| `execute_invalidName_doesNotInvokeAction` | 실패 호출 후에도 액션 호출 횟수 0 |

## 4. 검증 이력 (실패 → 승인된 repair → 재시도)

### 4.1 1차 실행 — FAIL

- 시각: 2026-12-03 14:03:59–14:04:12 KST, 소요 13.05s, **exit 1**.
- 명령(승인된 combined): `./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon`
- 원인: `compileTestJava` 단계에서 `AbstractActionRegistryTest.java:29` — `ObjectArrayAssert<String>`에 `first()` 메서드가 없음. `test`·`spotlessCheck` 태스크는 **미도달**.
- 조치: Batch 강제 중단 조건 1에 따라 Stage 1을 커밋하지 않고 `hold: BLOCKED`로 중단. 작업지시자가 첫 배열 원소 단언을 지원되는 **JUnit `assertEquals`(첫 원소 검사 유지)** 로 교체하고 동일 명령을 재실행하는 재개안을 `승인`.

### 4.2 2차 실행 — PASS

- 시각: 2026-12-03 KST, 소요 24.37s, **exit 0**.
- 명령: 1차와 동일한 combined 명령(변경 없음).
- 결과: `test`·`spotlessCheck` **둘 다 실행**되어 통과. `spotlessApply`는 실행하지 않았다.
- JUnit XML(읽기 전용 확인):

| 스위트 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `AbstractActionExecutorTest` | 6 | 0 | 0 | 0 |
| `AbstractActionRegistryTest` | 3 | 0 | 0 | 0 |
| **합계** | **9** | **0** | **0** | **0** |

- `src/main` 무변경: `git diff --stat cb6a0c630 -- now-cm/now-cm-action/src/main` 빈 출력.
- 작업 트리: 테스트 소스 3개가 미추적(`??`) 상태이며, 인덱스 staging은 없다.

## 5. 위험·미실행·한계

- **커밋 미생성**: 상위 지시에 따라 이 Stage에서 커밋하지 않았다. Batch 자동 진행 조건 2(Stage 커밋 존재)가 충족되지 않아 Stage 2로 자동 진입하지 않는다.
- Stage 2·3 미착수, 최종 보고·통합·Issue 종료 PENDING.
- Graphify는 Stage 3에서 bootstrap 예정이며 이번 Stage에서는 실행하지 않았다.
- 1차 실패는 컴파일 단계였으므로 테스트 로직 자체의 실패는 아니었다. 2차 실행에서 9건 전부 통과했다.

## 6. 다음 단계 진입 조건

1. 이 Stage 1 보고 승인(또는 승인된 Stage 커밋 생성).
2. Stage 2(중복 등록·null 입력 4건) 착수 — 구현계획 §5.
3. Stage 3에서 `:now-cm:now-cm-action:build` + Graphify bootstrap + 역방향 대조.

## 7. 승인 요청

Stage 1 결과(`tests=9`, failures/errors/skipped 0, `spotlessCheck` 통과, `src/main` 무변경, Stage 커밋 미생성)를 검토하고 Stage 1 승인 및 Stage 2 진행을 승인해 주십시오. Stage 2 착수 전 별도 Java 수정은 하지 않는다.
