# #144 구현계획서 v1 — 문자열 변환·URL 유틸리티 경계값 계약 정리 (F-08)

- 기준: [수행계획서 v1](task_m100_144.md), 승인 문장 `#144 수행계획서 v1과 Stage 1~3을 Batch 모드로 승인합니다.`(2026-12-02). 대상 브랜치 `local/task144`, Worktree `../wt/task144/now-msa`, 기준 커밋 `6f4f8238a`.
- 허용 파일·예산·금지 항목은 수행계획서 §5를 그대로 적용한다. 이 구현계획서의 별도 승인 전에는 소스 수정·테스트 실행·단계 커밋을 하지 않는다.
- 이 계획은 수행계획서 §3의 기본안을 구현 절차와 검증으로 구체화한 것이다. §3.3의 퍼센트·중복 키·경로 인코더·약어 그룹핑은 **deferred/out-of-scope**이며 아래 어느 Stage에도 포함하지 않는다.
- Batch 모드의 자동 진행은 각 Stage 커밋 + 검증 종료 코드 0 + 허용 범위 이내 + 강제 중단 조건 없음일 때만 성립한다. 실패를 유도하는 red 실행은 하지 않고, 기존 결함의 근거는 수행계획 단계의 읽기 전용 조사로 고정한다.

## 1. Stage 1 — 문자열 계약과 기준선

### 변경

- `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/CamelSnakeUtil.java`
  - `toSnake`는 동작을 바꾸지 않는다. Javadoc에 첫 문자 처리, 이후 원본 대문자 앞 `_`, 후행·연속 `_`/공백/약어를 정규화하지 않음(`userID` → `user_i_d`), null/빈 입력 반환을 명시한다.
  - `toCamel`은 null → null, 빈 문자열 → 빈 문자열로 유지하고, 선행·후행 `_`를 제거하며 연속 `_`를 하나의 구분자로 취급한다. `"_"`·`"__"` → `""`, `"user_"` → `"user"`, `"user__name"` → `"userName"`, `"_user"` → `"User"`. `capitalizeFirstLetter=true`는 구분자 정리 후 첫 문자를 대문자로 바꾸며 빈 결과에는 예외를 내지 않는다.
  - `toCapital`·`toLower`는 null → null, 빈 문자열 → 빈 문자열, 그 외에는 첫 글자만 대소문자 변환하고 나머지는 보존한다.
  - 기존 공개 시그니처·클래스 형태는 유지한다. 새 공개 메서드를 추가하지 않는다.
- `docs/manual/architecture.md`
  - 기존 「민감정보·파일 저장 계약」 뒤에 「문자열 변환·URL 유틸 계약」 절을 추가하고, Stage 1에서는 문자열 소절을 작성한다. 값 표·계약 위주로 간결하게 쓰고 구현 세부를 복사하지 않는다.
- `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/CamelSnakeUtilTest.java` (신규)

### 테스트 명세 — `CamelSnakeUtilTest`

| 케이스 | 입력 | 기대 |
|---|---|---|
| toSnake null | `null` | `null` |
| toSnake empty | `""` | `""` |
| toSnake camel | `"userName"` | `"user_name"` |
| toSnake trailing | `"user_"` | `"user_"`(현행 보존) |
| toSnake consecutive | `"user__name"` | `"user__name"`(현행 보존) |
| toSnake acronym | `"userID"`, `"URLValue"` | `"user_i_d"`, `"u_r_l_value"` |
| toSnake upper | `"userName", true` | `"USER_NAME"` |
| toCamel null/empty | `null`, `""` | `null`, `""` |
| toCamel separators | `"_"`, `"__"`, `"user_"`, `"user_id_"` | `""`, `""`, `"user"`, `"userId"` |
| toCamel consecutive/leading | `"user__name"`, `"_user"` | `"userName"`, `"User"` |
| toCamel normal | `"user_name"` | `"userName"` |
| toCamel capitalize | `"user_name", true` | `"UserName"` |
| toCapital/toLower | `null`, `""`, `"user"`, `"User"` | `null`, `""`, `"User"`, `"user"` |

- 테스트는 JUnit 5로 작성하고, 각 케이스에 계약 의도를 한국어 주석으로 남긴다. 예외가 발생하지 않아야 하는 케이스에서 예외가 나면 실패로 둔다.
- 구현 전 결함 근거는 수행계획서 §7의 `jshell`·원문 대조 기록을 인용한다. Batch 중 실패를 유도하는 테스트를 별도로 실행하지 않는다.

### 검증 명령

```bash
# 1) 기준선: 소스 수정 전, 현재 모듈 전체 테스트
./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon

# 2) 신규 테스트
./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon \
  --tests 'com.nowone.cm.util.CamelSnakeUtilTest'

# 3) 회귀: 모듈 전체 테스트
./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon
```

- 기준선은 1)의 종료 코드, 콘솔 결과, `now-cm/now-cm-cmm/build/test-results/test/TEST-*.xml`의 `tests`·`failures`·`errors`·`skipped` 합계로 기록한다.
- 기준선에 기존 실패가 있어 모듈 전체 테스트가 종료 코드 0이 아니면 Batch 자동 진행 조건을 충족할 수 없다. 이 경우 Stage 1을 커밋하지 않고 `hold: BLOCKED`로 중단해 작업지시자 판단을 받는다.
- Stage 1 통과: 2)와 3) 종료 코드 0, 신규 실패 0, 기준선 대비 실패 증가 0.

## 2. Stage 2 — URL 계약

### 변경

- `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/UrlUtil.java`
  - `encode`/`decode`는 form-urlencoded 의미(공백 `+`, `+` → 공백)로 Javadoc에 명시하고 동작은 바꾸지 않는다.
  - `encodeURIComponent`는 JavaScript `encodeURIComponent` 스타일(공백 `%20`, `!'()*~` 미인코딩)로 명시하고, 전체 경로 인코더가 아님을 적는다. 동작은 바꾸지 않는다.
  - `getServerUrl`은 `URI.create`/`toURL`의 `IllegalArgumentException`을 `MalformedURLException`과 동일하게 처리해 원문을 반환한다. 명시 포트가 없으면 포트를 생략하고 기본 포트를 붙이지 않는다는 점을 Javadoc에 적는다.
  - `isSameServer`는 같은 `IllegalArgumentException`에서 `false`를 반환한다. 포트 비교는 기존 `getEffectivePort` 의미(명시 포트 또는 프로토콜 기본 포트)를 유지한다.
  - 쿼리 재조립(`extractQueryString`/`rebuildUrl`/`toQueryString`)은 동작을 바꾸지 않고, 기존 쿼리 폐기 후 재작성·프래그먼트 보존·null 키 생략·null 값은 key만 출력한다는 사실을 Javadoc에 적는다. 퍼센트·중복 키 정책은 다루지 않는다.
- `docs/manual/architecture.md`
  - Stage 1에서 만든 절에 URL 소절을 추가한다. form/컴포넌트/전체 경로 인코딩의 구분, `getServerUrl` 포트 표기, 잘못된 URI 폴백, 쿼리 재조립 규칙을 적는다. 퍼센트·중복 키는 수용 기준으로 쓰지 않는다.
- `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/UrlUtilTest.java` (신규)

### 테스트 명세 — `UrlUtilTest`

| 케이스 | 입력 | 기대 |
|---|---|---|
| form encode | `"a b"` | `"a+b"` |
| component encode | `encodeURIComponent("a b!*'()~")` | `"a%20b!*'()~"` |
| form decode | `"a+b"`, `"a%20b"` | `"a b"`, `"a b"` |
| null/empty encode | `encode(null)`, `encode("")` | `null`, `""` |
| null decode | `decode(null)` | `null` |
| server URL path | `"http://example.com/path?x=1#f"` | `"http://example.com"` |
| server URL port | `"http://example.com:8080/path"` | `"http://example.com:8080"` |
| server URL default port omitted | `"https://example.com:443/path"` | `"https://example.com:443"`(명시 포트 유지) |
| server URL no explicit port | `"https://example.com/path"` | `"https://example.com"` |
| relative URI | `"/relative/path"` | `"/relative/path"`(원문 반환) |
| malformed URI | `"http://exa mple.com"` | 원문 그대로 |
| null/empty server URL | `null`, `""` | `null`, `""` |
| same server effective port | `"http://a.com/x"`, `"http://a.com:80/y"` | `true` |
| different server | `"http://a.com"`, `"https://a.com"` | `false` |
| invalid same server | `"/relative"`, `"http://a.com"` | `false` |
| null/empty same server | `null` 포함 | `false` |
| query rebuild + fragment | `getUrl("http://h/p?x=1#f", Map.of("y","2"))` | `"http://h/p?x=1&y=2#f"` |
| null value query | `toQueryString(Map.of("k", null))` 불가 시 `LinkedHashMap` | `"k"` |
| null key skipped | null 키가 있는 map | 키 생략 |

- `Map.of`는 null 값을 허용하지 않으므로 null 값·null 키 케이스는 `LinkedHashMap`으로 작성한다.
- 중복 키 오버로드 차이, 잘못된 퍼센트 예외/반환은 테스트하지 않는다(범위 밖).
- 테스트는 `@TempDir`·파일·네트워크를 사용하지 않는다. 순수 문자열·URI 변환만 검증한다.

### 검증 명령

```bash
# 1) 신규 테스트
./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon \
  --tests 'com.nowone.cm.util.UrlUtilTest'

# 2) 회귀: 모듈 전체 테스트
./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon
```

- Stage 2 통과: 두 명령 종료 코드 0, 신규 실패 0, Stage 1 기준선 대비 실패 증가 0.
- Stage 2에서도 실패를 유도하는 red 실행을 하지 않는다. `getServerUrl`/`isSameServer`의 기존 예외는 수행계획서 §7의 읽기 전용 `jshell` 기록으로 입증한다.

## 3. Stage 3 — 통합 검증·Graphify·보고

### 변경·산출물

- `aiworks/working/2026_12/task_m100_144_stage1.md`, `task_m100_144_stage2.md`, `task_m100_144_stage3.md`
- `aiworks/report/2026_12/task_m100_144_report.md` (초안)
- `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md` — Graphify 갱신 산출물. `graph.html`과 로컬 캐시·메타데이터·잠금 파일은 만들거나 커밋하지 않는다.
- 소스 변경은 없다.

### 검증 명령

```bash
# 1) 모듈 통합 빌드(spotlessCheck 포함, spotlessApply 아님)
./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon

# 2) 정적 검사
git diff --check
git status --porcelain
git diff --name-only

# 3) Graphify: 그래프가 없으면 부트스트랩, HTML 미생성
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
test ! -e graphify-out/graph.html
```

- 빌드 종료 코드 0, 신규 실패 0, 기준선 초과 실패 0을 확인한다. `build`는 테스트와 `spotlessCheck`를 포함한다.
- `git diff --name-only` 결과를 수행계획서 §5 허용 목록과 1:1로 대조한다. 목록 밖 파일이 있으면 커밋하지 않고 `hold: BLOCKED`로 중단한다.
- Graphify: 현재 Worktree에 `graphify-out/graph.json`이 없어 `graphify query`는 사용할 수 없다. Stage 3의 `graphify update .`가 그래프를 새로 만들 수 있다. 도구 실행이 실패하면 오류·종료 코드를 Stage 3 보고서에 `NOT_RUN`/실패로 기록하고, 호출자·범위 확인은 `grep`·원문 대조로 대체한다. Graphify 실패만으로 코드 검증을 통과 처리하지 않는다.
- Stage 보고서에는 Stage별 커밋 해시, 실행 명령·종료 코드, JUnit XML 합계, 기준선 대비 증감, 허용 범위 대조, 미실행 항목을 적는다.
- 최종 보고서에는 사전 일괄 승인 Stage와 직접 승인 항목을 구분하고, deferred/out-of-scope 항목, 외부 publish 소비자 미검증, Graphify 상태를 남긴다.

## 4. 기준선·예산·롤백

| 항목 | 값 |
|---|---|
| 기준선 | Stage 1 소스 수정 전 `:now-cm:now-cm-cmm:test` 1회. 종료 코드, JUnit XML tests/failures/errors/skipped 합계, 잔존 실패 목록 |
| 예산 | 120분, 변경 파일 30개 이하, 커밋 6개 이하(Stage 1~3 각 1개 + 보고 보정 여유) |
| 롤백 단위 | Stage 커밋 1개 |
| 롤백 방법 | 실패·범위 이탈 시 `git revert <stage-commit>`으로 되돌리거나 Stage 이전 커밋 위에 복구 커밋을 만든다. `reset --hard`·`clean`·force-push 금지 |
| 금지 | 운영 DDL, Issue 조작, push/merge, `spotlessApply`, 전체 저장소 빌드, `:now-cm:now-cm-gen:test`, 생성 코드 변경, 허용 목록 밖 호출자 수정 |

## 5. 추적성 — 승인된 §5와 F-08

| 승인 범위(수행계획 §5) | Stage | 변경/검증 |
|---|---|---|
| `now-cm/now-cm-cmm/.../CamelSnakeUtil.java` | 1 | null/빈/후행/연속 구분자, Javadoc |
| `now-cm/now-cm-cmm/.../UrlUtil.java` | 2 | 잘못된 URI 폴백, 인코딩·포트·쿼리 Javadoc |
| `.../CamelSnakeUtilTest.java`(신규) | 1 | 문자열 계약 회귀 |
| `.../UrlUtilTest.java`(신규) | 2 | URL 계약 회귀 |
| `docs/manual/architecture.md` | 1·2 | 문자열·URL 계약 절 |
| `aiworks/todos/2026_12/todo_20261202.md` | 전 단계 | 진행 기록 |
| `aiworks/plans/2026_12/task_m100_144.md` | - | 승인된 수행계획, 수정하지 않음 |
| `aiworks/plans/2026_12/task_m100_144_impl.md` | - | 이 문서 |
| `aiworks/working/2026_12/task_m100_144_stage{1,2,3}.md` | 1·2·3 | 단계 보고 |
| `aiworks/report/2026_12/task_m100_144_report.md` | 3 | 최종 보고 초안 |
| `.scratch/workflow/state/task_github_144.md` | 전 단계 | 상태·승인·검증 기록 |
| `graphify-out/graph.json`, `GRAPH_REPORT.md` | 3 | Graphify 갱신 산출물 |

- F-08 대응: 빈 입력·후행 구분자(Stage 1), 비정상 URI(Stage 2), 경로/폼 인코딩 의미 문서화(Stage 2). 퍼센트·중복 키·약어 그룹핑은 대응표에 넣지 않는다(범위 밖).
- 대상 모듈 밖 호출자(`now-cm-gen`, `now-cm-data`, `now-cm-sns`, `now-inter`)는 수정하지 않는다.

## 6. 중단 기준

다음 중 하나라도 발생하면 판단 없이 `hold: BLOCKED`로 중단하고 미완료 Stage를 커밋하지 않는다.

- 기준선 또는 Stage 검증의 종료 코드가 0이 아니거나 신규/기준선 초과 실패가 발생
- 허용 목록 밖 파일·모듈·공개 API 변경이 필요해짐
- 승인된 기본안 밖의 설계 결정이 필요해짐(퍼센트·중복 키·약어 그룹핑 포함)
- 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경·예상 밖 diff와 충돌
- destructive 조작 또는 push/merge/Issue/DDL 등 외부 시스템 연동이 필요해짐

중단 시 마지막 성공 Stage 커밋과 보고서까지만 남기고, 사유·필요한 결정을 상태 파일과 Stage 보고서에 기록한다. 대안을 임의로 적용하지 않는다.

## 7. 미확정·주의

- **기준선 미측정**: 현재 테스트 건수·잔존 실패·소요 시간은 실행 전이라 확정하지 않았다. Stage 1에서 측정해 기록한다.
- **Graphify 부트스트랩**: `graphify` 실행 파일은 확인했으나 Worktree에 `graph.json`이 없어 `update .`가 새로 만들 수 있다. 성공·실패 모두 Stage 3에 기록하고, 실패 시 grep 대체 사실을 남긴다.
- **외부 소비자**: 저장소 밖 publish 소비자의 사용은 확인하지 못했다. "없음"으로 단정하지 않고 최종 보고서의 미검증 항목으로 남긴다.
- **동작 변경 범위**: `toCamel("__")`는 현재 `"_"`지만 승인된 기본안에 따라 `""`가 된다. `toSnake`는 동작을 바꾸지 않는다. `getServerUrl`/`isSameServer`는 기존 예외 입력에서만 폴백이 추가된다.
- **승인 범위**: 이 문서는 구현계획 초안이며, 별도 승인 전에는 소스 수정·테스트 실행·커밋을 하지 않는다. 최종 보고·통합·Issue 종료는 별도 승인이다.

## 8. 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. Batch Stage 1~3 사전 일괄 승인은 수행계획서 v1에 대해 이미 받았으며, 이 구현계획서 승인은 그 범위 안의 실행 승인이다. 최종 결과보고서·통합(merge·push)·Issue 종료는 각각 별도 승인이다.
