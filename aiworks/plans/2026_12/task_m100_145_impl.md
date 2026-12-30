# #145 구현계획서 v1 — 반환 계약 교정과 목록 격리 회귀 고정

- 기준: [수행계획서 v1](task_m100_145.md), 승인 문장 `#145 수행계획서 v1과 Stage 1~3을 Batch 모드로 승인합니다.`(2026-12-02 KST, 실제 발화 인용). 대상 브랜치 `local/task145`, Worktree `../wt/task145/now-msa`, 기준 커밋 `4f3a0cded`.
- 허용 파일·예산·금지 항목은 수행계획서 §5를 그대로 적용한다. 이 구현계획서의 별도 승인 전에는 소스 수정·테스트 실행·단계 커밋을 하지 않는다.
- 이 계획은 수행계획서 §3.1의 기본안(대안 A, 코드 교정)만 구현한다. 대안 B(테스트를 `assertThrows`로 변경)·C(전체 불변화)는 승인 범위 밖이며 어떤 Stage에도 넣지 않는다.
- Batch 모드의 자동 진행은 **Stage 커밋 생성 + 검증 종료 코드 0 + 신규 실패 0 + 허용 범위 이내 + 강제 중단 조건 없음**일 때만 성립한다.

## 1. 기준선과 fail-stop 정책

### 1.1 기준선은 기존 증거를 인용한다

| 항목 | 값 | 근거 |
|---|---|---|
| `now-cm-data` 테스트 | 43건 | `aiworks/working/2026_12/task_m100_139_stage2.md` §3(XML 합계) |
| 실패 | 1건 | 같은 문서. ID `DefaultMapDataServiceTest.test_returned_data_does_not_expose_internal_state()` |
| 실패 예외 | `UnsupportedOperationException` | `aiworks/working/2026_12/task_m100_139_stage1.md` §4 |
| 모듈 빌드 | 종료 코드 1(이 1건 때문) | `aiworks/report/2026_12/task_m100_139_report.md` §6 |
| 그 밖의 `now-cm-data` 기준선 실패 | 기록 없음 | 같은 보고서 §6은 이 1건만 남겼다 |

- **수정 전 실패를 재현하는 red 실행을 Stage에 넣지 않는다.** 실패 원인은 `DefaultMapDataAdapter.java:127-129`의 `Collections::unmodifiableMap`과 테스트 `:368`의 `put` 대조로 확정됐다(수행계획서 §2.1).
- 기준선 수치를 새로 측정하지 않는다. 구현계획 승인 후 Stage 1에서 **수정 후** 명령만 실행하고, 결과를 위 기준선과 대조한다.
- 기준선 인용과 실제 XML 합계가 다르면(예: 43건이 아님) 그 자체를 이상 신호로 보고 `hold: BLOCKED`로 중단한다. 수치를 맞추기 위해 테스트를 추가·삭제하지 않는다.

### 1.2 fail-stop

- Stage 1·2는 `:now-cm:now-cm-data:test` 종료 코드 0, `failures=0`, `errors=0`이어야 한다.
- Stage 3은 `:now-cm:now-cm-data:build` 종료 코드 0(`spotlessCheck` 포함)이어야 한다.
- 하나라도 0이 아니면 **미완료 Stage를 커밋하지 않고** `hold: BLOCKED`로 중단하고 실패 ID·메시지·종료 코드를 보고한다.
- 실패를 숨기는 행위를 금지한다: `@Disabled`, `assumeTrue`, `@Test` 제거, 기대값 완화, 테스트 제외, `--tests` 지정 실행만으로 최종 통과 대체, 기준선에 없는 실패를 "기존 실패"로 분류.
- 기존 테스트 `test_returned_data_does_not_expose_internal_state`의 이름·본문·기대값은 수정하지 않는다. 이 테스트가 수정 없이 통과하는 것이 수락 조건이다.

### 1.3 얕은 복사 경계 — 일반 `Object` 값의 불변성을 가정하지 않는다

- `DefaultMapDataAdapter`의 값 타입은 제네릭 `Object`다. `copy(Map<String, Object>)`는 `new HashMap<>(data)`로 **맵 컨테이너만** 복사하며, 값 객체의 참조는 공유한다.
- 현재 테스트 데이터(`DefaultMapDataServiceTest.testData`, `:48-68`)의 값은 `String`·`Integer`·`Long`·`Double`뿐이고 모두 불변이다. 저장소 안에서 이 어댑터에 값을 넣는 다른 프로덕션 호출자는 확인되지 않았다.
- 따라서 "현재 사용 범위에서 내부 상태와 분리된다"까지만 계약으로 삼는다. **일반적으로 값이 불변이라고 가정하지 않는다.** 값에 가변 `List`/`Map`/배열이 들어오면 반환 복사본을 통해 내부 중첩 객체가 바뀔 수 있다.
- Javadoc에는 이 경계를 명시한다: 값이 불변 타입이면 내부 상태와 분리되고, 가변 값이면 참조가 공유되어 깊은 격리를 보장하지 않는다.
- 테스트·수용 기준에 **깊은 복사 격리를 넣지 않는다.** 중첩 가변 값을 추가해 실패를 유도하거나, 깊은 복사를 구현하지 않는다. 깊은 복사가 필요하면 별도 Issue다.

## 2. Stage 1 — `listAll()` 반환 계약 교정

### 2.1 변경 파일

- `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java`

### 2.2 변경 내용

- `listAll()`을 다음 형태로 바꾼다. 원소마다 `copy`를 적용해 분리된 `HashMap` 복사본을 반환하고, 리스트 컨테이너는 `Stream.toList()`의 읽기 전용 성질을 유지한다.

```java
@Override
public List<Map<String, Object>> listAll() {
    return dataById.values().stream().map(this::copy).toList();
}
```

- `Collections` import를 제거한다. 이 파일에서 `Collections`를 쓰는 곳은 `listAll()` 한 곳뿐임을 확인했다.
- `copy`의 Javadoc을 실제 시그니처에 맞게 고친다. 현재 `:42-47`은 존재하지 않는 `@param oid`, `@param isCopy`를 설명한다. "맵 컨테이너를 얕게 복사한 새 `HashMap`을 반환하며, null이면 null을 반환한다. 값 객체 참조는 공유된다"로 적는다.
- `listAll()` Javadoc에 "내부 상태와 분리된 원소 복사본 목록을 반환한다. 리스트는 읽기 전용이고 값은 얕게 복사된다"를 적는다.
- 클래스 Javadoc(`:12-14`)에 "조회 반환값은 내부 상태와 분리된 복사본" 한 줄을 추가한다.
- 공개 시그니처, 다른 메서드 동작, 상속 구조, 필드, 생성자는 바꾸지 않는다.

### 2.3 검증 명령과 기대 결과

```bash
# 1) 대상 테스트 클래스 — 기존 실패 1건이 사라졌는지 직접 확인
./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon \
  --tests 'com.nowone.cm.data.service.DefaultMapDataServiceTest'
# 기대: 종료 코드 0, DefaultMapDataServiceTest 25건·실패 0

# 2) 모듈 전체 테스트 — 회귀 확인
./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon
# 기대: 종료 코드 0, 43건·실패 0·오류 0·스킵 0 (기준선 43건·실패 1건과 대조)

# 3) JUnit XML 합계
python3 - <<'PY'
import glob, xml.etree.ElementTree as ET
t = f = e = s = 0
for p in glob.glob('now-cm/now-cm-data/build/test-results/test/TEST-*.xml'):
    r = ET.parse(p).getroot()
    t += int(r.get('tests', 0)); f += int(r.get('failures', 0))
    e += int(r.get('errors', 0)); s += int(r.get('skipped', 0))
print(f'tests={t} failures={f} errors={e} skipped={s}')
PY
# 기대: tests=43 failures=0 errors=0 skipped=0
```

- 1)이 실패하면 원인을 더 파고들지 않고 중단한다. `--tests` 실행만 통과하고 2)가 실패하는 경우도 중단한다.
- Stage 1 커밋은 2)와 3) 통과 후에만 생성한다. 커밋 메시지 예: `[#145] Stage 1 DefaultMapDataAdapter 반환 계약 교정`.

## 3. Stage 2 — 목록 API 격리 계약 회귀 고정

### 3.1 변경 파일

- `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/service/DefaultMapDataServiceTest.java` (테스트 3건 추가)

### 3.2 테스트 명세

각 테스트는 JUnit 5 `@Test`로 추가하고, 계약 의도를 한국어 주석으로 남긴다. 기존 헬퍼(`getService`, `getMap`, `testData`)를 재사용하고 새 데이터를 만들지 않는다. 변수 타입은 명시한다(`var` 금지).

| 테스트 | 절차 | 기대 |
|---|---|---|
| `test_listAll_returns_detached_snapshot` | `listAll()` 결과의 0번 원소 `name`을 `"스냅샷 수정"`으로 바꾼다. 이어서 `edit`로 내부 `key_0`의 `name`을 `"내부 수정"`으로 바꾼다 | 내부 `get("key_0").get("name")`은 `"내부 수정"`이고, 앞서 받은 목록의 0번 원소 `name`은 `"스냅샷 수정"`으로 남는다(라이브 뷰 아님, 양방향 분리) |
| `test_list_result_maps_are_detached_copies` | `list(SearchParam.builder().build())` 결과의 0번 원소 `name`을 `"목록 수정"`으로 바꾼다 | 예외 없이 수정되고, 내부 `get("key_0").get("name")`은 `"이기자"`로 유지된다 |
| `test_listWithPage_result_maps_are_detached_copies` | `listWithPage(SearchParam.builder().page(0).size(3).build())`의 `getList().get(0)` `name`을 `"페이지 수정"`으로 바꾼다 | 예외 없이 수정되고, 내부 `get("key_0").get("name")`은 `"이기자"`로 유지된다 |

- `testData` 0번은 `{"이기자", 20, 1974L, 30.0}`이므로 `key_0`의 초기 `name`은 `"이기자"`다.
- `edit`에 넘기는 맵은 `getMap(0, new Object[] {"내부 수정", 20, 1974L, 30.0})`로 만들어 `key`를 포함시킨다(`edit`는 `requireKey`를 호출한다).
- 리스트 컨테이너의 불변성(`add`/`remove` 예외)은 이번 계약의 수용 기준이 아니므로 새로 고정하지 않는다. 기존 동작을 바꾸지도 않는다.
- **깊은 복사 테스트를 추가하지 않는다.** 중첩 가변 값은 현재 데이터에 없고, 계약 경계 밖이다(§1.3).
- 기존 테스트 25건은 수정하지 않는다. 총 28건이 된다.

### 3.3 검증 명령과 기대 결과

```bash
# 1) 대상 테스트 클래스 — 신규 3건 포함
./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon \
  --tests 'com.nowone.cm.data.service.DefaultMapDataServiceTest'
# 기대: 종료 코드 0, 28건·실패 0

# 2) 모듈 전체 테스트
./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon
# 기대: 종료 코드 0, 46건·실패 0·오류 0·스킵 0

# 3) JUnit XML 합계(Stage 1과 같은 python3 블록)
# 기대: tests=46 failures=0 errors=0 skipped=0
```

- 신규 테스트가 Stage 1 이전 코드에서 실패하고 Stage 1 이후 통과한다는 사실은 Stage 1 보고서의 원인 분석과 기존 테스트 통과로 갈음한다. **Batch 중 실패를 유도하는 red 실행을 하지 않는다.**
- `--tests` 실행만 통과하고 모듈 전체가 실패하면 중단한다.
- Stage 2 커밋 메시지 예: `[#145] Stage 2 목록 API 격리 계약 회귀 테스트`.

## 4. Stage 3 — 통합 검증·Graphify·보고

### 4.1 변경 파일

- 소스·테스트 변경 없음.
- `aiworks/working/2026_12/task_m100_145_stage3.md`
- `aiworks/report/2026_12/task_m100_145_report.md`(초안)
- `aiworks/todos/2026_12/todo_20261202.md`
- `.scratch/workflow/state/task_github_145.md`
- `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md`(갱신 산출물, `.gitignore` 대상이라 커밋하지 않음)

### 4.2 검증 명령

```bash
# 1) 모듈 통합 빌드 — spotlessCheck·컴파일·테스트 포함
./gradlew :now-cm:now-cm-data:build --offline --console=plain --no-daemon
# 기대: 종료 코드 0, 실패 0

# 2) 추적 파일 변경의 공백 오류
git diff --check

# 3) 미추적 신규 문서의 공백 오류(스테이징 없이)
git ls-files --others --exclude-standard -z | xargs -0 -r grep -nE '[[:blank:]]+$'
# 판정: 출력 0줄

# 4) gitignore 대상 상태 파일은 위 3)에 잡히지 않으므로 직접 검사
grep -nE '[[:blank:]]+$' .scratch/workflow/state/task_github_145.md
# 판정: 출력 0줄

# 5) 허용 범위 대조
git status --porcelain
git diff --name-only 4f3a0cded
git ls-files --others --exclude-standard

# 6) 커밋 직전(스테이징 후) 최종 공백 확인
git diff --cached --check

# 7) Graphify — HTML 미생성
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
test ! -e graphify-out/graph.html
```

- `git diff --check`는 **미추적 파일을 검사하지 않는다.** 2026-12-02에 임시 Git 저장소에서 확인한 실제 동작이다: 후행 공백 2칸이 있는 미추적 `a.md`에 대해 `git diff --check`는 출력 없이 종료 코드 0, `git ls-files --others ... | xargs ... grep`는 `2:bad line  ` 출력, `git diff --no-index --check /dev/null a.md`는 `trailing whitespace.`와 종료 코드 3. 따라서 3)·4)를 함께 수행한다.
- 3)의 grep 종료 코드(무일치 1/일치 0)는 판정 근거로 쓰지 않고 **출력 줄 수**로 판정한다.
- 허용 범위 대조는 §5 목록과 1:1로 한다. `graphify-out/`은 `.gitignore` 대상이므로 추적 목록에서 제외한다. 목록 밖 추적 파일이 있으면 커밋하지 않고 중단한다.
- `build`가 테스트를 `UP-TO-DATE`로 재사용하면 그 사실과 Stage 2 XML(46건)을 함께 기록한다. 재실행 여부를 숨기지 않는다.
- Graphify가 실패하면 종료 코드·오류를 `NOT_RUN`/실패로 기록하고, 호출자·범위 확인은 `grep`·원문 대조로 대체한다. Graphify 실패만으로 코드 검증을 통과 처리하지 않는다.
- Stage 3 커밋 메시지 예: `[#145] Stage 3 통합 검증 및 최종 보고`.

## 5. 승인된 §5 허용 파일과 Stage 매핑

| 허용 파일(수행계획 §5) | Stage | 변경/검증 |
|---|---|---|
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java` | 1 | `listAll()` 복사본 반환, import·Javadoc 정리 |
| `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/service/DefaultMapDataServiceTest.java` | 2 | 회귀 테스트 3건 추가(기존 25건 불변) |
| `aiworks/plans/2026_12/task_m100_145.md` | - | 승인된 수행계획, 수정하지 않음 |
| `aiworks/plans/2026_12/task_m100_145_impl.md` | - | 이 문서 |
| `aiworks/working/2026_12/task_m100_145_stage{1,2,3}.md` | 1·2·3 | 단계 보고 |
| `aiworks/report/2026_12/task_m100_145_report.md` | 3 | 최종 보고 초안 |
| `aiworks/todos/2026_12/todo_20261202.md` | 전 단계 | 진행 기록(기존 #144 절 불변) |
| `.scratch/workflow/state/task_github_145.md` | 전 단계 | 상태·승인·검증 기록 |
| `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md` | 3 | 갱신 산출물, 커밋하지 않음 |

- 목록 밖 수정이 필요하면 커밋하지 않고 `hold: BLOCKED`로 중단해 재승인을 요청한다. 특히 `AbstractLocalDataAdapter.java`, `now-cm-data/build.gradle`, 의존성, DBML, `docs/manual/architecture.md`, 다른 모듈 소스·테스트는 수정하지 않는다.

## 6. 예산·롤백·중단

| 항목 | 값 |
|---|---|
| 예산 | 120분, 변경 파일 30개 이하, 커밋 6개 이하(Stage 1~3 각 1개 + 보정 여유 3개) |
| 롤백 단위 | Stage 커밋 1개 |
| 롤백 방법 | 실패·범위 이탈 시 `git revert <stage-commit>`으로 되돌리거나 Stage 이전 커밋 위에 복구 커밋을 만든다. `reset --hard`·`clean`·force-push 금지 |
| 커밋 금지 | 구현계획서 승인 전, 검증 실패 Stage, 허용 범위 이탈 Stage |
| 금지 동작 | 운영 DDL, Issue 조작, push/merge, `spotlessApply`, 전체 저장소 빌드, `:now-cm:now-cm-gen:test`, 생성 코드 변경, 대안 B·C 전환 |

**강제 중단**: 아래 중 하나라도 해당하면 판단 없이 `hold: BLOCKED`로 중단하고 미완료 Stage를 커밋하지 않는다.

- 검증 실패(신규 실패 또는 기준선 초과 실패), 기준선 수치 불일치
- 허용 범위 밖 파일·모듈·공개 API 변경 필요
- 미결 설계 결정 발생(예: 코드 교정만으로 기존 테스트가 통과하지 않아 대안 B/C가 필요해짐)
- 예산 초과(120분·30파일·6커밋)
- 파괴적 조작 또는 외부 시스템 연동(push·merge·Issue·DDL) 필요
- 사용자 미커밋 변경과 충돌 감지(`git status` 변경, 예상 밖 diff)

## 7. 미실행 항목

- 전체 저장소 빌드·전체 테스트, `:now-cm:now-cm-gen:test`·생성기, `spotlessApply`
- `now-cm-crypto-bc` 등 다른 모듈의 기준선 실패(이 작업과 무관)
- 저장소 밖 publish 소비자의 컴파일·실행
- 운영 환경·운영 DB 검증
- 깊은 복사 격리 검증(계약 경계 밖, §1.3)

## 8. 승인 상태

- 수행계획서 v1과 Batch Stage 1~3 사전 일괄 승인은 **완료**됐다(2026-12-02, 문장 `#145 수행계획서 v1과 Stage 1~3을 Batch 모드로 승인합니다.`).
- 이 구현계획서 v1과 Stage 1~3의 **소스 수정·로컬 검증·단계 커밋**은 아직 **PENDING**이다. 이 문서에 대한 명시적 승인 전에는 소스 수정·테스트 실행·커밋을 시작하지 않는다.
- 최종 결과보고서 승인, 통합(merge·push), Issue 종료는 각각 별도 승인이다.
