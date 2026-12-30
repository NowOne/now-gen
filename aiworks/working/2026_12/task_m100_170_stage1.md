# Stage 1 완료보고서 — flush 전용 전환·계약 단언 갱신·격리 H2 회귀

- **GitHub Issue / 마일스톤:** NowOne/now-msa #170 (상위 #165, JPA-09), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task170` / `4e6da6418`
- **작성일:** 2026-12-04
- **승인 근거:** 작업지시자 `승인`(2026-12-04)으로 [구현계획서 v1](../../plans/2026_12/task_m100_170_impl.md)과 소스 수정 범위가 승인되었다. 수행계획서 v1 §2.1 권장안(flush 전용)과 Batch Stage 1~3은 기존 `승인`(2026-12-04)으로 사전 일괄 승인되어 있다.
- **단계 상태:** Stage 1 완료·검증 통과·커밋 대상. Stage 2는 부모 조정 후 착수한다(미착수).

## 1. 사전 확인

- 필수 문서 확인: `AGENTS.md`, `docs/manual/source-generation-workflow.md`, `.agents/skills/java-coding-standards/SKILL.md`.
- 기존 엔티티 기능 개발이므로 GenTest·소스 생성을 실행하지 않았다. 검증 명령이 소스를 변경하지 않는지 dry-run 작업 그래프로 확인했다.
- Java 규칙: 명시적 타입 선언만 사용했고 `var`를 쓰지 않았다. 인터페이스·구현·테스트에 한국어 주석을 추가했다.

## 2. 승인된 dry-run (편집 전)

| 명령 | 결과 |
| --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | BUILD SUCCESSFUL, exit 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPersistenceContextContractTest --dry-run` | BUILD SUCCESSFUL, exit 0 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | BUILD SUCCESSFUL, exit 0 |

- 작업 그래프에 자산 재생성·`GenTest`·관리자 서버·webui·`build` 작업이 없음을 확인했다.
- dry-run 결과는 테스트 실행 증거와 구분해 기록한다.

## 3. 현재 기준선 측정 (편집 전)

```bash
./gradlew :now-cm:now-cm-data-jpa:test --rerun-tasks
```

- exit **0**, **86 tests / 0 failures / 0 errors / 0 skipped**.
- 클래스별: `AbstractJPAAdapterAddAllTest` 7, `AbstractJPAAdapterAddAllTest$TransactionTests` 3, `JpaNestedJoinContractTest` 7, `JpaPageOffsetContractTest` 5, `JpaPageOffsetContractTest$SqlTests` 2, `OffsetLimitPageableTest` 4, `JpaCriteriaSupportTest` 58.
- 과거 86건은 참고치일 뿐이며, 위 수치는 이번 Stage 1에서 **직접 측정한 #170의 기준선**이다.

## 4. 변경 내용

1. `AbstractJPAGenericAdapter.updateNativeQuery:139–158` — `entityManager.clear()`(:155)를 제거했다. `flush()`, 네이티브 쿼리 생성·바인딩, `executeUpdate()`, `updatedCount` 반환은 그대로다. 메서드 시그니처 불변.
2. `AbstractJPAAdapter.addAll:664–684` — 100건 경계의 `clear()`(:677)와 마지막 `clear()`(:683)를 제거하고 두 `flush()`(:676, :682)는 유지했다. `null`/빈 목록 조기 반환, `BATCH_SIZE = 100`, 원소별 `add` 위임(#167 계약), `@Transactional` 경계, `Integer.MAX_VALUE` 읽기 경로는 불변이다.
3. `AbstractJPAAdapterAddAllTest:116–132` — 승인된 계약 변경. flush 횟수 기대값(`99→1`, `100→2`, `101→2`)은 유지하고 `clear()` 횟수 검증을 `verify(entityManager, never()).clear()`로 교체했다. 다른 단언은 약화·삭제하지 않았다. 테스트 이름을 `preservesFlushCountsAtChunkBoundariesWithoutClearing`으로 정정했다.
4. `JpaPersistenceContextContractTest.java` (신규) — 기존 `TransactionTests`와 같은 공유 `EntityManager` + `JpaTransactionManager` + `TransactionInterceptor` 패턴, 테스트별 고유 인메모리 H2, `@AfterEach` 팩토리 destroy를 사용한다.
   - `keepsUnrelatedManagedEntityTrackedAndPersistedAfterAddAll` — `addAll` 이후 무관 관리 엔티티 수정이 커밋에 반영(=추적 유지).
   - `persistsExactRowCountsAtChunkBoundaries` — 99·100·101·199·200건 행 수 일치.
   - `rollsBackBatchRowsAndUnrelatedEntityChangeOnMidBatchFailure` — 100건 경계 flush 후 101번째 실패 시 배치 행과 무관 엔티티 변경이 함께 롤백.

## 5. 최종 검증 (Spotless 선행)

```bash
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPersistenceContextContractTest --rerun-tasks
./gradlew :now-cm:now-cm-data-jpa:test --rerun-tasks
```

| 명령 | exit | JUnit |
| --- | --- | --- |
| `spotlessJavaCheck` | 0 | — (Spotless 통과 후 테스트 실행) |
| 대상 클래스 테스트 | 0 | 7 tests / 0 F / 0 E / 0 S |
| 모듈 전체 테스트 | 0 | **93 tests / 0 F / 0 E / 0 S** |

- 기준선 대비: **86 → 93 (+7)**, 신규 7건 전부 통과, 기존 86건 실패·오류·건너뜀 0 유지.
- 신규 테스트 ID: `keepsUnrelatedManagedEntityTrackedAndPersistedAfterAddAll`, `rollsBackBatchRowsAndUnrelatedEntityChangeOnMidBatchFailure`, `persistsExactRowCountsAtChunkBoundaries[1..5]`.
- 실행 명령은 모두 승인된 3개이며, 추가 빌드·전체 스위트·관리자·GenTest·포매터 CLI·`spotlessApply`는 실행하지 않았다.

## 6. 개발 중 중간 실패와 해소 (은폐 없이 기록)

1. **컴파일 오류 1회:** 신규 테스트 어댑터가 `remove(D)`를 구현하지 않아 `compileTestJava`가 실패했다. 테스트 파일 안에서 `remove`를 재정의해 해소했다(허용 범위 내).
2. **H2 DDL 오류 1회:** 컬럼명 `value`가 H2 2.x 예약어라 테이블 생성이 실패해 신규 테스트 7건이 실패했다. 엔티티 컬럼을 `@Column(name = "stored_value")`로 매핑해 해소했다(테스트 전용).
3. **Spotless 포맷 위반 1회:** 신규 테스트의 줄바꿈 3곳이 Palantir 규칙과 달라 `spotlessJavaCheck`가 exit 1이었다. `spotlessApply` 없이 수동으로 포맷해 exit 0을 확인했다.

모두 신규 테스트/테스트 픽스처 범위의 수정이며, 제품 코드 계약이나 승인 범위를 바꾸지 않았다. 최종 승인 명령은 모두 exit 0이다.

## 7. 범위·예산

- 추적 변경: main 2, test 2(신규 1·기존 1), 계획·할일·보고 문서. 수행계획서 §5 허용 목록 이내다.
- 파일 예산 30 이내, 커밋 1건 예정, 120분 이내. Graphify·매뉴얼·원격 조작 없음.
- 공개/보호 시그니처 변경 없음.

## 8. 다음 단계

- Stage 1 변경과 이 보고서를 커밋하고 Batch 자동 승인을 기록한다.
- **Stage 2는 부모 조정 후 착수**한다. 네이티브 쓰기 계약 테스트, 매뉴얼 문구, Graphify, 최종 보고서는 아직 수행하지 않았다.
