# Stage 1 완료보고서 — 기준선과 캐시 TTL·키 계약 회귀 테스트 (#175)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #175 (상위 #165 JPA-09 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task175` / `8cc66d82e`
- **단계:** Stage 1 / 4 (기준선 + 회귀 테스트 작성 + 현재 동작 확인)
- **실행일:** 2026-12-04
- **상태:** 완료. **프로덕션 소스는 수정하지 않았다.**

## 1. 선행 상태 확인

- **수락 조건 1(테스트 타깃 구성)은 #174에서 이미 충족**되어 있다. `now-share/now-share-persistence-jpa/build.gradle`에 JUnit Jupiter·Mockito·`spring-boot-starter-data-jpa`·H2 테스트 의존성이 있고 `src/test`가 존재한다. 이번 작업은 **수락 조건 2·3(회귀 테스트)** 에 집중했다.
- **현재 코드 확인:** `DateUtil.currentTime()` = `Instant.now().toEpochMilli()`(밀리초)이고, 두 어댑터의 만료 조회는 `findActive(keyHash, keyBytes, DateUtil.currentTime())`다. #171의 단위 정정이 반영돼 있으나 **자동 회귀로 고정되어 있지 않았던** 것이 이번 작업의 출발점이다.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-persistence-jpa:test` (기준선) | 0 | **3건** / 실패 0 / 오류 0 / 건너뜀 0 (#174의 그룹 조회 테스트) |
| `:now-share:now-share-inter-default:test` (기준선) | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | 1 (기존 실패) | 위반 **5개 파일** — 4개는 #171 유래 메인 소스, 1개는 #174에서 생성된 `ShareDbCacheGroupQueryTest.java`(미사용 import) |
| `:now-share:now-share-persistence-jpa:test` (신규 테스트 포함) | 0 | **18건** / 실패 0 / 오류 0 / 건너뜀 0 (TTL 8 + 키 계약 7 + 기존 3) |

## 3. 새로 작성한 회귀 테스트

### 3.1 테스트 하네스 `ShareCacheJpaTestSupport`

- 격리 인메모리 H2 + `LocalContainerEntityManagerFactoryBean` + `HibernateJpaVendorAdapter` + `PersistenceManagedTypes` + `create-drop`. **실제** `ShareDbCacheEntity`·`ShareSolidCacheEntity`를 매핑하고, **실제** 두 어댑터를 `JpaRepositoryFactory`로 구성해 사용한다(미러 엔티티 아님).
- H2 인덱스 메타데이터 조회 헬퍼(JDBC `getIndexInfo`), 엔티티 저장 헬퍼, 16바이트 ID 생성 헬퍼를 제공한다.
- 어댑터 저장 경로는 네이티브 MERGE 전에 `flush()`를 호출하므로 **활성 트랜잭션**이 필요하다. 테스트는 어댑터를 직접 호출하므로(프록시 아님) 트랜잭션을 명시적으로 열고 닫는다.

### 3.2 TTL(만료) 회귀 테스트 `ShareCacheTtlContractTest` — 8건

| 케이스 | db cache | solid cache |
| --- | --- | --- |
| 만료된 항목(`expires_at` 경과)은 조회되지 않는다 | ✔ | ✔ |
| `expires_at`이 `null`(영구 저장)인 항목은 조회된다 | ✔ | ✔ |
| 만료 경계 — 아직 만료 전(현재 시각 직전)은 조회된다 | ✔ | — |
| 만료 경계 — 이미 만료(현재 시각 직후)은 조회되지 않는다 | ✔ | — |
| 저장되는 만료 시각의 단위가 **밀리초**다 | ✔ | ✔ |

- 밀리초 단위 검증은 저장 시각을 `before`/`after` 로 감싸 `expiresAt ∈ [저장시각 + ttlMillis]`를 확인하고, epoch 밀리초 스케일(`> 1e12`)인지 함께 확인한다.
- 만료 케이스는 저장 후 `expires_at`을 과거 시각으로 갱신해 만든다(어댑터의 TTL은 `> 0`일 때만 만료를 설정하므로 음수 TTL로는 만들 수 없다).

### 3.3 키 계약 회귀 테스트 `ShareCacheKeyContractTest` — 7건

| 케이스 | 내용 |
| --- | --- |
| DB Cache 유니크 제약 | `cache_key` 단독 유니크가 있고 `key_hash` 단독·복합 유니크는 없다 |
| Solid Cache 유니크 제약 | 동일 |
| `(key_hash, cache_key)` 조회 | 키·해시 쌍이 일치할 때만 조회된다(다른 키·다른 해시는 조회되지 않음) |
| Solid Cache 쌍 조회 | 동일 |
| `(key_hash, cache_key)` 삭제 | 해당 행만 지우고 다른 행은 남는다 |
| 그룹 태그 갱신 | 같은 키를 다른 그룹으로 재저장하면 **행은 하나**이고 `cache_group`은 **마지막 기록자 값**이 된다 |
| Solid Cache 그룹 태그 갱신 | 동일 |

## 4. 회귀 테스트가 계약 위반을 실제로 잡는지 확인(변이 검증)

테스트가 "통과하기만 하는" 무의미한 검증이 되지 않는지 확인하기 위해, **의도적으로 결함을 주입**하고 되돌렸다.

- 주입: `ShareDbCacheJPAdapterRepository`의 `findActive(...)` 인자를 `DateUtil.currentTime()`(밀리초) → **`DateUtil.currentSecond()`(초)** 로 변경.
- 결과: `expiredEntryIsNotReturnedFromDbCache`, `entryJustExpiredIsNotReturnedFromDbCache` **2건 실패**(만료된 항목이 조회됨을 검출).
- 복구: 변경을 되돌리고 전체 18건 재통과 확인.
- → **epoch 초/밀리초 불일치가 재발하면 이 테스트가 즉시 잡아낸다.**

## 5. 포맷 정리

- `spotlessJavaCheck` 위반 목록이 **5개 → 4개**로 줄었다.
  - `ShareDbCacheGroupQueryTest.java`(#174 생성 파일)의 미사용 static import 제거와 Palantir 포맷 적용.
  - **변경 전부터 위반이던 메인 소스 4개 파일(`ShareDbCacheEntity`, `ShareSolidCacheEntity`, `ShareDbCacheJPARepository`, `ShareSolidCacheJPARepository`)은 이번 범위 밖이므로 포매터를 모듈 단위로 적용한 뒤 원복해 기존 상태를 유지했다.**
- 이번에 만든 3개 테스트 파일은 위반 목록에 없다.

## 6. 변경 파일

- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheJpaTestSupport.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheKeyContractTest.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheGroupQueryTest.java` (포맷 정리만)
- `aiworks/plans/2026_12/task_m100_175.md`, `aiworks/plans/2026_12/task_m100_175_impl.md`

## 7. 위험·미해결 사항

- **upsert 검증은 H2 호환 MERGE 템플릿을 사용한다.** 운영 SQL(`db.query.common.xml`의 `query.solid.cache.upsert`)은 Oracle 계열 `MERGE INTO ... USING (VALUES ...)` 문법이라 H2에서 그대로 실행되지 않는다. 따라서 검증되는 것은 "어댑터가 그룹 태그를 갱신 경로에 전달하고, 동일 키 재저장 시 마지막 기록자 태그가 남는다"는 **의도 계약**까지이며, **운영 방언의 MERGE 실행 의미는 증명되지 않는다.**
- 격리 DB 검증은 H2 단일 스키마에 한정된다. 동시성·락·운영 데이터 상태는 보증 대상이 아니다.
- 메인 소스 4개 파일의 Spotless 위반은 여전히 남아 있다(후속 항목).

## 8. 다음 단계

**Stage 2 착수.** Stage 1에서 계약 위반이 발견되지 않았으므로 **프로덕션 수정 없이 계약 확정**으로 진행한다(두 어댑터의 대칭성과 문서화 대상 계약을 확정).
