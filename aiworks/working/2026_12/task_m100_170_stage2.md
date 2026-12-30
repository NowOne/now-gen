# Stage 2 완료보고서 — 네이티브 쓰기 계약 검증

- **GitHub Issue / 마일스톤:** NowOne/now-msa #170 (상위 #165, JPA-09), V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task170` / Stage 1 커밋 `01c08600b`
- **작성일:** 2026-12-04
- **승인 근거:** 작업지시자 승인으로 [구현계획서 v1](../../plans/2026_12/task_m100_170_impl.md) §2와 Batch Stage 1~3 사전 일괄 승인이 유효하다. 부모가 Stage 1 커밋 `01c08600b`과 JUnit 93건을 조정한 뒤 Stage 2만 실행했다.
- **단계 상태:** Stage 2 완료·검증 통과·커밋 대상. Stage 3는 부모 조정 후 착수한다(미착수).

## 1. 범위와 사전 확인

- **생산 코드 변경 없음.** Stage 1에서 승인된 `clear()` 제거 외에 `now-cm-data-jpa` main 소스를 수정하지 않았다. `git diff --stat -- .../src/main/java`는 비어 있다.
- 변경은 승인된 신규 테스트 파일 `JpaPersistenceContextContractTest.java` 확장에만 한정했다.
- `updateNativeQuery`는 운영 시그니처를 바꾸지 않고, 테스트 전용 `ContractAdapter.runNativeUpdate`에서만 노출했다.
- 기존 공유 `EntityManager` + `JpaTransactionManager` + `TransactionInterceptor` 패턴과 테스트별 고유 인메모리 H2, `@AfterEach` 팩토리 destroy를 그대로 사용했다.

## 2. 승인된 dry-run 가드

| 명령 | 결과 |
| --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | BUILD SUCCESSFUL, exit 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests ...JpaPersistenceContextContractTest --dry-run` | BUILD SUCCESSFUL, exit 0 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | BUILD SUCCESSFUL, exit 0 |

금지 작업(자산 재생성·`GenTest`·관리자 서버·전체 스위트·`build`)은 작업 그래프에 없었다.

## 3. 추가한 계약과 증거

| # | 계약 | 테스트 ID | 증거 |
| --- | --- | --- | --- |
| 1 | 네이티브 문장 실행 전에 관리 엔티티의 대기 변경이 flush된다 | `flushesPendingManagedChangeBeforeNativeStatement()` | 관리 엔티티를 `pending`으로 수정 → 네이티브 SQL이 DB의 현재 값에 `-native`를 붙임 → 커밋 값 **`pending-native`**. 선행 flush가 없으면 `before-native` 또는 `pending`이 되어 실패한다. |
| 2 | 네이티브 쓰기 이후에도 무관한 관리 엔티티가 추적되어 후속 변경이 영속된다 | `keepsUnrelatedManagedEntityTrackedAfterNativeWrite()` | 네이티브 쓰기 전에 조회한 추적 엔티티를 쓰기 후 `after`로 수정 → 커밋 값 **`after`**, 네이티브 대상 행은 **`native`**. `clear()`가 있으면 추적 값이 `before`로 남는다. |
| 3 | 같은 트랜잭션의 일반 재조회는 갱신 전 값(오래된 값)을, `refresh` 후에는 갱신 후 값을 반환한다 | `assertsDocumentedStaleReReadAfterNativeBulkUpdate()` | 1차 캐시에 `before`를 올린 뒤 네이티브 UPDATE로 DB를 `native`로 변경 → `find` 결과 **`before`**, `entityManager.refresh` 후 **`native`**, 최종 커밋 값 **`native`**. §2.1 문구와 정확히 일치하며 결정적이었다(2회 연속 통과). |
| 4 | 읽기 경로(list·단건 조회·getFirst)는 영속성 컨텍스트를 clear하지 않는다 | `doesNotClearPersistenceContextOnReadPaths()` | 관리 엔티티 조회 → `get`·`list(new SearchParam())`·`getFirst(new SearchParam())` 수행 → setter로 `after` 수정 → 커밋 값 **`after`**. 읽기 경로가 clear하면 변경이 사라진다. |

- 3번이 비결정적이거나 승인 계약과 다르면 단언을 약화하지 않고 중단하도록 했으며, 실제 실행에서 계약대로 결정적으로 재현되었다.
- Stage 1의 7건(추적 유지·청크 경계 5·중간 실패 롤백)은 그대로 유지되어 회귀 없음.

## 4. 최종 검증 (Spotless 선행)

```bash
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPersistenceContextContractTest --rerun-tasks
./gradlew :now-cm:now-cm-data-jpa:test --rerun-tasks
```

| 명령 | exit | JUnit |
| --- | --- | --- |
| `spotlessJavaCheck` | 0 | — |
| 대상 클래스 테스트 | 0 | 11 tests / 0 F / 0 E / 0 S |
| 대상 클래스 재실행(결정성 확인) | 0 | 11 / 0 / 0 / 0 |
| 모듈 전체 테스트 | 0 | **97 tests / 0 F / 0 E / 0 S** |

- Stage 1 기준선 **93 → 97 (+4)**, 신규 4건 전부 통과, 기존 93건 실패·오류·건너뜀 0 유지.
- 신규 테스트 ID: `flushesPendingManagedChangeBeforeNativeStatement`, `keepsUnrelatedManagedEntityTrackedAfterNativeWrite`, `assertsDocumentedStaleReReadAfterNativeBulkUpdate`, `doesNotClearPersistenceContextOnReadPaths`.
- 추가 빌드·전체 스위트·관리자·GenTest·포매터 CLI·`spotlessApply`는 실행하지 않았다.

## 5. 중간 실패 (은폐 없이 기록)

- **Spotless 포맷 위반 1회:** `afterNativeFind` 대입 줄이 Palantir 규칙과 달라 `spotlessJavaCheck`가 exit 1이었다. `spotlessApply` 없이 수동 줄바꿈으로 수정해 exit 0을 확인했다.
- 그 외 컴파일·테스트 실패 없음.

## 6. 범위·예산

- 추적 변경: 테스트 1개 파일(기존 신규 파일 확장), 보고 문서. 생산 코드·매뉴얼·의존성·빌드 설정 변경 없음.
- 허용 목록 이내, 파일 예산 30 이내, 커밋 1건, 120분 이내. Graphify·원격 조작 없음.

## 7. 다음 단계

- Stage 2 변경과 이 보고서를 커밋하고 Batch 자동 승인을 기록한다.
- **Stage 3는 부모 조정 후 착수**한다. 매뉴얼 flush/clear 계약 문구, 최종 회귀, Graphify 로컬 산출물, 최종 보고서는 아직 수행하지 않았다.
