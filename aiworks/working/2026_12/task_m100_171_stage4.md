# Stage 4 완료보고서 — 문서 정합화·안정화 회귀·Graphify

- **GitHub Issue / 마일스톤:** NowOne/now-msa #171 (상위 #165, JPA-10), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task171` / `334531c07`
- **작성일:** 2026-12-04
- **승인 근거:**
  - Stage 4 실행: 작업지시자 원문 **`승인`**(2026-12-04).
  - Stage 2·3 설계 유지: 작업지시자 원문 **`2·3 설계를 그대로 유지`**(2026-12-04).
  - ignored graphify 예산 예외: 작업지시자 원문 **`제외`**(2026-12-04). 범위는 Git-ignored local `graphify-out/` cache/manifest에 한정하며, HTML 생성과 산출물 커밋은 금지한다.
- **Stage:** 4 / 4.

## 1. 변경 범위

- `aiworks/plans/2026_12/task_m100_171_impl.md`
  - §5 허용 목록에 `docs/specs/now-share/GLOSSARY.md`(`keyHash` entry만)를 추가했다.
  - `2·3 설계를 그대로 유지` 승인 근거와 `docs/specs/now-share/GLOSSARY.md` 문서 정합화 승인을 기록했다.
- `docs/manual/persistence-jpa-guide.md`
  - §21 Solid Cache 키·그룹 계약을 정정했다.
  - 논리 키 `cache_key` 전역 유일, `key_hash` 파생 비유일 조회 인덱스, 해시 단독 조회 재도입 금지, upsert의 `cache_group` 마지막 기록자 갱신, `removeByGroup`의 근사성(공유 키가 남거나 다른 그룹을 위해 제거될 수 있음), `DefaultSharePersistCacheInterService`의 엄격한 그룹 처리, 운영 DDL 별도 승인을 명시했다.
- `docs/specs/now-share/GLOSSARY.md`
  - `keyHash` entry만 `cacheKey`의 파생 비유일 조회 인덱스이며 논리 키는 `cacheKey`라는 의미로 정정했다. 다른 entry는 변경하지 않았다.
- `aiworks/working/2026_12/task_m100_171_stage4.md` — 이 보고서.
- Java 소스·DBML·리소스·의존성·`build.gradle`은 변경하지 않았다.

## 2. 안정화 회귀

모든 Gradle 실제 실행 전에 동일 명령의 dry-run을 수행했다.

| 검증 | Exit | 결과 |
| --- | ---: | --- |
| `:now-cm:now-cm-data-jpa:test --tests ...SolidCacheKeyContractTest --rerun-tasks --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:test --rerun-tasks --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-share:now-share-persistence-jpa:compileJava --dry-run` | 0 | `BUILD SUCCESSFUL` |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 테스트 실행 전 수행, 이후 Java 소스 변경 없음 |
| `SolidCacheKeyContractTest --rerun-tasks` | 0 | **5건 / 실패 0 / 오류 0 / 건너뜀 0** |
| `:now-cm:now-cm-data-jpa:test --rerun-tasks` | 0 | **102건 / 실패 0 / 오류 0 / 건너뜀 0** |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | `BUILD SUCCESSFUL` |

`--rerun-tasks`로 대상 클래스와 전체 모듈을 다시 실행해 9개 테스트 suite XML을 모두 재생성했다. JUnit 식별자는 다음과 같다.

- `SolidCacheKeyContractTest.revisedMappingCreatesCacheKeyUniqueAndNonUniqueHashIndex()`
- `SolidCacheKeyContractTest.revisedMappingRejectsSameCacheKeyInDifferentGroups()`
- `SolidCacheKeyContractTest.revisedMappingUpdatesGroupTagOnExistingRow()`
- `SolidCacheKeyContractTest.revisedMappingAllowsSameHashAndRequiresKeyPairLookup()`
- `SolidCacheKeyContractTest.revisedMappingKeyPairDeleteRemovesOnlyTargetRow()`

Stage 2 대비 Java 소스가 바뀌지 않아 전체 102건(대상 5건)과 동일하며, 신규 실패·오류·건너뜀은 0이다.

## 3. Graphify와 예산

- 승인 기록: WSM에 ignored graphify 예산 예외 **APPROVED**(2026-12-04, 원문 `제외`)를 기록했다.
- 실행: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` → exit 0.
- 산출물: ignored `graphify-out/` 파일 **2,937개**, HTML **0개**, Git 추적 파일 **0개**, 산출물 커밋 없음.
- 예산: tracked/task 파일은 Stage 1~4 및 최종 문서를 포함해 22/40, 커밋은 6/8 이내다. ignored `graphify-out/` 2,937개는 2026-12-04 `제외` 승인으로 `max_files` 계산에서 제외했다. HTML 생성·산출물 커밋 금지는 유지한다.

## 4. 별도 승인 후속 항목

다음은 이번 변경에서 수행하지 않았으며 별도 승인이 필요하다.

1. **epoch-seconds vs epoch-millis 불일치:** `ShareSolidCacheJPAdapterRepository.java:190`과 `ShareDbCacheJPAdapterRepository.java:189`는 `findActive`에 `DateUtil.currentSecond()`를 전달하지만, `expires_at`은 `AbstractSolidCacheEntity.java:48,57`에서 `System.currentTimeMillis()` 기준 millis로 저장된다. millis 값이 seconds 값보다 항상 크므로 읽기 시점 TTL 검사가 사실상 비활성화된다. 별도 승인 후 수정이 필요하다.
2. **운영 DDL·중복 사전 점검:** 기존 데이터베이스에 단독 `key_hash` 유니크 제거, `cache_key` 유니크 추가, `key_hash` 비유일 인덱스 추가를 적용하려면 기존 `cache_key`·`key_hash` 중복을 사전 점검하고 별도 승인을 받아야 한다. 이번 변경은 코드·DBML 정합화만 수행했다.
3. **`DefaultSharePersistCacheInterService` 그룹 조회:** `DefaultSharePersistCacheInterService.java:36`은 매핑된 `cacheGroup` 속성이 아니라 `groupId` 컬럼으로 `SearchParam`을 만들고, `:53`의 `key.startsWith(groupId)`와 `:57`의 prefix substring으로 그룹을 판별한다. 이 서비스는 HTTP 파라미터와 키 쌍을 저장해 재생성 가능한 캐시가 아니므로 그룹 처리 오류가 데이터 유실로 이어질 수 있다. 별도 승인 후 정합화가 필요하다.
4. **해시 충돌 확률:** `key_hash`는 64-bit이므로 충돌 확률은 대략 `N² / (2·2^64)`로 무시할 수준이다. 그럼에도 개정 설계는 `cache_key` 유니크와 `(key_hash, cache_key)` 조회·삭제로 충돌 여부와 무관하게 안전하다.

## 5. 위험과 한계

- H2는 MySQL/MariaDB의 `ON DUPLICATE KEY UPDATE` 의미를 증명하지 않는다. Stage 3의 SQL 검증은 XML 파싱·placeholder·문자열 정적 검사다.
- `now-share` 모듈에는 테스트 소스와 승인된 테스트 의존성이 없어 실제 저장소 JPQL을 실행하지 않았다. 컴파일과 `now-cm-data-jpa` 미러 계약 테스트로 확인했다.
- 운영 DDL·마이그레이션은 수행하지 않았다.
- 관리자 서버 테스트, `GenTest`, 전체 스위트, `build` 작업은 수행하지 않았다.

## 6. 다음 단계

- 이 보고서를 Stage 4 커밋으로 남긴다.
- 최종 결과보고서와 오늘 할 일을 별도 커밋으로 남긴다.
- WSM을 `FINAL_REPORT_DRAFTED`로 전환하고 최종 승인을 요청한다.
- 통합·push·Issue 종료는 별도 승인 전 수행하지 않는다.
