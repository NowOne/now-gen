# 구현계획서 v1 — Solid Cache 키 계약 정합화 (논리 키 `cache_key` 단독)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #171 (상위 #165, JPA-10), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task171` / `334531c07`
- **작성일 / 분류:** 2026-12-04, HIGH / Full, `BUG_FIX`, `TEST`. 공유 엔티티 매핑, `now-share` 모듈, 관리자 SQL 자원, DBML 모델에 걸친 교차 모듈 변경이다.
- **승인 근거:** 작업지시자가 2026-12-04 원문 **`Batch 승인`**으로 [수행계획서 v1](task_m100_171.md)의 정밀 설계(논리 키 `cache_key` 단독, `key_hash`는 비유일 조회 보조, MySQL/MariaDB `cache_group` 갱신 포함)와 Batch Stage 1~4 사전 일괄 승인을 받았다. 수행계획서 개정도 이 승인과 함께 승인되었다. **이 구현계획서와 소스 수정 범위는 2026-12-04 원문 `승인`으로 승인되었다.**
- **추가 승인 근거 (2026-12-04):** 작업지시자 원문 **`2·3 설계를 그대로 유지`**로 Stage 2·3의 커밋된 설계(`cache_key` 전역 유일, `key_hash` 비유일 조회 인덱스, `(key_hash, cache_key)` 조회·삭제, common MERGE의 `cache_group` 갱신, MySQL/MariaDB `cache_group = VALUES(cache_group)`, DBML 논리 키 `cache_key`)를 그대로 유지하고, `docs/specs/now-share/GLOSSARY.md`의 `keyHash` 문서 정합화를 승인했다.
- **상태:** 승인 완료. Stage 4 문서 정합화·회귀·Graphify·보고를 진행한다.

## 1. Stage 1 — 사전 dry-run, 새 기준선, 제약 집합·실패 모드 특성화

1. **작업 트리 확인.** `git status --short`로 사용자 미커밋 변경을 확인한다. 이 작업에서 승인된 문서 변경 외의 충돌이 있으면 편집 전에 중단·보고한다. 기준 커밋이 `334531c07`인지 확인한다.
2. **사전 dry-run.** §5의 각 Gradle 명령에 `--dry-run`을 붙여 실행하고, 작업 그래프에 금지 작업(관리자 서버 테스트, `GenTest`, 전체 스위트, `build`, 자산 재생성)이 없는지 확인한다. dry-run 출력과 실제 실행 증거를 구분해 기록한다.
3. **새 기준선 측정.** `./gradlew :now-cm:now-cm-data-jpa:test`를 실제 실행해 **#171의 현재 기준선**을 측정한다. 과거 모듈 **97건은 역사적 참고치일 뿐 현재 기준선이 아니며**, 기준선·통과 근거로 인용하지 않는다. 이어 `:now-cm:now-cm-data-jpa:spotlessJavaCheck`와 `:now-share:now-share-persistence-jpa:compileJava`의 편집 전 상태를 측정한다. 하나라도 종료 코드가 0이 아니거나 실패가 있으면 **소스를 편집하지 않고 중단·보고**한다. 각 실행의 종료 코드와 JUnit 실행·성공·실패·오류·건너뜀 건수를 기록한다.
4. **테스트 파일 생성.** `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/SolidCacheKeyContractTest.java`를 신규 1개 만든다. 테스트 소유 미러 엔티티는 **같은 파일의 중첩 엔티티**로 두고, 프로덕션 엔티티·의존성·빌드 설정은 변경하지 않는다.
5. **현재 매핑 미러.** `CurrentMirrorEntity`는 `AbstractSolidCacheEntity`를 상속하고, 테이블에 현재 공유 엔티티와 같은 복합 유니크 `(cache_group, key_hash, cache_key)`와 `expires_at` 인덱스를 선언한다. 이 미러는 상위 엔티티의 단독 `key_hash` 유니크와 하위 테이블의 복합 유니크가 **같은 테이블에 함께 생성되는 현재 상태**를 재현한다.
6. **중간 상태 미러.** `CompositeOnlyMirrorEntity`는 같은 컬럼 집합을 직접 선언하고 복합 유니크만 둔다. 이는 단독 `key_hash` 유니크만 제거하고 조회를 해시 단독으로 두는 이전 초안의 중간 상태에서 **해시 단독 조회 다중 행 모호성**이 드러나는지 확인하기 위한 테스트 소유 엔티티다. 프로덕션에는 존재하지 않는다.
7. **H2 스키마 구성.** 테스트마다 고유한 인메모리 H2를 사용하고, Hibernate `Configuration`과 `SchemaManager`/`SchemaExport`로 미러 엔티티의 스키마를 생성한다. Spring 컨텍스트는 만들지 않으며, 기존 테스트 의존성(`spring-boot-starter-data-jpa`, H2)만 사용한다. 테스트 종료 시 세션 팩토리와 DB를 정리한다.
8. **실제 제약 집합 단언.** H2 `INFORMATION_SCHEMA.INDEXES`와 `INDEX_COLUMNS`를 JDBC로 읽어, 인덱스 이름이 아니라 **컬럼 집합과 유일성 정보(`INDEX_TYPE_NAME`)**로 단언한다. 기본키 `cache_id` 인덱스는 논리 유니크 집합에서 제외한다.
   - `CurrentMirrorEntity`: 유일 인덱스가 정확히 `(key_hash)` 하나와 `(cache_group, key_hash, cache_key)` 하나 존재한다. `(cache_key)` 단독 유니크는 없다.
   - `CompositeOnlyMirrorEntity`: 유일 인덱스가 정확히 `(cache_group, key_hash, cache_key)` 하나 존재하고, `(key_hash)` 단독 유니크는 없다.
9. **현재 실패 모드 단언.** 각 실패 시나리오는 **별도 트랜잭션/세션**에서 실행하고, 제약 위반 후 롤백한 뒤 새 트랜잭션에서 행 수를 확인한다.
   - **교차 그룹:** `CurrentMirrorEntity`에 같은 `cache_key` 바이트·같은 `key_hash`를 그룹 A와 B로 각각 저장하면 제약 위반이 발생하고 행 수가 늘지 않는다. 위반이 단독 해시 유니크 때문인지, 실패 후 해당 키로 행이 하나만 남는지 확인한다.
   - **해시 충돌:** 같은 `key_hash`·서로 다른 `cache_key`·같은 그룹을 저장하면 현재 매핑에서는 단독 해시 유니크 때문에 제약 위반이 발생해 충돌 쌍을 저장할 수 없다. 실제 xx3 충돌을 찾는 것이 아니라, `key_hash`를 직접 지정해 충돌 상황을 **모사**한다.
   - **해시 단독 조회 모호성:** `CompositeOnlyMirrorEntity`에 같은 `key_hash`·서로 다른 `cache_key` 두 행을 저장하면 둘 다 남는다. 해시 단독 JPQL `getSingleResult()`는 `NonUniqueResultException`을 던지고, `(key_hash, cache_key)` 조건은 정확히 한 행을 반환한다. 같은 `cache_key`를 그룹 A·B로 저장하면 복합 유니크 때문에 두 행이 공존한다(그룹 범위 유일성의 결과).
10. **Stage 1 종료.** 프로덕션 소스는 수정하지 않는다. §5의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_171_stage1.md`에 기준선·제약 집합·실패 모드·명령 결과를 기록하고, 테스트와 보고서를 Stage 1 커밋으로 남긴다. 단언이 실제 H2 동작과 다르거나 비결정적이면 단언을 약화하지 말고 **중단·보고**한다.

## 2. Stage 2 — 엔티티 매핑·공유 조회 정합화

1. **`AbstractSolidCacheEntity` 수정.** `:24`의 `key_hash`에서 `unique = true`만 제거한다. `nullable = false`, 타입, 컬럼명, 생성자, `equals`/`hashCode`, 나머지 컬럼은 그대로 둔다. `key_hash` 필드 주석을 "cacheKey의 xx3 64-bit 파생 해시. 단독 유일성 없음. `(key_hash, cache_key)` 조회 보조"로 정정한다.
2. **`ShareSolidCacheEntity` 테이블 정의.** `@Table`을 다음 의미로 바꾼다.
   - `uniqueConstraints`: `uk_share_solid_cache_key`를 **`cache_key` 단독**으로 선언한다.
   - `indexes`: 기존 `idx_share_solid_cache_expires (expires_at)`를 유지하고, **비유일** `idx_share_solid_cache_key_hash (key_hash)`를 추가한다.
   - 기존 복합 유니크 `(cache_group, key_hash, cache_key)`는 제거한다.
   - `@DynamicUpdate`, 생성자, `serialVersionUID`는 유지한다.
3. **`ShareDbCacheEntity` 테이블 정의.** 같은 규칙으로 `uk_share_db_cache_key`를 `cache_key` 단독 유니크로, `idx_share_db_cache_key_hash (key_hash)`를 비유일 인덱스로 선언하고, 기존 `idx_share_db_cache_expires`와 생성자는 유지한다.
4. **`cache_key` 유니크 인덱스 길이 확인.** `cache_key`는 `length = 512`인 `byte[]`다. H2와 MySQL InnoDB에서 `VARBINARY(512)` 유니크 인덱스가 생성 가능한지 Stage 2 테스트·컴파일·정적 검토로 확인한다. 인덱스 길이 제한으로 생성이 실패하면 **임의로 컬럼 길이를 줄이지 말고 중단·보고**한다. 운영 DDL의 `cache_key` 중복 사전 점검은 §3 후속 항목에 기록한다.
5. **`ShareSolidCacheJPARepository` 수정.**
   - `findByKey(Long keyHash, byte[] cacheKey)`로 바꾸고 JPQL에 `e.cacheKey = :cacheKey`를 추가한다.
   - `findActive(Long keyHash, byte[] cacheKey, Long now)`로 바꾸고 같은 키 조건을 추가한다.
   - `deleteByKeyHash`를 `deleteByKeyHashAndCacheKey(Long keyHash, byte[] cacheKey)`로 바꾸고 JPQL에 두 조건을 모두 넣는다.
   - `deleteByCacheGroup`, `deleteExpired`, `findExpiredIds`, `findOldestCacheIds`, `deleteByCacheIdIn`은 변경하지 않는다.
   - Javadoc에 논리 키가 `cache_key`이고 `(key_hash, cache_key)` 조회가 단일 행을 유지한다는 점, `cache_group`이 무효화 태그라는 점을 기록한다.
6. **`ShareDbCacheJPARepository` 수정.** 같은 규칙으로 세 메서드를 바꾸고 나머지는 유지한다.
7. **`ShareSolidCacheJPAdapterRepository` 수정.**
   - `getIdByKey`: `byte[] keyBytes = getBytes(key); long keyHash = generateHash(keyBytes);`를 계산해 `findByKey(keyHash, keyBytes)`를 호출한다. 기존 `ByteUtil.equals` 방어 비교는 유지한다.
   - `getValueByKey`: 같은 방식으로 `findActive(keyHash, keyBytes, DateUtil.currentSecond())`를 호출하고 기존 `ByteUtil.equals` 방어 비교를 유지한다.
   - `removeByKey`: `null` 검사 후 키 바이트와 해시를 계산해 `deleteByKeyHashAndCacheKey(keyHash, keyBytes)`를 호출한다.
   - `removeByGroup`, `removeExpiresAt`, `removeOldest`, `getTableName`, `toEntity`, DTO 변환, 공개 시그니처는 변경하지 않는다.
8. **`ShareDbCacheJPAdapterRepository` 수정.** 같은 규칙으로 `getIdByKey`·`getValueByKey`·`removeByKey`만 바꾼다.
9. **JPQL 바이너리 바인딩 확인.** `byte[]` 파라미터가 H2에서 `VARBINARY` 비교로 정상 바인딩되는지 **미러 쿼리**로 확인한다. 실패하면 **해시 단독 조회로 되돌리지 말고 중단·보고**한다. 해시 단독으로 약화하면 해시 충돌 시 다중 행 모호성이 다시 생기기 때문이다. 실제 `now-share` 저장소 JPQL은 테스트 작업 없이 컴파일·정적 검토로만 확인하며, 이 한계를 Stage 2 보고서에 기록한다.
10. **Stage 1 테스트 갱신.** 승인된 새 계약에 맞춰 `SolidCacheKeyContractTest`를 수정한다. 이는 단언 약화가 아니라 **승인된 계약 교체**다.
    - `CurrentMirrorEntity`를 **`cache_key` 유니크 + `key_hash` 비유일 인덱스**로 바꾸고, 단독 `key_hash` 유니크가 없고 `(cache_key)` 유니크와 비유일 `(key_hash)` 인덱스가 실제로 생성되는지 단언한다.
    - 같은 `cache_key`를 그룹 A·B로 저장하면 **행은 하나**이고, `cache_key` 유니크 충돌이 발생한다. 기존 행의 `cache_group`을 B로 갱신하면 마지막 기록자 태그가 B가 된다.
    - 같은 `key_hash`·서로 다른 `cache_key` 두 행은 모두 저장된다. 해시 단독 조회는 여전히 다중 행 모호성을 보이고(부정 통제), `(key_hash, cache_key)` 조회는 정확히 한 행을 반환한다.
    - `(key_hash, cache_key)` 삭제는 대상 한 행만 지우고, 해시 단독 삭제는 두 행을 지운다(부정 통제). 두 시나리오는 데이터를 분리해 실행한다.
    - `CompositeOnlyMirrorEntity`는 refined 미러가 같은 모호성을 재현하므로 제거한다. 테스트 소유 코드이며 프로덕션·기존 테스트에는 영향이 없다.
    - 관리자 MERGE의 그룹 갱신 SQL 자체는 Stage 3에서 정적으로 검토하며, Stage 2 테스트는 **엔티티 수준의 단일 행·마지막 기록자 태그 계약**을 확인한다.
11. **Stage 2 종료.** §5의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_171_stage2.md`에 매핑·조회 변경, 테스트 계약 교체, 컴파일·테스트 결과를 기록하고 Stage 2 커밋을 남긴다. `now-share` JPQL은 컴파일과 정적 검토로만 확인하며, 실행 의미는 미러 계약 테스트로 대체한다는 한계를 기록한다.

## 3. Stage 3 — 관리자 SQL·DBML 정합화

1. **`db.query.common.xml` MERGE 수정.** `query.solid.cache.upsert`의 `ON` 절을 `target.key_hash = source.key_hash AND target.cache_key = source.cache_key`로 바꾼다. `WHEN MATCHED THEN UPDATE SET`에 `target.cache_group = source.cache_group`을 추가하고, 기존 `cache_value`·`byte_size`·`expires_at` 갱신은 유지한다. `WHEN NOT MATCHED`의 INSERT 컬럼·값은 변경하지 않는다.
2. **`db.query.mysql.xml` 수정.** `ON DUPLICATE KEY UPDATE`에 `cache_group = VALUES(cache_group)`를 추가한다. 기존 `cache_value`, `byte_size`, `expires_at` 갱신은 유지한다. 이 파일은 매칭 절 없이 유니크 인덱스 충돌에 의존하므로, `cache_key` 유니크 충돌 시 `cache_group`도 마지막 기록자 값으로 갱신해야 한다.
3. **`db.query.mariadb.xml` 수정.** MySQL과 같은 한 줄을 추가한다. 두 파일 모두 §5 허용 목록에 포함한다.
4. **`docs/db/dbml/share.dbml` 수정.** `now_share_db_cache`와 `now_share_solid_cache` 두 테이블을 다음 규칙으로 맞춘다.
   - `key_hash` 컬럼 note: "cacheKey의 xx3 64-bit 파생 해시. 단독 유일성 없음. 조회 보조 비유일 인덱스."
   - `cache_key` 컬럼 note: "논리 키. 전역 유일. 업서트 기준."
   - `cache_group` 컬럼 note: "마지막 기록자의 무효화 태그. 키 유일성 축이 아님."
   - Indexes: `(cache_key) [unique, name: 'uk_share_db_cache_key']` / `(cache_key) [unique, name: 'uk_share_solid_cache_key']`, `(key_hash) [name: 'idx_share_db_cache_key_hash']` / `(key_hash) [name: 'idx_share_solid_cache_key_hash']`, 기존 `(expires_at)` 인덱스 유지.
   - 테이블 Note: "키: `cache_key` 전역 유일. `key_hash`는 비유일 조회 보조. `cache_group`은 마지막 기록자의 무효화 태그. upsert."와 "`removeByGroup(group)`은 현재 해당 그룹 태그가 붙은 행만 삭제하므로 그룹 간 공유 키의 evict는 근사적이며, 캐시 레벨 miss만 만들고 원본에는 영향을 주지 않는다."를 포함한다.
   - 기존 복합 유니크 `(cache_group, key_hash, cache_key)` 표기를 모두 제거한다.
5. **운영 DDL 후속 기록.** Stage 3 보고서와 수행계획서 §2.3에 다음을 **실행하지 않고** 기록한다: 단독 `key_hash` 유니크 제거(실제 제약 이름 확인 포함), `cache_key` 유니크 추가, `key_hash` 비유일 인덱스 추가, 기존 `cache_key`·`key_hash` 중복 사전 점검. 운영 DDL·마이그레이션은 별도 승인 없이는 수행하지 않는다.
6. **정적 검증.** 세 XML에 `xmllint --noout`을 실행해 well-formedness만 확인한다. DBML은 설치된 CLI가 없으므로 수동으로 구조·표기·잔여 복합 유니크 문구를 검토하고, 파서 통과를 주장하지 않는다. MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미는 H2로 증명할 수 없으므로 실행 검증으로 주장하지 않는다.
7. **Stage 3 종료.** §5의 통과 조건을 충족하면 `aiworks/working/2026_12/task_m100_171_stage3.md`에 SQL·DBML 변경, 후속 DDL, 정적 검증 결과를 기록하고 Stage 3 커밋을 남긴다.

## 4. Stage 4 — 안정화 회귀, 매뉴얼, Graphify, 보고

1. **안정화 회귀.** §5의 명령을 다시 실행해 Stage 1 기준선 대비 **신규 실패 0·기준선 초과 실패 0**을 확인한다. 새 계약 테스트가 추가되므로 전체 건수는 Stage 1 기준선과 달라질 수 있지만, 실패·오류는 0이어야 한다. 하나라도 실패하면 즉시 중단한다.
2. **매뉴얼 문구.** `docs/manual/persistence-jpa-guide.md`의 §20 뒤에 캐시 키·그룹 계약 절을 추가한다(예: `## 21. Solid Cache 키·그룹 계약`). 다음을 포함한다.
   - 논리 키는 `cache_key` 단독 전역 유일. `key_hash`는 xx3 64-bit 파생 해시이며 비유일 조회 보조 인덱스.
   - 조회·삭제는 `(key_hash, cache_key)`를 함께 사용해 `Optional` 단일 행을 유지한다.
   - `cache_group`은 마지막 기록자의 무효화 태그이며 키 유일성 축이 아니다. 같은 키를 여러 그룹이 사용해도 행은 하나다.
   - `removeByGroup(group)`은 현재 해당 그룹 태그가 붙은 행만 삭제하므로 그룹 간 공유 키의 evict는 근사적이다. 이는 캐시 레벨 miss만 만들고 원본(source of truth)에는 영향을 주지 않는다.
   - 관리자 MERGE는 `(key_hash, cache_key)`로 매칭하고 `cache_group`도 갱신한다. MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE`도 `cache_group`을 갱신한다.
   - 운영 DDL·마이그레이션은 별도 승인 후속이며, H2는 MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미를 증명하지 않는다.
3. **Graphify.** 승인된 계획대로 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행해 **Git 무시 로컬 `graphify-out/` 산출물(캐시·매니페스트)만** 갱신한다. HTML 생성과 Graphify 산출물 커밋은 금지한다. Graphify가 설치되어 있지 않거나 실행에 실패하면 이를 보고하고 일반 코드 탐색으로 대체하며, 갱신했다고 주장하지 않는다. 파일 예산은 추적·커밋 대상 파일 기준으로 계산하고, Git 무시 `graphify-out/` 산출물에 임의 예외를 적용하지 않는다. 예산 해석상 별도 예외가 필요하면 **중단·승인 요청**한다.
4. **보고·커밋.** `aiworks/working/2026_12/task_m100_171_stage4.md`와 `aiworks/report/2026_12/task_m100_171_report.md`를 작성하고, `aiworks/todos/2026_12/todo_20261204.md`를 갱신한 뒤 Stage 4 커밋을 남긴다. 이어 최종 결과 승인을 요청한다.
5. **승인 경계.** 통합(merge), `git push`, Issue 종료, 운영 DDL·마이그레이션은 각각 별도 승인 전 수행하지 않는다. Batch 모드에서도 최종 승인·통합·Issue 종료는 생략되지 않는다.

## 5. 검증 명령 및 통과 조건

```bash
./gradlew :now-cm:now-cm-data-jpa:test
./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.entity.SolidCacheKeyContractTest
./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck
./gradlew :now-share:now-share-persistence-jpa:compileJava
xmllint --noout now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.mysql.xml now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.mariadb.xml
```

- 각 Gradle 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 확인하고, dry-run 결과는 테스트 실행 증거와 구분해 기록한다.
- 실행 명령·종료 코드, JUnit 실행·성공·실패·오류·건너뜀 건수를 단계별로 기록한다. 대상 클래스가 실제 실행됐는지 JUnit 결과로 확인한다.
- **통과 조건:** 승인된 검증 명령 종료 코드 0, 신규 실패 0, Stage 1 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. **통과한 게이트만** 다음 Stage로 넘어가며, 하나라도 어긋나면 즉시 중단한다.
- **금지:** 자산 재생성, `GenTest`, 관리자 서버 테스트, 전체 스위트 실행, `build` 작업, 포매터 CLI 직접 실행, `spotlessApply`, 공개/보호 시그니처 변경, 의존성·빌드 설정 변경. Java 구현은 `java-coding-standards`와 명시적 타입 선언을 따르고, 포맷은 Gradle `spotlessJavaCheck`만 사용한다.
- **검증 한계:** `now-share:now-share-persistence-jpa`에는 테스트 소스와 승인된 테스트 의존성이 없어 테스트 작업을 실행하지 않는다. 해당 모듈의 JPQL·어댑터 변경은 컴파일과 정적 검토로 확인하고, 데이터 계약은 `now-cm-data-jpa` 미러 테스트로 검증한다. `xmllint`는 XML well-formedness만 확인하며, 없는 환경에서는 동등한 XML 파서로 대체하고 도구·결과를 기록한다. DBML은 수동 검토다. H2는 MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미를 증명하지 않는다.
- 과거 모듈 97건은 참고치이며 통과 근거로 쓰지 않는다.

## 6. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_171.md#5-허용-파일-목록)으로 제한한다. 정확한 목록은 다음과 같다.

- `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractSolidCacheEntity.java` — `key_hash` 단독 `unique=true` 제거와 파생 해시 주석만.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareSolidCacheEntity.java` — `cache_key` 유니크 + `key_hash` 비유일 인덱스.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareDbCacheEntity.java` — 같은 범위.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareSolidCacheJPARepository.java` — `(key_hash, cache_key)` 조회·삭제.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareDbCacheJPARepository.java` — 같은 범위.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareSolidCacheJPAdapterRepository.java` — 조회·삭제 호출부만.
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java` — 같은 범위.
- `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml` — MERGE 매칭·`cache_group` 갱신만.
- `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.mysql.xml` — `cache_group = VALUES(cache_group)` 추가만.
- `now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.mariadb.xml` — 같은 범위.
- `docs/db/dbml/share.dbml` — 두 캐시 테이블의 논리 키·인덱스·주석만(모델 변경, 승인됨).
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/entity/SolidCacheKeyContractTest.java` (신규 1개, 테스트 소유 미러 엔티티 포함)
- `docs/manual/persistence-jpa-guide.md` (캐시 키·그룹 계약 절만)
- `docs/specs/now-share/GLOSSARY.md` (`keyHash` glossary entry만)
- `aiworks/plans/2026_12/task_m100_171.md`
- `aiworks/plans/2026_12/task_m100_171_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_171_stage1.md`
- `aiworks/working/2026_12/task_m100_171_stage2.md`
- `aiworks/working/2026_12/task_m100_171_stage3.md`
- `aiworks/working/2026_12/task_m100_171_stage4.md`
- `aiworks/report/2026_12/task_m100_171_report.md`
- `.scratch/workflow/state/task_github_171.md` (Git 무시 로컬 상태 파일)
- `graphify-out/`의 Git 무시 로컬 산출물(캐시·매니페스트 포함, HTML 제외, 커밋 금지)

> 위 목록을 넘는 파일·모듈·공개 API·의존성·빌드 설정 변경이 필요하면 즉시 중단하고 재승인을 받는다.

- **승인 게이트:** 수행계획서 v1 개정과 Batch Stage 1~4는 2026-12-04 원문 **`Batch 승인`**으로 승인되었다. **이 구현계획서와 소스 수정 범위는 2026-12-04 원문 `승인`으로 승인되었다.** 문서 정합화(`docs/specs/now-share/GLOSSARY.md` `keyHash` entry)는 2026-12-04 원문 **`2·3 설계를 그대로 유지`**로 승인되었다. 승인 후에도 현재 Stage 검증 통과, 허용 범위 준수, 단계 보고서·커밋, 강제 중단 조건 없음이 모두 충족돼야 다음 Stage에 들어간다.
- **예산:** 120분 / 추적 40파일 / 8커밋. 초과하면 중단한다.
- **엄격 중단:** 범위 밖 파일·모듈·공개 API 변경이 필요해지거나, 검증 실패, 예산 초과, 미결 설계 결정(특히 §2.1 계약과 다른 동작), 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 미완료 Stage는 커밋하지 않으며, 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
