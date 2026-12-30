# Stage 1 완료보고서 — 기준선, 최소 테스트 인프라, 특성화(재현) 테스트 (#174)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #174 (상위 #165 JPA-10 후속), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task174` / `0b5bc775f`
- **단계:** Stage 1 / 4 (기준선 + 테스트 인프라 + 특성화 재현)
- **실행일:** 2026-12-04
- **상태:** 완료. **프로덕션 로직은 아직 수정하지 않았다.**

## 1. 수행 내용

1. 두 now-share 모듈의 기준선 측정.
2. 수락 조건 5가 명시한 선행 조건(#175의 테스트 타깃 구성)의 **최소분**을 구성: `now-share-inter-default`에 JUnit·Mockito, `now-share-persistence-jpa`에 H2 기반 테스트 의존성.
3. 서비스 단위 특성화 테스트 6건과 격리 DB 특성화 테스트 3건으로 **현재 동작을 고정**했다.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-share:now-share-inter-default:test` | 0 | **6건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-persistence-jpa:test` | 0 | **3건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-share:now-share-inter-default:spotlessJavaCheck` | 0 | 통과 |
| `:now-share:now-share-persistence-jpa:spotlessJavaCheck` | **1 (기존 실패)** | **변경 전에도 실패하던 4개 파일의 포맷 위반** (아래 §6) |

> 편집 전 두 모듈은 `src/test` 소스가 없어 `test` 작업이 `NO-SOURCE`였다. **이번 Stage가 이 모듈들의 첫 회귀 테스트 기반**이다.

## 3. 특성화 테스트가 고정한 현재 동작 (결함의 증거)

| 관찰 | 현재 동작 | 근거 테스트 |
| --- | --- | --- |
| 그룹 조회 컬럼명 | **`groupId`** 로 조회 요청한다(엔티티 속성은 `cacheGroup`) | `groupQueryCurrentlyUsesGroupIdColumn` |
| 접두 검사 | 구분자 없이 `startsWith(groupId)` → 그룹 `abc` 조회에 `abcd` 그룹 항목이 **섞이고 이름이 `:y` 로 깨진다** | `groupQueryCurrentlyLeaksOtherGroupEntries` |
| 키 생성 | `getKey("a:b","c")` == `getKey("a","b:c")` → **구분자로 인한 키 충돌** | `keyGenerationCurrentlyCollidesOnSeparator` |
| DB 조회 | 존재하지 않는 속성 `groupId`로 조회하면 **`IllegalArgumentException`**으로 실패한다 | `groupQueryWithUnknownColumnCurrentlyFails` |
| DB 조회(올바른 속성) | `cacheGroup`으로 조회하면 **해당 그룹 행만** 반환한다 | `groupQueryWithCacheGroupColumnReturnsOnlyThatGroup` |
| 그룹 태그 | `cache_group`에는 **원본 그룹 식별자**가 저장되고, 그룹 기준 삭제는 그 태그의 행만 지운다 | `groupDeleteRemovesOnlyThatGroupRows` |
| 제거 경로 | `remove(groupId)` → `removeByGroup(groupId)`, `remove(groupId,name)` → `removeByKey(getKey(...))` 위임 | `removeByGroupCurrentlyDelegatesToRemoveByGroup`, `removeByNameCurrentlyDelegatesToRemoveByKey` |
| 저장 경로 | `saveValue("g1:n1", "v1", 0L, "g1")` — 그룹 태그는 원본 값 | `setCurrentlySavesRawGroupId` |

- 1·4번이 **그룹 조회가 성립하지 않는** 원인이다. 2·3번이 **다른 그룹 항목 혼입과 그룹 간 키 충돌**의 원인이다.
- 5·6·7·8번은 **정상 동작으로 확인된 기준**이며 Stage 2에서 회귀 계약으로 고정한다.

## 4. 최소 테스트 인프라 (수락 조건 5의 선행 조건)

- `now-share-inter-default/build.gradle`: `testImplementation platform("org.junit:junit-bom:${junitVersion}")`, `junit-jupiter`, `mockito-junit-jupiter`, `testRuntimeOnly junit-platform-launcher` 추가. 기존 `tasks.named('test') { useJUnitPlatform() }`는 그대로다. **운영 의존성과 버전은 변경하지 않았다.**
- `now-share-persistence-jpa/build.gradle`: `testImplementation 'org.springframework.boot:spring-boot-starter-data-jpa'`, `testRuntimeOnly 'com.h2database:h2'` 추가. **운영 의존성과 버전은 변경하지 않았다.**
- 격리 DB 테스트는 `LocalContainerEntityManagerFactoryBean` + `HibernateJpaVendorAdapter` + `PersistenceManagedTypes.of(ShareDbCacheEntity.class.getName())` + `hibernate.hbm2ddl.auto=create-drop` 패턴을 사용한다(`now-cm-data-jpa`의 `SolidCacheKeyContractTest`와 동일 패턴). Spring 컨텍스트 전체를 만들지 않고 운영·공유 DB는 사용하지 않는다.
- **#175와 겹치는 부분:** 테스트 타깃 구성(#175 수락 조건 1). #175의 남은 항목(만료 TTL 회귀 테스트, 키 계약 테스트)은 **#175에 그대로 남긴다.**

## 5. 변경 파일

- `now-share/now-share-inter-default/build.gradle` (테스트 의존성)
- `now-share/now-share-inter-default/src/test/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterServiceTest.java` (신규 1개)
- `now-share/now-share-persistence-jpa/build.gradle` (H2 테스트 의존성)
- `now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheGroupQueryTest.java` (신규 1개)
- `aiworks/plans/2026_12/task_m100_174.md`, `aiworks/plans/2026_12/task_m100_174_impl.md`, `aiworks/todos/2026_12/todo_20261204.md`

## 6. 기존 상태의 문제(이번 변경과 무관)

`:now-share:now-share-persistence-jpa:spotlessJavaCheck`는 **이번 변경 이전에도 실패**한다. 위반 파일은 `ShareDbCacheEntity.java`, `ShareSolidCacheEntity.java`, `ShareDbCacheJPARepository.java`, `ShareSolidCacheJPARepository.java` 4개로, 모두 #171에서 수정된 파일의 Palantir 포맷 정합 문제다. **이번 Stage에서 만든 파일은 위반 목록에 없다.** 포매터 직접 실행(`spotlessApply`)은 금지되어 있어 손대지 않았고, 별도 후속 항목으로 기록한다.

## 7. 위험·미해결 사항

- 어댑터 생성자에 필요한 upsert 쿼리 문자열이 비어 있으면 `CmException`이 발생한다. 테스트는 운영과 동일한 `[solid_cache_name]` 치환 규칙의 **최소 MERGE 템플릿**을 사용하며 이 쿼리는 **실행되지 않는다**.
- 격리 DB 검증은 H2 단일 스키마에 한정된다. 운영 DB 방언·동시성·기존 저장 키의 마이그레이션은 보증 대상이 아니다.

## 8. 다음 단계

**Stage 2 착수.** D1(조회 컬럼명 `cacheGroup`)·D2(접두에 구분자 포함)·D3(키 인코딩 규칙)·D4(그룹 태그 원본 유지)를 구현하고, 특성화 단언을 승인된 계약 단언으로 교체한다.
