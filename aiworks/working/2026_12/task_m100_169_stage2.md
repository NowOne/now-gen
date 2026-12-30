# Stage 2 완료보고서 — 빈 집합 정책 및 요소 타입 정규화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #169 (상위 #165, JPA-04·JPA-05), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task169` / Stage 1 커밋 `02fc984ad`
- **단계:** Stage 2 (전체 3단계 중 2) / `BUG_FIX`, `TEST`
- **승인 근거:** 작업지시자 `Batch 모드로 승인`(2026-12-04, 수행계획서 v1 §2·Stage 1~3)과 `승인`(2026-12-04, 구현 v1·소스 수정 범위), `승인`(2026-12-04, Stage 1 결과 및 Stage 2 진행).
- **상태:** Stage 2 완료. Stage 3 미착수(부모 조정 후).

## 1. 구현 내용

### 1.1 빈 집합 정책 (승인된 §2-2)

- 빈 `IN` → `cb.disjunction()`(거짓), 빈 `NOT_IN` → `cb.conjunction()`(참)을 **Java `List`와 JSON `"[]"` 두 표현에 동일하게** 적용했다. 기존 "Java 빈 리스트는 조건 생략(`null` 반환)" 분기를 제거했다.
- **AND/OR 의미(코드 주석으로 문서화):**
  - 빈 `IN`: `AND`에서는 0행으로 좁히고, `OR`에서는 다른 분기만 남아 결과를 넓히지 않는다.
  - 빈 `NOT_IN`: `AND`에서는 항등원이라 행을 줄이지 않고, `OR`에서는 참이 되어 전체를 허용한다.
- `isPredicateOmitted`는 더 이상 빈 집합을 생략으로 보지 않는다. 키워드 자체가 없는 경우(`null`, 빈/공백 문자열)만 생략을 유지해, 기존 "조건 없음" 의미를 보존했다.

### 1.2 요소 타입 정규화 (승인된 §2-3)

- 새 `resolveListValues(Path<?>, Object)`가 Java `List` 요소를 JSON 값과 **동일한 경로 타입 파서**(`parseSingleValue(Path, String)`)로 변환한다.
- 변환 불가능한 요소는 JSON과 같은 `IllegalArgumentException`으로 거부하고, `null` 요소는 평가 전에 제거한다. 제거 후 남은 집합이 비면 1.1의 빈 집합 정책을 적용한다.
- 숫자·불리언·열거형 컬럼에서 두 표현이 같은 결과를 내는 것을 단위 테스트로 고정했다.

### 1.3 Stage 1 동작 보존

- 생략 인식 조인 계획(`isPredicateOmitted` 공유)은 그대로다. 빈 Java `List`는 이제 평가되는 조건이므로 조인 계획에 포함되지만, 거짓 술어라 결과는 0행이다. 키워드가 빈 중첩 필터는 여전히 생략되어 조인이 만들어지지 않고 연관 없는 행이 보존된다.
- 실제 평가 필터 INNER 조인, fetch·정렬 경로, `isOr`/AND 합성, COUNT 위임, 공개 시그니처는 불변이다.

## 2. 기대값 변경 매핑 (승인 정책으로 바뀐 것만)

| 테스트 | 이전 기대 | 변경 후 기대 | 사유 |
| --- | --- | --- | --- |
| `extractPredicatePaths*EmptyJavaList` (Stage 1 테스트) | 조인 경로 없음 | `containsExactly("dept")` — 경로 유지 | 빈 집합은 생략이 아니라 평가되는 조건 |
| `isPredicateOmitted*EmptyJavaList` (Stage 1 테스트) | `true` | `false` (IN·NOT_IN) | 같은 사유 |
| `emptyJavaListNestedFilter*` (Stage 1 통합) | 3행, 조인 없음 | 0행, 조인 있음, COUNT 0 | 빈 `IN` = 거짓 |
| `listAndCountAgree*` | 빈 List COUNT 3 | 빈 List COUNT 0 | 같은 사유 |

기존 단언은 삭제·약화하지 않았고, 새 정책 케이스는 별도 테스트로 추가했다. 승인 정책에서 유도되지 않는 기존 기대값은 없었다.

## 3. 검증 결과

### 3.1 dry-run (실행 전)

| 명령 | 종료 코드 |
| --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.support.JpaCriteriaSupportTest --dry-run` | 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaNestedJoinContractTest --dry-run` | 0 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0 |

### 3.2 Stage 2 최종 (편집 후)

- `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` → exit **0** (테스트보다 먼저 실행, 포매터 CLI·`spotlessApply` 미사용)
- `./gradlew :now-cm:now-cm-data-jpa:test --rerun-tasks` → exit **0**, JUnit **81 / 0 failures / 0 errors / 0 skipped**

| JUnit ID | Stage 1 | Stage 2 |
| --- | --- | --- |
| `...AbstractJPAAdapterAddAllTest` | 7 | 7 |
| `...AbstractJPAAdapterAddAllTest$TransactionTests` | 3 | 3 |
| `...JpaPageOffsetContractTest` | 5 | 5 |
| `...JpaPageOffsetContractTest$SqlTests` | 2 | 2 |
| `...OffsetLimitPageableTest` | 4 | 4 |
| `...JpaCriteriaSupportTest` | 46 | 55 (+9) |
| `...JpaNestedJoinContractTest` | 5 | 5 |
| **합계** | **72 / 0 / 0 / 0** | **81 / 0 / 0 / 0** |

신규 단위 테스트 9건: 빈 Java List `IN` 거짓, 빈 Java List `NOT_IN` 참, 요소 정규화, 변환 불가 요소 거부, `null` 요소 제거, 전부 `null`일 때 빈 집합 정책, 불리언 표현 동등성, 열거형 표현 동등성, 키워드 없는 `IN` 생략 유지.

## 4. 범위·후속

- 변경 파일: `JpaCriteriaSupport.java`(main), `JpaCriteriaSupportTest.java`·`JpaNestedJoinContractTest.java`(test), 구현계획서 헤더 상태 줄, 계획·보고·할일 문서. `AbstractJPAAdapter.java`는 이번 단계에서 추가 변경 없음.
- 매뉴얼(`persistence-jpa-guide.md`)은 이번 단계에서 수정하지 않았다(지시: 이 단계 수동 편집 금지). Stage 3 또는 별도 승인에서 문구 반영이 필요하다.
- Stage 3(H2 선택적 연관 검증, `StatementInspector`)은 착수하지 않았다.
- 통합·push·Issue 종료·Graphify는 미승인 상태다.

## 5. 다음 단계 진입 조건

- 요청 승인 항목: Stage 2 결과 승인 및 Stage 3 착수 승인(부모 조정).
- Stage 3에서 빈 `NOT_IN`의 참 의미, `null` 연관 보존, 목록·COUNT 일치, 실제 평가 필터에만 조인이 나타나는지를 H2에서 마무리한다.
