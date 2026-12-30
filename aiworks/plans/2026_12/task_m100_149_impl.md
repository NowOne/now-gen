# #149 구현계획서 v1 — 디스패치 계약 특성화 테스트 3단계 구현

## 1. 승인 근거와 현재 상태

- 기준: [수행계획서 v1](task_m100_149.md). 2026-12-03 KST 작업지시자 승인 문장(실제 발화 인용): `#149 수행계획서 v1, Stage 1~3 Batch 실행, 역방향 검증 대체안을 승인합니다.`
- 승인 범위: 수행계획서 v1 기본안, Stage 1~3 Batch 사전 일괄 승인, **리터럴 단언 flip 대신 실제 실행 경로 기반 in-suite 역방향 대조** 사용.
- 대상: `local/task149`, Worktree `../wt/task149/now-msa`, 기준 커밋 `cb6a0c630`. `provider: github`, `NowOne/now-msa`, Issue #149, 마일스톤 `V1.0.0`(GitHub 번호 2, `m100`).
- 현재 상태: `IMPL_PLAN_DRAFTED`. `task_plan=APPROVED`, `batch_approval=APPROVED`, `implementation_plan=PENDING`, `source_change=PENDING`. **이 구현계획서 승인 전에는 Java·설정을 수정하지 않고 빌드·테스트도 실행하지 않는다.**
- Skill: `.agents/skills/`에 `hyper-waterfall`, `skill-router`, `java-coding-standards`가 설치되어 있다. `verification-planning` Skill 파일은 이 Worktree에 없어 **미설치**로 기록하고, 아래 §2의 수동 검증 계획으로 대체한다. Skill을 실행했다고 표기하지 않는다.

### 1.1 읽기 전용으로 확인한 Gradle 환경

소스·설정을 수정하지 않고 파일만 대조했다.

- 루트 `build.gradle`의 `subprojects { dependencies { … } }`가 모든 하위 모듈에 `org.junit.jupiter:junit-jupiter`(6.0.3), `org.assertj:assertj-core`, `org.mockito:mockito-junit-jupiter`, `testRuntimeOnly junit-platform-launcher`를 제공한다. `tasks.withType(Test)`에 `useJUnitPlatform()`이 적용되어 있다. 따라서 **`now-cm-action/build.gradle`과 루트 설정은 수정하지 않는다.**
- Java toolchain 25, Gradle Wrapper 9.1.0, `spotless`는 `palantirJavaFormat('2.100.0')`·`removeUnusedImports`·`trimTrailingWhitespace`·`endWithNewline`을 모든 Java 소스(테스트 포함)에 적용한다. `build`는 `check`를 거치므로 `spotlessCheck`가 포함된다.
- `now-cm-action`은 `GenTest`·코드 생성 훅·DB·외부 서비스 접근이 없다. 테스트 기준선은 **0건, 실패 0건**이다.
- Mockito는 필요 없다. 호출 여부는 직접 만든 기록용 `CmAction` 구현으로 확인한다(테스트 의존 최소화).

## 2. 검증 전략 (verification-planning 대체)

- 프레임워크: JUnit 5 `org.junit.jupiter.api` + AssertJ. `var` 금지, 모든 변수 타입 명시(`AGENTS.md` §5-2).
- **공유 오라클**: `CmExceptionAssert.assertErrorId(String expectedErrorId, Executable executable)` 하나만 사용한다. 동작은 (1) 실행, (2) `CmException`이 아니면 `AssertionError`, (3) `getErrorId()`가 기대와 다르면 `expected errorId=<기대> but was <실제>`를 담은 `AssertionError`, (4) 예외 미발생 시 `AssertionError`. 부정 경로 테스트와 역방향 대조가 **같은 오라클**을 쓴다.
- 테스트 수는 Stage별로 아래 표에 고정한다. 실제 JUnit XML 합계가 표와 다르면 그 자체를 이상 신호로 보고 `hold: BLOCKED`로 중단한다. 수치를 맞추려고 테스트를 추가·삭제·비활성화하지 않는다.
- XML 합계 확인(모든 Stage 공통, 경로만 고정):

```bash
python3 - <<'PY'
import glob, xml.etree.ElementTree as ET
t = f = e = s = 0
for p in glob.glob('now-cm/now-cm-action/build/test-results/test/TEST-*.xml'):
    r = ET.parse(p).getroot()
    t += int(r.get('tests', 0)); f += int(r.get('failures', 0))
    e += int(r.get('errors', 0)); s += int(r.get('skipped', 0))
print(f'tests={t} failures={f} errors={e} skipped={s}')
PY
```

- 실패를 숨기는 행위 금지: `@Disabled`, `assumeTrue`, `@Test` 제거, 기대값 완화, `--tests` 단독 실행으로 최종 통과 대체, 기준선에 없는 실패를 "기존 실패"로 분류.
- **역방향 대조는 실제 실행 경로로 1회만** 수행한다. 별도 red 실행(단언 flip)을 Stage에 넣지 않는다.

## 3. 공통 실행 규칙 (모든 Stage)

### 3.1 커밋 게이트 — 테스트와 spotlessCheck를 함께 통과해야 커밋한다

각 Stage는 아래 명령 **하나**로 모듈 테스트와 포맷 검사를 동시에 확인한 뒤에만 커밋한다(#145에서 포맷 지연 발견을 반복하지 않기 위함).

```bash
./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck \
  --offline --console=plain --no-daemon
```

- 기대: 종료 코드 0, `spotlessCheck` UP-TO-DATE 또는 SUCCESS, XML 합계가 해당 Stage 표와 일치.
- `spotlessApply`는 금지한다. 포맷 오류는 손으로 고친 뒤 같은 명령을 재실행한다.

### 3.2 화이트스페이스·미추적 파일 확인 (커밋 전)

```bash
# 신규 파일의 행 끝 공백 (0줄이어야 함)
grep -nE '[[:space:]]+$' <이번 Stage 신규 파일들>
# 미추적 파일 포함 diff 공백 검사 (출력이 없어야 함)
git diff --no-index --check /dev/null <이번 Stage 신규 파일>
# 상태 목록 (허용 목록 이내인지 눈으로 대조)
git status --porcelain=v1 --untracked-files=all
```

- `git diff --no-index --check`는 차이가 있으면 종료 코드 1을 반환하므로 **종료 코드가 아니라 출력**으로 판단한다(신규 파일 비교의 정상 동작).
- 파일은 모두 UTF-8, LF, 마지막 개행 1개로 끝낸다.

### 3.3 범위·무변경 확인 (커밋 전)

```bash
git diff --stat cb6a0c630 -- now-cm/now-cm-action/src/main      # 빈 출력이어야 함
git diff --name-only cb6a0c630                                  # 추적 파일은 §7 허용 목록 이내
```

- `src/main`·`build.gradle`·`settings.gradle`·`gradle.properties`·소비 모듈 변경은 어떤 Stage에서도 허용하지 않는다.
- 공개 API·예외 코드·중복 정책·null 계약을 바꾸지 않는다. 테스트는 현행 동작만 고정한다.

### 3.4 fail-stop

다음 중 하나라도 발생하면 **미완료 Stage를 커밋하지 않고** `hold: BLOCKED`로 중단하고 실패 ID·메시지·종료 코드를 보고한다.

1. `test` 또는 `spotlessCheck` 종료 코드 ≠ 0
2. XML 합계 `failures>0`·`errors>0`·`skipped>0` 또는 §4~§6 표의 건수 불일치
3. 허용 목록 밖 파일·모듈·공개 API 변경 필요
4. Graphify 실행 실패(명령이 존재하는데 종료 코드 ≠ 0)
5. 예산 초과(120분·30파일·6커밋), 파괴적 조작 필요, 외부 시스템 연동 필요, 사용자 미커밋 변경과 충돌
6. 미결 설계 결정 발생

### 3.5 Stage 롤백

- 실패한 Stage는 커밋하지 않는다. 작업 파일은 임의로 삭제하지 않고 `BLOCKED` 보고 후 작업지시자 결정을 받는다.
- 이미 커밋된 Stage를 되돌려야 하면 해당 Stage 커밋(`[#149] Stage N …`)을 `git revert --no-edit <sha>`로 되돌린다. **`reset --hard`·`clean`·`force-push`·브랜치 삭제는 금지**한다.
- 롤백 단위는 Stage 커밋 1개다.

## 4. Stage 1 — 등록·조회·실행 계약 특성화

### 4.1 변경 파일 (신규 3개)

- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/support/CmExceptionAssert.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java`

### 4.2 테스트 명세 (9건)

`AbstractActionRegistryTest`:

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 1 | `register_then_getAction_returns_same_instance` | `registry.register("greet", action)` 후 `getAction("greet")` | `assertSame(action, …)` |
| 2 | `getAction_unregistered_throws_not_found` | 액션 미등록 상태에서 `getAction("missing")` | `CmExceptionAssert.assertErrorId("NOT_FOUND", …)`, `msgArgs[0]=="missing"` |
| 3 | `getAction_emptyName_throws_not_found` | `getAction("")` | `NOT_FOUND`(registry 단독 경로는 `NULL_ERROR`가 아님을 고정) |

`AbstractActionExecutorTest`:

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 4 | `execute_registeredAction_returns_result_and_passes_param` | param `"p"`를 받아 `"p-ok"`를 반환하는 액션 등록 후 `execute("greet", "p")` | 결과 `"p-ok"`, 액션이 받은 param이 `"p"` |
| 5 | `execute_unregistered_throws_not_found` | 빈 registry에서 `execute("missing", null)` | `NOT_FOUND`(executor의 `NULL_ERROR`가 아님) |
| 6 | `execute_nullName_throws_null_error` | `execute(null, null)` | `NULL_ERROR` |
| 7 | `execute_emptyName_throws_null_error` | `execute("", null)` | `NULL_ERROR` |
| 8 | `execute_blankName_throws_null_error` | `execute("   ", null)` | `NULL_ERROR` |
| 9 | `execute_invalidName_doesNotInvokeAction` | 기록용 액션 등록 후 5~8의 실패 호출을 각각 수행 | 각 호출이 예외, 기록된 호출 횟수 0 |

- `AbstractActionRegistry`는 추상 클래스이나 추상 메서드가 없으므로 테스트에서 `new AbstractActionRegistry<String, String>() {}` 익명 구현으로 인스턴스화한다.
- 기록용 액션은 `int calls`를 가진 로컬 클래스로 만들고 `perform`에서 증가시킨다.
- 헬퍼 `CmExceptionAssert`는 `com.nowone.cm.action.support` 패키지에 두고 정적 메서드 하나만 제공한다. Javadoc에 "부정 경로 공통 오라클. 기대와 실제 코드를 메시지에 남긴다"를 적는다.

### 4.3 검증과 커밋

```bash
./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck \
  --offline --console=plain --no-daemon
# 기대: 종료 코드 0, tests=9 failures=0 errors=0 skipped=0
```

- XML 합계·화이트스페이스·`src/main` 무변경을 확인한 뒤 커밋한다. 커밋 메시지 예: `[#149] Stage 1 디스패치 등록·조회·실행 계약 특성화`.

## 5. Stage 2 — 중복 등록·null 입력 현행 동작 특성화

### 5.1 변경 파일 (기존 2개 테스트 확장)

- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java` (+3건)
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` (+1건)

### 5.2 테스트 명세 (4건, 누적 13건)

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 10 | `register_duplicateKey_silentlyReplacesWithLastAction` | 같은 키로 `"first"`→`"second"` 액션을 차례로 등록하고 `execute` | 결과 `"second"`, `first` 호출 횟수 0(무음 교체) |
| 11 | `register_nullName_throws_nullPointerException` | 기존 `"keep"` 등록 후 `register(null, other)` | `NullPointerException`, 이어 `getAction("keep")`은 기존 액션 유지 |
| 12 | `register_nullAction_throws_nullPointerException` | 기존 `"keep"` 등록 후 `register("keep", null)` | `NullPointerException`, 이어 `getAction("keep")`은 기존 액션 유지 |
| 13 | `getAction_nullName_throws_nullPointerException` | `getAction(null)` | `NullPointerException` |

- 10~13 모두 "현행 특성 고정이며 정책 승인이 아니다. 후속 F-04에서 변경 예정"을 한국어 주석으로 남긴다.
- NPE는 `assertThrows(NullPointerException.class, …)`로 단언하고, `CmException`으로 바뀌지 않았음을 확인한다.

### 5.3 검증과 커밋

```bash
./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck \
  --offline --console=plain --no-daemon
# 기대: 종료 코드 0, tests=13 failures=0 errors=0 skipped=0
```

- 커밋 메시지 예: `[#149] Stage 2 중복 등록·null 입력 현행 동작 특성화`.

## 6. Stage 3 — `CmDataMap` 계약 + 역방향 대조 + 통합 검증

### 6.1 변경 파일

- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java` (신규)
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` (+1건: 역방향 대조)
- `aiworks/working/2026_12/task_m100_149_stage3.md`(및 Stage 1·2 보고서는 각 Stage에서 작성)

### 6.2 `CmDataMapTest` 명세 (8건)

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 14 | `getDataMap_isUnmodifiable` | `CmDataMap.of(Map.of("a", 1))` 후 `getDataMap().put("b", 2)` | `UnsupportedOperationException`; 빈 `CmDataMap`도 동일 |
| 15 | `get_name_class_typeMismatch_throwsIllegalArgumentException` | `get("k", Integer.class)` (저장 값 `"text"`) | `IllegalArgumentException`, 메시지에 `name=k`·`expected=java.lang.Integer`·`actual=java.lang.String` 포함 |
| 16 | `getString_typeMismatch_throwsIllegalArgumentException` | `getString("k")` (저장 값 `100`) | `IllegalArgumentException` |
| 17 | `getString_withNullDefault_typeMismatch_throwsClassCastException` | `getString("k", null)` (저장 값 `100`) | `ClassCastException`(F-02 현행 특성, 후속 주석) |
| 18 | `getString_withNonNullDefault_typeMismatch_returnsDefault` | `getString("k", "dflt")` (저장 값 `100`) | `"dflt"` |
| 19 | `getString_absent_returnsNullOrDefault` | 값 없는 키에 `getString("none")`·`getString("none", "d")` | `null`, `"d"` |
| 20 | `get_nullDefault_returnsStoredValueWithoutCast` | `Integer v = map.get("k", (Integer) null)` (저장 값 `100`) | `100`(이 경로에는 CCE 없음 — 17과 대조) |
| 21 | `constructor_defensivelyCopiesAndHandlesNull` | 원본 `HashMap`으로 생성 후 원본 수정; `CmDataMap.of((Map<String,Object>) null)`도 확인 | 인스턴스 값 불변, null 생성은 빈 불변 맵 |

- 17에는 "`getString` 반환 시점의 compiler-inserted `checkcast String` 때문에 CCE가 난다. 정책 변경은 F-02"를 주석으로 남긴다.
- `get(name, Class)`의 null 값 경로는 `null` 반환(예외 없음)임을 15의 보조 단언으로 확인한다.

### 6.3 역방향 대조 (1건, 누적 22건) — 리터럴 flip 대체안

`AbstractActionExecutorTest`에 추가한다.

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 22 | `negativeControl_detectsWrongExpectedCodeOnRealExecutorPath` | (a) `assertThrows(AssertionError.class, () -> CmExceptionAssert.assertErrorId("NULL_ERROR", () -> executor.execute("missing", null)))` (b) 같은 경로에 올바른 `"NOT_FOUND"`를 주면 예외 없음 (c) (a)의 `AssertionError` 메시지에 `NULL_ERROR`(기대)와 `NOT_FOUND`(실제)가 포함 | (a) `AssertionError` 검출, (b) 통과, (c) 메시지 확인 — 공허한 통과 배제 |

- 여기서 `executor`는 §4의 실제 `AbstractActionExecutor` + 실제 `AbstractActionRegistry`이고, `"missing"`은 미등록 이름이다. 5번 부정 테스트(`execute_unregistered_throws_not_found`)와 **동일한 실행 경로**를 호출하며 기대 코드만 일부러 틀리게 준다. 합성 예외를 던지지 않는다.
- 이 테스트가 통과하면 "부정 경로 오라클이 틀린 기대를 실제로 검출한다"는 1회 역방향 증거가 된다. 리터럴 flip은 수행하지 않는다(승인된 대체안).

### 6.4 최종 검증 — build + Graphify

```bash
# 1) 모듈 통합 빌드 (test + spotlessCheck 포함)
./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon
# 기대: 종료 코드 0, tests=22 failures=0 errors=0 skipped=0

# 2) 무변경·범위 확인
git diff --stat cb6a0c630 -- now-cm/now-cm-action/src/main   # 빈 출력
git diff --name-only cb6a0c630                               # §7 목록 이내
git status --porcelain=v1 --untracked-files=all

# 3) Graphify bootstrap (기존 그래프 없음 — 생략 사유 아님, #145 선례)
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
echo "graphify_exit=$?"
test ! -e graphify-out/graph.html && echo "no_html"
test -s graphify-out/graph.json && test -s graphify-out/GRAPH_REPORT.md && echo "graph_nonempty"
```

- 도구가 없으면 `NOT_RUN(도구 부재)`으로 기록하고 진행한다. **명령이 있는데 종료 코드 ≠ 0이면 Graphify 검증 실패로 `hold: BLOCKED`** 한다.
- `graph.html`이 생성되면 실패로 처리하고 원인을 보고한다. Graphify 산출물은 `.gitignore` 대상이라 커밋하지 않는다(추적 범위 대조에서 제외).
- 커밋 메시지 예: `[#149] Stage 3 CmDataMap 계약·역방향 대조·통합 검증`.

## 7. 허용 파일 목록 (수행계획서 §5와 동일, 추가 없음)

- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/support/CmExceptionAssert.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java`
- `aiworks/todos/2026_12/todo_20261203.md`
- `aiworks/plans/2026_12/task_m100_149.md`(승인본, 수정 금지), `aiworks/plans/2026_12/task_m100_149_impl.md`
- `aiworks/working/2026_12/task_m100_149_stage{1,2,3}.md`
- `aiworks/report/2026_12/task_m100_149_report.md`
- `.scratch/workflow/state/task_github_149.md`(미추적)
- `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md`(무시 대상, 커밋 금지) + 같은 명령의 로컬 메타데이터·캐시·잠금 부산물

금지: `src/main` 전체, Gradle 설정·의존성, 공개 시그니처·예외 코드·중복 정책·null 계약, 소비 모듈 파일, `spotlessApply`, DBML·마이그레이션, 운영 파일·DB, Issue 조작, push·merge, 승인된 수행계획서 수정.

## 8. 승인 요청

이 구현계획서 v1의 Stage 1~3 실행(테스트 22건, Stage별 테스트+`spotlessCheck` 게이트, Stage 3 `build`+Graphify bootstrap, 역방향 대조 1건)을 승인해 주십시오. 승인 전에는 Java·설정 수정, 빌드·테스트 실행, Stage 커밋을 하지 않는다. 최종 보고서·통합·Issue 종료는 별도 승인 대상이다.
