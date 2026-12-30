# #150 Stage 1 완료보고서 — CmDataMap 조회 계약 통일

## 1. 단계 개요

- Issue: [GitHub #150](https://github.com/NowOne/now-msa/issues/150), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task150`, `../wt/task150/now-msa`, 기준 커밋 `8c634ad63`.
- 단계: Stage 1 / 3, `STAGE_REVIEW_PENDING`. 상위 세션이 소스 diff·status·XML·소비자 로그를 검사했고, 커밋은 상위 세션이 수행한다.
- 승인 근거(2026-12-03 14:32 KST, verbatim): `#150 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`
- 승인 범위: 구현계획서 v1 §3 Stage 1, 수행계획서 v1 §5 허용 파일, `batch.approved_stages: 1-3`.

## 2. 변경 파일

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmDataMap.java` | +56/−8 | 조회 계약 통일, Javadoc, `typeMismatch` 헬퍼 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java` | +99/−20 | 표 기반 조회 계약 테스트 20건(파라미터 포함) |

`git diff --stat 8c634ad63 -- now-cm/now-cm-action/src/main` 결과는 `CmDataMap.java` 1개(+56/−8)다. `of()`와 `getDataMap()` Javadoc은 Stage 2 범위이므로 이번 단계에서 변경하지 않았다.

## 3. 구현 내용

- `getString(name)`은 `get(name, String.class)`를 유지하며, 타입 불일치는 `CmException(CmErrorCode.TYPE_MISMATCH)`로 통일했다. 기존 진단 메시지(`Attribute type mismatch. name=…, expected=…, actual=…`)는 유지한다.
- `getString(name, defaultValue)`는 제네릭 `get` 위임을 제거하고 `value instanceof String`으로 직접 검사한다.
  - 값 없음/저장 값 null → 기본값
  - 문자열 → 저장 값
  - 문자열이 아님 + 기본값 비-null → 기본값
  - 문자열이 아님 + 기본값 null → `CmException(TYPE_MISMATCH)` (CCE 제거)
- `get(name, Class<T>)`는 `clazz == null`을 값 조회 전에 `CmException(NULL_ERROR)`로 거부하고, 불일치는 `CmException(TYPE_MISMATCH)`로 바꿨다.
- 제네릭 `get(name, T)`는 값이 존재하고 `defaultValue == null`이면 `CmException(NULL_ERROR)`로 fail-fast한다. 부재/저장 값 null은 기존대로 기본값을 반환한다.
- `typeMismatch(name, expectedType, value)` private 헬퍼로 메시지와 오류 코드를 한 곳에 모았다.
- 무캐스트 `get(name, null)`이 `get(String, Class)` 오버로드로 선택된다는 사실과 null 기본값 미지원을 Javadoc에 명시했다.

## 4. 테스트 결과

`CmDataMapTest`는 20건(파라미터 케이스 포함), 기존 `AbstractActionExecutorTest` 8건, `AbstractActionRegistryTest` 6건으로 총 **34건**이다.

| 테스트 묶음 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `CmDataMapTest` | 20 | 0 | 0 | 0 |
| `AbstractActionExecutorTest` | 8 | 0 | 0 | 0 |
| `AbstractActionRegistryTest` | 6 | 0 | 0 | 0 |
| **합계** | **34** | **0** | **0** | **0** |

커버한 시나리오: 부재/저장 값 null, 문자열 값, 오타입, null 기본값 오타입(CCE 아님), 비-null 기본값 fallback, null `Class` 선검증, 무캐스트 null의 Class 오버로드 선택, 제네릭 null 기본값 거부, 상위 타입(`Number.class`) 호환, 정수 기본값의 런타임 타입 사용, raw `get`, 방어적 복사·불변성.

## 5. 검증 명령과 결과

모든 명령은 구현계획서 §3.4의 승인된 명령이며 exit 0이다. 로그는 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task150-stage1.KahyT2/`에 있다.

| 명령 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-action:test --offline --console=plain --no-daemon` | exit 0 | `test.log`: `BUILD SUCCESSFUL in 10s`, XML 34/0/0/0 |
| `./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon` | exit 0 | `spotlessCheck.log`: `spotlessJavaCheck`·`spotlessCheck`, `BUILD SUCCESSFUL in 6s` |
| `./gradlew :now-cm:now-cm-webmvc:compileJava :now-login:now-login-graphql-service-default:compileJava :now-inter:common-impl:compileJava --offline --console=plain --no-daemon` | exit 0 | `consumerCompile.log`: 세 소비자 `compileJava` 실행, `BUILD SUCCESSFUL in 17s` |
| `git diff --check` | exit 0 | `diffCheck.log` 0바이트, 공백 오류 없음 |

- XML 실측: `CmDataMapTest` 20, `AbstractActionExecutorTest` 8, `AbstractActionRegistryTest` 6 → **34 / 0 / 0 / 0**.
- 소비자 컴파일은 `:now-cm:now-cm-webmvc`, `:now-login:now-login-graphql-service-default`, `:now-inter:common-impl` 세 경로 모두 로그에서 태스크 실행을 확인했다.
- `spotlessCheck`는 `spotlessApply` 없이 통과했다.

## 6. 범위·상태 확인

- Stage 1 코드 변경은 허용된 Java 2개 경로에 한정됐다. `src/main` 변경은 `CmDataMap.java` 1개다.
- 수정하지 않은 것: `AbstractAction*Test`, `CmExceptionAssert`, `CmException`·`CmErrorCode`, 소비 모듈, `build.gradle`·`settings.gradle`, DBML, `of()`·`getDataMap()` Javadoc(Stage 2).
- Stage 1 커밋은 아직 생성되지 않았다. 상위 세션이 보고서·TODO·상태를 확인한 뒤 커밋한다.
- 상태 파일은 `STAGE_REVIEW_PENDING`으로 갱신했고, 승인 대상 수행계획서·구현계획서는 수정하지 않았다.

## 7. 위험·후속

- 외부 Nexus 소비자의 `IllegalArgumentException` catch 또는 null 기본값 사용 여부는 저장소 밖이라 확인할 수 없다. 배포 노트에 행동 변경을 명시하는 조건이 유지된다.
- Stage 2에서 `of()`를 `new CmDataMap(EMPTY)`로 바꾸고 `getDataMap()` 값 비복사 경계를 Javadoc·테스트로 고정한다.
- Stage 3에서 모듈 `build`, 대표 소비자 재컴파일, Graphify bootstrap(`GRAPHIFY_VIZ_NODE_LIMIT=0`, HTML 미생성)을 수행한다.
- Stage 1 검증 실패·범위 위반 시 커밋하지 않고 `hold: BLOCKED`로 중단한다. 커밋 후 문제가 발견되면 `git revert --no-edit <sha>`로 롤백한다.
