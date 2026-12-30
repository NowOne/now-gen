# #149 Stage 3 완료보고서 — `CmDataMap` 계약·역방향 대조·통합 검증

- Issue: [GitHub #149](https://github.com/NowOne/now-msa/issues/149), 상위 #137, 마일스톤 `V1.0.0`(`m100`)
- 브랜치/Worktree: `local/task149` / `../wt/task149/now-msa`, 기준 커밋 `cb6a0c630`, Stage 1 `185af46e5`, Stage 2 `0436f73b0`
- 단계: Stage 3 / 3. 상태: `STAGE_REVIEW_PENDING`(hold `NONE`)
- 승인 근거: `#149 수행계획서 v1, Stage 1~3 Batch 실행, 역방향 검증 대체안을 승인합니다.`, `#149 구현계획서 v1과 Stage 1~3의 테스트 소스 수정·로컬 검증·단계 커밋을 승인합니다.`(2026-12-03 KST)

## 1. 목표와 결과

목표는 `CmDataMap` 조회 계약 8건과 승인된 역방향 대조 1건을 고정하고, 모듈 `build`와 Graphify 갱신까지 완료하는 것이다.

| 수락 기준 | 결과 |
|---|---|
| `CmDataMapTest` 8건 + 역방향 대조 1건 | 달성(누적 22건) |
| 승인된 combined `test`+`spotlessCheck` | **exit 0, 8.24s**, 둘 다 실행 |
| 모듈 `build`(`spotlessCheck` 포함) | **exit 0, 6.67s** |
| XML 합계 | **22**, failures/errors/skipped **0** |
| 역방향 대조(실제 실행 경로) | 달성. `expected errorId=NULL_ERROR but was NOT_FOUND` 검출, control 0.002s, 올바른 기대는 통과 |
| `src/main`·공개 API 무변경 | 달성. `src/main` diff 빈 출력 |
| Graphify bootstrap(HTML 미생성) | **exit 0, 39.98s**. 39,482 노드 / 93,742 엣지 / 2,102 커뮤니티 |
| Stage 커밋 | **미생성**(상위 지시: source/stage/commit 금지, 부모가 커밋) |

## 2. 변경 범위 (테스트 소스 2개)

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/CmDataMapTest.java` | 신규, 테스트 8건 |
| `now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionExecutorTest.java` | +17줄, 역방향 대조 1건 |

- 문서 변경 전 기준으로 변경은 위 2개 테스트 파일뿐이다. 운영 `src/main`, Gradle 설정, 소비 모듈, 공개 계약은 변경하지 않았다.
- `git diff --stat -- now-cm/now-cm-action/src/main` 빈 출력. `git diff --check` exit 0.

## 3. 테스트 명세와 결과 (누적 22건)

`CmDataMapTest` (8건):

| 테스트 | 단언 |
|---|---|
| `getDataMap_isUnmodifiable` | `getDataMap().put(...)` → `UnsupportedOperationException`(빈 맵 포함) |
| `get_name_class_typeMismatch_throwsIllegalArgumentException` | `get(name, Class)` 타입 불일치 → `IllegalArgumentException`(이름·기대·실제 포함) |
| `getString_typeMismatch_throwsIllegalArgumentException` | `getString(name)` 타입 불일치 → `IllegalArgumentException` |
| `getString_withNullDefault_typeMismatch_throwsClassCastException` | `getString(name, null)` → `ClassCastException`(F-02 현행 특성) |
| `getString_withNonNullDefault_typeMismatch_returnsDefault` | `getString(name, "dflt")` → `"dflt"` |
| `getString_absent_returnsNullOrDefault` | 값 부재 시 `null` / 기본값 |
| `get_nullDefault_returnsStoredValueWithoutCast` | `get(name, (Integer) null)` → 저장 값 그대로(CCE 없음) |
| `constructor_defensivelyCopiesAndHandlesNull` | 원본 맵 이후 변경 미반영, `null` 생성은 빈 불변 맵 |

`AbstractActionExecutorTest` 추가 1건:

| 테스트 | 단언 |
|---|---|
| `negativeControl_detectsWrongExpectedCodeOnRealExecutorPath` | 실제 `executor.execute("missing", null)`에 기대를 `NULL_ERROR`로 주면 `AssertionError` — 메시지 `expected errorId=NULL_ERROR but was NOT_FOUND`; 같은 경로에 `NOT_FOUND`를 주면 예외 없음 |

- 이는 리터럴 flip 대신 승인된 대체안이며, 부정 테스트와 **동일한 실제 실행 경로**를 사용한다. 합성 예외를 던지지 않는다.
- 기존 Stage 1·2 테스트의 이름·기대값은 수정하지 않았다.

## 4. 검증 결과

### 4.1 승인된 combined 명령

```bash
./gradlew :now-cm:now-cm-action:test :now-cm:now-cm-action:spotlessCheck \
  --offline --console=plain --no-daemon
```

- **exit 0, 8.24s**, `test`·`spotlessCheck` 둘 다 실행. `spotlessApply` 미실행.

### 4.2 모듈 통합 빌드

```bash
./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon
```

- **exit 0, 6.67s**. `test`·`spotlessCheck` 포함.

### 4.3 JUnit XML (읽기 전용 확인)

| 스위트 | tests | failures | errors | skipped | time(s) |
|---|---:|---:|---:|---:|---:|
| `CmDataMapTest` | 8 | 0 | 0 | 0 | 0.048 |
| `AbstractActionExecutorTest` | 8 | 0 | 0 | 0 | 0.010 |
| `AbstractActionRegistryTest` | 6 | 0 | 0 | 0 | 0.004 |
| **합계** | **22** | **0** | **0** | **0** | - |

- 역방향 대조 테스트 케이스 시간: **0.002s**(검출 즉시 통과).

### 4.4 Graphify (bootstrap)

```bash
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
```

- **exit 0, 39.98s**. 기존 그래프가 없어 신규 생성(#145 선례).
- 규모: **39,482 노드 / 93,742 엣지 / 2,102 커뮤니티**.
- 산출물: `graphify-out/graph.json` **63,661,668바이트**, `graphify-out/GRAPH_REPORT.md` **489,096바이트**, 둘 다 비어 있지 않음.
- `graphify-out/graph.html` **없음**(HTML 미생성 확인).
- 경고(비차단): SQL 파서 부재로 SQL 17건 제외, 부분 추출 180건, 심볼 없음 234건. 그래프 갱신 자체는 종료 코드 0.
- `graphify-out/`은 `.gitignore:53` 대상이라 커밋하지 않는다.

### 4.5 범위·공백

- `git diff --stat -- now-cm/now-cm-action/src/main` → 빈 출력.
- `git diff --check` → **exit 0**, 출력 없음.
- 문서 변경 전 기준 변경 파일은 승인된 테스트 2개뿐.

## 5. 위험·미실행·한계

- **Stage 3 커밋 미생성**: 상위 지시에 따라 소스·문서 커밋을 하지 않았다. 부모 세션이 검증 후 커밋한다.
- 최종 보고서 초안 작성 완료. 최종 승인·통합(`local/devel` → `devel` push)·Issue 종료는 별도 승인 대상이다.
- Graphify 경고(SQL 17·부분 180·심볼 없음 234)는 그래프 품질 참고 사항이며 이번 테스트 검증의 통과 근거가 아니다.
- 테스트는 현행 동작 특성화이며 F-02·F-04 정책 변경을 승인하지 않는다.

## 6. 다음 단계 진입 조건

1. 부모 세션의 Stage 3 변경 검증 및 Stage 3 커밋 생성.
2. Batch 자동 승인 조건(커밋·검증·범위) 충족 확인.
3. 최종 보고 승인 → 통합 → Issue 종료(각각 별도 승인).

## 7. 승인 요청

Stage 3 결과(누적 22건 PASS, combined·build exit 0, 역방향 대조 검출, Graphify bootstrap 완료, `src/main` 무변경, Stage 커밋 미생성)를 검토하고 Stage 3 승인 및 최종 보고 단계 진행을 승인해 주십시오.
