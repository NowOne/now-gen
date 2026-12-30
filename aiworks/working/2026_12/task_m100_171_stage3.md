# Stage 3 완료보고서 — 관리자 SQL·DBML 정합화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #171 (상위 #165, JPA-10), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task171` / `334531c07`
- **작성일:** 2026-12-04
- **승인 근거:** 작업지시자의 2026-12-04 원문 **`승인`**으로 Stage 3 실행이 승인되었다. 수행계획서 정밀 설계와 Batch Stage 1~4는 2026-12-04 원문 **`Batch 승인`**으로 사전 일괄 승인된 상태다.
- **Stage:** 3 / 4. Stage 3만 수행했으며 Stage 4는 착수하지 않았다.

## 1. 변경 범위

§5 허용 목록 안에서 다음 4개 파일만 변경했다. Java 소스·의존성·`build.gradle`은 변경하지 않았다.

- `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml`
  - Solid Cache MERGE의 `ON` 절을 `target.key_hash = source.key_hash AND target.cache_key = source.cache_key`로 바꿨다.
  - `WHEN MATCHED`의 UPDATE SET에 `target.cache_group = source.cache_group`을 추가했다.
  - 기존 `[solid_cache_name]` placeholder와 컬럼 바인딩, INSERT 절, 다른 쿼리는 그대로 유지했다.
- `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.mysql.xml`
  - Solid Cache `ON DUPLICATE KEY UPDATE`에 `cache_group = VALUES(cache_group)`를 추가했다.
  - 다른 statement와 placeholder는 변경하지 않았다.
- `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.mariadb.xml`
  - MySQL과 같은 한 줄을 추가했다.
- `docs/db/dbml/share.dbml`
  - `now_share_db_cache`·`now_share_solid_cache` 두 테이블만 수정했다.
  - `(cache_group, key_hash, cache_key)` 복합 유니크를 `(cache_key)` 유니크로 교체하고, `(key_hash)` 비유일 인덱스 `idx_share_db_cache_key_hash` / `idx_share_solid_cache_key_hash`를 추가했다.
  - `key_hash`는 xx3 64-bit 파생 해시이며 비유일 조회 보조 인덱스, `cache_key`는 논리 키이며 전역 유일, `cache_group`은 마지막 기록자의 무효화 태그임을 column note와 table note에 기록했다.
  - `removeByGroup(group)`이 현재 해당 그룹 태그가 붙은 행만 삭제하므로 그룹 간 공유 키의 evict는 근사적이며, 캐시 레벨 miss만 만들고 원본에는 영향을 주지 않는다는 점도 table note에 유지했다.

## 2. XML 검증 증거

### 2.1 Java `Properties.loadFromXML` 파싱

세 파일을 Java `Properties.loadFromXML`로 파싱하고 `query.solid.cache.upsert` 키의 SQL을 검사했다.

```text
PASS db.query.common.xml has key query.solid.cache.upsert
PASS db.query.common.xml contains placeholder :cacheid ... :expiresat (8개)
PASS db.query.common.xml uses [solid_cache_name] MERGE
PASS db.query.common.xml matches key_hash
PASS db.query.common.xml matches cache_key
PASS db.query.common.xml does not match cache_group in ON
PASS db.query.common.xml refreshes cache_group in WHEN MATCHED
PASS db.query.mysql.xml has key query.solid.cache.upsert
PASS db.query.mysql.xml contains placeholder :cacheid ... :expiresat (8개)
PASS db.query.mysql.xml uses [solid_cache_name] INSERT
PASS db.query.mysql.xml has ON DUPLICATE KEY UPDATE
PASS db.query.mysql.xml refreshes cache_group with VALUES(cache_group)
PASS db.query.mariadb.xml has key query.solid.cache.upsert
PASS db.query.mariadb.xml contains placeholder :cacheid ... :expiresat (8개)
PASS db.query.mariadb.xml uses [solid_cache_name] INSERT
PASS db.query.mariadb.xml has ON DUPLICATE KEY UPDATE
PASS db.query.mariadb.xml refreshes cache_group with VALUES(cache_group)
ALL XML PROPERTIES CHECKS PASSED
```

검사한 placeholder는 `:cacheId`, `:keyHash`, `:cacheKey`, `:cacheGroup`, `:cacheValue`, `:byteSize`, `:insertTime`, `:expiresAt` 8개다.

### 2.2 XML well-formedness

```text
xmllint --noout db.query.common.xml db.query.mysql.xml db.query.mariadb.xml
exit 0
```

### 2.3 변경 범위

`git diff`는 세 XML의 Solid Cache `query.solid.cache.upsert` entry에만 머물렀다. 다른 쿼리 entry는 변경되지 않았다.

## 3. DBML 검증 증거

설치된 DBML CLI가 없으므로 정적 검사로 확인했다.

```text
PASS now_share_db_cache: cache_key unique, key_hash non-unique index, notes
PASS now_share_solid_cache: cache_key unique, key_hash non-unique index, notes
PASS rest of share.dbml byte-identical outside the two table blocks
```

`share.dbml`의 변경 hunk는 두 캐시 테이블 범위에만 존재한다.

```text
@@ -538,3 +538,3 @@ Table now_share_db_cache {
@@ -547,2 +547,4 @@ Table now_share_db_cache {
@@ -557 +559,2 @@ Table now_share_db_cache {
@@ -559,0 +563,2 @@ Table now_share_db_cache {
@@ -578,3 +583,3 @@ Table now_share_solid_cache {
@@ -587,2 +592,4 @@ Table now_share_solid_cache {
@@ -597 +604,2 @@ Table now_share_solid_cache {
@@ -599,0 +608,2 @@ Table now_share_solid_cache {
```

## 4. 회귀 검증

| 검증 | Exit | 결과 |
| --- | ---: | --- |
| `:now-cm:now-cm-data-jpa:test --dry-run` | 0 | `BUILD SUCCESSFUL` |
| 대상 테스트 `--dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-share:now-share-persistence-jpa:compileJava --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 테스트 실행 전 수행, 이후 Java 소스 변경 없음 |
| `SolidCacheKeyContractTest` | 0 | **5건 / 실패 0 / 오류 0 / 건너뜀 0** |
| `:now-cm:now-cm-data-jpa:test` 전체 | 0 | **102건 / 실패 0 / 오류 0 / 건너뜀 0** |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | `BUILD SUCCESSFUL` |

JUnit 식별자는 Stage 2와 동일하다.

- `SolidCacheKeyContractTest.revisedMappingCreatesCacheKeyUniqueAndNonUniqueHashIndex()`
- `SolidCacheKeyContractTest.revisedMappingRejectsSameCacheKeyInDifferentGroups()`
- `SolidCacheKeyContractTest.revisedMappingUpdatesGroupTagOnExistingRow()`
- `SolidCacheKeyContractTest.revisedMappingAllowsSameHashAndRequiresKeyPairLookup()`
- `SolidCacheKeyContractTest.revisedMappingKeyPairDeleteRemovesOnlyTargetRow()`

Stage 2 대비 Java 소스가 바뀌지 않았으므로 기준선 102건(대상 5건)과 동일하며, 신규 실패·오류·건너뜀은 0이다.

## 5. 운영 DDL 후속 — 별도 승인 필요

다음 운영 DDL·마이그레이션은 이번 Stage에서 수행하지 않았다. **별도 승인 후속 작업**으로 기록한다.

- 기존 데이터베이스의 단독 `key_hash` 유니크 제거(실제 제약 이름 확인 포함).
- `cache_key` 유니크 추가.
- `key_hash` 비유일 인덱스 추가.
- 기존 `cache_key`·`key_hash` 중복 존재 여부 사전 점검.

## 6. 위험과 한계

- **H2는 MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미를 증명하지 않는다.** 이번 검증은 XML 파싱·placeholder·SQL 문자열 정적 검사이며, 운영 DB 방언의 충돌·갱신 동작을 보장하지 않는다.
- 관리자 서버 테스트 작업, `GenTest`, 전체 스위트, `build` 작업은 수행하지 않았다.
- DBML은 DBML CLI가 없어 정적 구조 검사와 diff 범위 확인으로 검증했다.
- Java 소스·의존성·`build.gradle`·그 밖의 리소스는 변경하지 않았다.

## 7. 다음 단계

- Stage 3 변경과 이 보고서를 Stage 3 커밋으로 남긴다.
- Stage 3은 Batch 사전 일괄 승인과 검증 통과로 자동 승인 처리한다.
- Stage 4는 착수하지 않으며, 상위 조정 후 진행한다.
