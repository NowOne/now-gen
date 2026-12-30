# CMS 다국어 라우팅 구현 Stage 1 완료보고서

## 1. 작업 식별·승인 상태

- Issue: GitHub `NowOne/now-msa` [#100](https://github.com/NowOne/now-msa/issues/100) `[CMS] 다국어 라우팅 구현` · 마일스톤 `V1.0.0`(플랫폼 번호 2, 문서 식별자 `m100`)
- 작업 브랜치: `local/task100` (기준 `c0b0aa424` = `devel` = `origin/devel`)
- Stage: **1 / 4** — 경로·로케일 정규화 규칙 고정 + 엔티티 제약 반영
- 승인 상태: 구현계획서 v1 **APPROVED**(2026-11-08) · Stage 1 소스 수정·커밋 허용 범위 **APPROVED**(2026-11-08, `계획서 그대로 허용`)
  - 허용 파일 5개: `CmsRoutePath.java` · `CmsRouteGuard.java`(신규) · `CmsRouteEntity.java` · `CmsRoutePathTest.java`(신규) · `CmsRouteGuardTest.java`(신규)
  - 허용 명령 3개 + 커밋 1건. **범위 밖 파일은 1건도 변경되지 않았다.**
- 이전 단계: Stage 없음 (첫 Stage). 선행 승인: 수행계획 v1 APPROVED, 구현계획 v1 APPROVED

## 2. Stage 목표

1. `now-cms/GLOSSARY.md` §5.6.1 의 경로 정규화 8단계를 **코드 순서 그대로** 구현하고 회귀 테스트로 고정한다.
2. §5.6.2 의 로케일 정책(소문자 BCP-47, `_`→`-`, 10자)을 서비스 계층 검증 규칙으로 만든다.
3. DBML `now_cms_route` 의 UNIQUE · index 가 실제 DB(H2 포함)에 생성되도록 엔티티 제약(D20)을 반영한다.
4. Stage 2 이후 서비스 구현이 재사용할 **규칙 계층(`CmsRouteGuard`)** 을 세운다.

## 3. 변경 내용

### 3.1 `CmsRoutePath.java` (cmm) — 정규화 3건 정정

| 문제 | 현행 | 이번 변경 |
| --- | --- | --- |
| 처리 순서 | query/fragment 제거가 percent-decode 보다 **앞** | GLOSSARY §5.6.1 순서대로 **percent-decode 를 먼저** 수행. `%3F` 로 인코딩된 `?` 는 디코딩 후 query 로 판정되어 제거된다 |
| `+` 훼손 | `java.net.URLDecoder.decode` → `+` 가 **공백으로 변환** | 자체 percent-decoder 로 교체. `+` 는 보존하고 `%2B` 는 `+` 로 복원. 잘못된 percent 표기(16진 2자리 미완성·비-hex)는 기존 fallback 과 동일하게 **전체 원문 유지** |
| `..` 처리 | `value.replace("/..", "").replace("..", "")` → `/a/../b` 가 `/a/b` 로 축약되지 않음 | `/` 기준 **세그먼트 단위 해석**. `..` 는 직전 세그먼트를 제거하고 루트를 넘지 않으며, `.` 는 제거 |

- 공개 시그니처·상수는 **변경하지 않았다**: `MAX_PATH_LENGTH=300`, `MAX_LOCALE_LENGTH=10`, `normalizePath`, `isValidPath`, `isPathTooLong`, `normalizeLocale`, `isValidLocale`, `decode`, `isLanguageTag`. (#105 가 재사용 예정인 public API 이므로 유지)
- `normalizePath` 의 반환 규약 유지: 입력 null/공백 → **null**(예외 아님), 루트 `/` 는 유지.
- `isLanguageTag` 를 BCP-47 형태로 좁혔다: 첫 언어는 영문자 2~8자, 하위 태그는 영숫자 1~8자. 숫자로 시작하는 언어(`1ko`)와 빈 태그(`-ko`, `ko-`, `ko--kr`)를 거부한다.
- `normalizeLocale` 은 길이를 검사하지 않고 정규화만 한다(길이는 `isValidLocale` 과 서비스 가드가 각각 검증).
- JavaDoc 을 **실제 구현 순서**에 맞게 갱신했다(클래스 JavaDoc + 전 메서드).

### 3.2 `CmsRouteGuard.java` (service-default/util) — 신규

`CmsContentGuard` 와 동일한 스타일(`public final class` + private 생성자 + 정적 메서드만, JPA 미참조, `CmException` + `CmErrorCode`).

| 메서드 | 동작 |
| --- | --- |
| `normalizeAndValidatePath(String)` | 정규화 결과 반환. null·공백(정규화 결과 null) 또는 300자 초과 → `DATA_VALIDATE_ERROR` + `{"cntPath"}` |
| `normalizeAndValidateLocale(String)` | 정규화 결과 반환. null·형식 오류 또는 10자 초과 → `DATA_VALIDATE_ERROR` + `{"cntLocale"}` |
| `validatePrimaryYn(String)` | `CmsConst.RoutePrimary.isValid` 실패(소문자 `y`, `X`, null 포함) → `DATA_VALIDATE_ERROR` + `{"primaryYn"}` |
| `assertRouteOwned(String, CmsRoute.DTO)` | 라우트 없음 → `DATA_NOT_FOUND`, 회사 불일치 → `ACCESS_DENIED` + `{"compOid"}`. 비교는 `Objects.equals` 로 null-safe |

- 클래스 JavaDoc 에 "저장·조회·트랜잭션 처리는 서비스 계층의 책임이며 JPA 를 직접 참조하지 않는다" · "정규화 호출은 CMS 서비스 계층에서만 수행한다(GLOSSARY §5.6)" 를 명시했다.

### 3.3 `CmsRouteEntity.java` (persistence-jpa) — D20 제약 반영

```java
@Table(
        name = "now_cms_route",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_now_cms_route_comp_locale_path",
                columnNames = {"comp_oid", "cnt_locale", "cnt_path"}),
        indexes = {
            @Index(
                    name = "idx_now_cms_route_comp_cnt_locale_primary",
                    columnList = "comp_oid, cnt_oid, cnt_locale, primary_yn")
        })
```

- DBML `now_cms_route` 의 Indexes 블록과 **1:1 대응**한다. 컬럼 매핑·필드·`@DynamicUpdate` 는 변경하지 않았다.
- **왜 필요한가**: H2 스키마는 `now-cms-webmvc-server/src/main/resources/sql/h2/db-schema.sql` 이 사실상 빈 스텁이라 Hibernate DDL 로 생성된다. 엔티티에 제약이 없으면 **DB UNIQUE 이중 방어가 실제로 존재하지 않아** Stage 2 의 동시 중복 등록 테스트가 서비스 사전 검사만 통과한다.

### 3.4 테스트

- `CmsRoutePathTest` (cmm) **신규 11건**: 한글/인코딩 한글 동일성 · `+` 보존 · 잘못된 인코딩 원문 유지 · `..`·`.` 세그먼트 해석 · 슬래시 정리와 루트 유지 · 디코딩 후 query/fragment/호스트 제거 · 빈 입력 무효 · 300자 경계 · 로케일 정규화 · 잘못된 언어 태그 거부 · 길이 상수 확인.
- `CmsRouteGuardTest` (service-default) **신규 8건**: 경로 정규화 반환 · 빈·초과 경로 거부 · 로케일 정규화 반환 · 빈·형식·길이 오류 로케일 거부 · `primary_yn` Y/N 만 허용 · 동일 회사 소유 허용 · 다른 회사 소유 거부 · 미존재 라우트 `DATA_NOT_FOUND`.
- 테스트 이름·주석은 한국어, `CmsContentGuardTest` 와 같은 JUnit 5 + `CmErrorCode.getErrorId()` 비교 패턴을 따랐다.

## 4. 구현계획서 대비 조정 사항

1. **허용 명령 외 추가 검증 1건을 실행했다** — `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test` (모듈 전체 회귀). 변경한 공용 유틸(`CmsRoutePath`)의 기존 호출자 부재를 확인한 뒤 회귀를 확정하기 위해 실행했으며 **소스를 변경하지 않는다**. 결과는 §5 에 기록했다.
2. `isLanguageTag` 판정 강도를 BCP-47 형태로 좁혔다. GLOSSARY §5.6.2 의 "소문자 BCP-47 language tag" 에 부합하며, `1ko` 처럼 숫자로 시작하는 값이 이전 구현에서는 통과했으나 현재는 거부된다. **저장 데이터 호환성 영향은 §7 참조**.
3. `normalizeLocale` 은 길이를 검사하지 않는다. 길이 검사는 `isValidLocale`(유틸)과 `CmsRouteGuard.normalizeAndValidateLocale`(서비스) 두 곳에서 수행한다. 중복 판정의 근거가 되는 정규화 결과는 항상 가드를 통과한 값이다.

## 5. 검증 결과

Orchestrator 가 **직접 재실행**해 확인한 값이다(서브에이전트 보고에 의존하지 않음).

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | `./gradlew :now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.util.CmsRoutePathTest"` | `0` (BUILD SUCCESSFUL) | **11건 통과 · 실패 0 · 스킵 0** (JUnit XML `TEST-com.nowone.cms.cmm.util.CmsRoutePathTest.xml`) |
| 2 | `./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.util.CmsRouteGuardTest"` | `0` (BUILD SUCCESSFUL) | **8건 통과 · 실패 0 · 스킵 0** (JUnit XML `TEST-com.nowone.cms.service.util.CmsRouteGuardTest.xml`) |
| 3 | `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-persistence-jpa:compileJava` | `0` (BUILD SUCCESSFUL) | 컴파일 성공 |
| 4 (추가) | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test` | `0` (BUILD SUCCESSFUL) | `now-cms-cmm` **16건 통과**(기준선 5 + 신규 11) · `now-cms-service-default` **72건 통과**(기준선 64 + 신규 8) · 실패 0 · 에러 0 |

- Gradle deprecation 경고(Gradle 10 비호환 예정 기능)와 native-access 경고가 출력되었으나 **빌드·테스트는 성공**했다.
- **미실행**: `:now-cm:now-cm-gen:test` 전체 · 루트 `build`/`test` · `spotlessApply` · `graphify update .` · `:now-mvc-server:now-admin-mvc-server:test` · GenTest 재실행.
  - `graphify update .` 은 Stage 4 계획(소스 변경 후 1회)에 배치했다.

## 6. 변경 파일

| 구분 | 파일 | 상태 |
| --- | --- | --- |
| 수정 | `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/util/CmsRoutePath.java` | 정규화 순서·`+` 보존 디코더·`..` 세그먼트 해석·JavaDoc |
| 신규 | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsRouteGuard.java` | 규칙 검증 4종 |
| 수정 | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsRouteEntity.java` | UNIQUE 1건 + index 1건 |
| 신규 | `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/util/CmsRoutePathTest.java` | 11건 |
| 신규 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/util/CmsRouteGuardTest.java` | 8건 |
| 문서 | `aiworks/working/2026_11/task_m100_100_stage1.md` | 본 보고서 |

- 커밋: `feat(cms): #100 Stage 1 라우팅 정규화 규칙 고정 + 엔티티 제약 반영` (허용된 5개 소스 파일 + 본 보고서)

## 7. 위험·미해결 사항

1. **정규화 순서 변경의 데이터 호환성** — `CmsRoutePath` 의 호출자는 현재 0건이고 `now_cms_route` 는 신규 도메인이라 **기존 저장 데이터가 없다.** 운영 데이터 유입 후에는 순서를 되돌릴 수 없으므로 Stage 2 에서 저장값 계약(§5.6.1)이 그대로 지켜지는지 저장 경로 테스트로 확인해야 한다.
2. **H2 실제 제약 생성은 아직 미확인** — Stage 1 은 엔티티에 제약을 **선언**했지만, H2 DDL 에 UNIQUE 가 실제로 생성되는지는 Stage 2 의 `CmsRouteConstraintTest` 에서 검증한다. Stage 1 검증 범위에는 persistence-jpa 테스트가 포함되지 않았다.
3. **운영 DB collation 미확인** — 확정 (마) "경로 대소문자 유지"는 운영 MySQL collation 이 case-insensitive 이면 대소문자만 다른 경로가 중복으로 판정될 수 있다. 운영 스키마 collation 확인은 Stage 4 검증 항목에 포함한다.
4. **`isLanguageTag` 강화의 파급** — `1ko` 류 값이 이전에는 통과했으나 이제 거부된다. 저장 데이터가 없어 즉시 영향은 없으나, #105 가 같은 유틸을 재사용하므로 규칙을 JavaDoc 에 고정했다.
5. **관리자 서버 스키마 테스트 기준선** — Stage 1 은 관리자 서버 모듈을 건드리지 않았다. 잔존 실패 기준선은 Stage 4 에서 재확인한다.

## 8. Skill Router 결과

| Workflow 단계 | 선택된 Skill | 선택 이유 | 상태 |
| --- | --- | --- | --- |
| STAGE_1 | `java-coding-standards` | 명시적 타입(가변 `var` 금지)·JavaDoc·Palantir 포맷 준수 | 적용 완료(구현 에이전트가 문서 확인 후 반영) |
| STAGE_1 | `tdd` | 정규화 순서·`+`·`..`·로케일·검증 계약을 테스트로 고정 | 적용 완료(신규 테스트 19건) |
| STAGE_1 | `hyper-waterfall` | 허용 범위 준수·단계 보고·승인 게이트 | 적용 완료 |
| STAGE_1 | `skill-router` | 위험도 HIGH 유지·필수 검증 항목 정의 | 적용 완료(§5 검증) |
| — | `code-review` · `simplify` · `diagnosing-bugs` | Stage 2 이후 후보 | 미실행 |

- Router 출력은 제안이며 승인 증거가 아니다. 누락 Skill 없음(설치 확인된 Skill 중 단계에 필요한 것만 사용).

## 9. 다음 단계 진입 조건

Stage 2(저장 규칙·기본 라우트 단일성·중복 차단)로 진입하려면 **Stage 1 승인이 필요**하다. Stage 2 는 아래를 포함하므로 Stage 1 산출물을 전제로 한다.

- `CmsRouteService` SPI 확장(`disable`/`enable`/`resolve` 선언) 및 `DefaultCmsRouteService` 구현
- `CmsRouteRepository` SPI + `CmsRouteJPARepository` 파생 쿼리(`findByPath` · `findPrimaryForUpdate` 등) + JPAdapter 구현
- `primary_yn` demote 를 `PESSIMISTIC_WRITE` row lock(oid 오름차순) 으로 구현
- DB UNIQUE 위반 → `ALREADY_REGISTERED_VALUE` 변환 (**Stage 1 의 엔티티 제약이 전제** — 없으면 검증 불가)
- 신규 테스트 3종(`DefaultCmsRouteServiceTest` · `CmsRouteConstraintTest` · `CmsRouteConcurrencyIntegrationTest`)

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: Stage 1 허용 범위(소스 5개 파일) 안에서 정규화 규칙 고정·규칙 가드 신설·엔티티 제약 반영·테스트 19건 추가를 구현했다.
- **검증**: 4개 명령(허용 3개 + 회귀 1개) 전부 종료 코드 0. 신규 테스트 **19건 통과**, 대상 모듈 회귀 **88건 통과(cmm 16 + service-default 72)**, 실패 0.
- **미실행**: GenTest 실행, 루트 `build`/`test`, `spotlessApply`, `graphify update .`, 관리자 서버 테스트, push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING` (stage 1/4). `current_stage` 승인 `PENDING`.

### 요청할 승인

1. **Stage 1 결과 승인** — §3 변경 내용·§5 검증 결과·§7 위험을 검토해 승인해 주신다. 승인 시 상태는 `STAGE_APPROVED` 로 전이하고 Stage 2 구현으로 진입한다.
2. **Stage 2 소스 수정·커밋 허용 범위 지정** — 허용 파일·허용 명령·허용 커밋 건수를 지정해 주신다(기본안: 구현계획서 `aiworks/plans/2026_11/task_m100_100_impl.md` Stage 2 표 그대로).
3. **미승인 사항 유지** — push·merge·PR·태그·Issue 종료·`now-cm-webui` `dist/` 반영은 별도 승인 대상이며 이번 승인 범위에 포함되지 않는다.
