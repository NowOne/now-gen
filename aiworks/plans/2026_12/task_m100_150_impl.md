# #150 구현계획서 v1 — CmDataMap 조회 계약과 값 노출 경계 정리

## 1. 승인 근거와 범위

- 승인 대상: `aiworks/plans/2026_12/task_m100_150.md` v1(이하 "수행계획서")과 그 `batch:` 블록.
- 작업지시자 승인 원문(2026-12-03 14:28 KST, verbatim):

```text
#150 수행계획서 v1의 조회 계약 변경과 of() 대체안, Stage 1~3 Batch 실행을 승인합니다.”
```

- 승인 범위: 수행계획서 §3의 조회 계약 변경, `of()` 대체안(`new CmDataMap(EMPTY)`), Stage 1~3 Batch 실행. `batch.approved_stages: 1-3`, `scope: 'aiworks/plans/2026_12/task_m100_150.md §5 허용 파일 목록'`, 예산 120분·30파일·6커밋, 금지 `운영 DDL · Issue 조작 · push/merge`를 그대로 적용한다.
- 이 승인은 **구현계획서 승인이 아니다.** 본 문서는 초안이며, 작업지시자의 별도 승인 전에는 소스 수정·Stage 커밋을 시작하지 않는다. `approvals.implementation_plan`, `approvals.source_change`, `approvals.current_stage`는 PENDING이다.
- `verification-planning` Skill은 이 런타임에서 `Permission denied: skill`로 로드되지 않았고 `.agents/skills/`·전역 Skill 디렉터리에도 없었다. 실행했다고 표기하지 않으며, 아래의 read-only 검증 체크리스트로 대체한다.

## 2. read-only 사전 검증 결과

소스·설정·테스트·빌드 산출물을 수정하지 않았고 Gradle 빌드·테스트를 실행하지 않았다. 아래 경로·옵션은 원문 대조로 확인했다.

| 항목 | 확인 결과 | 근거 |
|---|---|---|
| 모듈 경로 | `:now-cm:now-cm-action` | `settings.gradle:22` |
| 소비 모듈 경로 | `:now-cm:now-cm-webmvc`, `:now-inter:common-impl`, `:now-login:now-login-graphql-service-default` | `settings.gradle:48,55,127` |
| 테스트 런타임 | JUnit 5(`useJUnitPlatform`), AssertJ, Mockito. 루트 `subprojects`가 제공 | `build.gradle:104-123,307-310` |
| 포맷 게이트 | `palantirJavaFormat('2.100.0')`, `removeUnusedImports`, `trimTrailingWhitespace`, `endWithNewline` | `build.gradle:63-69` |
| Java/Gradle | toolchain 25, wrapper Gradle 9.1.0, 실행 JDK 25.0.2 | `build.gradle:81-85`, `gradle/wrapper/gradle-wrapper.properties` |
| 예외 API | `CmException(ErrorCode, String)`가 `super(msg)` + `errorId`/`msgId` 설정. `getErrorId()` 존재 | `CmException.java:211-215`, `:186-187` |
| 오류 코드 | `TYPE_MISMATCH("error.type.mismatch")`, `NULL_ERROR("error.null")` | `CmErrorCode.java:75,51` |
| 의존성 | `api project(':now-cm:now-cm-cmm')` — 새 의존성 불필요 | `now-cm/now-cm-action/build.gradle:27` |
| 테스트 기준선 | 22건 = Registry 6 + Executor 8 + CmDataMap 8 | #149 최종 보고서 및 `@Test` 카운트 |
| 소스 생성 | 모듈에 `*GenTest`·generated 소스 없음. DBML·생성 테스트 무관 | `find now-cm/now-cm-action` |
| 소스 생성 금지 | `:now-cm:now-cm-gen:test` 전체 실행 금지, 생성 테스트는 검증이 아님 | `source-generation-workflow.md` §7.1 |

- 테스트 XML은 현재 Worktree에 없다(빌드 미실행). 기준선 22건은 #149 보고서와 소스의 `@Test` 합계로 대조했고, Stage 1 첫 실행에서 실제 XML 건수로 재확인한다.
- `CmDataMapTest`만 `CmDataMap`을 직접 참조한다. `AbstractActionRegistryTest`·`AbstractActionExecutorTest`·`CmExceptionAssert`는 이번 변경과 무관하므로 수정하지 않는다.

## 3. Stage 1 — 조회 계약 통일

### 3.1 변경 파일

- `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmDataMap.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java`

### 3.2 구현 내용

1. `getString(String name)`은 `get(name, String.class)`를 유지하되, `get(name, Class)`의 불일치 예외를 `CmException(CmErrorCode.TYPE_MISMATCH, message)`로 바꾼다. 메시지는 기존 `Attribute type mismatch. name=%s, expected=%s, actual=%s`를 유지한다.
2. `getString(String name, String defaultValue)`는 제네릭 `get` 위임을 제거하고 직접 조회한다.
   - 값 없음/저장 값 null → `defaultValue`
   - `value instanceof String` → 값
   - 그 외 + `defaultValue != null` → `defaultValue`
   - 그 외 + `defaultValue == null` → `CmException(TYPE_MISMATCH, ...)`
3. `get(String name, Class<T> clazz)`:
   - `clazz == null` → `CmException(NULL_ERROR, "Class type must not be null. name=...")` (키 존재 여부 무관)
   - 값 null → null
   - `!clazz.isInstance(value)` → `CmException(TYPE_MISMATCH, ...)`
   - 일치 → `clazz.cast(value)`
4. 제네릭 `get(String name, T defaultValue)`:
   - 값 null → `defaultValue`
   - `defaultValue == null` → `CmException(NULL_ERROR, "Null default value is not supported. Use get(name, Class). name=...")`
   - `defaultValue.getClass().isInstance(value)` → `(T) value`
   - 그 외 → `defaultValue`
5. Javadoc에 위 동작, 무캐스트 `get(name, null)`이 `get(String,Class)`로 선택된다는 사실, null 기본값 미지원, `get(name, Class)` 사용 권장을 명시한다.
6. `@SuppressWarnings("unchecked")`는 제네릭 `get`에만 유지한다. 새 public 메서드·시그니처 변경은 없다.

### 3.3 테스트 행렬 (Stage 1)

| # | 시나리오 | 기대 |
|---|---|---|
| 1 | `getString(name)` 부재 / 저장 값 null | null |
| 2 | `getString(name)` String 값 | 값 |
| 3 | `getString(name)` Integer 값 | `CmException`, `errorId=TYPE_MISMATCH`, 메시지에 name/expected/actual |
| 4 | `getString(name, null)` 부재 | null |
| 5 | `getString(name, null)` String 값 | 값 |
| 6 | `getString(name, null)` Integer 값 | `CmException(TYPE_MISMATCH)`, CCE 아님 |
| 7 | `getString(name, "d")` 부재 / 저장 값 null / Integer 값 | `"d"` |
| 8 | `getString(name, "d")` String 값 | 값 |
| 9 | `get(name, String.class)` 부재 / 저장 값 null | null |
| 10 | `get(name, Integer.class)` Integer 값 | 값 |
| 11 | `get(name, Integer.class)` String 값 | `CmException(TYPE_MISMATCH)` |
| 12 | `get(name, (Class<Integer>) null)` 값 존재/부재 | `CmException(NULL_ERROR)` |
| 13 | `get(name, (Integer) null)` Integer 값 | `CmException(NULL_ERROR)` (값이 맞아도 기대 타입 검증 불가) |
| 14 | `get(name, (Integer) null)` 부재 | null |
| 15 | `get(name, 0)` Integer/String 값 | 값 / `0` |
| 16 | `get(name, null)` 무캐스트, 값 존재 | `CmException(NULL_ERROR)` — Class 오버로드 선택 고정 |
| 17 | `get(name)` | 저장 `Object` 그대로 |

- 표 기반 테스트는 `@ParameterizedTest`/`@MethodSource` 또는 명시적 케이스 루프로 작성하되, 실패 메시지에 케이스 이름을 남긴다. `CmExceptionAssert.assertErrorId`를 공통 오라클로 사용한다.
- #149의 `getString_withNullDefault_typeMismatch_throwsClassCastException`, `get_name_class_typeMismatch_throwsIllegalArgumentException`, `getString_typeMismatch_throwsIllegalArgumentException`, `get_nullDefault_returnsStoredValueWithoutCast`는 새 계약으로 교체한다. 나머지 #149 테스트는 유지한다.

### 3.4 게이트 (각 명령의 종료 코드를 개별 기록)

```bash
./gradlew :now-cm:now-cm-action:test --offline --console=plain --no-daemon
./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon
./gradlew :now-cm:now-cm-webmvc:compileJava :now-login:now-login-graphql-service-default:compileJava :now-inter:common-impl:compileJava --offline --console=plain --no-daemon
git diff --check
```

- 통과: 세 Gradle 명령 모두 exit 0, `test` XML 22건 이상·신규 실패 0, `spotlessCheck` exit 0, `git diff --check` 무출력. 포맷 오류는 `spotlessApply` 없이 수동 수정한다.
- 검증 후 Stage 1 커밋 1개를 만든다(커밋 메시지에 `[#150]` 포함, 예: `[#150] CmDataMap 조회 계약을 CmException 기반으로 통일`). Stage 보고서는 `aiworks/working/2026_12/task_m100_150_stage1.md`.

## 4. Stage 2 — `of()` 정리와 값 노출 경계

### 4.1 변경 파일

- `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmDataMap.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java`

### 4.2 구현 내용

1. `of()`를 `return new CmDataMap(EMPTY);`로 바꾼다. `(Map<String, Object>) null` 캐스트와 생성자 모호성을 제거한다.
2. `CmDataMap` 클래스 Javadoc, 생성자, `of()`, `getDataMap()`에 다음 경계를 명시한다.
   - 생성 시 맵 구조는 방어적 복사 + `unmodifiableMap`.
   - `getDataMap()`은 내부 불변 맵을 그대로 반환하며 값 객체는 복사·소거하지 않는다.
   - 배열·컬렉션 등 가변 값의 생명주기는 호출자 책임이다. 민감 값 자동 소거·깊은 복사는 이 클래스 책임이 아니다.
3. 동작 변경은 `of()`의 내부 구현뿐이며 외부 관찰 결과는 동일하다.

### 4.3 테스트 추가

| # | 시나리오 | 기대 |
|---|---|---|
| 1 | `CmDataMap.of()` | 빈 맵, `put` 시 `UnsupportedOperationException` |
| 2 | builder/생성자 원본 맵 이후 변경 | 복사본에 미반영 |
| 3 | `getDataMap()` 반환 맵 | 구조 불변, 새 키 추가 불가 |
| 4 | `char[]` 값을 넣고 `getDataMap().get(...)` | 동일 참조(복사·소거 없음), 배열 원소 변경이 관찰됨 |
| 5 | `of((Map)null)` / `of(emptyMap)` | 빈 불변 맵 |
| 6 | `of()` 소스에 unchecked 캐스트 없음 | `grep -n 'Map<String, Object>) null' CmDataMap.java` 무출력(문서화 목적 확인) |

### 4.4 게이트

Stage 1과 동일한 `test` + `spotlessCheck` + 대표 소비자 3개 `compileJava` + `git diff --check`를 실행하고 Stage 2 커밋 1개를 만든다. Stage 보고서는 `aiworks/working/2026_12/task_m100_150_stage2.md`.

## 5. Stage 3 — 최종 build·소비자 컴파일·Graphify

### 5.1 검증 명령

```bash
./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon
./gradlew :now-cm:now-cm-webmvc:compileJava :now-login:now-login-graphql-service-default:compileJava :now-inter:common-impl:compileJava --offline --console=plain --no-daemon
git diff --check
git diff --stat 8c634ad63 -- now-cm/now-cm-action/src/main
git status --porcelain --untracked-files=all
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
test ! -e graphify-out/graph.html
test -s graphify-out/graph.json
test -s graphify-out/GRAPH_REPORT.md
```

- `build`는 `test`·`spotlessCheck`를 포함한다. XML 건수와 실패/오류/스킵을 기록한다.
- `git diff --stat 8c634ad63 -- now-cm/now-cm-action/src/main`은 `CmDataMap.java` 1개만 보여야 한다.
- `git status`는 수행계획서 §5 허용 목록 이내여야 한다. `graphify-out/`·`.scratch/`는 Git 미추적 부산물로 제외한다.
- Graphify는 기존 그래프가 없는 Worktree이므로 bootstrap이며, `graph.html`이 없어야 한다. 도구 부재는 `NOT_RUN(도구 부재)`, 명령 실패는 검증 실패로 기록해 `hold: BLOCKED`로 중단한다.
- 단계 보고서 `aiworks/working/2026_12/task_m100_150_stage3.md` 작성 후 Stage 3 커밋 1개. 최종 결과보고서는 Stage 3 승인 후 별도 작성·승인 대상이다.

## 6. 롤백·중단·예산

- **사전 중단:** 검증 실패, 허용 범위 밖 변경 필요, 미결 설계 결정, 예산 초과(120분·30파일·6커밋), 파괴적 조작 필요, 외부 시스템 연동 필요, 사용자 미커밋 변경 충돌 시 판단 없이 `hold: BLOCKED`. 미완료 Stage는 커밋하지 않는다.
- **Stage 커밋 롤백:** `git revert --no-edit <stage-sha>`로 이력 보존 롤백. `reset --hard`·`clean`·`force-push`·브랜치 삭제는 금지.
- **커밋 전 실패:** 해당 Stage의 허용 파일만 수정 전 상태로 되돌리고(`git checkout -- <files>`), 원인·재시도 계획을 Stage 보고서에 남긴다. 기존 무관 변경은 보존한다.
- **의도적 red 없음:** 실패를 만들기 위한 단언 flip·red 단계를 두지 않는다. 모든 Stage 스위트는 green이어야 한다.
- **금지:** 운영 DDL, Issue 조작, push/merge, `spotlessApply`, 전체 저장소 `build`/`test`, `:now-cm:now-cm-gen:test`, 소비 모듈 테스트 실행(컴파일만), 의존성·빌드 설정 변경.

## 7. 변경 범위와 추적

- 허용 파일은 수행계획서 §5와 동일하다. 운영 소스는 `CmDataMap.java` 1개, 테스트는 `CmDataMapTest.java` 1개만 수정한다.
- 문서: `aiworks/todos/2026_12/todo_20261203.md`, 본 구현계획서, Stage 보고서 3개, 최종 보고서(후속), `.scratch/workflow/state/task_github_150.md`.
- 금지: `CmException`/`CmErrorCode` 변경, 소비 모듈 소스, `build.gradle`·`settings.gradle`, DBML·마이그레이션, `AbstractAction*Test`·`CmExceptionAssert`, `spotlessApply`.
- 각 Stage 종료 시 실제 변경 파일 목록을 `git status --porcelain --untracked-files=all`로 대조하고, 목록 밖 파일이 있으면 커밋하지 않고 중단한다.

## 8. 위험과 미해결 사항

- **외부 Nexus 소비자:** 시그니처는 유지되지만 IAE→CmException, null 기본값 CCE/NPE→CmException은 행동 변경이다. 배포 노트에 명시하는 조건으로 승인되었으며, 저장소 밖 호출자는 검증할 수 없다.
- **#149 테스트 기대값 변경:** Stage 1에서 CCE/IAE 단언을 새 계약으로 교체한다. 이는 승인된 계약 변경의 직접 결과이며, 나머지 #149 테스트는 보존한다.
- **`of()` 문구 차이:** `new CmDataMap(null)`은 ambiguous로 컴파일되지 않으므로 `new CmDataMap(EMPTY)`를 사용한다. 승인 범위에 포함된 대체안이다.
- **Graphify 부재:** Worktree에 `graphify-out/`이 없어 bootstrap한다. HTML은 생성하지 않는다.
