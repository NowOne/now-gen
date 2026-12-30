# Stage 1 완료보고서 — 기준선 및 생략 인식 조인 계획

- **GitHub Issue / 마일스톤:** NowOne/now-msa #169 (상위 #165, JPA-04·JPA-05), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task169` / `e2ca5b86a`
- **단계:** Stage 1 (전체 3단계 중 1) / `BUG_FIX`, `TEST`
- **승인 근거:** 작업지시자 `Batch 모드로 승인`(2026-12-04, 수행계획서 v1 §2·§5 및 Stage 1~3)과 `승인`(2026-12-04, 구현 v1·소스 수정 범위), `승인`(2026-12-04, `allowFetchJoin` 재정의 변경 집합 제외 및 구현계획서 §1-2 보정).
- **상태:** Stage 1 완료. Stage 2 미착수(부모 조정 후).

## 1. 범위와 변경 요약

편집 전 확인에서 `allowFetchJoin` 재정의 1건을 발견했고, 작업지시자 승인으로 변경 집합 밖으로 확정한 뒤 Stage 1을 재개했다.

| 파일 | 변경 |
| --- | --- |
| `JpaCriteriaSupport.java` | 생략 판정 헬퍼 `isPredicateOmitted(SearchColumn)` 추가. `extractPredicateJoinPaths`가 이 판정으로 조인 경로를 계획하고, `buildPredicate`의 중복 키워드 판정을 헬퍼로 대체 |
| `AbstractJPAAdapter.java` | `getSpecification`이 `transformSearchColumn` 직후 같은 헬퍼로 생략 조건을 건너뛰어 `resolvePath` 보완 INNER 조인을 호출하지 않음. `resolvePath` 대체 코드는 그대로 유지 |
| `JpaCriteriaSupportTest.java` | 헬퍼·조인 경로 계획 단위 회귀 10건 추가(기존 기대값 변경 없음) |
| `JpaNestedJoinContractTest.java` | 신규. 격리 H2 + nullable `@ManyToOne` 픽스처로 계약 회귀 5건 |

불변 확인: 실제 평가되는 필터의 INNER 조인, fetch 경로(`buildFetchPlan`)·정렬 경로(`toSort`), `isOr`/`cb.and` 합성, `getCountSpecification` 위임, 모든 기존 `public`/`protected` 시그니처. Stage 2의 빈 집합 정책 변경(Java 빈 List의 `IN` 거짓 처리)은 **구현하지 않았다** — Java 빈 `List`는 여전히 조건 생략이며, JSON `"[]"`의 기존 집합 연산 동작도 그대로다.

## 2. 편집 전 호출 지점·오버라이드 확인

- 호출 지점 확인: `AbstractJPAAdapter.getJoinTypeMap:248–253`, `processJoinFetch:273–296`, `resolvePath:306–324`, `getSpecification:366–394`, `getCountSpecification:396–398`, `JpaCriteriaSupport.extractPredicateJoinPaths`, `buildPredicate`, `buildFetchPlan`, `ensureJoin`, `ensureFetch`를 확인했다.
- 하위 클래스 재정의 전수 확인: `extends AbstractJPAAdapter` 46개 클래스에서 여섯 메서드를 검색했다.
  - `allowFetchJoin`: **재정의 1건** — `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsContentTaxonJPAdapterRepository.java:73` (`return true;`). fetch 허용 여부만 결정하며 생략 인식 조인 계획이 바꾸는 대상이 아니다. fetch 경로 동작도 불변이라 변경 집합 밖으로 승인받았다.
  - `processJoinFetch`, `resolvePath`, `getJoinTypeMap`, `buildPredicate`, `extractPredicateJoinPaths`: 재정의 없음(정의·호출·주석·테스트 참조만).
- 보정 후 확인 범위는 실제 변경 메서드(`extractPredicateJoinPaths`, `buildPredicate`, `getSpecification`)이며, 구현계획서 §1-2에 2026-12-04 승인 근거와 함께 반영했다.

## 3. 검증 결과

### 3.1 dry-run (실행 전)

| 명령 | 종료 코드 |
| --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.support.JpaCriteriaSupportTest --dry-run` | 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaNestedJoinContractTest --dry-run` | 0 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0 |

작업 그래프에 자산 재생성·`GenTest`·관리자 서버·webui 작업이 없음을 확인했다. 최초 일괄 실행에서 셸 인자 분리 문제로 `--tests` 명령 2건이 exit 1을 반환했고, 개별 인용 실행으로 재확인해 모두 0임을 확인했다.

### 3.2 기준선 (편집 전 측정)

`./gradlew :now-cm:now-cm-data-jpa:test` → exit **0**, JUnit **57 / 0 failures / 0 errors / 0 skipped**

| JUnit ID | 건수 |
| --- | --- |
| `...AbstractJPAAdapterAddAllTest` | 7 |
| `...AbstractJPAAdapterAddAllTest$TransactionTests` | 3 |
| `...JpaPageOffsetContractTest` | 5 |
| `...JpaPageOffsetContractTest$SqlTests` | 2 |
| `...OffsetLimitPageableTest` | 4 |
| `...JpaCriteriaSupportTest` | 36 |

측정 전후 소스 변경이 없음을 `git status`로 확인한 뒤 이 기준선을 재사용했다.

### 3.3 Stage 1 최종 (편집 후, `--rerun-tasks`)

`./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` → exit **0** (테스트보다 먼저 실행, 포매터 CLI·`spotlessApply` 미사용)

`./gradlew :now-cm:now-cm-data-jpa:test --rerun-tasks` → exit **0**, JUnit **72 / 0 failures / 0 errors / 0 skipped**

| JUnit ID | 기준선 | Stage 1 |
| --- | --- | --- |
| `...AbstractJPAAdapterAddAllTest` | 7 | 7 |
| `...AbstractJPAAdapterAddAllTest$TransactionTests` | 3 | 3 |
| `...JpaPageOffsetContractTest` | 5 | 5 |
| `...JpaPageOffsetContractTest$SqlTests` | 2 | 2 |
| `...OffsetLimitPageableTest` | 4 | 4 |
| `...JpaCriteriaSupportTest` | 36 | 46 (+10) |
| `...JpaNestedJoinContractTest` (신규) | – | 5 |
| **합계** | **57 / 0 / 0 / 0** | **72 / 0 / 0 / 0** |

신규 통합 회귀 ID: `blankKeywordNestedFilterKeepsRowsWithoutAssociation`, `emptyJavaListNestedFilterKeepsRowsWithoutAssociation`, `orCompositionDoesNotDropRowsForOmittedNestedFilter`, `effectiveNestedFilterStillJoinsAndFilters`, `listAndCountAgreeForOmittedAndEffectiveNestedFilters`.

신규 단위 회귀: 조인 경로 생략 3건(빈 키워드·빈 Java List·JSON `"[]"` 유지), 평가 조건 경로 유지 1건, `isPredicateOmitted` 판정 6건.

### 3.4 회귀 검출력 확인의 한계 (정직 기록)

변경 전 소스로 신규 통합 테스트만 단독 실행하는 확인은 시도했으나, 테스트 컴파일 단위가 모듈 전체라 신규 단위 테스트의 `isPredicateOmitted` 참조 때문에 컴파일 단계에서 실패했다(코드 결함이 아닌 실험 설계 한계). 소스는 즉시 원복하고 체크섬 일치를 확인했으며, 최종 검증은 위 3.3 결과다. 회귀 검출력은 설계 근거로 판단한다: 기존 코드는 키워드가 빈 중첩 컬럼에도 `processJoinFetch`와 `resolvePath`에서 INNER 조인을 만들어 연관이 없는 1번 행을 탈락시킨다.

## 4. 위험·후속

- 매뉴얼(`docs/manual/persistence-jpa-guide.md`)의 빈 집합·생략 인식 조인 문구는 Stage 1에서 수정하지 않았다. Stage 2·3 범위다.
- CMS `allowFetchJoin` 재정의는 동작이 바뀌지 않지만, 향후 fetch 경로에 생략 판정을 적용하려는 변경이 생기면 별도 승인이 필요하다.
- Stage 2는 빈 집합 정책(빈 `IN` 거짓, 빈 `NOT_IN` 참, Java List/JSON 통일, 요소 타입 정규화)을 다루며, 이번 단계에서 해당 기대값은 바꾸지 않았다.

## 5. 다음 단계 진입 조건

- 요청 승인 항목: Stage 1 결과 승인 및 Stage 2 착수 승인(부모 조정).
- Stage 2는 승인 후 빈 집합 정책과 요소 타입 정규화만 구현하며, 이번 Stage 1 변경을 되돌리지 않는다.
- 통합·push·Issue 종료·Graphify는 여전히 미승인이다.
