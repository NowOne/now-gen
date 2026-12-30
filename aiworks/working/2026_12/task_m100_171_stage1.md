# Stage 1 완료보고서 — Solid Cache 키 제약·해시 조회 모호성 특성화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #171 (상위 #165, JPA-10), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task171` / `334531c07`
- **작성일:** 2026-12-04
- **승인 근거:** 작업지시자의 2026-12-04 원문 **`승인`**으로 [구현계획서 v1](../../plans/2026_12/task_m100_171_impl.md)과 소스 수정 범위가 승인되었다. Batch Stage 1~4는 2026-12-04 원문 **`Batch 승인`**으로 사전 일괄 승인된 상태다.
- **Stage:** 1 / 4. Stage 1만 수행했으며 Stage 2는 착수하지 않았다.

## 1. 범위와 변경

- 신규 테스트 1개만 추가했다: `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/SolidCacheKeyContractTest.java`.
- 프로덕션 엔티티·DBML·리소스·의존성·`build.gradle`은 변경하지 않았다.
- 테스트 소유 미러 엔티티는 같은 파일 안에 두었다.
  - `CurrentMappingMirrorEntity`: `AbstractSolidCacheEntity`를 상속해 단독 `key_hash` 유니크와 하위 테이블의 복합 유니크 `(cache_group, key_hash, cache_key)`가 함께 생성되는 현재 매핑을 재현한다.
  - `HashOnlyLookupMirrorEntity`: 단독 `key_hash` 유니크가 제거된 중간 상태를 재현하는 테스트 전용 대조군이다. 현재 매핑에서는 단독 유니크가 해시 충돌 행을 거부하므로, 해시 단독 조회의 다중 행 모호성은 현재 테이블에서 표면화되지 않는다. 이 대조군은 그 잠재 모호성을 고정하기 위한 것이며, 개정 설계의 `cache_key` 유니크를 단언하지 않는다. 이는 구현계획서 Stage 1 6항의 승인된 특성화 방식이다.

## 2. 사전 dry-run과 기준선

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run --console=plain` | 0 | `BUILD SUCCESSFUL` |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.entity.SolidCacheKeyContractTest --dry-run --console=plain` | 0 | `BUILD SUCCESSFUL` |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run --console=plain` | 0 | `BUILD SUCCESSFUL` |
| `./gradlew :now-share:now-share-persistence-jpa:compileJava --dry-run --console=plain` | 0 | `BUILD SUCCESSFUL` |

편집 전 기준선을 새로 측정했다. 과거 97건은 역사적 참고치이며 기준선 근거로 사용하지 않았다.

| 기준선 명령 | 종료 코드 | JUnit 결과 |
| --- | --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:test --console=plain` | 0 | 97건, 실패 0, 오류 0, 건너뜀 0 (8개 테스트 클래스) |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --console=plain` | 0 | `BUILD SUCCESSFUL` |
| `./gradlew :now-share:now-share-persistence-jpa:compileJava --console=plain` | 0 | `BUILD SUCCESSFUL` |

## 3. 제약 집합 증거

`DatabaseMetaData.getIndexInfo`로 H2의 실제 유일 인덱스를 읽어 컬럼 집합으로 단언했다. 진단 실행에서 확인한 실제 값은 다음과 같다.

```text
CURRENT_UNIQUE_INDEXES={CONSTRAINT_INDEX_A=[key_hash], PRIMARY_KEY_A=[cache_id], UK_TEST_SOLID_CACHE_CURRENT_KEY_INDEX_A=[cache_group, key_hash, cache_key]}
HASH_ONLY_UNIQUE_INDEXES={PRIMARY_KEY_AF=[cache_id], UK_TEST_SOLID_CACHE_HASH_ONLY_LOOKUP_KEY_INDEX_A=[cache_group, key_hash, cache_key]}
```

- 현재 매핑 미러에는 `(key_hash)` 단독 유니크와 `(cache_group, key_hash, cache_key)` 복합 유니크가 **동시에** 존재한다.
- 현재 매핑 미러에는 `(cache_key)` 단독 유니크가 아직 없다.
- 해시 단독 대조군에는 복합 유니크만 있고 `(key_hash)` 단독 유니크는 없다.

교차 그룹 저장과 해시 충돌 저장은 모두 다음 H2 제약 위반으로 거부되었다.

```text
Unique index or primary key violation: "PUBLIC.CONSTRAINT_A INDEX PUBLIC.CONSTRAINT_INDEX_A ON PUBLIC.TEST_SOLID_CACHE_CURRENT(KEY_HASH NULLS FIRST) VALUES ( /* 1 */ 7312004991 )"
```

이는 두 실패가 복합 유니크가 아니라 단독 `key_hash` 유니크 때문임을 보여 준다. 실패 후 해당 테이블 행 수는 1로 유지되었다.

## 4. 테스트 및 검증 결과

- 최초 Spotless 검사는 새 테스트의 포맷 위반 1건으로 종료 코드 1이었다. `spotlessApply`나 포매터 CLI를 사용하지 않고, Spotless가 제시한 포맷으로 해당 줄을 수동 수정한 뒤 재실행해 종료 코드 0을 확인했다.
- 최종 Spotless를 테스트 실행 전에 수행했고, 이후 소스를 변경하지 않았다.

| 검증 | 종료 코드 | 결과 |
| --- | --- | --- |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --console=plain` | 0 | `BUILD SUCCESSFUL` |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.entity.SolidCacheKeyContractTest --console=plain` | 0 | 4건, 실패 0, 오류 0, 건너뜀 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --console=plain` | 0 | 101건, 실패 0, 오류 0, 건너뜀 0 |
| `./gradlew :now-share:now-share-persistence-jpa:compileJava --console=plain` | 0 | `BUILD SUCCESSFUL` (변경 없음, 기준선과 동일) |

최종 JUnit 식별자는 다음과 같다.

- `SolidCacheKeyContractTest.currentMappingCreatesStandaloneHashUniqueAndCompositeUnique()`
- `SolidCacheKeyContractTest.currentMappingRejectsSameKeyInDifferentGroups()`
- `SolidCacheKeyContractTest.currentMappingRejectsDifferentKeysSharingOneKeyHash()`
- `SolidCacheKeyContractTest.hashOnlyLookupIsAmbiguousWhenStandaloneHashUniqueIsAbsent()`

기준선 대비 전체 건수는 97 → 101(+4)이며, 신규 실패 0·오류 0·건너뜀 0이다. 기존 테스트의 실패·오류·건너뜀도 0으로 기준선을 초과하지 않았다.

## 5. 위험과 한계

- H2에서 확인한 결과이며, MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미는 이 검증으로 보장되지 않는다.
- 현재 매핑은 단독 `key_hash` 유니크로 해시 충돌 행 자체를 거부하므로, 해시 단독 조회의 다중 행 모호성은 현재 테이블에서 발생하지 않는다. 이 보고서는 그 잠재 모호성을 테스트 전용 대조군으로 고정했으며, 개정 설계의 최종 제약을 Stage 1에서 단언하지 않는다.
- `now-share` 모듈은 이번 Stage에서 변경하지 않았다. 컴파일만 확인했으며 해당 모듈 테스트 작업은 실행하지 않았다.
- 관리자 서버 테스트, `GenTest`, 전체 스위트, `build` 작업, Graphify, 커밋 외 원격·외부 작업은 수행하지 않았다.

## 6. 다음 단계

- Stage 1 테스트와 이 보고서를 Stage 1 커밋으로 남긴다.
- Stage 1은 Batch 사전 일괄 승인과 검증 통과로 자동 승인 처리한다.
- Stage 2는 착수하지 않으며, 상위 조정 후 진행한다.
