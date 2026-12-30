# #144 최종 결과보고서 초안 — 문자열 변환·URL 유틸리티 경계값 계약 정리 (F-08)

- Issue: [GitHub #144](https://github.com/NowOne/now-msa/issues/144), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task144` / `../wt/task144/now-msa`, 기준 커밋 `6f4f8238a`
- Stage 1/2 커밋: `65e097b9b`, `9ead5803d`
- 상태: `STAGE_REVIEW_PENDING` · Stage 3/3 · Batch 모드 · 위험도 `HIGH` · `final_report: PENDING`
- 이 문서는 **최종 승인 전 초안**이다. 최종 보고 승인·통합·Issue 종료는 별도다.

## 1. 결과 요약

`now-cm-cmm`의 F-08 문자열·URL 유틸리티 경계값 계약을 정리했다.

| 항목 | 결과 |
|---|---|
| 문자열 계약 | `toCamel` 후행/연속 구분자 예외 제거, `toCapital`/`toLower` 빈 입력 예외 제거, `toSnake` 동작 유지·문서화 |
| URL 계약 | `getServerUrl`/`isSameServer`의 비정상·상대 URI `IllegalArgumentException` 폴백, form/컴포넌트 인코딩·포트·쿼리 재조립 계약 문서화 |
| 회귀 테스트 | `CamelSnakeUtilTest` 8건, `UrlUtilTest` 10건 신규 |
| 모듈 테스트 | 기준선 92건 → Stage 1 100건 → Stage 2 110건, 실패/오류/스킵 0 |
| 통합 빌드 | `:now-cm:now-cm-cmm:build` 종료 코드 0, 7.218초, `spotlessCheck` PASS |
| 정적 검사 | `git diff 6f4f8238a --check` 종료 코드 0 |
| 허용 범위 | 기준 커밋 이후 10개 경로, 승인 §5 이내(보고서 추가 전) |
| Graphify | 종료 코드 0, 39,094 노드·93,097 엣지·2,039 커뮤니티, HTML 미생성 |

**판정: Stage 1~3 수락 기준 충족. 최종 승인 대기.**

## 2. HOLD·재개 이력 (보존)

Stage 1 커밋 직전 Batch가 한 차례 강제 중단됐고, 사용자 승인으로 재개됐다. 이력은 다음과 같다.

1. **Stage 1 구현·검증 완료**: 기준선 92건, 신규 8건, 모듈 100건 통과. `git diff --check` 0.
2. **HOLD BLOCKED**: 부모가 승인 허용 목록을 `git add`한 뒤 `git diff --cached --check`가 **종료 코드 2**로 실패했다.
   - 위치: `aiworks/plans/2026_12/task_m100_144.md:105,107,109`
   - 원인: Stage 1·2·3 제목 줄 끝의 Markdown hard break용 후행 공백 2칸.
   - 승인된 계획서 수정 금지 원칙에 따라 임의 수정·인덱스 조작·`--no-verify`를 하지 않고 중단했다.
   - Stage 1 커밋 없음, 스테이징 변경 보존.
3. **사용자 HOLD 해제**: 원문 `승인` — 문맥은 "105/107/109행의 후행 공백만 제거하고, 스테이징을 재검사한 뒤 Batch를 재개"하는 명시적 동의(2026-12-02T16:09:40+09:00).
4. **formatting-only 수정**: 계획서 105/107/109행의 후행 공백만 제거(`git diff --numstat` 3/3). 본문·front matter·의미 변경 없음.
5. **재검사·재개**: 계획서만 재스테이징, `git diff --cached --check` **exit 0**, `hold: NONE`.
6. **Stage 1 커밋**: `65e097b9b [#144] 문자열 변환 경계값 계약 정리`.
7. **Stage 2·3 정상 진행**: Stage 2 커밋 `9ead5803d`, Stage 3 통합 검증 완료.

HOLD는 실패가 아니라 승인된 계획서를 보호하기 위한 안전한 종료였으며, 재승인 후 정상 재개됐다.

## 3. 변경 파일과 커밋

| 커밋 | 내용 | 규모 |
|---|---|---|
| `65e097b9b` | Stage 1 문자열 계약·테스트·문서·계획/보고 | 7파일, +640/−18 |
| `9ead5803d` | Stage 2 URL 계약·테스트·문서 | 5파일, +271/−12 |
| Stage 3 | 보고서·WSM·TODO (커밋 대기) | 보고 산출물만 |

기준 커밋 `6f4f8238a` 이후 변경 10개 경로(보고서 추가 전):

| 경로 | Stage |
|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/CamelSnakeUtil.java` | 1 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/UrlUtil.java` | 2 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/CamelSnakeUtilTest.java` | 1 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/UrlUtilTest.java` | 2 |
| `docs/manual/architecture.md` | 1·2 |
| `aiworks/todos/2026_12/todo_20261202.md` | 전 단계 |
| `aiworks/plans/2026_12/task_m100_144.md` | 계획(포맷 수정) |
| `aiworks/plans/2026_12/task_m100_144_impl.md` | 계획 |
| `aiworks/working/2026_12/task_m100_144_stage1.md` | 1 |
| `aiworks/working/2026_12/task_m100_144_stage2.md` | 2 |

- Stage 3 보고서·이 최종 보고서·WSM은 위 검증 이후 추가되는 허용 산출물이다.
- `graphify-out/`은 `.gitignore` 대상이라 커밋되지 않는다.

## 4. 계약 변경 요약

### 문자열 — `CamelSnakeUtil`

- `toCamel`: null/빈 문자열 유지, 선행·후행 `_` 제거, 연속 `_`를 하나로 처리. `"_"`·`"__"` → `""`, `"user_"` → `"user"`, `"user__name"` → `"userName"`, `"_user"` → `"User"`.
- `toCapital`/`toLower`: null/빈 문자열을 그대로 반환하고, 그 외에는 첫 글자만 변환.
- `toSnake`: 동작 무변경. 후행·연속 `_`, 공백, 약어(`userID` → `user_i_d`)를 정규화하지 않음을 문서화.

### URL — `UrlUtil`

- `encode`/`decode`: UTF-8 form-urlencoded(공백 `+`, `+` → 공백) 유지.
- `encodeURIComponent`: JavaScript `encodeURIComponent` 스타일(공백 `%20`, `!'()*~` 미인코딩)로 문서화. 전체 경로 인코더가 아님.
- `getServerUrl`: 비정상·상대 URI에서 예외 대신 원문 반환. 명시 포트만 유지하고 생략 시 기본 포트를 붙이지 않음.
- `isSameServer`: 같은 경우 `false`. 유효 포트(명시 포트 또는 프로토콜 기본 포트)로 비교.
- 쿼리 재조립: 기존 쿼리 폐기 후 재작성, 프래그먼트 보존, null 키 생략, null 값은 키만 출력. 동작 무변경.

## 5. 검증

| 검증 | 결과 |
|---|---|
| Stage 1 기준선 | 92건, exit 0 |
| Stage 1 신규/모듈 | 8건 / 100건, exit 0 |
| Stage 2 신규/모듈 | 10건 / 110건, exit 0, 19 XML |
| Stage 3 `build` | exit 0, 7.218초, `spotlessCheck` PASS, 테스트 UP-TO-DATE |
| Stage 2 XML | `tests=110`, `failures=0`, `errors=0`, `skipped=0` |
| `git diff 6f4f8238a --check` | exit 0 |
| Graphify | exit 0, 35.261초, 39,094/93,097/2,039 |
| Graphify 산출물 | `graph.json` 63,100,644B, `GRAPH_REPORT.md` 480,357B, HTML 없음 |

### 실행하지 않은 것

- `:now-cm:now-cm-gen:test`, 생성기 실행
- 전체 저장소 빌드·전체 테스트
- `spotlessApply`
- 운영 DB·운영 파일·외부 OAuth 제공자 왕복

## 6. 범위와 deferred

- F-08 범위: 빈 입력·후행 구분자, 비정상 URI, 경로/폼 인코딩 의미 문서화.
- deferred/out-of-scope로 유지: `toSnake` 약어 그룹핑, 퍼센트 예외/반환 정책, `getUrl` 오버로드 중복 키 의미, 전체 경로 인코더·경로 세그먼트 정책.
- 호출자 모듈(`now-cm-gen`, `now-cm-data`, `now-cm-sns`, `now-inter`)은 수정하지 않았다.

## 7. 미검증·위험

- **외부 publish 소비자 미검증**: 저장소 밖 `now-cm-cmm` 소비자의 사용은 확인하지 못했다. "영향 없음"으로 단정하지 않는다.
- **테스트 UP-TO-DATE**: Stage 3 빌드는 Stage 2 XML을 재사용했다. Stage 3에서 테스트를 재실행하지 않았다.
- **Graphify 한계**: SQL 파서 부재로 SQL 17개 제외, 파일 구문 경고 180건. 그래프는 탐색 보조이며 최종 판단 근거가 아니다.
- **Graphify 미추적**: `.gitignore`에 의해 `graphify-out/`은 커밋되지 않는다.
- **Stage 3 커밋 미생성**: 부모 검증·커밋 대기.

## 8. 최종 판정과 승인 요청

Stage 1~3의 수락 기준을 충족했고, 신규 실패·기준선 초과 실패·허용 범위 이탈·미결 설계 결정은 확인되지 않았다. **PASS(초안)**로 기록한다.

다음 승인을 별도로 요청한다.

1. 이 최종 결과보고서 승인
2. Stage 3 커밋 후 `local/devel`·`devel` 통합 및 `origin/devel` push
3. GitHub #144 종료

통합·push·Issue 종료는 최종 보고 승인과 별개이며, Batch 모드에서도 자동 승인되지 않는다.
