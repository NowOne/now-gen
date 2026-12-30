# 구현계획서 v1 — JPA 중첩 조인 누락 및 빈 집합 조건 계약 정규화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #169 (상위 #165, JPA-04·JPA-05), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task169` / `e2ca5b86a`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Full, `BUG_FIX`, `TEST`
- **승인 근거:** 작업지시자 메시지 `Batch 모드로 승인`(2026-12-04). [수행계획서 v1](task_m100_169.md) 전체와 그 §2의 세 가지 변경 방향(생략 인식 조인 계획, SQL 의미의 빈 집합 정책, 요소 타입 정규화), Batch Stage 1~3 사전 일괄 승인에 한정한다. §5에 추가된 `AbstractJPAAdapter.java` 허용 보정도 같은 승인에 포함된다.
- **상태:** 구현계획서 v1 및 소스 수정 범위 승인 완료(2026-12-04 `승인`). Batch Stage 1~3 순차 진행 중이며, 현재 **Stage 2 구현 단계**다. Stage 1은 완료·커밋(`02fc984ad`, JUnit 57 → 72 / 실패 0).

## 1. Stage 1 — 기준선 및 생략 인식 조인 계획

1. 소스 편집 **전에** §4의 네 명령을 각각 `--dry-run`으로 실행해 작업 그래프를 확인하고, 금지 작업(자산 재생성·`GenTest`·관리자 서버·전체 스위트)이 걸리지 않는지 확인한다. 이어 `./gradlew :now-cm:now-cm-data-jpa:test`를 실제 실행해 **#169의 현재 기준선**을 측정한다. 과거 모듈 57건은 참고치일 뿐 현재 기준선이 아니며, 기준선으로 인용하지 않는다. 종료 코드와 JUnit 실행·성공·실패·오류·건너뜀 건수를 기록한다.
2. 편집 전에 `JpaCriteriaSupport`와 `AbstractJPAAdapter`의 호출 지점을 전수 확인한다. 최소한 `AbstractJPAAdapter.getJoinTypeMap:248–253`, `processJoinFetch:273–296`, `resolvePath:306–324`, `getSpecification:366–394`, `getCountSpecification:396–398`과 `JpaCriteriaSupport.extractPredicateJoinPaths:144–172`, `buildPredicate:510–567`, `buildFetchPlan:186–226`, `ensureJoin`, `ensureFetch`를 확인한다. **변경 대상 메서드(`extractPredicateJoinPaths`, `buildPredicate`, `getSpecification`)에 대해서만** 하위 클래스 재정의를 확인하고 근거를 Stage 1 보고서에 남긴다. 오버라이드가 발견되면 편집하지 않고 중단·보고한다. (2026-12-04 승인 보정: 46개 `AbstractJPAAdapter` 하위 클래스를 확인한 실제 현황은 `allowFetchJoin` 1건 재정의뿐이다 — `CmsContentTaxonJPAdapterRepository.java:73`이며 fetch 허용 여부만 결정하고 생략 인식 조인 계획이 바꾸는 대상이 아니다. fetch 경로 동작도 불변이므로 이 재정의는 변경 집합 밖으로 확정한다. `processJoinFetch`·`resolvePath`·`getJoinTypeMap`·`buildPredicate`·`extractPredicateJoinPaths`는 재정의가 없다.)
3. `JpaCriteriaSupport`에 "이 `SearchColumn`이 실제로 평가되는가"를 판정하는 헬퍼를 하나 추가한다. 판정 기준은 승인된 정책과 §2의 빈 집합 정책을 함께 반영해 **한 곳에서만** 정의하고, 다음 세 지점이 같은 헬퍼를 사용하게 한다.
   - `extractPredicateJoinPaths`: 평가되지 않는 컬럼의 조인 경로를 계획에 넣지 않는다.
   - `buildPredicate`: 같은 판정으로 조건 생략 여부를 결정한다(중복 판정 로직 제거).
   - `AbstractJPAAdapter.getSpecification`: 평가되지 않는 컬럼에 대해서는 `resolvePath`를 호출하지 않는다. 이로써 `resolvePath:317–321`의 보완 INNER 조인이 생략된 컬럼에서 발생하지 않는다.
4. 다음 동작은 **변경하지 않는다**: 실제 평가되는 필터의 INNER 조인, fetch 경로 조인과 `buildFetchPlan`의 fetch 우선 규칙, 정렬 경로(`toSort`)의 조인, `isOr`에 따른 `cb.or`/`cb.and` 결합, `getCountSpecification`이 `getSpecification`을 그대로 위임하는 구조, `public`/`protected` 메서드 시그니처와 하위 클래스 오버라이드 의미. `resolvePath`의 보완 조인 코드 자체는 삭제하지 않는다.
5. 회귀 테스트를 추가한다. (a) 키워드가 빈 중첩 필터, (b) 빈 `List` 중첩 필터에서 조인이 생성되지 않고 연관이 없는 행이 보존되는지, (c) `OR` 결합에서 생략 조건이 결과를 좁히지 않는지, (d) 같은 조건에서 목록과 COUNT가 일치하는지 확인한다. 기대값은 승인된 §2 정책에서 유도하며, 유도할 수 없으면 단언을 약화하지 않고 중단·보고한다.
6. §4의 통과 조건을 충족하면 기준선·대상 결과를 `aiworks/working/2026_12/task_m100_169_stage1.md`에 기록하고, Stage 1 변경과 보고서를 함께 커밋한다.

## 2. Stage 2 — 빈 집합 정책 및 요소 타입 정규화

1. 빈 집합 정책을 SQL 의미로 통일한다: **빈 `IN` → 거짓 조건**, **빈 `NOT_IN` → 참 조건**. Java `List`와 JSON 문자열 `"[]"` 두 표현에 동일하게 적용하고, 현재의 "Java 빈 `List`는 조건 생략(`null` 반환)" 분기를 제거한다. `AND`/`OR` 결합 의미를 문서화한다: 빈 `IN`은 `OR`에서 다른 조건을 살리고 `AND`에서 0행을 만들며, 빈 `NOT_IN`은 `AND`에서 항등(전체 행)이고 `OR`에서 참 조건이 된다.
2. 요소 타입 정규화: Java `List` 요소를 JSON 값과 **동일한 경로 타입 파서**(`parseSingleValue(Path<?>, Object)` 경유)로 변환한다. 변환 불가능한 타입은 기존 파서와 같은 방식으로 예외로 거부하고, `null` 요소는 평가 전에 제거하며, 제거 후 남은 집합이 비면 1항의 빈 집합 정책을 적용한다. 숫자·불리언·열거형 컬럼에서 Java `List`와 JSON 표현의 결과가 같아야 한다.
3. `JpaCriteriaSupportTest`는 **승인된 정책 때문에 실제로 바뀌는 기대값만** 갱신한다. 기존 단언을 약화하거나 삭제하지 않고, 새 정책 케이스는 추가로 넣는다. 기존 기대값이 승인된 정책에서 유도되지 않으면 임의로 맞추지 않고 중단·보고한다.
4. 회귀 범위: 빈 `IN`/`NOT_IN`의 두 표현, `AND`/`OR` 결합, `null` 요소 제거, 숫자 요소 타입 변환, 빈 `IN`과 빈 `NOT_IN`이 목록·COUNT에서 동일하게 동작하는지.
5. §4의 통과 조건을 충족하면 결과를 `aiworks/working/2026_12/task_m100_169_stage2.md`에 기록하고 Stage 2 변경과 함께 커밋한다.

## 3. Stage 3 — 격리 H2 계약 검증, 최종 회귀 및 보고

1. `JpaNestedJoinContractTest`에 중첩 픽스처를 둔다. 선택적 연관(`@ManyToOne(optional = true)`, nullable FK)을 가진 엔티티와 연관이 없는 행을 포함하는 데이터로, 외부 DB나 서버 없이 JPA 모듈의 기존 H2 테스트 설정만 사용한다.
2. 검증 항목: (a) 생략된 필터(빈 키워드, 빈 집합)에서 연관이 없는 행이 결과에 남는지, (b) 같은 조건에서 목록 결과와 COUNT가 일치하는지, (c) `StatementInspector`로 실제 평가되는 필터에만 SQL 조인이 나타나고 생략된 필터에는 조인이 없는지. 픽스처 준비 SQL이 계측에 섞이지 않게 분리한다.
3. 안정화된 대상·모듈 회귀와 Spotless 검증을 마무리하고 Stage 1 기준선과 대조한다. 허용 경로·파일 예산을 확인한 뒤 승인된 계획대로 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행해 Git 무시 로컬 `graphify-out/` 산출물(캐시·매니페스트)만 갱신한다. **HTML 생성과 Graphify 산출물 커밋은 금지**하며 별도 승인 없는 파일 예산 예외를 적용하지 않는다.
4. 결과를 `aiworks/working/2026_12/task_m100_169_stage3.md`에 기록하고 Stage 3 변경과 함께 커밋한다. 이어 최종 결과보고서(`aiworks/report/2026_12/task_m100_169_report.md`)와 오늘 할 일 갱신을 커밋하고 최종 승인을 요청한다. 통합·push·Issue 종료는 별도 승인 전 수행하지 않는다.

## 4. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.support.JpaCriteriaSupportTest
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaNestedJoinContractTest
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
```

- 각 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 확인하고, dry-run 결과는 테스트 실행 증거와 구분해 기록한다.
- 실행 명령·종료 코드, JUnit 실행·성공·실패·오류·건너뜀 건수를 단계별로 기록한다. 대상 클래스가 실제 실행됐는지 JUnit 결과로 확인한다.
- **통과 조건:** 승인된 검증 명령 종료 코드 0, 신규 실패 0, Stage 1 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. 하나라도 어긋나면 다음 Stage로 넘어가지 않는다.
- 금지: 자산 재생성, `GenTest`, 관리자 서버 테스트, 전체 스위트 실행, 포매터 CLI 직접 실행, 공개 API 시그니처 변경, 의존성·빌드 설정 변경. Java 구현은 `java-coding-standards`와 명시적 타입 선언을 따르고, 포맷은 Gradle `spotlessJavaCheck`만 사용한다.
- 과거 모듈 57건은 참고치이며 통과 근거로 쓰지 않는다.

## 5. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_169.md#5-허용-파일-목록)으로 제한한다. 정확한 목록은 다음과 같다.

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/support/JpaCriteriaSupport.java`
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java` — 허용 변경은 "생략된 컬럼에 조인을 만들지 않는 것"과 "생략 판정 공유"로 한정한다. `public`/`protected` 시그니처·평가되는 필터·fetch 경로·정렬 경로 동작은 불변이다.
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/JpaNestedJoinContractTest.java` (신규 1개, 중첩 픽스처 포함)
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/support/JpaCriteriaSupportTest.java` (기존 기대값 갱신만)
- `docs/manual/persistence-jpa-guide.md` (빈 집합 정책과 생략 인식 조인 문구만)
- `aiworks/plans/2026_12/task_m100_169.md`
- `aiworks/plans/2026_12/task_m100_169_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_169_stage1.md`
- `aiworks/working/2026_12/task_m100_169_stage2.md`
- `aiworks/working/2026_12/task_m100_169_stage3.md`
- `aiworks/report/2026_12/task_m100_169_report.md`
- `.scratch/workflow/state/task_github_169.md` (Git 무시 로컬 상태 파일)
- `graphify-out/`의 Git 무시 로컬 산출물(캐시·매니페스트 포함, HTML 제외, 커밋 금지)

> **파일 예산 예외(2026-12-04 승인):** Stage 3 Graphify 갱신에서 `graphify-out/` Git 무시 로컬 산출물이 **2,917개**(최상위 8 + `cache/ast/` 2,909, 151MB)로 `max_files: 30`을 초과했다. 작업지시자가 **Git 무시 로컬 `graphify-out/` 산출물에만 한정한** 파일 예산 제외를 승인했다. 이 예외는 파일 예산 계산에만 적용하며, **HTML 생성과 Graphify 산출물 커밋 금지는 그대로 유지**한다. 추적 파일은 Stage 3 합계 8개(코드·매뉴얼 5, Stage 3 보고서 1, 최종 보고서 1, 오늘 할 일 1)로 30개 이내다.

- 이 구현계획서와 소스 수정 범위의 승인 전에는 Stage 1에 착수하지 않는다. 승인 후에도 현재 Stage 검증 통과, 허용 범위 준수, 단계 보고서·커밋, 강제 중단 조건 없음이 모두 충족돼야 다음 Stage에 들어간다.
- **엄격 중단:** 범위 밖 파일·모듈·공개 API 변경이 필요해지거나, 검증 실패, 예산 초과, 미결 설계 결정, 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 미완료 Stage는 커밋하지 않으며, 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
