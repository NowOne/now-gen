# 구현계획서 v1 — JPA 어댑터 flush/clear 영속성 컨텍스트 계약 정정

- **GitHub Issue / 마일스톤:** NowOne/now-msa #170 (상위 #165, JPA-09), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task170` / `4e6da6418`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Full, `BUG_FIX`, `TEST`
- **승인 근거:** 승인 질문 "수행계획서 v1을 Batch 모드로 승인하시겠습니까?"에 대해 작업지시자가 원문 **`승인`**(2026-12-04)으로 응답했다. 이 응답은 [수행계획서 v1](task_m100_170.md) 전체, 그중 **§2.1 권장안(두 `clear()`를 flush 전용으로 교체)** 채택, **§2.2 대안(clear 유지·현 계약 문서화) 미선택**, **Batch Stage 1~3 사전 일괄 승인**으로 해석해 승인 증거로 기록한다. 구현계획서와 소스 수정 범위는 **여전히 `PENDING`**이다.
- **상태:** 구현계획서 v1 초안, 승인 대기. 이 문서와 소스 수정 범위의 승인 전에는 Stage 1에 착수하지 않는다. 현재 Stage `0`, `hold: NONE`.

## 1. Stage 1 — 편집 전 기준선, flush 전용 전환, 계약 단언 갱신, 회귀

1. **소스 편집 전 선행 측정.** §4의 세 명령을 각각 `--dry-run`으로 먼저 실행해 작업 그래프를 확인하고, 금지 작업(자산 재생성·`GenTest`·관리자 서버·전체 스위트·`build`)이 걸리지 않는지 확인한다. 이어 `./gradlew :now-cm:now-cm-data-jpa:test`를 실제 실행해 **#170의 현재 기준선**을 측정한다. 과거 모듈 **86건은 참고치일 뿐 현재 기준선이 아니며**, 기준선·통과 근거로 인용하지 않는다. dry-run과 실제 실행은 구분해 기록하고, 각각 종료 코드와 JUnit 실행·성공·실패·오류·건너뜀 건수를 남긴다.
2. **`AbstractJPAGenericAdapter.updateNativeQuery:139–158` 수정.** `entityManager.clear()`(:155)만 제거한다. 다음은 그대로 유지한다: `entityManager.flush()`(:141), `createNativeQuery`, 파라미터 바인딩, `executeUpdate()`, `updatedCount` 반환. 메서드 시그니처(`protected int updateNativeQuery(String, Map<String, Object>)`)와 예외·반환 의미를 바꾸지 않는다.
3. **`AbstractJPAAdapter.addAll:664–684` 수정.** 100건 경계의 `entityManager.clear()`(:677)와 루프 종료 후 마지막 `entityManager.clear()`(:683)만 제거하고, 두 `entityManager.flush()`(:676, :682)는 유지한다. 다음 동작은 **모두 불변**이다:
   - `null`/빈 목록 조기 반환, `BATCH_SIZE = 100`, 인덱스 루프, 원소별 `add(dtoList.get(i))` 위임. **#167의 단건 등록 위임 계약**을 유지한다. 즉 `addAll`은 `persist`를 직접 호출하지 않고 `add`를 거치며, 테스트의 `RecordingAdapter`(`addCalls`/`remove`/`getJPARepository` 단언)와 `TransactionAdapter`(단건 `add` 오버라이드)가 이 계약을 계속 강제한다.
   - 읽기 경로의 `Integer.MAX_VALUE` 분기(`listEntityBySearchParam`의 `pr.getPageSize() == Integer.MAX_VALUE`, `toPageable`의 `Math.min(..., Integer.MAX_VALUE)` 클램프)는 **건드리지 않는다.** 이번 변경은 쓰기 경로의 `clear()` 두 곳에만 한정한다.
   - `public`/`protected` 메서드 시그니처, 하위 클래스 오버라이드 의미, `@Transactional` 경계 불변.
4. **기존 계약 단언 갱신.** `AbstractJPAAdapterAddAllTest:116–132`(`preservesFlushAndClearAtChunkBoundaries`)를 **승인된 계약 변경**으로 수정한다. `CsvSource`(99→1, 100→2, 101→2)의 **flush 횟수 기대값은 유지**하고, `verify(entityManager, times(expectedFlushes)).clear()`를 제거하는 대신 `verify(entityManager, never()).clear()`로 `clear()` 미호출을 단언한다. 이는 **단언 약화가 아니라 결함 있는 계약을 올바른 계약으로 교체**하는 것이다. "관리 상태 유지"는 모의 객체로 증명할 수 없으므로 실제 H2 회귀(5항)에서 검증한다.
5. **격리 H2 회귀 추가.** 기존 `TransactionTests`의 **공유 `EntityManager`(`SharedEntityManagerCreator.createSharedEntityManager`) + `JpaTransactionManager` + `TransactionInterceptor`** 패턴을 그대로 사용하고, 테스트마다 고유 인메모리 H2와 `PersistenceManagedTypes`로 픽스처 엔티티만 등록한다. Stage 1에서 다음을 검증한다:
   - (a) **무관 엔티티 추적:** 관리 중인 무관 엔티티를 `addAll` **이후** setter로 수정하면, `clear()`가 없으므로 변경 감지로 커밋에 반영된다(수정 후 flush/커밋 → 새 `EntityManager`에서 값 확인).
   - (b) **청크 경계 행 수:** 99·100·101·199·200건 입력에서 커밋 후 실제 행 수가 입력 수와 정확히 일치한다.
   - (c) **동시 롤백:** 배치 중간 실패 시 **배치 행과 무관 엔티티 변경이 함께 롤백**되어야 한다(새 `EntityManager`에서 둘 다 부재).
6. §4의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_170_stage1.md`에 기준선·변경·검증을 기록하고 Stage 1 변경과 함께 커밋한다.

## 2. Stage 2 — 네이티브 쓰기 계약 검증 (격리 H2)

1. **`JpaPersistenceContextContractTest`에 네이티브 쓰기 계약을 추가**한다(Stage 1에서 만든 동일 신규 테스트 파일). Stage 1과 같은 공유 `EntityManager` + `JpaTransactionManager` + `TransactionInterceptor` 패턴을 사용하고, `updateNativeQuery`는 `protected`이므로 테스트 전용 하위 어댑터에서 노출한다. 시그니처 변경 없이 테스트 픽스처에서만 노출한다.
2. 검증 항목:
   - (a) **선행 flush:** 관리 엔티티를 setter로 수정한 뒤 `updateNativeQuery`를 호출하면, 네이티브 문장 실행 전에 대기 변경이 DB에 **flush**되어 있어야 한다(같은 트랜잭션 연결 또는 `flush` 후 조회로 확인).
   - (b) **추적 유지:** 네이티브 쓰기 이후에도 무관한 관리 엔티티가 **추적**되어, 이후 setter 변경이 flush/커밋에 반영된다(`clear()`가 없으므로 분리되지 않음).
   - (c) **문서화된 stale 재조회:** 네이티브 벌크 UPDATE가 영속성 컨텍스트를 우회해 DB를 갱신한 뒤, 같은 트랜잭션에서 **일반 재조회(`find`/JPQL)는 갱신 전 값(오래된 값)을 반환**하고, **`entityManager.refresh(entity)` 후에는 갱신 후 값**이 보인다는 §2.1 계약을 그대로 단언한다. Hibernate 1차 캐시 동작상 결정적이어야 하며, 결정적이지 않거나 계약과 다르면 **단언을 약화하지 말고 중단·보고**한다.
   - (d) **조회 경로 무clear:** 목록·단건·`getFirst` 등 읽기 경로를 수행한 뒤에도 기존 관리 엔티티가 추적 상태로 남아(이후 변경이 반영됨) 영속성 컨텍스트를 `clear()`하지 않음을 검증한다.
3. 기존 `TransactionTests`와 중복되지 않도록 네이티브 쓰기 픽스처는 별도 엔티티·시나리오로 두되, 인메모리 DB 격리·정리(`@AfterEach` destroy) 규칙은 동일하게 따른다.
4. §4의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_170_stage2.md`에 결과를 기록하고 Stage 2 변경과 함께 커밋한다.

## 3. Stage 3 — 안정화 회귀, 매뉴얼 계약, 보고

1. **Stage 1 기준선과 대조한 안정화 회귀.** §4의 대상·모듈·Spotless를 다시 실행해 Stage 1 기준선 대비 신규 실패 0·기준선 초과 실패 0을 확인한다.
2. **매뉴얼 계약 문구.** `docs/manual/persistence-jpa-guide.md`에 flush/clear 계약 절만 추가·정정한다: (i) 쓰기(`flush`)는 대기 변경을 DB에 반영, (ii) 배치/네이티브 쓰기 이후에도 엔티티는 관리 상태로 유지·추적, (iii) 네이티브 벌크 UPDATE 직후 같은 트랜잭션 재조회는 갱신 전 값(오래된 값)일 수 있으므로 `refresh`/재조회로 해소, (iv) 배치 INSERT는 엔티티를 영속성 컨텍스트에 유지해 1차 캐시가 증가하며 100건 `flush`는 JDBC 배치만 제어. **`saveAndFlush` 문구 불일치는 이 이슈 범위 밖**이며 작업지시자가 명시적으로 포함하지 않는 한 수정하지 않는다.
3. **Graphify.** 승인된 계획대로 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행해 **Git 무시 로컬 `graphify-out/` 산출물(캐시·매니페스트)만** 갱신한다. HTML 생성과 Graphify 산출물 커밋은 금지하며, 별도 승인 없는 파일 예산 예외를 적용하지 않는다(추적 파일은 30개 이내여야 한다).
4. `aiworks/working/2026_12/task_m100_170_stage3.md`에 결과를 기록하고 Stage 3 변경과 함께 커밋한다. 이어 최종 결과보고서(`aiworks/report/2026_12/task_m100_170_report.md`)와 오늘 할 일 갱신을 커밋하고 최종 승인을 요청한다. 통합·push·Issue 종료는 별도 승인 전 수행하지 않는다.

## 4. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPersistenceContextContractTest
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
```

- 각 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 확인하고, dry-run 결과는 테스트 실행 증거와 구분해 기록한다.
- 실행 명령·종료 코드, JUnit 실행·성공·실패·오류·건너뜀 건수를 단계별로 기록한다. 대상 클래스가 실제 실행됐는지 JUnit 결과로 확인한다.
- **통과 조건:** 승인된 검증 명령 종료 코드 0, 신규 실패 0, Stage 1 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. **통과한 게이트만** 다음 Stage로 넘어가며, 하나라도 어긋나면 즉시 중단한다.
- **금지:** 자산 재생성, `GenTest`, 관리자 서버 테스트, 전체 스위트 실행, `build` 작업, 포매터 CLI 직접 실행, `spotlessApply`, 공개/보호 시그니처 변경, 의존성·빌드 설정 변경. Java 구현은 `java-coding-standards`와 명시적 타입 선언을 따르고, 포맷은 Gradle `spotlessJavaCheck`만 사용한다.
- 과거 모듈 86건은 참고치이며 통과 근거로 쓰지 않는다.

## 5. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_170.md#5-허용-파일-목록)으로 제한한다. 정확한 목록은 다음과 같다.

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAGenericAdapter.java` — `updateNativeQuery:139–158`의 `clear()`(:155) 제거, `flush()`·나머지 동작 불변.
- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java` — `addAll:664–684`의 `clear()`(:677, :683) 제거, 두 `flush()`(#676, #682)·#167 add 위임·`Integer.MAX_VALUE` 읽기 분기·시그니처 불변.
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/JpaPersistenceContextContractTest.java` (신규 1개, 격리 H2 계약 테스트)
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapterAddAllTest.java` (기존 `clear()` 단언을 flush/미호출·추적 기대값으로 교체하는 계약 변경만)
- `docs/manual/persistence-jpa-guide.md` (flush/clear 계약 절만)
- `aiworks/plans/2026_12/task_m100_170.md`
- `aiworks/plans/2026_12/task_m100_170_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_170_stage1.md`
- `aiworks/working/2026_12/task_m100_170_stage2.md`
- `aiworks/working/2026_12/task_m100_170_stage3.md`
- `aiworks/report/2026_12/task_m100_170_report.md`
- `.scratch/workflow/state/task_github_170.md` (Git 무시 로컬 상태 파일)
- `graphify-out/`의 Git 무시 로컬 산출물(캐시·매니페스트 포함, HTML 제외, 커밋 금지)

> **파일 예산 예외 승인(2026-12-04, #170):** Stage 3 Graphify 갱신에서 `graphify-out/` Git 무시 로컬 산출물이 **2,924개(151MB)**로 `max_files: 30`을 초과했다. 작업지시자가 **Git 무시 로컬 `graphify-out/` 산출물에만 한정한** 파일 예산 제외를 승인했다. 이 예외는 파일 예산 계산에만 적용하며, **HTML 생성과 Graphify 산출물 커밋 금지는 그대로 유지**한다. 추적 파일은 30개 이내다.

- 이 구현계획서와 소스 수정 범위의 승인 전에는 Stage 1에 착수하지 않는다. 승인 후에도 현재 Stage 검증 통과, 허용 범위 준수, 단계 보고서·커밋, 강제 중단 조건 없음이 모두 충족돼야 다음 Stage에 들어간다.
- **엄격 중단:** 범위 밖 파일·모듈·공개 API 변경이 필요해지거나, 검증 실패, 예산 초과, 미결 설계 결정(특히 §2.1 계약과 다른 stale 동작), 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 미완료 Stage는 커밋하지 않으며, 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
