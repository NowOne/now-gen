# #144 Stage 1 완료보고서 — 문자열 변환 계약과 기준선

- Issue: [GitHub #144](https://github.com/NowOne/now-msa/issues/144), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task144` / `../wt/task144/now-msa`, 기준 커밋 `6f4f8238a`
- 상태: `STAGE_REVIEW_PENDING` · Stage 1/3 · Batch 모드 · 위험도 `HIGH`
- 승인: 수행계획 v1·Batch Stage 1~3(`#144 수행계획서 v1과 Stage 1~3을 Batch 모드로 승인합니다.`), 구현계획 v1·소스/검증/커밋(`#144 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`)
- 선택 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`

## 1. 목표와 결과

Stage 1의 목표는 `CamelSnakeUtil`의 null/빈 입력·후행/연속 구분자 계약을 확정하고, 기준선과 회귀 테스트로 고정하는 것이다. 승인된 구현계획 §1 범위 안에서 완료했다.

| 수락 기준 | 결과 |
|---|---|
| `toCamel` 후행·단일 `_`의 `StringIndexOutOfBoundsException` 제거 | 달성. `"_"`·`"__"`·`"user_"`·`"user_id_"`가 예외 없이 빈 문자열/정상 값 반환 |
| `toCapital`/`toLower` 빈 문자열 예외 제거 | 달성. `null`과 `""`를 그대로 반환 |
| `toSnake` 동작 유지 | 달성. 후행·연속 `_`, 공백, 약어 분리 동작 무변경 |
| 계약 문서화 | 달성. `docs/manual/architecture.md`에 문자열 변환 계약 절 추가 |
| 회귀 테스트 | 달성. `CamelSnakeUtilTest` 8건 통과 |
| 기준선 대비 신규 실패 0 | 달성. 기준선 92건, 이후 모듈 100건, 실패/오류/스킵 0 |

## 2. 변경 파일

| 파일 | 변경 | 허용 §5 대조 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/CamelSnakeUtil.java` | 메서드 Javadoc 추가, `toCamel` 재구현, `toCapital`/`toLower` 빈 입력 가드 | 허용 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/CamelSnakeUtilTest.java` | 신규 8개 테스트 | 허용(신규) |
| `docs/manual/architecture.md` | 「문자열 변환·URL 유틸 계약」 중 문자열 소절 추가 | 허용 |

- `UrlUtil`, `UrlUtilTest`, URL 문서 소절은 Stage 2 범위이므로 변경하지 않았다.
- `now-cm-gen`·`now-cm-data`·`now-cm-sns`·`now-inter` 호출자, `build.gradle`, DBML, 의존성은 변경하지 않았다.
- 승인된 수행계획서·구현계획서는 수정하지 않았다.

## 3. 구현 내용

- `toCamel(String, boolean)`
  - `null`과 빈 문자열은 그대로 반환한다.
  - `_`를 만나면 다음 문자를 대문자로 바꾸는 방식으로 선행·후행·연속 구분자를 처리한다. 후행 구분자는 다음 문자가 없으므로 자연히 제거된다.
  - `capitalizeFirstLetter=true`는 구분자 처리 후 결과가 비어 있지 않을 때만 첫 글자를 대문자로 바꾼다. `"_"`·`"__"`에서 예외가 나지 않는다.
- `toCapital`/`toLower`
  - `null`과 빈 문자열을 그대로 반환하는 가드를 추가했다. 그 외에는 첫 글자만 변환하고 나머지를 보존한다.
- `toSnake`
  - 코드 동작은 바꾸지 않았다. 첫 문자 처리, 이후 원본 대문자 앞 `_`, 후행·연속 `_`/공백/약어 미정규화(`userID` → `user_i_d`)를 Javadoc으로 명시했다.
- 문서
  - 네 메서드의 null/빈 입력, `toSnake`의 비정규화, `toCamel`의 구분자 처리, `toCapital`/`toLower`의 첫 글자 변환을 표로 정리했다.

## 4. 테스트 명세와 결과

`CamelSnakeUtilTest`는 JUnit 5 + AssertJ로 8개 테스트를 작성했다.

| 테스트 | 확인 내용 |
|---|---|
| `toSnakePreservesNullAndEmptyInput` | `toSnake` null/빈, upper 모드 null/빈 |
| `toSnakeSplitsOriginalUppercaseLetters` | `userName`→`user_name`, upper, `userID`→`user_i_d`, `URLValue`→`u_r_l_value` |
| `toSnakePreservesExistingUnderscoresAndSpaces` | 후행·연속 `_`, 공백 보존 |
| `toCamelPreservesNullAndEmptyInput` | `toCamel` null/빈, capitalize 옵션 포함 |
| `toCamelRemovesTrailingAndSeparatorOnlyUnderscores` | `_`/`__`/`user_`/`user_id_`, capitalize 빈 결과 |
| `toCamelCapitalizesAfterUnderscores` | `user__name`→`userName`, `_user`→`User`, capitalize |
| `firstLetterConversionsPreserveNullAndEmptyInput` | `toCapital`/`toLower` null/빈 |
| `firstLetterConversionsPreserveTheRestOfTheString` | 첫 글자만 변환, 나머지 보존 |

실행 결과:

| 명령 | 시점 | 결과 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon` | 구현 전 기준선 | 종료 코드 0, **92건 통과** |
| `./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon --tests 'com.nowone.cm.util.CamelSnakeUtilTest'` | 구현 후 | 종료 코드 0, **8건 통과** |
| `./gradlew :now-cm:now-cm-cmm:test --offline --console=plain --no-daemon` | 구현 후 모듈 회귀 | 종료 코드 0, **100건 통과** |
| `git diff --check` | 검증 | 종료 코드 0 |

JUnit XML 확인:

- `now-cm/now-cm-cmm/build/test-results/test/TEST-*.xml` 18개 스위트
- 합계 `tests=100`, `failures=0`, `errors=0`, `skipped=0`
- `TEST-com.nowone.cm.util.CamelSnakeUtilTest.xml`: `tests=8`, `failures=0`, `errors=0`, `skipped=0`

## 5. 범위·품질 확인

- `git status` 기준 Stage 1 소스 변경은 `CamelSnakeUtil.java`(수정), `CamelSnakeUtilTest.java`(신규), `docs/manual/architecture.md`(수정)뿐이다. 모두 승인된 §5 허용 목록 이내다.
- `git diff --check` 종료 코드 0으로 공백 오류가 없다.
- 기존 `toSnake` 호출자(`FieldInfo`)와 `toCapital`/`toLower` 호출자(`now-cm-gen`)의 시그니처·동작 계약은 유지했다.
- 테스트는 파일·네트워크·운영 환경을 사용하지 않는다.

## 6. 미실행·위험

- **Stage 1 커밋 미생성**: 이 보고서 작성 시점에 커밋하지 않았다. 부모가 소스 diff·JUnit XML을 검토한 뒤 커밋한다.
- **Graphify 미실행**: Stage 3에서 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 수행한다. 현재 Worktree에 `graphify-out/graph.json`이 없다.
- **외부 publish 소비자 미검증**: 저장소 밖 `now-cm-cmm` 소비자의 `toCamel`·빈 입력 사용은 확인하지 못했다. "영향 없음"으로 단정하지 않는다.
- **URL 계약 미착수**: `UrlUtil`/`UrlUtilTest`와 URL 문서 소절은 Stage 2 범위다.
- **Stage 2 진입 조건**: Stage 1 커밋 생성 + Stage 1 검증 통과 + 허용 범위 이내 + 강제 중단 조건 없음. 커밋 전에는 Stage 2 소스를 수정하지 않는다.

## 7. 다음 단계

1. 부모가 Stage 1 소스 diff·허용 경로·JUnit XML을 검증하고 Stage 1 커밋을 생성한다.
2. 커밋 후 Batch 자동 진행 조건을 확인한다. 충족 시 Stage 2(URL 계약)로 진입하고, 불충족 시 `hold: BLOCKED`로 중단한다.
3. 최종 보고·통합(merge·push)·Issue 종료는 별도 승인이다.
