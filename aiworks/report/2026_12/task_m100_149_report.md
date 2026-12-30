# #149 최종 결과보고서 (초안) — now-cm-action 디스패치 계약 특성화 테스트

- Issue: [GitHub #149](https://github.com/NowOne/now-msa/issues/149), 상위 [#137](https://github.com/NowOne/now-msa/issues/137), 마일스톤 `V1.0.0`(GitHub 번호 2, `m100`)
- Provider/Project: `github` / `NowOne/now-msa`
- 브랜치/Worktree: `local/task149` / `../wt/task149/now-msa`
- 기준 커밋: `cb6a0c630` → Stage 1 `185af46e5` → Stage 2 `0436f73b0` → Stage 3 (부모 커밋 대기)
- 상태: `STAGE_REVIEW_PENDING`(Stage 3), 최종 승인 전

## 1. 요약

`now-cm/now-cm-action`에 테스트 소스가 전혀 없던 상태(F-01)를 해소하기 위해, 등록·조회·실행·실패와 `CmDataMap` 조회 계약을 **현행 동작 그대로** 고정하는 JUnit 5 테스트 22건을 추가했다. 운영 소스·공개 API·런타임 동작·호출자는 변경하지 않았다.

| 항목 | 결과 |
|---|---|
| 누적 테스트 | **22건** (Registry 6 + Executor 8 + CmDataMap 8) |
| 최종 검증 | combined `test`+`spotlessCheck` exit 0(8.24s), `build` exit 0(6.67s) |
| XML | tests=22, failures=0, errors=0, skipped=0 |
| 역방향 대조 | 실제 실행 경로에서 `expected errorId=NULL_ERROR but was NOT_FOUND` 검출(0.002s), 올바른 기대 통과 |
| `src/main` 변경 | 없음(`git diff` 빈 출력) |
| Graphify | exit 0(39.98s), 39,482 노드/93,742 엣지/2,102 커뮤니티, HTML 미생성 |
| 공개 동작 변경 | 없음 |

## 2. 승인 이력

| 대상 | 승인 문장 | 시점 |
|---|---|---|
| 수행계획 v1 + Stage 1~3 Batch + 역방향 대체안 | `#149 수행계획서 v1, Stage 1~3 Batch 실행, 역방향 검증 대체안을 승인합니다.` | 2026-12-03 KST |
| 구현계획 v1 + 테스트 소스 수정·검증·단계 커밋 | `#149 구현계획서 v1과 Stage 1~3의 테스트 소스 수정·로컬 검증·단계 커밋을 승인합니다.` | 2026-12-03 KST |
| Stage 1 재개(`first()` 단언 교체) | `승인` | 2026-12-03 KST |
| Stage 1·2 완료 | Batch 자동 승인(사전 일괄 승인, 계획서 v1 §4) | 2026-12-03 KST |

- 리터럴 단언 flip은 수행하지 않았다. 승인된 대체안(실제 실행 경로 + 기대 코드 오답 + `assertThrows(AssertionError.class)`)을 사용했다.

## 3. 단계별 결과

### Stage 1 — 등록·조회·실행 계약 (커밋 `185af46e5`, 7개 경로)

- 신규: `AbstractActionRegistryTest`(3), `AbstractActionExecutorTest`(6), `support/CmExceptionAssert`(공통 오라클).
- 검증: `test`+`spotlessCheck` PASS, XML 9건 전부 0.
- **중단·재개 이력**: 1차 실행(2026-12-03 14:03:59–14:04:12 KST) exit 1, 13.05s — `AbstractActionRegistryTest.java:29`의 `ObjectArrayAssert<String>.first()` 미지원으로 `compileTestJava` 실패, tests/spotless 미도달. Batch 강제 중단 조건 1로 `hold: BLOCKED`, 미커밋. 작업지시자 `승인` 후 첫 배열 원소 단언을 JUnit `assertEquals`로 교체(첫 원소 검사 유지)하고 동일 명령 재실행 → exit 0, 24.37s, 9건 PASS. 이후 Batch 자동 승인.

### Stage 2 — 중복 등록·null 입력 (커밋 `0436f73b0`, 4개 경로)

- `AbstractActionRegistryTest` +31줄(3건), `AbstractActionExecutorTest` +25줄(1건): 무음 교체(마지막 등록 승리), `register(null, …)`·`register(name, null)`·`getAction(null)`의 NPE, 실패 등록 후 기존 매핑 보존.
- 검증: combined exit 0, 30.85s, XML 7+6=13 전부 0. `git diff --check` exit 0, `src/main` 무변경.

### Stage 3 — `CmDataMap`·역방향 대조·통합 (커밋 부모 대기)

- 신규 `CmDataMapTest` 8건: `getDataMap()` 불변성(UOE), `get(name, Class)`/`getString(name)` 타입 불일치(IAE), `getString(name, null)` CCE(F-02 현행), 비-null 기본값 반환, 값 부재, `get(name, (Integer) null)` 무-cast, 방어적 복사·null 생성.
- `AbstractActionExecutorTest` +17줄: 실제 `executor.execute("missing", null)`에 기대 `NULL_ERROR`를 주어 `AssertionError`(메시지 `expected errorId=NULL_ERROR but was NOT_FOUND`) 검출, 같은 경로에 `NOT_FOUND`를 주면 통과.
- 검증: combined exit 0 8.24s, build exit 0 6.67s, XML 8/8/6=22 전부 0, control 테스트 0.002s.

## 4. 최종 검증 증거

- combined: `./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck --offline --console=plain --no-daemon` → exit 0, 8.24s, 두 태스크 모두 실행.
- build: `./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon` → exit 0, 6.67s.
- JUnit XML: `CmDataMapTest` 8, `AbstractActionExecutorTest` 8, `AbstractActionRegistryTest` 6 → **22 / 0 / 0 / 0**.
- 범위: `git diff --stat -- now-cm/now-cm-action/src/main` 빈 출력, `git diff --check` exit 0, 문서 변경 전 변경 파일은 승인된 테스트 2개뿐.
- Graphify: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` exit 0, 39.98s. 39,482 노드/93,742 엣지/2,102 커뮤니티. `graph.json` 63,661,668B, `GRAPH_REPORT.md` 489,096B, `graph.html` 없음. 경고: SQL 파서 부재 17, 부분 추출 180, 심볼 없음 234.

## 5. 산출물

| 종류 | 경로 | 상태 |
|---|---|---|
| 수행계획 | `aiworks/plans/2026_12/task_m100_149.md` | 승인(v1) |
| 구현계획 | `aiworks/plans/2026_12/task_m100_149_impl.md` | 승인(v1) |
| Stage 1 보고 | `aiworks/working/2026_12/task_m100_149_stage1.md` | 작성, 커밋 `185af46e5` |
| Stage 2 보고 | `aiworks/working/2026_12/task_m100_149_stage2.md` | 작성, 커밋 `0436f73b0` |
| Stage 3 보고 | `aiworks/working/2026_12/task_m100_149_stage3.md` | 작성, 커밋 대기 |
| 최종 보고 | `aiworks/report/2026_12/task_m100_149_report.md` | 초안(이 문서) |
| 오늘 할 일 | `aiworks/todos/2026_12/todo_20261203.md` | 갱신 |
| 테스트 | `now-cm/now-cm-action/src/test/java/...` 4개 파일 | 22건 |
| Graphify | `graphify-out/graph.json`, `GRAPH_REPORT.md` | 로컬 산출물(무시 대상) |

## 6. 위험·미실행·한계

- 최종 승인·통합(`local/devel` → `devel` push)·Issue 종료는 아직 수행하지 않았다. 각각 별도 승인 대상이다.
- Stage 3 커밋은 부모 세션이 검증 후 생성한다.
- 테스트는 현행 동작 특성화이며 F-02·F-04 정책 변경을 승인하지 않는다.
- 소비 모듈 통합 테스트, Spring 컨텍스트·HTTP 디스패치 검증은 Issue 범위 밖으로 미실행.
- Graphify 경고는 그래프 품질 참고 사항이며 테스트 통과 근거가 아니다.

## 7. 승인 요청

이 최종 결과보고서 초안과 Stage 1~3 결과(테스트 22건 PASS, `spotlessCheck`·`build` exit 0, 역방향 대조 검증, Graphify 완료, `src/main` 무변경)를 승인해 주십시오. 승인 후에만 최종 보고 확정, 통합, Issue 종료를 진행한다.
