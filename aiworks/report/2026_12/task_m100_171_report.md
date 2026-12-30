# 최종 결과보고서 — Solid Cache 키 계약 정합화 (논리 키 `cache_key` 단독)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #171 (상위 #165, JPA-10), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task171` / `334531c07`
- **작성일:** 2026-12-04
- **상태:** 최종 승인·`local/devel` 통합(`056c8e75c`) 완료. TTL millis 정정(`456bd6a41`) 반영. 원격 push·Issue 종료는 별도 승인 대기.

## 1. 결론

Solid Cache의 논리 키를 `cache_key` 단독 전역 유일로 정합화하고, `key_hash`를 비유일 조회 보조 인덱스로 한정했다. 공유 저장소·어댑터의 조회·삭제는 `(key_hash, cache_key)`를 함께 사용해 `Optional` 단일 행 계약을 유지한다. 관리자 MERGE와 MySQL/MariaDB UPSERT는 `cache_group`을 마지막 기록자의 무효화 태그로 갱신하며, DBML·매뉴얼·용어집도 같은 계약으로 정합화했다.

## 2. 승인 근거

- 수행계획서·Batch Stage 1~4: 2026-12-04 원문 **`Batch 승인`**.
- 구현계획서 v1·소스 수정 범위: 2026-12-04 원문 **`승인`**.
- Stage 2·3 설계 유지: 2026-12-04 원문 **`2·3 설계를 그대로 유지`**.
- ignored graphify 예산 예외: 2026-12-04 원문 **`제외`**. Git-ignored local `graphify-out/` cache/manifest에 한정하며 HTML 생성·산출물 커밋은 금지한다.

## 3. 단계별 결과와 커밋

| Stage | 내용 | 커밋 |
| --- | --- | --- |
| Stage 1 | 현재 매핑의 제약 집합·교차 그룹·해시 충돌·해시 단독 조회 모호성 특성화 | `efc4eb34f` |
| Stage 2 | `cache_key` 유니크 + `key_hash` 비유일 인덱스, `(key_hash, cache_key)` 조회·삭제, 계약 테스트 갱신 | `798471fd2` |
| Stage 3 | 관리자 MERGE·MySQL/MariaDB `cache_group` 갱신, DBML 정합화 | `c10e4397e` |
| Stage 4 | 매뉴얼 §21·용어집 `keyHash`·구현계획서 문서 정합화, 안정화 회귀, Graphify, Stage 4 보고서 | `3cb9ceeb1` |
| 후속 | TTL 조회 시각을 epoch millis로 정정 (`findActive`의 `currentSecond` → `currentTime`) | `456bd6a41` |

## 4. 주요 변경

- `AbstractSolidCacheEntity`의 `key_hash` 단독 `unique = true` 제거.
- `ShareSolidCacheEntity`·`ShareDbCacheEntity`를 `cache_key` 유니크 + `key_hash` 비유일 인덱스로 변경.
- `ShareSolidCacheJPARepository`·`ShareDbCacheJPARepository`와 어댑터의 조회·삭제를 `(key_hash, cache_key)`로 변경. 공개 `ShareSolidCacheInterService.get/evict`, `CmSolidCache`, `AbstractLocalSolidCache` 시그니처는 유지.
- `db.query.common.xml` MERGE는 `(key_hash, cache_key)`로 매칭하고 `cache_group`을 갱신. MySQL/MariaDB는 `cache_group = VALUES(cache_group)` 추가.
- `share.dbml` 두 캐시 테이블을 `cache_key` 유니크 + `key_hash` 비유일 인덱스로 정합화.
- `persistence-jpa-guide.md` §21에 키·그룹 계약, `removeByGroup`의 근사성, `DefaultSharePersistCacheInterService`의 엄격한 그룹 처리, 운영 DDL 별도 승인을 기록.
- `docs/specs/now-share/GLOSSARY.md`의 `keyHash` entry만 파생 비유일 조회 인덱스·논리 키 `cacheKey`로 정정.
- TTL 조회 시각 정정: `ShareSolidCacheJPAdapterRepository.java:190`과 `ShareDbCacheJPAdapterRepository.java:189`가 `findActive`에 `DateUtil.currentTime()`(epoch millis)을 전달한다. `expires_at`도 epoch millis이므로 읽기 시점 TTL 비교가 정상화되었다. (커밋 `456bd6a41`)

## 5. 검증

- `:now-cm:now-cm-data-jpa:test --tests ...SolidCacheKeyContractTest --rerun-tasks` → exit 0, **5건 / 실패 0 / 오류 0 / 건너뜀 0**.
- `:now-cm:now-cm-data-jpa:test --rerun-tasks` → exit 0, **102건 / 실패 0 / 오류 0 / 건너뜀 0**.
- `:now-cm:now-cm-data-jpa:spotlessJavaCheck` → exit 0 (테스트 실행 전 수행).
- `:now-share:now-share-persistence-jpa:compileJava` → exit 0.
- Stage 3 XML 3개: `Properties.loadFromXML` 파싱, `query.solid.cache.upsert` 키·8개 placeholder·`cache_group` 갱신 확인, `xmllint --noout` exit 0.
- Stage 3 DBML: 두 테이블만 변경, 나머지 byte-identical, `cache_key` 유니크·`key_hash` 비유일 인덱스 확인.
- Graphify: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` exit 0, ignored **2,937** files, HTML **0**, tracked **0**, 산출물 커밋 없음.
- TTL 정정 후 `:now-cm:now-cm-data-jpa:test` → exit 0, **102건 / 실패 0 / 오류 0 / 건너뜀 0**; `:now-share:now-share-persistence-jpa:compileJava` → exit 0.
- TTL 수정은 코드 수준 검증과 컴파일로 확인했으나, `now-share` 모듈에는 테스트 타깃이 없어 read-time TTL 동작의 자동 회귀 테스트는 아직 없다.

JUnit 식별자:

- `SolidCacheKeyContractTest.revisedMappingCreatesCacheKeyUniqueAndNonUniqueHashIndex()`
- `SolidCacheKeyContractTest.revisedMappingRejectsSameCacheKeyInDifferentGroups()`
- `SolidCacheKeyContractTest.revisedMappingUpdatesGroupTagOnExistingRow()`
- `SolidCacheKeyContractTest.revisedMappingAllowsSameHashAndRequiresKeyPairLookup()`
- `SolidCacheKeyContractTest.revisedMappingKeyPairDeleteRemovesOnlyTargetRow()`

## 6. 예산

- tracked/task 파일: **22 / 40** (Stage 1~4, 최종 보고서, 오늘 할 일).
- 커밋: **7 / 8** (Stage 1~4, 최종 보고서, 오늘 할 일, TTL 정정).
- ignored `graphify-out/`: 2,937개. 2026-12-04 `제외` 승인으로 `max_files` 계산에서 제외. HTML 생성·산출물 커밋 금지는 유지.

## 7. 별도 승인 후속 항목

1. **운영 DDL·중복 사전 점검:** 기존 데이터베이스에 단독 `key_hash` 유니크 제거, `cache_key` 유니크 추가, `key_hash` 비유일 인덱스 추가를 적용하려면 기존 `cache_key`·`key_hash` 중복을 사전 점검하고 별도 승인을 받아야 한다. 이번 변경은 코드·DBML 정합화만 수행했다.
2. **`DefaultSharePersistCacheInterService` 그룹 조회:** `DefaultSharePersistCacheInterService.java:36`은 매핑된 `cacheGroup` 속성이 아니라 `groupId` 컬럼으로 `SearchParam`을 만들고, `:53`의 `key.startsWith(groupId)`와 `:57`의 prefix substring으로 그룹을 판별한다. 이 서비스는 HTTP 파라미터와 키 쌍을 저장해 재생성 가능한 캐시가 아니므로 그룹 처리 오류가 데이터 유실로 이어질 수 있다. 별도 승인 후 정합화가 필요하다.
3. **read-time TTL 자동 회귀 테스트 부재:** TTL millis 정정은 코드 수준 검증과 컴파일로 확인했지만, `now-share` 모듈에 테스트 타깃이 없어 읽기 시점 TTL 동작을 검증하는 자동 회귀 테스트가 없다. 별도 후속이 필요하다.
4. **해시 충돌 확률:** `key_hash`는 64-bit이므로 충돌 확률은 대략 `N² / (2·2^64)`로 무시할 수준이다. 그럼에도 개정 설계는 `cache_key` 유니크와 `(key_hash, cache_key)` 조회·삭제로 충돌 여부와 무관하게 안전하다.

## 8. 위험과 한계

- H2는 MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미를 증명하지 않는다. Stage 3 SQL 검증은 XML 파싱·placeholder·문자열 정적 검사다.
- `now-share` 모듈에는 테스트 소스와 승인된 테스트 의존성이 없어 실제 저장소 JPQL과 read-time TTL 동작을 실행 검증하지 않았다. 컴파일과 `now-cm-data-jpa` 미러 계약 테스트로 확인했으며, TTL 동작의 자동 회귀 테스트 부재는 별도 후속으로 남긴다.
- 운영 DDL·마이그레이션은 수행하지 않았다.
- 관리자 서버 테스트, `GenTest`, 전체 스위트, `build` 작업은 수행하지 않았다.

## 9. 최종 승인 요청

- 최종 결과보고서 승인 및 `local/devel` 통합은 완료되었다. TTL 정정은 `456bd6a41`로 반영했다.
- 원격 push·Issue 종료는 각각 별도 승인 대상이며 수행하지 않았다.
