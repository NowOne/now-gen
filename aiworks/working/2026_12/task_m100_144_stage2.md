# #144 Stage 2 완료보고서 — URL 계약과 회귀 검증

- Issue: [GitHub #144](https://github.com/NowOne/now-msa/issues/144), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task144` / `../wt/task144/now-msa`, 직전 Stage 1 커밋 `65e097b9b`
- 상태: `STAGE_REVIEW_PENDING` · Stage 2/3 · Batch 모드 · 위험도 `HIGH`
- 승인: 수행계획 v1·Batch Stage 1~3, 구현계획 v1·소스/검증/커밋. Stage 2는 사전 일괄 승인(계획서 v1 §4 Stage 2)으로 진입했다.
- 선택 Skill: `hyper-waterfall`, `java-coding-standards`

## 1. 목표와 결과

Stage 2의 목표는 `UrlUtil`의 비정상 URI·경로/폼 인코딩 의미를 실제 소스와 사용처에 맞게 문서화하고, 승인된 동작만 최소 수정하며, 회귀 테스트로 고정하는 것이다.

| 수락 기준 | 결과 |
|---|---|
| `getServerUrl`/`isSameServer`의 비정상·상대 URI 예외 전파 제거 | 달성. `IllegalArgumentException`을 기존 `MalformedURLException` 폴백과 동일하게 처리 |
| form/컴포넌트 인코딩 의미 구분 | 달성. `encode`/`decode`는 폼, `encodeURIComponent`는 JS 스타일 컴포넌트로 Javadoc·문서에 명시 |
| `getServerUrl`의 명시 포트만 유지 | 달성. 명시 포트는 기본 포트와 같아도 유지, 생략 시 기본 포트를 덧붙이지 않음 |
| 쿼리 재조립 규칙 문서화 | 달성. 기존 쿼리 폐기 후 재조립, 프래그먼트 보존, null 키 생략, null 값은 키만 출력 |
| 회귀 테스트 | 달성. `UrlUtilTest` 10건, 모듈 110건 통과 |
| 기준선 대비 신규 실패 0 | 달성. Stage 2 기준선(Stage 1 이후) 100건 → Stage 2 모듈 110건, 실패/오류/스킵 0 |

## 2. 변경 파일

| 파일 | 변경 | 허용 §5 대조 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/UrlUtil.java` | Javadoc 보강, `getServerUrl`/`isSameServer`의 `IllegalArgumentException` 폴백 | 허용 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/UrlUtilTest.java` | 신규 10개 테스트 | 허용(신규) |
| `docs/manual/architecture.md` | 「URL 변환(`UrlUtil`)」 소절 추가 | 허용 |
| `aiworks/todos/2026_12/todo_20261202.md` | Stage 1 커밋·Stage 2 진행 기록 | 허용(승인된 disjoint write, scope drift 아님) |

- `encode`/`decode`/`encodeURIComponent`의 인코딩 방식은 바꾸지 않았다.
- 퍼센트 예외/반환 정책, `getUrl` 오버로드 중복 키 의미, 전체 경로 인코더는 범위 밖이므로 변경하지 않았다.
- `now-cm-gen`·`now-cm-data`·`now-cm-sns`·`now-inter` 호출자, `build.gradle`, DBML, 의존성은 변경하지 않았다.
- `aiworks/report/2026_12/task_m100_144_report.md` HOLD 초안은 수정하지 않았다.

## 3. 구현 내용

- **`encodeURIComponent`**
  - Javadoc을 JavaScript `encodeURIComponent` 스타일로 정정했다. 공백은 `%20`, `!'()*~`는 미인코딩이며 전체 경로 인코더가 아니다.
- **`encode`/`decode`**
  - UTF-8 form-urlencoded 의미(공백 `+`, `+` → 공백)를 Javadoc에 명시했다. 동작은 그대로다.
- **`getServerUrl`**
  - `URI.create`/`toURL`의 `IllegalArgumentException`을 `MalformedURLException`과 함께 처리해 원문을 반환한다.
  - 상대 URI, 문법 오류, null, 빈 문자열에서 예외 없이 원문을 반환한다.
  - 명시 포트가 있으면 `protocol://host:port`, 없으면 `protocol://host`를 반환한다.
- **`isSameServer`**
  - 같은 `IllegalArgumentException`에서 `false`를 반환한다.
  - 비교 자체는 기존 `getEffectivePort`(명시 포트 또는 프로토콜 기본 포트)를 유지한다.
- **쿼리 재조립**
  - `toQueryString`, `extractQueryString`, `rebuildUrl`의 계약을 Javadoc으로 명시했다. 동작 변경은 없다.
  - 기존 쿼리를 map으로 읽은 뒤 새 쿼리로 재작성하고 프래그먼트를 보존한다. null 키는 생략, null 값은 등호 없이 키만 출력한다.
- **문서**
  - `docs/manual/architecture.md`에 `UrlUtil`의 인코딩·서버 주소·동일 서버·쿼리 재조립 계약을 표로 추가했다.

## 4. 테스트 명세

`UrlUtilTest`는 JUnit 5 + AssertJ로 10개 테스트를 작성했다.

| 테스트 | 확인 내용 |
|---|---|
| `formEncodingUsesPlusForSpaces` | `encode("a b")="a+b"`, `decode("a+b")`, `decode("a%20b")` |
| `componentEncodingUsesPercent20AndPreservesPunctuation` | `encodeURIComponent("a b!*'()~")="a%20b!*'()~"` |
| `formEncodingPreservesNullAndEmptyValues` | `encode(null)`, `encode("")`, `decode(null)` |
| `getServerUrlDropsPathAndPreservesOnlyExplicitPorts` | 경로·쿼리·프래그먼트 제거, 8080/443 유지, 생략 포트 미추가 |
| `getServerUrlReturnsOriginalInputWhenItCannotExtractServer` | 상대 URI·공백 포함 URI·null·빈 문자열 원문 반환 |
| `isSameServerComparesEffectivePortsAndProtocols` | `http://a.com`과 `http://a.com:80` 동일, http/https 차이 |
| `isSameServerReturnsFalseForAnUnusableUrl` | 상대 URI·문법 오류·null·빈 문자열 false |
| `getUrlRebuildsTheQueryAndPreservesTheFragment` | `?x=1#f`에 `y=2` 추가 후 `?x=1&y=2#f` |
| `toQueryStringWritesOnlyTheKeyForANullValue` | null 값은 `key`만 출력 |
| `toQueryStringSkipsNullKeys` | null 키 생략, 정상 항목 유지 |

## 5. 검증 결과

| 명령 | 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon --tests 'com.nowone.cm.util.UrlUtilTest'` | 종료 코드 0, **10건 통과**, 8.045초 |
| `./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon` | 종료 코드 0, **110건 통과**, 6.787초 |
| JUnit XML | **19개 스위트**, `tests=110`, `failures=0`, `errors=0`, `skipped=0` |
| `TEST-com.nowone.cm.util.UrlUtilTest.xml` | `tests=10`, `failures=0`, `errors=0`, `skipped=0` |
| `git diff --check` | 종료 코드 0 |

- Stage 2 기준선(Stage 1 이후) 100건에서 `UrlUtilTest` 10건이 추가되어 110건이 됐다. 기존 100건의 실패/오류/스킵은 0으로 유지됐다.
- XML은 Stage 2 실행 후 새로 생성된 결과를 확인했다.

## 6. 범위·품질 확인

- Stage 2 소스 변경은 `UrlUtil.java`, 신규 `UrlUtilTest.java`, `docs/manual/architecture.md` URL 소절뿐이다.
- `aiworks/todos/2026_12/todo_20261202.md` 수정은 승인된 disjoint write이며 Stage 1 커밋·Stage 2 진행 기록이다. 소스 범위 이탈이 아니다.
- `git status`상 Stage 2 커밋은 아직 없다. 부모가 diff·XML을 검증한 뒤 커밋한다.
- HOLD 초안 `aiworks/report/2026_12/task_m100_144_report.md`는 untracked 상태로 보존했다.

## 7. 미실행·위험

- **Stage 2 커밋 미생성**: 부모 검증·커밋 대기.
- **Graphify 미실행**: Stage 3에서 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 수행한다.
- **외부 publish 소비자 미검증**: 저장소 밖 `UrlUtil` 사용은 확인하지 못했다.
- **범위 밖 유지**: 퍼센트 예외/반환 정책, 중복 키 오버로드 통일, 전체 경로 인코더·경로 세그먼트 정책은 변경하지 않았다.
- **Stage 3 진입 조건**: Stage 2 커밋 + 검증 통과 + 허용 범위 이내 + 강제 중단 조건 없음.

## 8. 다음 단계

1. 부모가 Stage 2 diff·허용 경로·JUnit XML을 검증하고 Stage 2 커밋을 생성한다.
2. 커밋 후 Batch 조건을 확인하고 Stage 3(통합 검증·Graphify·보고)로 진입한다.
3. 최종 보고·통합(merge·push)·Issue 종료는 별도 승인이다.
