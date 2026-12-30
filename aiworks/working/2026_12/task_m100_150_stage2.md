# #150 Stage 2 완료보고서 — of() 정리와 값 노출 경계

## 1. 단계 개요

- Issue: [GitHub #150](https://github.com/NowOne/now-msa/issues/150), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task150`, `../wt/task150/now-msa`, 기준 커밋 `f0e59e51d`(Stage 1).
- 단계: Stage 2 / 3, `STAGE_REVIEW_PENDING`. 상위 세션이 diff·XML·소비자 로그를 검사했고, 커밋은 상위 세션이 수행한다.
- 승인 근거(2026-12-03 14:32 KST, verbatim): `#150 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`

## 2. 변경 파일

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmDataMap.java` | +27/−2 | `of()`를 `new CmDataMap(EMPTY)`로 변경, 클래스·생성자·`getDataMap()`·`of(Map)` Javadoc 보강 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java` | +41/−0 | `of()` 빈 원본, builder 스냅샷, 가변 값 참조 테스트 3건 추가 |

변경 파일은 승인된 Java 2개 경로뿐이다. `git status --porcelain`에서도 두 파일만 수정 상태이며, `src/main` 변경은 `CmDataMap.java` 1개다.

## 3. 구현 내용

- `of()`의 `(Map<String, Object>) null` 캐스트를 제거하고 `new CmDataMap(EMPTY)`로 바꿨다. 생성자 모호성과 unchecked cast가 없어지고 동작은 동일하게 빈 불변 맵이다.
- 클래스 Javadoc에 구조만 방어적 복사하고 값은 복사·소거하지 않는다는 경계를 명시했다.
- 생성자 Javadoc에 `null`/빈 맵 처리와 값 비복사 정책을 추가했다.
- `getDataMap()` Javadoc에 "내부 불변 맵을 그대로 반환하며 값의 변경·소거는 호출자 책임"을 명시했다.
- `of(Map)` Javadoc에 "구조만 방어적 복사, `null`/빈 입력은 `of()`와 동일"을 명시했다.
- `of()` 소스에 unchecked cast가 남지 않았음을 `grep`으로 확인했다(로그 0바이트).

## 4. 테스트 결과

`CmDataMapTest` 23건(Stage 1의 20건 + Stage 2의 3건), 기존 `AbstractActionExecutorTest` 8건, `AbstractActionRegistryTest` 6건으로 총 **37건**이다.

| 테스트 묶음 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `CmDataMapTest` | 23 | 0 | 0 | 0 |
| `AbstractActionExecutorTest` | 8 | 0 | 0 | 0 |
| `AbstractActionRegistryTest` | 6 | 0 | 0 | 0 |
| **합계** | **37** | **0** | **0** | **0** |

Stage 2 추가 시나리오:
- `of(emptySource)`가 빈 불변 맵을 반환하고, 원본을 나중에 채워도 반영되지 않는다.
- builder가 입력 맵을 방어적으로 복사하며, 빌드 후 builder를 재사용해도 기존 스냅샷이 바뀌지 않는다.
- `getDataMap()`이 `char[]` 값을 동일 참조로 노출하며, 배열 변경이 관찰된다(값 비복사 정책 고정).

## 5. 검증 명령과 결과

모든 명령은 구현계획서 §4.4의 승인된 명령이며 exit 0이다. 로그는 `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task150-stage2.O3o9QR/`에 있다.

| 명령 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-action:test --offline --console=plain --no-daemon` | exit 0 | `test.log`: `BUILD SUCCESSFUL in 8s`, XML 37/0/0/0 |
| `./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon` | exit 0 | `spotlessCheck.log`: `spotlessJavaCheck`·`spotlessCheck`, `BUILD SUCCESSFUL in 6s` |
| `./gradlew :now-cm:now-cm-webmvc:compileJava :now-login:now-login-graphql-service-default:compileJava :now-inter:common-impl:compileJava --offline --console=plain --no-daemon` | exit 0 | `consumerCompile.log`: 세 소비자 태스크 `UP-TO-DATE`, `BUILD SUCCESSFUL in 8s`, 32 up-to-date |
| `git diff --check` | exit 0 | `diffCheck.log` 0바이트, 공백 오류 없음 |
| `grep` (of() unchecked cast 부재) | PASS | `grep.log` 0바이트 |

- XML 실측: `CmDataMapTest` 23, `AbstractActionExecutorTest` 8, `AbstractActionRegistryTest` 6 → **37 / 0 / 0 / 0**.
- 소비자 컴파일은 세 태스크 모두 `UP-TO-DATE`였다. Stage 2가 공개 시그니처를 바꾸지 않아 재컴파일이 발생하지 않았으며, 이는 실패가 아니라 변경 없음의 증거다.
- `spotlessCheck`는 `spotlessApply` 없이 통과했다.

## 6. 범위·상태 확인

- Stage 2 코드 변경은 허용된 Java 2개 경로에 한정됐다. `of()`·`getDataMap()` 외 동작 변경은 없다.
- 수정하지 않은 것: `AbstractAction*Test`, `CmExceptionAssert`, `CmException`·`CmErrorCode`, 소비 모듈, `build.gradle`·`settings.gradle`, DBML.
- Stage 2 커밋은 아직 생성되지 않았다. 상위 세션이 보고서·TODO·상태를 확인한 뒤 커밋한다.
- 승인 대상 수행계획서·구현계획서는 수정하지 않았다.

## 7. 위험·후속

- 외부 Nexus 소비자의 null 기본값·`IllegalArgumentException` catch 사용 여부는 저장소 밖이라 확인할 수 없다. 배포 노트 조건이 유지된다.
- Stage 3에서 모듈 `build`, 대표 소비자 재컴파일, Graphify bootstrap(`GRAPHIFY_VIZ_NODE_LIMIT=0`, HTML 미생성), 최종 범위 대조를 수행한다.
- Stage 2 검증 실패·범위 위반 시 커밋하지 않고 `hold: BLOCKED`로 중단한다. 커밋 후 문제가 발견되면 `git revert --no-edit <sha>`로 롤백한다.
