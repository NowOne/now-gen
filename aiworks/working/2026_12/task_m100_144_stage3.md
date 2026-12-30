# #144 Stage 3 완료보고서 — 통합 검증·Graphify·보고

- Issue: [GitHub #144](https://github.com/NowOne/now-msa/issues/144), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task144` / `../wt/task144/now-msa`
- Stage 1/2 커밋: `65e097b9b`, `9ead5803d`
- 상태: `STAGE_REVIEW_PENDING` · Stage 3/3 · Batch 모드 · 위험도 `HIGH`
- 승인: 수행계획 v1·Batch Stage 1~3, 구현계획 v1·소스/검증/커밋. Stage 3는 사전 일괄 승인(계획서 v1 §4 Stage 3)으로 진입했다.

## 1. 목표와 결과

Stage 3의 목표는 Stage 1·2 변경의 통합 빌드·정적 검사·허용 범위 대조·Graphify 갱신과 최종 보고서 준비다. 소스 변경은 없다.

| 수락 기준 | 결과 |
|---|---|
| 모듈 통합 빌드 | 달성. `:now-cm:now-cm-cmm:build` 종료 코드 0, 7.218초, `spotlessCheck` 통과 |
| 테스트 회귀 | 달성. Stage 2 XML 19개 스위트·110건·실패/오류/스킵 0 유지. Stage 3에서 테스트는 UP-TO-DATE |
| 정적 검사 | 달성. `git diff 6f4f8238a --check` 종료 코드 0 |
| 허용 범위 | 달성. 기준 커밋 이후 변경 10개 경로가 승인 §5 이내(보고서 추가 전) |
| Graphify 갱신 | 달성. 종료 코드 0, 35.261초, 39,094 노드·93,097 엣지·2,039 커뮤니티. HTML 미생성 |
| 보고 | 달성. Stage 3 보고서와 최종 결과보고서 초안 작성 |

## 2. 검증 결과

| 명령 | 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | 종료 코드 0, 7.218초, `spotlessCheck` PASS |
| 테스트 상태 | `UP-TO-DATE` — Stage 2 XML 재사용 |
| JUnit XML | 19개 스위트, `tests=110`, `failures=0`, `errors=0`, `skipped=0` |
| 기준선 | Stage 1 착수 전 92건 |
| `git diff 6f4f8238a --check` | 종료 코드 0 |
| 변경 경로 수(보고서 추가 전) | 10개 — 승인 §5 이내 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 종료 코드 0, 35.261초 |
| Graphify 산출물 | `graph.json` 63,100,644바이트, `GRAPH_REPORT.md` 480,357바이트, 비어 있지 않음 |
| `graphify-out/graph.html` | 없음 |

### Graphify 결과와 한계

- 노드 39,094 / 엣지 93,097 / 커뮤니티 2,039.
- SQL 파서가 없어 SQL 파일 17개는 그래프에서 제외됐다.
- 파일 구문 경고 180건이 보고됐다. 그래프 갱신 자체는 종료 코드 0이다.
- `graphify-out/`은 `.gitignore` 대상이다. 산출물은 Worktree에 생성됐지만 Git 추적·커밋 대상이 아니다.
- `graph.html`은 생성하지 않았다.

### 실행하지 않은 것

- `:now-cm:now-cm-gen:test` 및 생성기 실행
- 전체 저장소 빌드·전체 테스트
- `spotlessApply`
- 운영 DB·운영 파일·외부 OAuth 제공자 왕복

## 3. 범위·추적성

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

- Stage 3 보고서·최종 보고서·WSM은 이 검증 이후 추가되는 허용 산출물이다.
- 범위 밖 deferred 항목은 변경하지 않았다: `toSnake` 약어 그룹핑, 퍼센트 예외/반환 정책, `getUrl` 중복 키 의미, 전체 경로 인코더·경로 세그먼트 정책.
- 대상 모듈 밖 호출자(`now-cm-gen`, `now-cm-data`, `now-cm-sns`, `now-inter`)는 수정하지 않았다.

## 4. 미검증·위험

- **외부 publish 소비자 미검증**: 저장소 밖 `now-cm-cmm` 소비자의 `CamelSnakeUtil`·`UrlUtil` 사용은 확인하지 못했다. "영향 없음"으로 단정하지 않는다.
- **테스트 UP-TO-DATE**: Stage 3 빌드는 Stage 2에서 생성된 XML을 재사용했다. Stage 3에서 테스트를 재실행하지 않았으며, Stage 2 검증 결과(110건)를 그대로 인용한다.
- **Graphify 한계**: SQL 17개 제외, 구문 경고 180건. 그래프는 탐색 보조이며 최종 판단 근거로 사용하지 않았다.
- **Graphify 산출물 미추적**: `.gitignore`에 의해 `graphify-out/`은 커밋되지 않는다.
- **Stage 3 커밋 미생성**: 부모 검증·커밋 대기.

## 5. 다음 단계

1. 부모가 Stage 3 산출물·검증 증거를 확인하고 Stage 3 커밋을 생성한다.
2. 최종 결과보고서 승인을 요청한다.
3. 통합(`local/devel`·`devel`), `origin/devel` push, Issue 종료는 각각 별도 승인이다.
