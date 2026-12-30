# #151 구현계획서 v1 — registry/executor 계약 통일 3단계 구현

## 1. 승인 근거와 현재 상태

- 승인 대상: `aiworks/plans/2026_12/task_m100_151.md` v1(이하 "수행계획서")과 그 `batch:` 블록.
- 작업지시자 승인 원문(2026-12-03 KST, verbatim):

```text
#151 수행계획서 v1의 예외·중복 등록 정책과 Stage 1~3 Batch 실행을 승인합니다.
```

- 승인 범위: 수행계획서 §3의 예외·중복 등록 정책(단일 registry 계약, executor의 비준수 null 방어, `ALREADY_NAME_EXIST`+`putIfAbsent` 중복 거부, 교체 API 미도입)과 **Stage 1~3 Batch 실행**. `batch.approved_stages: 1-3`, `scope: 'aiworks/plans/2026_12/task_m100_151.md §5 허용 파일 목록'`, 예산 120분·30파일·6커밋, 금지 `운영 DDL · Issue 조작 · push/merge`를 적용한다.
- 이 승인은 **구현계획서 승인이 아니다.** 본 문서는 초안이며, 별도 승인 전에는 소스·테스트를 수정하거나 Stage 커밋을 만들지 않는다. `approvals.implementation_plan`, `approvals.source_change`, `approvals.current_stage`는 PENDING이다.
- 수행계획서는 승인 후 변경하지 않는다. 이번 작업 범위는 `aiworks/todos/2026_12/todo_20261203.md`, `.scratch/workflow/state/task_github_151.md`, 본 구현계획서 작성뿐이며 소스·설정·빌드·테스트·스테이징·커밋은 없다.
- `verification-planning` Skill은 `.agents/skills/`에 없고 이 런타임에서도 별도 Skill로 로드되지 않았다. 실행했다고 표기하지 않으며, 아래 §2~§4의 검증 계획으로 대체한다.

## 2. read-only 사전 검증 결과

소스·설정·테스트·빌드 산출물을 수정하지 않았고 Gradle 빌드·테스트를 실행하지 않았다. 경로·옵션은 원문 대조로 확인했다.

| 항목 | 확인 결과 | 근거 |
|---|---|---|
| 대상 모듈 | `:now-cm:now-cm-action` | `settings.gradle:22` |
| 대표 소비 모듈 | `:now-cm:now-cm-webmvc`, `:now-cm:now-cm-webmvc-upload`, `:now-cm:now-cm-webmvc-boot`, `:now-inter:web-common-impl` | `settings.gradle:48,49,50,57` |
| 실행 경로 | `AbstractHtmlActionController.java:39`, `AbstractRestActionController.java:41`, `AbstractAdminHttpActionController.java`, `Default*ActionController.java`가 executor/registry 사용 | 소스 대조 |
| 테스트 런타임 | 루트 `subprojects`가 JUnit 5·AssertJ·Mockito 제공, `useJUnitPlatform()` 적용 | `build.gradle:307-310` |
| 포맷 게이트 | `palantirJavaFormat('2.100.0')`, `removeUnusedImports`, `trimTrailingWhitespace`, `endWithNewline` | `build.gradle:63-69` |
| Gradle/Java | Wrapper 9.1.0, Java toolchain 25 | `gradle/wrapper/gradle-wrapper.properties`, `build.gradle:81-85` |
| 의존성 | `api project(':now-cm:now-cm-cmm')` — 새 의존성 불필요 | `now-cm/now-cm-action/build.gradle:27` |
| 예외 API | `CmException(ErrorCode, String[])`가 `errorId`·`msgArgs` 설정 | `CmException.java:217-224` |
| 오류 코드 | `NULL_ERROR`, `NOT_FOUND`, `ALREADY_NAME_EXIST` 기존 존재. `CmErrorCode` 변경 불필요 | `CmErrorCode.java:51,66,102` |
| 테스트 기준선 | **37건** = `CmDataMapTest` 23 + `AbstractActionRegistryTest` 6 + `AbstractActionExecutorTest` 8 | `@Test` 카운트 및 #150 최종 보고 |
| 소스 생성 | `now-cm-action`에 `*GenTest`·generated 소스·DB 접근 없음 | `find now-cm/now-cm-action` |
| 소스 생성 금지 | `:now-cm:now-cm-gen:test` 전체 실행 금지, 생성 테스트는 검증이 아님. 일반 `test`/`build`도 `now-cm-gen`을 포함하지 않는 대상만 실행 | `docs/manual/source-generation-workflow.md` §7.1 |
| Graphify | `/opt/anaconda3/bin/graphify` 0.9.97, Worktree에 `graphify-out/` 없음 | `command -v`, `.gitignore:53` |

- 현재 Worktree에 테스트 XML은 없다(빌드 미실행). 기준선 37건은 #150 보고와 `@Test` 합계로 대조했고, Stage 1 첫 실행에서 실제 XML 건수로 재확인한다.
- `now-cm-action:build`는 `now-cm-gen`을 의존하지 않으므로 소스 생성 위험이 없다. 그래도 Stage 3 이전에 `git diff --stat`로 `now-cm-gen`·DBML·생성 경로 변경이 0건임을 확인한다.

## 3. 검증 전략 (verification-planning 대체)

- 프레임워크: JUnit 5 + AssertJ. `var` 금지, 모든 변수 타입 명시(`AGENTS.md` §5-2). 공통 오라클은 기존 `CmExceptionAssert.assertErrorId(expected, executable)`를 재사용하고 수정하지 않는다.
- 각 Stage는 **scoped test + `spotlessCheck` + `git diff --check`**를 통과해야 커밋한다. Stage 3만 모듈 전체 `build`와 대표 소비자 컴파일을 실행한다.
- 테스트 수는 Stage별로 고정한다. 실제 JUnit XML 합계가 표와 다르면 `hold: BLOCKED`로 중단하고, 수치를 맞추기 위해 테스트를 추가·삭제·비활성화하지 않는다.
- XML 합계 확인(각 Stage, 경로 고정):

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

- **의도적 red/flip 없음.** null 반환 stub은 실패를 만들기 위한 변조가 아니라, 계약을 위반한 실제 외부 구현을 재현하는 정식 테스트다. 모든 Stage 스위트는 green이어야 한다.
- `@Disabled`, `assumeTrue`, `@Test` 제거, 기대값 완화, `--tests` 단독 실행으로 최종 build 통과를 대체하는 행위를 금지한다.

## 4. 공통 실행 규칙

### 4.1 Stage 커밋 게이트

- 각 Stage는 해당 scoped test와 `spotlessCheck`를 **개별 명령**으로 실행해 종료 코드를 기록한다. `spotlessApply`는 금지하며 포맷 오류는 손으로 고친다.
- Stage 1·2는 해당 Stage 보고서를 작성하고 소스·테스트·보고서를 한 커밋으로 묶는다. 커밋 메시지는 `[#151] Stage N …` 형식을 쓴다.
- Stage 3은 전체 `build`·대표 소비자 컴파일·Graphify·범위 대조 후 Stage 보고서를 커밋한다. 최종 결과보고서는 Stage 3 승인 후 별도 작성·승인 대상이다.

### 4.2 화이트스페이스·미추적 파일 확인(커밋 전)

```bash
grep -nE '[[:space:]]+$' <이번 Stage 변경·신규 파일들>
git diff --no-index --check /dev/null <이번 Stage 신규 파일>
git status --porcelain=v1 --untracked-files=all
```

- `git diff --no-index --check`는 차이가 있으면 종료 코드 1을 반환하므로 **출력이 0줄인지**로 판단한다(신규 파일 비교의 정상 동작).
- 모든 파일은 UTF-8, LF, 마지막 개행 1개를 유지한다.

### 4.3 범위·무변경 확인(각 Stage 커밋 전)

```bash
git diff --stat 23932351f -- now-cm/now-cm-action/src/main
git diff --name-only 23932351f
git diff --check
```

- `src/main` 변경은 Stage 1의 `CmActionRegistry.java`·`AbstractActionRegistry.java`, Stage 2의 `AbstractActionExecutor.java`만 허용한다. `CmDataMap`, `CmException`, `CmErrorCode`, 소비 모듈, `build.gradle`·`settings.gradle`·`gradle.properties`, DBML·생성 경로는 diff 0이어야 한다.
- 추적 파일은 수행계획서 §5 허용 목록 이내여야 한다. 목록 밖 파일이 있으면 커밋하지 않고 중단한다.

### 4.4 fail-stop

다음 중 하나라도 발생하면 **미완료 Stage를 커밋하지 않고** `hold: BLOCKED`로 중단하고 실패 ID·메시지·종료 코드를 보고한다.

1. test 또는 `spotlessCheck` 종료 코드 ≠ 0
2. XML 합계 `failures>0`·`errors>0`·`skipped>0` 또는 Stage별 고정 건수 불일치
3. 허용 목록 밖 파일·모듈·공개 시그니처·오류 코드 변경 필요
4. Graphify 실행 실패(명령이 존재하는데 종료 코드 ≠ 0) 또는 `graph.html` 생성
5. 예산 초과(120분·30파일·6커밋), 파괴적 조작 필요, 외부 시스템 연동 필요, 사용자 미커밋 변경과 충돌
6. 미결 설계 결정 발생
7. Stage 1 변경으로 기존 #149 executor 테스트가 실패하는데, 승인된 경로 안에서 기대값을 조정할 수 없는 경우

### 4.5 롤백

- 실패한 Stage는 커밋하지 않는다. 작업 파일을 임의로 삭제하지 않고 `BLOCKED` 보고 후 작업지시자 결정을 받는다.
- 이미 커밋된 Stage를 되돌려야 하면 해당 Stage 커밋을 `git revert --no-edit <sha>`로 되돌린다. **`reset --hard`·`clean`·`force-push`·브랜치 삭제는 금지**한다.
- 롤백 단위는 Stage 커밋 1개다.

## 5. Stage 1 — registry 단일 계약과 원자적 중복 거부

### 5.1 변경 파일

- `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/CmActionRegistry.java` (계약 Javadoc)
- `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java` (검증·중복 거부·조회 계약)
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java` (계약 테스트 갱신·추가)
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` (**중복 테스트 1건만** Stage 1 정책에 맞게 갱신)

### 5.2 구현 내용

1. `CmActionRegistry` Javadoc에 다음을 명시한다.
   - `register`: 비공백 이름 + 비-null 액션만 허용. null/공백 이름·null 액션은 `CmException(NULL_ERROR)`. 이미 등록된 이름은 `CmException(ALREADY_NAME_EXIST)`이며 기존 액션은 보존된다.
   - `getAction`: 등록된 이름은 동일 인스턴스, 미등록 비공백 이름은 `CmException(NOT_FOUND)`, null/공백은 `CmException(NULL_ERROR)`. **null을 반환하지 않는다.**
   - 각 메서드에 `@throws CmException`과 `@param`·`@return`을 실제 동작과 일치하게 적는다.
2. `AbstractActionRegistry.register`:
   - `name == null || name.isBlank()` → `CmException(NULL_ERROR, {name})`. 맵 연산 전에 거부한다.
   - `action == null` → `CmException(NULL_ERROR, {name + " action"})`. 맵 연산 전에 거부한다.
   - `CmAction<T, R> existing = actions.putIfAbsent(name, action);` 후 `existing != null`이면 `CmException(ALREADY_NAME_EXIST, {name})`. `putIfAbsent`가 원자적이며 기존 매핑을 교체하지 않는다. `containsKey`+`put`은 쓰지 않는다.
3. `AbstractActionRegistry.getAction`:
   - `name == null || name.isBlank()` → `CmException(NULL_ERROR, {name})`.
   - `actions.get(name)` 결과가 null이면 `CmException(NOT_FOUND, {name})`.
   - null을 반환하는 경로를 남기지 않는다.
4. **Stage 1에서 executor 중복 테스트를 함께 갱신하는 이유:** registry의 중복 정책이 바뀌면 기존 #149 테스트 `register_duplicateKey_silentlyReplacesWithLastAction`은 같은 키 두 번째 등록에서 `ALREADY_NAME_EXIST`가 발생해 실패한다. 이를 방치하면 Stage 1 scoped gate는 통과해도 Stage 3 전체 build가 실패한다. 따라서 승인된 테스트 경로 안에서 해당 테스트를 `register_duplicateKey_throwsAlreadyNameExistAndKeepsFirstAction`으로 갱신해 **Stage 1부터 관련 스위트 전체가 green**이 되게 한다. executor 운영 코드는 Stage 1에서 수정하지 않는다.

### 5.3 테스트 행렬 (Stage 1, registry 9건 + executor 8건 = 17건)

`AbstractActionRegistryTest`:

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 1 | `register_then_getAction_returns_same_instance` | `"greet"` 등록 후 조회 | `assertSame(action, …)` |
| 2 | `getAction_unregistered_throws_not_found` | 미등록 `"missing"` 조회 | `NOT_FOUND`, `msgArgs[0]="missing"` |
| 3 | `getAction_emptyName_throws_null_error` | `getAction("")` | `NULL_ERROR` |
| 4 | `getAction_blankName_throws_null_error` | `getAction("   ")` | `NULL_ERROR` |
| 5 | `getAction_nullName_throws_null_error` | `getAction(null)` | `NULL_ERROR` |
| 6 | `register_nullName_throws_null_error` | 기존 `"keep"` 등록 후 `register(null, other)` | `NULL_ERROR`, `"keep"` 기존 액션 유지 |
| 7 | `register_blankName_throws_null_error` | 기존 `"keep"` 등록 후 `register("   ", other)` | `NULL_ERROR`, `"keep"` 유지 |
| 8 | `register_nullAction_throws_null_error` | 기존 `"keep"` 등록 후 `register("keep", null)` | `NULL_ERROR`, `"keep"` 유지 |
| 9 | `register_duplicateName_throws_alreadyNameExistAndKeepsFirst` | `"keep"`에 first 등록 후 second 재등록 | `ALREADY_NAME_EXIST`, `msgArgs[0]="keep"`, `getAction("keep")`은 first |

`AbstractActionExecutorTest` (기존 8건 유지, 7번만 갱신):

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 1 | `execute_registeredAction_returns_result_and_passes_param` | 실제 registry에 등록 후 실행 | 결과·파라미터 전달 |
| 2 | `execute_unregistered_throws_not_found` | 실제 registry에서 미등록 실행 | `NOT_FOUND` |
| 3 | `execute_nullName_throws_null_error` | `execute(null, null)` | `NULL_ERROR` |
| 4 | `execute_emptyName_throws_null_error` | `execute("", null)` | `NULL_ERROR` |
| 5 | `execute_blankName_throws_null_error` | `execute("   ", null)` | `NULL_ERROR` |
| 6 | `execute_invalidName_doesNotInvokeAction` | 등록 액션에 실패 호출 4종 | 모두 예외, 호출 횟수 0 |
| 7 | `register_duplicateKey_throwsAlreadyNameExistAndKeepsFirstAction` | 실제 registry에 `"greet"` first 등록 후 second 재등록 | `ALREADY_NAME_EXIST`, 이후 `execute("greet")`는 first 결과 |
| 8 | `negativeControl_detectsWrongExpectedCodeOnRealExecutorPath` | 실제 executor 경로에서 기대 코드만 뒤집음 | `AssertionError` 메시지에 `expected errorId=NULL_ERROR but was NOT_FOUND`, 올바른 기대는 통과 |

- 원자성은 `ConcurrentHashMap.putIfAbsent` 사용으로 보장하고, 단위 테스트는 관찰 가능한 **거부·기존 보존** 계약을 고정한다. 스레드 경쟁 스트레스 테스트는 이번 범위 밖이며, 동시성 스케줄링에 의존하는 비결정적 테스트를 추가하지 않는다.
- Stage 1에서 `AbstractActionExecutor` 운영 코드와 나머지 executor 테스트는 수정하지 않는다.

### 5.4 게이트 (정확한 명령, 각각 종료 코드 기록)

```bash
./gradlew :now-cm:now-cm-action:test \
  --tests 'com.nowone.cm.action.abst.AbstractActionRegistryTest' \
  --tests 'com.nowone.cm.action.abst.AbstractActionExecutorTest' \
  --offline --console=plain --no-daemon
./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon
git diff --check
```

- 기대: 두 Gradle 명령 exit 0, XML `tests=17 failures=0 errors=0 skipped=0`, `spotlessCheck` SUCCESS/UP-TO-DATE, `git diff --check` 무출력.
- `git diff --stat 23932351f -- now-cm/now-cm-action/src/main`은 `CmActionRegistry.java`·`AbstractActionRegistry.java` 2개만 가리켜야 한다.
- Stage 1 보고서 `aiworks/working/2026_12/task_m100_151_stage1.md` 작성 후 Stage 1 커밋 1개.

## 6. Stage 2 — executor의 비준수 null 방어와 계약 테스트

### 6.1 변경 파일

- `now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionExecutor.java`
- `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java`

### 6.2 구현 내용

1. `execute`의 null/공백 입력 검증(`NULL_ERROR`)은 그대로 유지한다. 이는 registry 계약이 아니라 실행 입력 경계의 검증이다.
2. `registry.getAction(actionName)`이 반환한 값이 null이면 `CmException(NOT_FOUND, {actionName})`을 던진다. 기존 `NULL_ERROR` 분기를 대체한다.
3. Javadoc·주석에 다음을 명시한다.
   - `CmActionRegistry` 계약상 `getAction`은 null을 반환하지 않는다.
   - 이 분기는 계약을 위반한 구현체에 대한 **방어적 정규화**이며 두 번째 유효 계약이 아니다.
   - null 반환은 "입력 null"이 아니라 "이름을 액션으로 해결하지 못함"이므로 `NOT_FOUND`로 수렴한다.
4. registry가 던진 예외는 래핑하지 않고 그대로 전파한다.

### 6.3 테스트 행렬 (Stage 2, executor 10건)

| # | 테스트 | 절차 | 기대 |
|---|---|---|---|
| 1~6 | 기존 정상·미등록·null/빈/공백·미호출 테스트 | **실제 conforming `AbstractActionRegistry`** 사용 | 기존과 동일 |
| 7 | `register_duplicateKey_throwsAlreadyNameExistAndKeepsFirstAction` | Stage 1에서 갱신된 실제 registry 중복 계약 | `ALREADY_NAME_EXIST`, first 보존 |
| 8 | `negativeControl_detectsWrongExpectedCodeOnRealExecutorPath` | 실제 executor 경로 | 기대/실제 코드 메시지 검출 |
| 9 | `execute_nonconformingRegistryReturnsNull_throwsNotFound` | `getAction`이 항상 null을 반환하는 **비준수 stub** | `NOT_FOUND` (기존 `NULL_ERROR` 아님) |
| 10 | `execute_registryThrowsNotFound_propagates` | `getAction`이 `CmException(NOT_FOUND)`를 던지는 stub | 동일 코드 그대로 전파, 래핑 없음 |

- 9번은 "registry가 null을 반환해도 된다"는 계약을 승인하는 테스트가 아니다. 기본 registry 계약과 비준수 구현의 방어 결과가 동일 코드로 수렴함을 고정하는 테스트다. Javadoc/주석과 테스트 이름에 이 구분을 남긴다.
- conforming 경로는 실제 `AbstractActionRegistry` 인스턴스로 검증하고, stub은 `CmActionRegistry` 익명 구현으로 만든다. Mockito는 사용하지 않는다.

### 6.4 게이트 (정확한 명령)

```bash
./gradlew :now-cm:now-cm-action:test \
  --tests 'com.nowone.cm.action.abst.AbstractActionExecutorTest' \
  --offline --console=plain --no-daemon
./gradlew :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon
git diff --check
```

- 기대: 두 Gradle 명령 exit 0, XML `tests=10 failures=0 errors=0 skipped=0`, `spotlessCheck` SUCCESS/UP-TO-DATE, `git diff --check` 무출력.
- `git diff --stat 23932351f -- now-cm/now-cm-action/src/main`은 Stage 1의 2개 + Stage 2의 `AbstractActionExecutor.java`, 총 3개만 가리켜야 한다.
- Stage 2 보고서 `aiworks/working/2026_12/task_m100_151_stage2.md` 작성 후 Stage 2 커밋 1개.

## 7. Stage 3 — 전체 build·대표 소비자 컴파일·Graphify

### 7.1 검증 명령

```bash
./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon
./gradlew \
  :now-cm:now-cm-webmvc:compileJava \
  :now-cm:now-cm-webmvc-upload:compileJava \
  :now-cm:now-cm-webmvc-boot:compileJava \
  :now-inter:web-common-impl:compileJava \
  --offline --console=plain --no-daemon
git diff --check
git diff --stat 23932351f -- now-cm/now-cm-action/src/main
git diff --name-only 23932351f
git status --porcelain --untracked-files=all
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
test ! -e graphify-out/graph.html
test -s graphify-out/graph.json
test -s graphify-out/GRAPH_REPORT.md
```

- `build`는 `test`·`spotlessCheck`를 포함한다. 기대 XML **42건** = `CmDataMapTest` 23 + `AbstractActionRegistryTest` 9 + `AbstractActionExecutorTest` 10, `failures=0 errors=0 skipped=0`.
- `git diff --stat 23932351f -- now-cm/now-cm-action/src/main`은 `CmActionRegistry.java`, `AbstractActionRegistry.java`, `AbstractActionExecutor.java` 3개만 보여야 한다. `CmDataMap`·`CmException`·`CmErrorCode`·소비 모듈·빌드 설정 변경은 0건이어야 한다.
- `git status`는 수행계획서 §5 허용 목록 이내여야 한다. `graphify-out/`·`.scratch/`는 Git 미추적 부산물로 제외한다.
- Graphify는 bootstrap이며 `graph.html`이 없어야 한다. 도구 부재는 `NOT_RUN(도구 부재)`로 기록하고 Batch 중단, 명령 실패는 검증 실패로 기록해 `hold: BLOCKED`로 중단한다. HTML은 생성하지 않는다.
- `now-cm-gen`·DBML·생성 경로 diff가 0건인지 `git diff --name-only 23932351f -- now-cm/now-cm-gen docs/db`로 추가 확인한다.
- Stage 3 보고서 `aiworks/working/2026_12/task_m100_151_stage3.md` 작성 후 Stage 3 커밋 1개. 최종 결과보고서는 Stage 3 승인 후 별도 작성·승인 대상이다.

## 8. 변경 범위와 추적

- 허용 파일은 수행계획서 §5와 동일하다. 운영 소스는 `CmActionRegistry.java`·`AbstractActionRegistry.java`·`AbstractActionExecutor.java` 3개, 테스트는 `AbstractActionRegistryTest.java`·`AbstractActionExecutorTest.java` 2개만 수정한다.
- 문서: `aiworks/todos/2026_12/todo_20261203.md`, 본 구현계획서, Stage 보고서 3개, 최종 보고서(후속), `.scratch/workflow/state/task_github_151.md`.
- 금지: `CmDataMap`·`CmDataMapTest`·`CmExceptionAssert`, `CmException`·`CmErrorCode`, 새 오류 코드·교체 API, 소비 모듈 소스, `build.gradle`·`settings.gradle`·`gradle.properties`, DBML·마이그레이션·생성 테스트, `spotlessApply`, 운영 DDL, Issue 조작, push·merge, `graphify-out/graph.html`.
- 각 Stage 종료 시 `git status --porcelain --untracked-files=all`로 실제 변경 파일을 대조하고, 목록 밖 파일이 있으면 커밋하지 않고 중단한다.

## 9. 위험과 미해결 사항

- **#149 executor 중복 테스트 충돌:** registry 중복 정책 변경으로 기존 무음 교체 테스트가 실패한다. Stage 1에서 해당 테스트 1건만 `ALREADY_NAME_EXIST`+first 보존으로 갱신해 관련 스위트를 green으로 유지한다. 이는 승인된 계약 변경의 직접 결과이며 executor 운영 코드는 Stage 2까지 변경하지 않는다.
- **외부 Nexus 소비자:** 시그니처는 유지되지만 NPE→`CmException`, 무음 교체→`ALREADY_NAME_EXIST`, `getAction(blank)` NOT_FOUND→`NULL_ERROR`, 비준수 null 반환→`NOT_FOUND`는 행동 변경이다. 저장소 밖 구현·호출자는 검증할 수 없으며 배포 노트에 명시하는 조건으로 승인되었다.
- **동시성:** `putIfAbsent`의 원자성은 API 의미에 의존한다. 경쟁 스트레스 테스트는 비결정적이므로 추가하지 않으며, 동시 등록 시나리오의 운영 검증은 범위 밖이다.
- **Graphify 부재:** Worktree에 `graphify-out/`이 없어 bootstrap한다. HTML은 생성하지 않는다.
- **구현계획 승인 전 금지:** 본 문서 승인 전에는 소스·테스트 수정, Gradle 실행, Stage 보고서·커밋을 만들지 않는다.
