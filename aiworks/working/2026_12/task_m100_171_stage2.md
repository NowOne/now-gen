# Stage 2 완료보고서 — Solid Cache 키 계약 정합화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #171 (상위 #165, JPA-10), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task171` / `334531c07`
- **작성일:** 2026-12-04
- **승인 근거:** 작업지시자의 2026-12-04 원문 **`승인`**으로 Stage 2 실행이 승인되었다. 수행계획서 정밀 설계와 Batch Stage 1~4는 2026-12-04 원문 **`Batch 승인`**으로 사전 일괄 승인된 상태다.
- **Stage:** 2 / 4. Stage 2만 수행했으며 Stage 3은 착수하지 않았다.

## 1. 변경 범위

§5 허용 목록 안에서 다음 8개 운영·테스트 파일과 이 보고서를 변경했다.

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java`
  - `key_hash` 컬럼의 단독 `unique = true`만 제거했다. 컬럼명·타입·nullable은 유지했다.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareSolidCacheEntity.java`
  - 복합 유니크 `(cache_group, key_hash, cache_key)`를 `cache_key` 단독 유니크로 교체했다.
  - `key_hash` 비유일 인덱스 `idx_share_solid_cache_key_hash`를 추가하고 기존 만료 인덱스를 유지했다.
  - 유니크 제약 이름 `uk_share_solid_cache_key`는 유지했다.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareDbCacheEntity.java`
  - 같은 규칙으로 `uk_share_db_cache_key`를 `cache_key` 단독 유니크로 바꾸고 `key_hash` 비유일 인덱스 `idx_share_db_cache_key_hash`를 추가했다.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareSolidCacheJPARepository.java`
  - `findByKey(keyHash, cacheKey)`, `findActive(keyHash, cacheKey, now)`로 키 쌍을 조건에 추가했다.
  - `deleteByKeyHash`를 `deleteByKeyHashAndCacheKey(keyHash, cacheKey)`로 교체했다.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareDbCacheJPARepository.java`
  - 같은 규칙으로 조회·삭제 메서드를 교체했다.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareSolidCacheJPAdapterRepository.java`
  - `getIdByKey`·`getValueByKey`가 키 바이트를 조회 전에 계산해 `(key_hash, cache_key)`로 조회하도록 바꿨다.
  - `removeByKey`가 키 바이트를 계산해 키 쌍 삭제를 호출하도록 바꿨다.
  - 기존 `ByteUtil.equals` 방어 비교와 공개 시그니처는 유지했다.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java`
  - 같은 규칙으로 세 메서드만 바꿨다.
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/SolidCacheKeyContractTest.java`
  - 개정 매핑 미러와 개정 계약 단언으로 갱신했다. Stage 1 기준선은 클래스 Javadoc과 Stage 1 보고서에 보존했다.

프로덕션 공개 API(`ShareSolidCacheInterService.get/evict`, `CmSolidCache`, `AbstractLocalSolidCache`) 시그니처는 변경하지 않았다. DBML·리소스·의존성·`build.gradle`도 변경하지 않았다.

## 2. 호출 지점 열거

변경한 저장소 메서드의 전체 호출 지점을 검색했다.

```text
grep -rn "findByKey\|findActive\|deleteByKeyHash" --include=*.java .
```

결과는 다음 두 어댑터뿐이며, 다른 모듈과 Share GraphQL 컨트롤러에는 직접 호출이 없다.

- `ShareSolidCacheJPAdapterRepository.java:169` — `findByKey(keyHash, keyBytes)`
- `ShareSolidCacheJPAdapterRepository.java:190` — `findActive(keyHash, keyBytes, now)`
- `ShareSolidCacheJPAdapterRepository.java:227` — `deleteByKeyHashAndCacheKey(keyHash, keyBytes)`
- `ShareDbCacheJPAdapterRepository.java:168` — `findByKey(keyHash, keyBytes)`
- `ShareDbCacheJPAdapterRepository.java:189` — `findActive(keyHash, keyBytes, now)`
- `ShareDbCacheJPAdapterRepository.java:224` — `deleteByKeyHashAndCacheKey(keyHash, keyBytes)`

두 어댑터 모두 원본 `key` 문자열을 보유하고 기존에 `getBytes(key)`로 캐시 키 바이트를 계산하고 있었다. 따라서 새 파라미터는 각 호출 지점에서 추가 공개 계약 변경 없이 공급 가능하다. `ShareSolidCacheJPARepository`·`ShareDbCacheJPARepository` 타입 참조도 두 어댑터에만 존재한다.

## 3. 변경된 제약 집합 증거

JDBC `DatabaseMetaData.getIndexInfo`로 개정 매핑 미러의 실제 H2 인덱스를 읽었다. 진단 실행에서 확인한 값은 다음과 같다.

```text
REVISED_INDEXES={
  IDX_TEST_SOLID_CACHE_REVISED_EXPIRES=IndexDefinition[columns=[expires_at], unique=false],
  IDX_TEST_SOLID_CACHE_REVISED_KEY_HASH=IndexDefinition[columns=[key_hash], unique=false],
  PRIMARY_KEY_A=IndexDefinition[columns=[cache_id], unique=true],
  UK_TEST_SOLID_CACHE_REVISED_KEY_INDEX_A=IndexDefinition[columns=[cache_key], unique=true]
}
```

- `(cache_key)` 단독 유니크가 존재한다.
- `(key_hash)` 단독 유니크는 존재하지 않는다.
- `(cache_group, key_hash, cache_key)` 복합 유니크는 존재하지 않는다.
- `(key_hash)` 비유일 인덱스가 존재한다.

같은 캐시 키를 서로 다른 그룹에 저장한 경우의 H2 위반 메시지는 다음과 같다.

```text
Unique index or primary key violation: "PUBLIC.UK_TEST_SOLID_CACHE_REVISED_KEY INDEX PUBLIC.UK_TEST_SOLID_CACHE_REVISED_KEY_INDEX_A ON PUBLIC.TEST_SOLID_CACHE_REVISED(CACHE_KEY NULLS FIRST) VALUES ( /* 1 */ X'7368617265642d6b6579' )"
```

즉 그룹과 무관하게 `cache_key` 유니크가 두 번째 행을 거부하며, `key_hash` 단독 유니크 때문이 아니다.

## 4. 테스트 갱신과 Stage 1 기준선 보존

개정 계약을 검증하는 테스트 5건으로 갱신했다.

- `revisedMappingCreatesCacheKeyUniqueAndNonUniqueHashIndex()`
  - `cache_key` 유니크, `key_hash` 비유일 인덱스, `key_hash` 단독 유니크·복합 유니크 부재를 단언한다.
- `revisedMappingRejectsSameCacheKeyInDifferentGroups()`
  - 같은 키를 다른 그룹에 저장하면 `cache_key` 유니크 위반이 발생하고 행이 하나만 남는지 확인한다.
- `revisedMappingUpdatesGroupTagOnExistingRow()`
  - 기존 행의 그룹 태그가 마지막 기록자 그룹으로 갱신되고 행은 하나로 유지되는지 확인한다.
- `revisedMappingAllowsSameHashAndRequiresKeyPairLookup()`
  - 같은 해시·서로 다른 키 두 행이 공존하고, 해시 단독 조회는 2행을 반환해 `NonUniqueResultException`이 발생하며, `(key_hash, cache_key)` 조회는 정확히 1행을 반환하는지 확인한다.
- `revisedMappingKeyPairDeleteRemovesOnlyTargetRow()`
  - 키 쌍 삭제가 대상 1행만 지우고, 해시 단독 삭제는 같은 해시의 두 행을 모두 지우는 부정 통제를 확인한다.

Stage 1의 현재 매핑 특성화(단독 `key_hash` 유니크 + 복합 유니크, 교차 그룹·해시 충돌 거부, 해시 단독 조회 모호성)는 삭제하지 않았다. 테스트 클래스 Javadoc에 Stage 1 커밋 `efc4eb34f`와 함께 기준선으로 기록했고, [Stage 1 보고서](task_m100_171_stage1.md)도 그대로 보존했다. 개정 미러가 해시 충돌 행을 허용하므로 Stage 1의 테스트 전용 대조군 엔티티는 제거했지만, 그 증거와 단언은 개정 테스트 5건과 문서로 유지했다.

## 5. 검증 결과

| 검증 | Exit | 결과 |
| --- | ---: | --- |
| `:now-cm:now-cm-data-jpa:test --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:test --tests ...SolidCacheKeyContractTest --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-share:now-share-persistence-jpa:compileJava --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` (최종) | 0 | 테스트 실행 전 수행, 이후 소스 변경 없음 |
| `:now-cm:now-cm-data-jpa:test --tests ...SolidCacheKeyContractTest` | 0 | **5건 / 실패 0 / 오류 0 / 건너뜀 0** |
| `:now-cm:now-cm-data-jpa:test` (전체 모듈) | 0 | **102건 / 실패 0 / 오류 0 / 건너뜀 0** |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | `BUILD SUCCESSFUL` |

- Stage 1 최종 101건(대상 4건) → Stage 2 최종 102건(대상 5건). 실패·오류·건너뜀은 모두 0이다.
- 편집 전 기준선 97건 대비 신규 실패 0, 기준선 초과 실패 0이다.
- 최초 Spotless 검사는 새 테스트의 포맷 위반 2건으로 exit 1이었다. `spotlessApply`/포매터 CLI 없이 제안된 포맷으로 수동 수정한 뒤 최종 Spotless exit 0을 확인했다.
- Stage 2 dry-run은 편집 전이 아니라 최종 검증 전에 수행했다. 실제 편집 전에는 동일 명령의 dry-run을 별도로 실행하지 않았으며, 이는 이번 Stage의 절차상 생략이다.

## 6. 위험과 한계

- `now-share` 모듈에는 테스트 소스와 승인된 테스트 의존성이 없어 실제 저장소 JPQL을 실행하지 않았다. 컴파일과 정적 검토, `now-cm-data-jpa` 미러 계약 테스트로 확인했으며, 이 한계는 남아 있다.
- H2 결과이며 MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미는 이 검증으로 보장되지 않는다.
- 운영 DDL(단독 `key_hash` 유니크 제거, `cache_key` 유니크 추가, `key_hash` 비유일 인덱스 추가)은 이번 Stage에서 수행하지 않았다. 별도 승인 후속이다.
- 관리자 서버 테스트, `GenTest`, 전체 스위트, `build` 작업, Graphify는 수행하지 않았다.

## 7. 다음 단계

- Stage 2 변경과 이 보고서를 Stage 2 커밋으로 남긴다.
- Stage 2는 Batch 사전 일괄 승인과 검증 통과로 자동 승인 처리한다.
- Stage 3은 착수하지 않으며, 상위 조정 후 진행한다.
