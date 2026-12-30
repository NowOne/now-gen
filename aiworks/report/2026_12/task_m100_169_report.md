# 최종 결과보고서 — JPA 중첩 조인 누락 및 빈 집합 조건 계약 정규화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #169 (상위 #165, JPA-04·JPA-05), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task169` / `e2ca5b86a`
- **분류:** MEDIUM / Full, `BUG_FIX`, `TEST`
- **완료일:** 2026-12-04
- **상태:** 최종 승인 대기. 통합·push·Issue 종료는 미수행.

## 1. 승인 이력

| 승인 | 근거 | 범위 |
| --- | --- | --- |
| 작업·수행계획 초안 | `승인` (2026-12-04) | Worktree, 계획 초안 |
| 수행계획서 v1 + Batch Stage 1~3 | `Batch 모드로 승인` (2026-12-04) | §2 세 방향, §5 허용 목록 |
| 구현계획서 v1·소스 수정 | `승인` (2026-12-04) | 구현·소스 범위 |
| `allowFetchJoin` 재정의 제외·§1-2 보정 | `승인` (2026-12-04) | 오버라이드 확인 범위 축소 |
| 구현계획서 헤더 정정 및 Stage 2 진행 | `승인` (2026-12-04) | 헤더 상태 줄 |
| Stage 3 진행 | `승인` (2026-12-04) | Stage 3 |
| Graphify 무시 산출물 파일 예산 예외 | `승인` (2026-12-04) | `graphify-out/` 2,917개에만 한정, HTML·커밋 금지 유지 |

## 2. 결함과 수정

### 2.1 JPA-04 — 평가되지 않는 조건의 중첩 INNER JOIN

- 원인: `extractPredicateJoinPaths`가 컬럼명만 보고 조인 경로를 계획했고, `getSpecification`이 `buildPredicate`보다 먼저 `resolvePath`를 호출해 생략될 조건에도 INNER JOIN을 만들었다.
- 수정: `JpaCriteriaSupport.isPredicateOmitted`를 조인 계획·조건 생성·`getSpecification`이 공유. 생략 조건은 경로 해석 자체를 하지 않아 `resolvePath` 보완 조인이 발생하지 않는다.
- 결과: 키워드가 빈 중첩 필터와 OR 결합에서 연관이 없는 행이 보존된다. 실제 평가되는 필터는 기존처럼 INNER JOIN을 사용한다.

### 2.2 JPA-05 — 빈 집합 조건의 표현별 불일치

- 원인: Java 빈 `List`는 조건 생략(전체 행)이었고 JSON `"[]"`는 거짓/참으로 갈렸으며, Java `List` 요소는 타입 파서를 우회했다.
- 수정: 빈 `IN`=거짓, 빈 `NOT_IN`=참을 두 표현에 동일 적용. Java `List` 요소를 JSON과 같은 경로 타입 파서로 정규화하고, 불량 타입은 동일하게 거부하며 `null`은 제거 후 빈 집합 정책을 적용한다.
- 추가 정합화: 빈 집합은 경로 값을 참조하지 않는 상수 술어이므로(`isPathIndependentPredicate`) 조인을 만들지 않는다. 이로써 참인 빈 `NOT_IN`이 INNER JOIN 때문에 연관 없는 행을 잃지 않고, 목록·COUNT가 동일하게 동작한다.

### 2.3 동작 계약 변화 (공개 API 시그니처 불변)

- Java 빈 `List`의 `IN`: 전체 행 → **0행**. 빈 `NOT_IN`: 조건 생략 → **참(전체 행, AND 항등원/OR 참)**.
- 생략되는 중첩 필터(빈 키워드)에서 조인이 사라져 연관 없는 행이 결과에 포함된다.
- `SearchParam`/`PageResult`/DTO 구조, `public`/`protected` 메서드 시그니처는 변경하지 않았다.

## 3. 변경 파일 (누적, 추적 기준 9개)

| 구분 | 파일 |
| --- | --- |
| main | `JpaCriteriaSupport.java`, `AbstractJPAAdapter.java` |
| test | `JpaCriteriaSupportTest.java`, `JpaNestedJoinContractTest.java`(신규) |
| manual | `docs/manual/persistence-jpa-guide.md` (§8.5, 생략 인식 조인 규칙) |
| 계획·보고 | 수행계획서 v1, 구현계획서 v1(§1-2 보정·헤더·예산 예외), Stage 1~3 보고서, 본 보고서 |
| 할 일 | `aiworks/todos/2026_12/todo_20261204.md` |
| 무시 | `.scratch/workflow/state/task_github_169.md`, `graphify-out/` |

## 4. 검증

### 4.1 단계별 결과

| 단계 | 커밋 | Spotless | JUnit |
| --- | --- | --- | --- |
| 기준선(편집 전) | – | – | 57 / 0 / 0 / 0 |
| Stage 1 | `02fc984ad` | 0 | 72 / 0 / 0 / 0 |
| Stage 2 | `d1a10be89` | 0 | 81 / 0 / 0 / 0 |
| Stage 3 | `2ac484885` | 0 | **86 / 0 / 0 / 0** |

Stage 3 구성: `AbstractJPAAdapterAddAllTest` 7, `…$TransactionTests` 3, `JpaPageOffsetContractTest` 5, `…$SqlTests` 2, `OffsetLimitPageableTest` 4, `JpaCriteriaSupportTest` 58, `JpaNestedJoinContractTest` 7.

### 4.2 SQL 계측 (H2, nullable `@ManyToOne`, `StatementInspector`)

| 시나리오 | SQL | 행/COUNT |
| --- | --- | --- |
| 빈 키워드 중첩 | `where 1=1`, JOIN 없음 | 3 |
| OR 결합 | `where nr1_0.id=?`, JOIN 없음 | 1 |
| 빈 `IN` (List·JSON) | `where 1<>1`, JOIN 없음 | 0 / 0 |
| 빈 `NOT_IN` (List·JSON) | `where 1=1`, JOIN 없음 | 3 / 3 |
| 유효 필터 | `join nested_join_test_assoc … where a1_0.assocName=?` | 1 / 1 |

픽스처 DDL·INSERT는 측정 전 `reset`으로 제외했고, 목록과 COUNT가 같은 조인 유무를 보였다.

### 4.3 파일 예산

- 추적 파일: **9개** (코드·매뉴얼 5, Stage 3 보고서 1, 최종 보고서 1, 할 일 1, 구현계획서 1) — 상한 30 이내.
- Graphify 무시 산출물: 2,917개(최상위 8 + cache 2,909, 151MB), HTML 0. 2026-12-04 승인된 예외로 예산 계산에서만 제외했고 커밋하지 않았다.

## 5. 위험·한계

- 현재 DBML FK는 모두 `not null`이므로 확인된 운영 데이터 유실은 없다. 이번 수정은 향후 nullable 연관·빈 요청·OR 결합에서의 잠재 결함을 제거한다.
- CMS `CmsContentTaxonJPAdapterRepository`의 `allowFetchJoin` 재정의는 fetch 허용만 결정하며 이번 변경의 영향을 받지 않는다. 승인대로 변경 집합 밖이다.
- `graphify` 실행 경고(SQL 파서 미설치 17건, 일부 build.gradle 구문 오류)는 이번 작업과 무관한 기존 환경 사항이다.
- `devel` 통합 시 JPA-04·JPA-05 관련 신규 테스트 충돌 여부는 통합 단계에서 확인해야 한다.

## 6. 남은 승인

1. **최종 결과 승인** (본 보고서).
2. 통합(merge) 승인 — 미수행.
3. push 승인 — 미수행.
4. Issue #169 종료 승인 — 미수행.

원격 조작, Issue 코멘트·종료, Graphify 산출물 커밋은 하지 않았다.
