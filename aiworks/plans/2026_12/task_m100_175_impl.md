# 구현계획서 v1 — now-share-persistence-jpa 캐시 읽기 TTL·키 계약 회귀 검증

- **GitHub Issue / 마일스톤:** NowOne/now-msa #175 (상위 #165 JPA-09 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task175` / `8cc66d82e`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Standard, `TEST`, `BUG_FIX`(발견 시), `DOCUMENTATION`.
- **승인 근거:** 작업지시자의 `/todaytodo #175 batch`으로 [수행계획서 v1](task_m100_175.md) front matter(`mode: BATCH`, `approved_stages: 1-4`)와 상태 파일의 `workflow.mode: BATCH`·`approvals.batch_approval: APPROVED`로 **수행계획서 v1과 Batch Stage 1~4가 사전 승인**되었다.
- **상태:** 승인 완료. Stage 1 착수.

## 1. Stage 1 — 기준선 + 회귀 테스트 작성

1. **작업 트리 확인.** `git status --short`로 미커밋 변경이 없는지 확인하고 기준 커밋이 `8cc66d82e`인지 확인한다.
2. **사전 dry-run.** §5의 각 Gradle 명령에 `--dry-run`을 붙여 금지 작업(관리자 서버 테스트, GenTest, 전체 스위트, build)이 없는지 확인한다.
3. **기준선 측정.** `:now-share:now-share-persistence-jpa:test`(기존 #174 테스트 3건), `:now-share:now-share-persistence-jpa:spotlessJavaCheck`, `:now-share:now-share-persistence-jpa:compileJava`, `:now-share:now-share-inter-default:test`를 실행해 측정한다.
   - `now-share-persistence-jpa`의 Spotless는 **변경 전부터 실패**하는 4개 파일(#171 유래)이 있어 종료 코드 0을 기대하지 않는다. **위반 파일 목록이 이번 변경으로 늘어나지 않는지**를 확인하는 것이 이 모듈의 판정 기준이다.
4. **테스트 지원 기반 클래스 작성.** `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheJpaTestSupport.java`를 **패키지-private 추상 클래스**로 만든다.
   - 격리 인메모리 H2 + `LocalContainerEntityManagerFactoryBean` + `HibernateJpaVendorAdapter` + `PersistenceManagedTypes` + `hibernate.hbm2ddl.auto=create-drop` 하네스(두 엔티티를 함께 관리 타입으로 등록).
   - `ShareDbCacheJPARepository`·`ShareSolidCacheJPARepository`를 `JpaRepositoryFactory`로 만들고, 실제 어댑터 두 개(`ShareDbCacheJPAdapterRepository`, `ShareSolidCacheJPAdapterRepository`)를 구성한다. 어댑터 생성에는 `IdGenerator` 스텁과 **H2 호환 MERGE 템플릿**을 쓴다(§2.1 D4).
   - H2 인덱스 메타데이터 조회 헬퍼(컬럼 집합·유일성), 엔티티 저장 헬퍼, 16바이트 ID 생성 헬퍼를 둔다.
5. **TTL 회귀 테스트 작성.** `ShareCacheTtlContractTest.java`를 만든다(db cache·solid cache 대칭으로 2종 계약을 각각 검증).
   1. `expires_at`이 지난 항목은 `getValueByKey` 로 **조회되지 않는다**.
   2. `expires_at`이 `null`인 항목은 **조회된다**.
   3. 만료 경계: 현재 시각 **직전**(미래 +5초)은 조회되고 **직후**(과거 −5초)는 조회되지 않는다.
   4. 저장되는 만료 시각의 단위가 **밀리초**다 — 어댑터의 `toEntity(...)`가 만든 엔티티의 `expiresAt`이 `저장시각 + ttlMillis` 범위(밀리초)에 있고, 초 단위 값과 다르다.
6. **키 계약 회귀 테스트 작성.** `ShareCacheKeyContractTest.java`를 만든다.
   1. 실제 매핑에 `cache_key` **단독 유니크**가 있고 `(cache_group, key_hash, cache_key)`·`(key_hash)` 단독 유니크는 없다(H2 인덱스 메타데이터).
   2. `(key_hash, cache_key)` 조회가 해당 키의 행만 반환하고 다른 키의 행은 반환하지 않는다.
   3. `(key_hash, cache_key)` 삭제가 해당 행만 지운다.
   4. 같은 키를 다른 그룹으로 재저장하면 **행은 하나**이고 `cache_group`은 **마지막 기록자 값**이 된다(H2 호환 MERGE 경로).
7. **현재 동작 확인.** 작성한 테스트를 실행해 통과 여부를 확인한다.
   - **모두 통과하면** #171의 정정이 실제 매핑에서 성립함이 확인된 것이므로 Stage 2는 **수정 없이 계약 확정**으로 진행한다.
   - **실패하면** 실패가 **계약 위반의 재발**을 뜻하므로 Stage 2에서 최소 수정하고, 재현 근거(엔티티 값·예외·SQL)를 기록한다. 임의로 단언을 약화하지 않는다.
8. **Stage 1 종료.** `aiworks/working/2026_12/task_m100_175_stage1.md`에 기준선·테스트 설계·현재 동작 결과를 기록하고 Stage 1 커밋을 남긴다.

## 2. Stage 2 — 계약 확정(필요 시 최소 수정)

1. **계약 위반이 있으면** 허용 목록(`ShareDbCacheJPAdapterRepository`, `ShareSolidCacheJPAdapterRepository`) 안에서만 최소 수정한다. 수정은 **만료 판정 단위·키 조회/삭제 조건·upsert 그룹 갱신**에 한정하고, 엔티티 매핑·SQL 자원·운영 의존성은 건드리지 않는다.
2. **수정이 없으면** 프로덕션 소스를 변경하지 않고 계약 테스트를 확정한다(Stage 1 결과를 그대로 유지).
3. **두 어댑터의 대칭성**을 확인한다(db cache·solid cache가 같은 계약을 갖는가). 한쪽만 어긋나면 그쪽만 수정한다.
4. **검증.** §5의 명령을 실행한다. 실패하면 중단하고 원인을 기록한다.
5. **Stage 2 종료.** `aiworks/working/2026_12/task_m100_175_stage2.md`에 계약 확인 결과(수정 여부·근거)를 기록하고 Stage 2 커밋을 남긴다.

## 3. Stage 3 — 문서 정합화 + 회귀 + Graphify

1. **매뉴얼 추가.** `docs/manual/persistence-jpa-guide.md`에 `## 25. 공유 캐시 만료·키 계약` 절을 추가하고 `## 문서 이력`에 행을 추가한다. 다음을 포함한다.
   - `expires_at`은 **epoch 밀리초**로 저장·비교된다(조회 기준 `DateUtil.currentTime()`).
   - `expires_at`이 `null`이면 **영구 저장**이고 조회된다. 지난 값은 조회되지 않는다.
   - 논리 키는 `cache_key` 단독 전역 유일이며, 조회는 `(key_hash, cache_key)` 쌍으로 한다.
   - `cache_group`은 **마지막 기록자의 무효화 태그**이고 upsert로 갱신된다.
   - **검증 범위와 한계:** 격리 H2 + H2 호환 MERGE 템플릿으로 검증하며, 운영 방언(Oracle 계열 MERGE·MySQL/MariaDB `ON DUPLICATE KEY UPDATE`)의 실행 의미는 증명 대상이 아니다.
2. **GLOSSARY 정합화.** `docs/specs/now-share/GLOSSARY.md`의 ShareDbCache 절에 만료 단위와 키 계약 문장을 보강한다.
3. **회귀.** §5의 명령을 다시 실행해 기준선 대비 신규 실패 0을 확인한다.
4. **Graphify.** `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 **Git 무시 로컬 `graphify-out/` 산출물만** 갱신한다. HTML 생성과 산출물 커밋은 금지한다.
5. **Stage 3 종료.** `aiworks/working/2026_12/task_m100_175_stage3.md`에 문서·회귀·Graphify 결과를 기록하고 Stage 3 커밋을 남긴다.

## 4. Stage 4 — 최종 보고서와 todo 갱신

1. `aiworks/report/2026_12/task_m100_175_report.md`에 선행 상태(수락 조건 1 충족 근거)·결함·결정·단계별 커밋·검증 명령과 종료 코드·변경 파일·한계·후속 항목을 기록한다.
2. `aiworks/todos/2026_12/todo_20261204.md`에 `## GitHub #175` 절을 갱신한다.
3. Stage 4 커밋 후 `git status`로 미커밋 변경이 없는지 확인하고 최종 승인을 요청한다.
4. **승인 경계.** 통합(merge)·push·Issue 종료는 각각 별도 승인 전 수행하지 않는다.

## 5. 검증 명령 및 통과 조건

```bash
./gradlew :now-share:now-share-persistence-jpa:test
./gradlew :now-share:now-share-persistence-jpa:spotlessJavaCheck
./gradlew :now-share:now-share-persistence-jpa:compileJava
./gradlew :now-share:now-share-inter-default:test
```

- 각 Gradle 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 확인하고 dry-run 결과는 실행 증거와 구분해 기록한다.
- **통과 조건:** 검증 명령 종료 코드 0(단, `now-share-persistence-jpa`의 Spotless는 **위반 파일 목록이 변경 전과 동일한 상태**를 통과 조건으로 삼는다), 신규 실패 0, 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음.
- **금지:** 자산 재생성, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업, 포매터 CLI 직접 실행, `spotlessApply`, 운영 의존성·버전 변경, 엔티티 매핑·SQL 자원·DBML 변경, 운영 DDL, Issue 조작·push·merge. 포맷은 Gradle `spotlessJavaCheck`만 사용한다.
- **검증 한계:** 격리 인메모리 H2 단일 스키마 검증이며 운영 DB·동시성·운영 데이터 상태는 보증하지 않는다. 운영 방언의 MERGE 실행 의미는 증명 대상이 아니다.

## 6. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_175.md#5-허용-파일-목록)으로 제한한다.

- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheJpaTestSupport.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java` (신규)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheKeyContractTest.java` (신규)
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java` (최소 수정만, 발생 시)
- `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareSolidCacheJPAdapterRepository.java` (최소 수정만, 발생 시)
- `docs/manual/persistence-jpa-guide.md`, `docs/specs/now-share/GLOSSARY.md`
- `aiworks/plans/2026_12/task_m100_175.md`, `aiworks/plans/2026_12/task_m100_175_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_175_stage1.md` ~ `task_m100_175_stage4.md`
- `aiworks/report/2026_12/task_m100_175_report.md`
- `.scratch/workflow/state/task_github_175.md` (Git 무시 로컬)
- `graphify-out/`의 Git 무시 로컬 산출물(커밋 금지)

- **승인 게이트:** 수행계획서 v1과 Batch Stage 1~4는 2026-12-04 `/todaytodo #175 batch`로 사전 승인되었다. **최종 결과 승인·통합·push·Issue 종료는 각각 별도 승인 대상**이다.
- **예산:** 150분 / 추적 25파일 / 8커밋. 초과하면 중단한다.
- **엄격 중단:** 범위 밖 파일·모듈·운영 의존성·SQL 자원 변경이 필요해지거나, 검증 실패, 미결 설계 결정, 예산 초과, 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
