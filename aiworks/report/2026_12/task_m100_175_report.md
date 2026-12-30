# 최종 결과보고서 — now-share-persistence-jpa 캐시 읽기 TTL·키 계약 회귀 검증 (#175)

- **GitHub Issue:** NowOne/now-msa #175 (상위 #165 JPA-09 후속, #171 반영 시 발견) — https://github.com/NowOne/now-msa/issues/175
- **마일스톤:** V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task175` / `8cc66d82e` (`devel`, #174 통합 후)
- **모드:** Batch (`/todaytodo #175 batch`) — Stage 1~4 사전 일괄 승인, 통합·push·Issue 종료는 별도 승인 대상
- **작성일:** 2026-12-04
- **상태:** **최종 승인 대기.** 통합(merge)·push·Issue 종료는 수행하지 않았다.

## 1. 선행 상태 — 수락 조건 1은 이미 충족

- #175 수락 조건 1(`now-share-persistence-jpa`에 테스트 타깃 구성)은 **#174에서 선행 구성**되었다. `now-share/now-share-persistence-jpa/build.gradle`에 JUnit Jupiter·Mockito·`spring-boot-starter-data-jpa`·H2 테스트 의존성이 추가돼 있고 `src/test`가 존재한다.
- 따라서 이번 작업은 **수락 조건 2(만료 TTL 회귀)·3(키 계약 회귀)** 에 집중했다.

## 2. 결과 — 계약 위반 없음, 프로덕션 수정 없음

- #171에서 **코드 검토와 컴파일로만** 검증된 두 가지가 실제 share 매핑에서 성립함을 확인했다.
  1. **만료 판정 단위** — `expires_at`은 epoch 밀리초로 저장되고 조회 기준도 밀리초(`DateUtil.currentTime()`)다.
  2. **키 계약** — `cache_key` 단독 유니크, `(key_hash, cache_key)` 조회·삭제, `cache_group` 마지막 기록자 갱신이 실제 `ShareDbCacheEntity`·`ShareSolidCacheEntity` 매핑에서 성립한다.
- 수행계획서 §2.1 **D5(계약 위반이 있을 때만 최소 수정)** 에 따라 **프로덕션 소스를 수정하지 않았다.**

## 3. 추가한 회귀 테스트 (15건, 신규 3개 파일)

### 3.1 하네스 `ShareCacheJpaTestSupport`

격리 인메모리 H2 + `LocalContainerEntityManagerFactoryBean` + `create-drop`. **실제 share 엔티티 2종과 실제 어댑터 2종**을 그대로 사용한다(미러 엔티티 아님). H2 인덱스 메타데이터 조회 헬퍼를 포함한다.

### 3.2 `ShareCacheTtlContractTest` — 8건

| 케이스 | db cache | solid cache |
| --- | --- | --- |
| 만료된 항목은 조회되지 않는다 | ✔ | ✔ |
| `expires_at`이 `null`(영구 저장)인 항목은 조회된다 | ✔ | ✔ |
| 만료 경계 — 만료 전(현재 시각 직전)은 조회된다 | ✔ | — |
| 만료 경계 — 만료 후(현재 시각 직후)는 조회되지 않는다 | ✔ | — |
| 저장되는 만료 시각의 단위가 밀리초다 | ✔ | ✔ |

### 3.3 `ShareCacheKeyContractTest` — 7건

| 케이스 | 내용 |
| --- | --- |
| DB Cache 유니크 제약 | `cache_key` 단독 유니크 존재, `key_hash` 단독·복합 유니크 없음 |
| Solid Cache 유니크 제약 | 동일 |
| `(key_hash, cache_key)` 조회 | 키·해시 쌍이 일치할 때만 조회 |
| Solid Cache 쌍 조회 | 동일 |
| `(key_hash, cache_key)` 삭제 | 해당 행만 삭제 |
| 그룹 태그 갱신 | 같은 키 재저장 시 행은 하나, `cache_group`은 마지막 기록자 값 |
| Solid Cache 그룹 태그 갱신 | 동일 |

## 4. 회귀 테스트가 계약 위반을 실제로 잡는지 확인(변이 검증)

테스트가 "통과하기만 하는" 무의미한 검증이 되지 않는지 확인하기 위해 **의도적으로 결함을 주입**하고 되돌렸다.

- 주입: `ShareDbCacheJPAdapterRepository`의 만료 조회 인자를 `DateUtil.currentTime()`(밀리초) → **`DateUtil.currentSecond()`(초)** 로 변경.
- 결과: `expiredEntryIsNotReturnedFromDbCache`, `entryJustExpiredIsNotReturnedFromDbCache` **2건 실패**(만료된 항목이 반환됨을 검출).
- 복구: 변경을 되돌리고 전체 18건 재통과 확인.
- → **epoch 초/밀리초 불일치가 재발하면 이 테스트가 즉시 잡아낸다.**

## 5. 검증 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-persistence-jpa:test` | 0 | **18건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:test` | 0 | **8건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:compileJava` | 0 | 통과 |
| `:now-share:now-share-inter-default:compileJava` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | 1 (기존 실패) | 위반 목록 **4개 파일로 유지**(변경 전부터 있던 메인 소스). 이번 파일은 위반 목록에 없음 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 40,663 nodes / 96,403 edges / 2,173 communities, HTML 0건 |

- **신규 실패 0.** 격리 인메모리 H2 단일 스키마로 검증했다.
- 운영 DDL, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업, 원격 조작은 수행하지 않았다.

## 6. 변경 파일

프로덕션 소스 변경 없음. 테스트 4개(신규 3 + 포맷 정리 1), 문서 10개 — 총 **14개** 추적 파일(예산 25 이내).

- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheJpaTestSupport.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheKeyContractTest.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheGroupQueryTest.java` (포맷 정리만)
- `docs/manual/persistence-jpa-guide.md` (§25 + 이력 1.12)
- `docs/specs/now-share/GLOSSARY.md` (2.7 만료 계약)
- `aiworks/plans/2026_12/task_m100_175.md`, `aiworks/plans/2026_12/task_m100_175_impl.md`
- `aiworks/working/2026_12/task_m100_175_stage1.md` ~ `task_m100_175_stage4.md`
- `aiworks/report/2026_12/task_m100_175_report.md`, `aiworks/todos/2026_12/todo_20261204.md`

`.scratch/workflow/state/task_github_175.md`는 Git 무시 로컬 상태 파일이고, `graphify-out/` 산출물도 Git 무시이며 커밋하지 않았다.

## 7. 한계와 위험

1. **upsert 검증은 H2 호환 MERGE 템플릿**을 사용한다. 운영 SQL(`db.query.common.xml`)은 Oracle 계열 `MERGE INTO ... USING (VALUES ...)` 문법이라 H2에서 그대로 실행되지 않는다. 검증되는 것은 "어댑터가 그룹 태그를 갱신 경로에 전달하고, 동일 키 재저장 시 마지막 기록자 태그가 남는다"는 **의도 계약**까지이며, **운영 방언의 MERGE 실행 의미는 증명되지 않는다.**
2. **격리 DB 검증** — H2 단일 스키마에 한정된다. 동시성·락·운영 DB 방언·운영 데이터 상태는 보증하지 않는다.
3. **메인 소스 4개 파일의 Spotless 위반** — 변경 전부터 있던 상태이며 이번 범위 밖이라 그대로 두었다.
4. **삭제 계약의 대칭성** — `(key_hash, cache_key)` 삭제 검증은 db cache 어댑터에서 수행했다(solid cache는 동일한 상위 클래스 경로를 사용).

## 8. 후속 항목(별도 승인 필요)

1. `now-share-persistence-jpa`의 기존 Spotless 위반 4건(`ShareDbCacheEntity`, `ShareSolidCacheEntity`, `ShareDbCacheJPARepository`, `ShareSolidCacheJPARepository`)을 정리한다.
2. 운영 방언(Oracle/MySQL/MariaDB) 대상 MERGE 의미 검증이 필요하면 별도 격리 DB 환경에서 수행한다.
3. 캐시 정리 배치(`removeExpiresAt`·`removeOldest`)의 회귀 테스트를 추가한다(이번 작업 범위 밖).

## 9. 승인 요청

- **최종 결과 승인**을 요청한다.
- **통합(merge) → `local/devel`**, **`git push`**, **GitHub Issue #175 종료**는 각각 **별도 승인 대상**이며 현재 미수행 상태다.
