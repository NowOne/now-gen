# 구현계획서 v1 — PersistCache 그룹 조회의 컬럼명·접두사 불일치 정합화

- **GitHub Issue / 마일스톤:** NowOne/now-msa #174 (상위 #165 JPA-10 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task174` / `0b5bc775f`
- **작성일 / 분류:** 2026-12-04, MEDIUM / Standard, `BUG_FIX`, `TEST`, `DOCUMENTATION`.
- **승인 근거:** 작업지시자의 `/todaytodo #174 batch`으로 [수행계획서 v1](task_m100_174.md) front matter(`mode: BATCH`, `approved_stages: 1-4`)와 상태 파일의 `workflow.mode: BATCH`·`approvals.batch_approval: APPROVED`로 **수행계획서 v1과 Batch Stage 1~4가 사전 승인**되었다.
- **상태:** 승인 완료. Stage 1 착수.

## 1. Stage 1 — 기준선 + 테스트 인프라 + 특성화(재현)

1. **작업 트리 확인.** `git status --short`로 미커밋 변경이 없는지 확인하고 기준 커밋이 `0b5bc775f`인지 확인한다.
2. **사전 dry-run.** §5의 각 Gradle 명령에 `--dry-run`을 붙여 금지 작업(관리자 서버 테스트, GenTest, 전체 스위트, build)이 없는지 확인한다.
3. **기준선 측정.** `:now-share:now-share-inter-default:test`, `:now-share:now-share-persistence-jpa:test`, 두 모듈의 `spotlessJavaCheck`·`compileJava`를 실제 실행해 측정한다. 종료 코드가 0이 아니면 소스를 편집하지 않고 중단·보고한다.
4. **최소 테스트 인프라.**
   - `now-share-inter-default/build.gradle`에 `testImplementation platform("org.junit:junit-bom:${junitVersion}")`, `testImplementation 'org.junit.jupiter:junit-jupiter'`, `testImplementation "org.mockito:mockito-junit-jupiter:${mockitoVersion}"`, `testRuntimeOnly "org.junit.platform:junit-platform-launcher:${junitLauncherVersion}"`, `useJUnitPlatform()`을 추가한다. **운영 의존성과 버전은 변경하지 않는다.**
   - `now-share-persistence-jpa/build.gradle`에 `testImplementation 'org.springframework.boot:spring-boot-starter-data-jpa'`, `testRuntimeOnly 'com.h2database:h2'`를 추가한다. **운영 의존성과 버전은 변경하지 않는다.**
5. **서비스 특성화 테스트 작성**(`now-share-inter-default/src/test/.../DefaultSharePersistCacheInterServiceTest.java`).
   - `ShareDbCacheService`를 Mockito로 목 처리한다.
   - 특성화 ①: `getByGroup("abc")`가 `SearchParam`에 **컬럼 `groupId`**로 조회 요청한다(현재 동작 고정).
   - 특성화 ②: `getByGroup`가 `groupId`만 접두로 검사하므로, 키 `"abcd:x"`(다른 그룹)가 `"abc"` 조회 결과에 **섞여 이름이 깨진다**는 현재 동작을 고정한다.
   - 특성화 ③: `getKey("a:b", "c")`와 `getKey("a", "b:c")`가 **같은 키** `"a:b:c"`가 된다는 현재 동작을 고정한다.
   - 특성화 ④: `remove(groupId)`는 `removeByGroup(groupId)`로 위임되고 `remove(groupId, name)`은 `removeByKey(getKey(...))`로 위임된다는 현재 동작을 고정한다(회귀 기준).
6. **격리 DB 특성화 테스트 작성**(`now-share-persistence-jpa/src/test/.../ShareDbCacheGroupQueryTest.java`).
   - 격리 인메모리 H2 + `LocalContainerEntityManagerFactoryBean` + `HibernateJpaVendorAdapter` + `PersistenceManagedTypes.of(ShareDbCacheEntity.class.getName())` + `hibernate.hbm2ddl.auto=create-drop` 패턴을 사용한다(`now-cm-data-jpa`의 `SolidCacheKeyContractTest`와 같은 방식). Spring 컨텍스트 전체를 만들지 않는다.
   - 실제 `ShareDbCacheEntity`를 **JPA 속성(`cacheGroup`)** 으로 저장해 두 그룹의 행을 만든다.
   - 특성화 ⑤: 검색 컬럼이 `groupId`인 `SearchParam`으로 조회하면 **속성 없음 예외**로 실패한다(현재 동작).
   - 특성화 ⑥: 검색 컬럼이 `cacheGroup`인 `SearchParam`으로 조회하면 **해당 그룹 행만** 반환한다(올바른 기준 속성).
   - 특성화 ⑦: `deleteByCacheGroup`은 **해당 그룹 행만** 지우고 다른 그룹 행은 남긴다.
7. **재현 확인.** 두 특성화 테스트가 **의도대로 현재 동작을 고정하는지**(예외 유형, 섞임 결과) 확인하고 결과를 기록한다. 특성화가 의도와 다르면 **단언을 약화하지 말고 중단·보고**한다.
8. **Stage 1 종료.** 프로덕션 로직은 수정하지 않는다. `aiworks/working/2026_12/task_m100_174_stage1.md`에 기준선·테스트 인프라·특성화 결과를 기록하고 Stage 1 커밋을 남긴다.

## 2. Stage 2 — 계약 구현(조회 컬럼명·접두사·키 규칙)

1. **D1 적용.** `DefaultSharePersistCacheInterService.getByGroup`의 검색 컬럼명을 `groupId` → **`cacheGroup`**으로 바꾼다(엔티티 속성명 일치). 컬럼 값은 **원본 `groupId`** 그대로다(D4).
2. **D2 적용.** 접두 검사를 `key.startsWith(groupId + ":")`로 바꾸고, 이름 추출은 접두 길이만큼 자른다. 접두가 맞지 않는 항목은 건너뛴다.
3. **D3 적용.** `getKey(groupId, name)`를 `encode(groupId) + ":" + name`으로 바꾸고, `encode`는 `%`를 먼저 `%25`로, `:`를 `%3A`로 치환한다. `name`은 가공하지 않는다.
   - 인코딩은 **그룹 접두에만** 적용한다. `name`에 `:`가 있어도 첫 `:` 이후 전체가 이름이므로 충돌하지 않는다.
   - `get`·`set`·`remove(groupId, name)`이 **같은 `getKey`** 를 쓰므로 키 생성 규칙이 세 경로에 일관되게 적용된다.
4. **접두 파싱 헬퍼.** D2·D3의 접두 비교와 이름 추출을 한 곳에 모은다(서비스 클래스 내부의 패키지-private 메서드). 조회·키 생성 규칙이 한 곳에서만 정의되게 한다.
5. **서비스 테스트를 계약 단언으로 교체.**
   - 조회 컬럼명이 `cacheGroup`이고 값이 원본 `groupId`다.
   - `getKey("a:b", "c")` ≠ `getKey("a", "b:c")`이고, 각각 `a%3Ab:c`·`a:b:c`가 된다. `getKey("a%3Ab", "c")`는 `a%253Ab:c`가 되어 앞의 두 키와 다르다.
   - `getByGroup("abc")` 결과에 그룹 `"abcd"`의 항목이 섞이지 않고, 이름이 깨지지 않는다.
   - 이름에 `:`가 포함돼도 이름 전체가 그대로 반환된다.
   - `remove(groupId)`·`remove(groupId, name)`의 위임 계약이 유지된다.
6. **격리 DB 테스트를 계약 단언으로 교체.** 검색 컬럼 `cacheGroup`으로 조회하면 해당 그룹 행만 반환하고, `groupId` 컬럼은 사용하지 않는다. `removeByGroup`은 해당 그룹만 지운다.
7. **검증.** §5의 명령을 실행한다. 실패하면 중단하고 원인을 기록한다.
8. **Stage 2 종료.** `aiworks/working/2026_12/task_m100_174_stage2.md`에 구현·계약 교체·검증 결과를 기록하고 Stage 2 커밋을 남긴다.

## 3. Stage 3 — 문서 정합화 + 회귀 + Graphify

1. **매뉴얼 추가.** `docs/manual/persistence-jpa-guide.md`에 `## 24. PersistCache 그룹·키 계약` 절을 추가하고 `## 문서 이력`에 행을 추가한다. 다음을 포함한다.
   - PersistCache 키 형식 `encode(groupId) + ":" + name`, 인코딩 규칙(`%`→`%25`, `:`→`%3A`), 이름은 첫 `:` 이후 전체.
   - 그룹 조회는 `cache_group` 태그(원본 `groupId`)로 필터하고 접두는 구분자를 포함해 검사한다.
   - `remove(groupId)`는 같은 태그 기준이므로 조회·제거가 일치한다.
   - 그룹 식별자는 요청 파라미터에서 오므로 구분자를 포함한 식별자도 안전하게 처리된다.
   - 기존 저장 키 중 인코딩 대상 문자(`%`, `:`)를 포함한 키는 새 규칙으로 조회되지 않으며, 세션 단위 임시 데이터이므로 마이그레이션 대상이 아니다.
2. **GLOSSARY 정합화.** `docs/specs/now-share/GLOSSARY.md`의 ShareDbCache 절에 PersistCache 키 형식과 그룹 태그 기준을 한두 문장으로 추가한다.
3. **회귀.** §5의 명령을 다시 실행해 기준선 대비 신규 실패 0을 확인한다.
4. **Graphify.** `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 **Git 무시 로컬 `graphify-out/` 산출물만** 갱신한다. HTML 생성과 산출물 커밋은 금지한다.
5. **Stage 3 종료.** `aiworks/working/2026_12/task_m100_174_stage3.md`에 문서·회귀·Graphify 결과를 기록하고 Stage 3 커밋을 남긴다.

## 4. Stage 4 — 최종 보고서와 todo 갱신

1. `aiworks/report/2026_12/task_m100_174_report.md`에 결함·결정·단계별 커밋·검증 명령과 종료 코드·변경 파일·한계·후속 항목을 기록한다.
2. `aiworks/todos/2026_12/todo_20261204.md`에 `## GitHub #174` 절을 갱신한다.
3. Stage 4 커밋 후 `git status`로 미커밋 변경이 없는지 확인하고 최종 승인을 요청한다.
4. **승인 경계.** 통합(merge)·push·Issue 종료는 각각 별도 승인 전 수행하지 않는다.

## 5. 검증 명령 및 통과 조건

```bash
./gradlew :now-share:now-share-inter-default:test
./gradlew :now-share:now-share-persistence-jpa:test
./gradlew :now-share:now-share-inter-default:spotlessJavaCheck
./gradlew :now-share:now-share-persistence-jpa:spotlessJavaCheck
./gradlew :now-share:now-share-inter-default:compileJava
./gradlew :now-share:now-share-persistence-jpa:compileJava
```

- 각 Gradle 실제 실행 전에 같은 명령에 `--dry-run`을 붙여 확인하고 dry-run 결과는 실행 증거와 구분해 기록한다.
- **통과 조건:** 검증 명령 종료 코드 0, 신규 실패 0, 기준선 초과 실패 0, 허용 범위 준수, 강제 중단 조건 없음. **통과한 게이트만** 다음 Stage로 넘어간다.
- **금지:** 자산 재생성, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업, 포매터 CLI 직접 실행, `spotlessApply`, 공개 API 시그니처 변경, 운영 의존성·버전 변경, 스키마·DBML 변경, 운영 DDL, Issue 조작·push·merge. 포맷은 Gradle `spotlessJavaCheck`만 사용한다.
- **검증 한계:** 격리 인메모리 H2 단일 스키마 검증이며 운영 DB·동시성·기존 키 마이그레이션은 보증하지 않는다.

## 6. 허용 범위 및 승인 게이트

변경은 [수행계획서 v1 §5 허용 파일 목록](task_m100_174.md#5-허용-파일-목록)으로 제한한다.

- `now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterService.java`
- `now-share/now-share-inter-default/build.gradle` (테스트 의존성 추가만)
- `now-share/now-share-inter-default/src/test/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterServiceTest.java` (신규)
- `now-share/now-share-persistence-jpa/build.gradle` (H2 테스트 의존성 추가만)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheGroupQueryTest.java` (신규)
- `docs/manual/persistence-jpa-guide.md`, `docs/specs/now-share/GLOSSARY.md`
- `aiworks/plans/2026_12/task_m100_174.md`, `aiworks/plans/2026_12/task_m100_174_impl.md`
- `aiworks/todos/2026_12/todo_20261204.md`
- `aiworks/working/2026_12/task_m100_174_stage1.md` ~ `task_m100_174_stage4.md`
- `aiworks/report/2026_12/task_m100_174_report.md`
- `.scratch/workflow/state/task_github_174.md` (Git 무시 로컬)
- `graphify-out/`의 Git 무시 로컬 산출물(커밋 금지)

- **승인 게이트:** 수행계획서 v1과 Batch Stage 1~4는 2026-12-04 `/todaytodo #174 batch`로 사전 승인되었다. **최종 결과 승인·통합·push·Issue 종료는 각각 별도 승인 대상**이다.
- **예산:** 150분 / 추적 25파일 / 8커밋. 초과하면 중단한다.
- **엄격 중단:** 범위 밖 파일·모듈·공개 API·스키마 변경이 필요해지거나, 검증 실패, 미결 설계 결정, 예산 초과, 사용자 미커밋 변경과의 충돌이 발생하면 즉시 중단하고 사유·재개 조건을 기록한다. 롤백은 별도 승인 후 Stage 커밋 단위로 수행한다.
