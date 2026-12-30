# Stage 3 완료보고서 — 격리 H2 계약 검증, 매뉴얼, 최종 회귀

- **GitHub Issue / 마일스톤:** NowOne/now-msa #169 (상위 #165, JPA-04·JPA-05), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task169` / Stage 2 커밋 `d1a10be89`
- **단계:** Stage 3 (전체 3단계 중 3) / `BUG_FIX`, `TEST`
- **승인 근거:** 작업지시자 `Batch 모드로 승인`(2026-12-04)과 `승인`(2026-12-04, Stage 2 결과 및 Stage 3 진행).
- **상태:** **검증 완료, 파일 예산 승인 대기(BLOCKED).** Graphify 로컬 산출물이 `max_files: 30`을 초과해 #169 파일 예산 예외가 필요하다. 커밋하지 않았다.

## 1. 구현 내용

### 1.1 빈 집합 상수 술어의 조인 분리

- Stage 2에서 빈 `IN`=거짓, 빈 `NOT_IN`=참으로 정책을 통일했지만, 빈 집합도 "평가되는 조건"으로 조인 계획에 포함되면 INNER JOIN이 만들어져 참인 빈 `NOT_IN`이 연관 없는 행을 탈락시킨다. 이는 승인된 빈 집합 의미를 깨뜨린다.
- `JpaCriteriaSupport.isPathIndependentPredicate(SearchColumn)`를 추가해, 빈 집합(빈 Java `List`, `null`만 있는 `List`, JSON `"[]"`)을 **경로 값을 참조하지 않는 상수 술어**로 판정했다. 조인 경로 계획과 `getSpecification`이 이 판정을 함께 사용해 해당 조건은 JOIN·경로 해석 없이 거짓/참으로만 평가한다.
- 결과: 빈 `IN`은 조인 없이 0행, 빈 `NOT_IN`은 조인 없이 전체 행(항등원). 목록·COUNT 경로가 같은 Specification을 공유하므로 두 경로의 결과가 동일하다.

### 1.2 매뉴얼

`docs/manual/persistence-jpa-guide.md`에 승인 범위대로 두 곳만 추가했다.

- `## 8.5 빈 집합 조건 (IN / NOT_IN)`: 빈 `IN`=거짓, 빈 `NOT_IN`=참, AND/OR 의미 표, `null` 제거·조건 생략과의 구분, 조인 미생성.
- `연관 검색` 절의 `### 생략 인식 조인 계획`: 평가되는 조건에만 조인, 생략·상수 술어는 조인 없음, fetch·정렬 경로 불변.

## 2. 검증 결과

### 2.1 dry-run (실행 전)

네 명령 모두 exit 0 (`test`, `test --tests …JpaCriteriaSupportTest`, `test --tests …JpaNestedJoinContractTest`, `spotlessJavaCheck`).

### 2.2 최종 회귀 (Spotless 선행, `--rerun-tasks`)

| 항목 | 결과 |
| --- | --- |
| `spotlessJavaCheck` | exit **0** (CLI·`spotlessApply` 미사용) |
| `test --rerun-tasks` | exit **0**, **86 / 0 failures / 0 errors / 0 skipped** |

| JUnit ID | Stage 1 기준선 | Stage 3 |
| --- | --- | --- |
| `...AbstractJPAAdapterAddAllTest` | 7 | 7 |
| `...AbstractJPAAdapterAddAllTest$TransactionTests` | 3 | 3 |
| `...JpaPageOffsetContractTest` | 5 | 5 |
| `...JpaPageOffsetContractTest$SqlTests` | 2 | 2 |
| `...OffsetLimitPageableTest` | 4 | 4 |
| `...JpaCriteriaSupportTest` | 36 | 58 |
| `...JpaNestedJoinContractTest` | – | 7 |
| **합계 대비** | **57 / 0 / 0 / 0** | **86 / 0 / 0 / 0** |

`JpaNestedJoinContractTest` 7건: `blankKeywordNestedFilterKeepsRowsWithoutAssociation`, `emptyJavaListNestedFilterNarrowsToZeroRows`, `emptyNotInNestedFilterKeepsRowsWithoutAssociation`, `jsonEmptyArrayInNestedFilterNarrowsToZeroRowsWithoutJoin`, `orCompositionDoesNotDropRowsForOmittedNestedFilter`, `effectiveNestedFilterStillJoinsAndFilters`, `listAndCountAgreeForOmittedAndEffectiveNestedFilters`.

### 2.3 SQL 계측 증거 (`StatementInspector`)

측정 전 `sqlCapture.reset()`으로 DDL·픽스처 INSERT·이전 호출 SQL을 제외했다. 각 측정 호출의 수집 SQL은 다음과 같다.

| 시나리오 | 수집 SQL(요약) | 행/COUNT |
| --- | --- | --- |
| 빈 키워드 중첩 필터 | `select … from nested_join_test_row nr1_0 where 1=1 order by id` — JOIN 없음 | 3행 |
| OR 결합(생략 조건 포함) | `… where nr1_0.id=? order by id` — JOIN 없음 | 1행 |
| 빈 `IN` (Java List) | `… where 1<>1` — JOIN 없음 | 0행 / COUNT 0 |
| 빈 `IN` (JSON `"[]"`) | `… where 1<>1` — JOIN 없음 | 0행 / COUNT 0 |
| 빈 `NOT_IN` (Java List·JSON) | `… where 1=1` — JOIN 없음 | 3행 / COUNT 3 |
| 실제 평가 필터(`assoc.assocName='matched'`) | `… join nested_join_test_assoc a1_0 on a1_0.id=nr1_0.assoc_id where a1_0.assocName=?` | 1행 / COUNT 1 |

COUNT 경로도 같은 형태(`select count(nr1_0.id) …`)로 목록과 동일한 조인 유무를 보였다. 계측용 임시 출력은 측정 후 제거했고 최종 소스에 남기지 않았다.

### 2.4 Graphify

- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` → exit 0 (39초), 39,922 nodes / 94,650 edges / 2,090 communities. HTML 0건.
- 산출물: `graphify-out/` 최상위 8개 파일 + `cache/ast/` 2,909개 = **2,917개 파일(151MB)**, 모두 `.gitignore:53`으로 무시됨.

## 3. 파일 예산 계정 및 차단 사유

| 구분 | 파일 수 |
| --- | --- |
| 추적 변경(manual 1, main 2, test 2) | 5 |
| Stage 3 보고서 | 1 |
| 최종 결과보고서 | 1 |
| 오늘 할 일 | 1 |
| **추적 합계** | **8** |
| Graphify 무시 산출물 | **2,917** |
| **합계** | **2,925** |

`max_files: 30`을 크게 초과한다. #167/#168처럼 무시 로컬 Graphify 산출물에 대한 **파일 예산 예외가 필요**하다. 이 예외는 아직 승인되지 않았으므로 Stage 3을 완료로 처리하지 않고 커밋도 하지 않았다.

## 4. 다음 단계 진입 조건

1. **요청 승인:** `graphify-out/` Git 무시 로컬 산출물(2,917개)에 대한 #169 파일 예산 예외.
2. 승인 후 Stage 3 변경·보고서를 커밋하고, 이어 최종 결과보고서·오늘 할 일을 별도 커밋한다.
3. 최종 결과 승인 후에만 통합·push·Issue 종료를 별도 승인 범위에서 진행한다.
