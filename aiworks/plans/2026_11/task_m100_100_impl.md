# CMS 다국어 라우팅 구현 구현계획서

## 1. 개요와 승인 기준

- 버전: v1 / 작성일: 2026-11-08 (시스템 시각 KST 기준 `2026-11-08 08:2x`)
- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / [#100](https://github.com/NowOne/now-msa/issues/100)
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 작업 브랜치: `local/task100` (기준 `c0b0aa424` = `devel` = `origin/devel`)
- 승인된 수행계획: `aiworks/plans/2026_11/task_m100_100.md` **v1 승인 완료(2026-11-08, 사용자 메시지 `승인`)**
  - 승인 범위: §3.3 설계 결정 **D1~D20** · §5 영향·제외 범위 · §6 수락 조건 **17개** · §7 검증 경로
  - **§3.4 미확정 11건은 전부 기본안 적용으로 확정**(2026-11-08, 사용자 명시 승인)
- Task Tiering: **Full Task (HIGH)** — 본 구현계획은 **4단계**로 나누며, **각 단계 완료 시마다 작업지시자 승인을 받는다**.
- 이번 사용자 지시의 허용 범위: Issue 조회, 브랜치 확인, 읽기 조사, 오늘 할 일·Workflow 상태·수행계획서·구현계획서 작성까지. **소스 수정·커밋·push·merge·Issue 종료는 허용되지 않았다.**
- **본 문서는 승인 전이다. 소스 수정은 이 문서가 승인되고 Stage별 허용 범위가 명시된 뒤에만 시작한다.**

### 1.1 확정된 §3.4 기본안 (11건)

| 항목 | 확정 내용 |
| --- | --- |
| (가) | 정규화 순서·`+`·`..` 정정을 **이번 작업에서 수행**한다 (D3·D4) |
| (나) | 해석 결과의 content 는 **live 리비전**으로 채운다 (`CmsContentService.getLiveContent`) |
| (다) | InterService 는 **해석 결과 전체(route + content)** 를 노출한다 (D13) |
| (라) | `enable`(재활성화) 을 `disable` 와 **함께 제공**한다 (D10) |
| (마) | 경로는 **대소문자를 유지**한다(case-sensitive). 운영 DB collation 확인을 검증 항목에 포함한다 (D5) |
| (바) | `primary_yn` 서비스 기본은 `'N'`, **DBML 은 무변경**이다 (D7·D16) |
| (사) | `resolve` 의 `compOid` 는 **필수**다 (D11) |
| (아) | 목록 조회는 `ENABLED`/`DISABLED` 를 포함하고 `TRASHED`/`DELETED` 를 제외한다 |
| (자) | **REST 노출은 이번 범위에서 제외**한다 (GraphQL · InterService 만) |
| (차) | `primary_yn` 단일성 기준은 **`now-cms/GLOSSARY.md` §5.6.3** 이다. DBML·specs 문구는 변경하지 않는다 |
| (카) | SDL 은 **엔티티별 `cms.route.graphqls` 에만** 추가한다. 단일 `cms.graphqls` 통합은 별도 이슈로 분리한다 |

### 1.2 구현계획 정정 기록

- **2026-11-08 (Stage 2 착수 전)** — Stage 2 표의 `CmsRouteService` SPI 추가 목록에 있던 `resolve` 를 제거하고 Stage 3 으로 옮겼다. 반환 타입 `CmsRoute.ResolveResult` 가 Stage 3 에서 생성되므로 Stage 2 에서는 컴파일할 수 없다. **Stage 2 의 허용 파일 목록·커밋 범위·수락 조건은 변경되지 않았고(`resolve` 는 Stage 3 에 이미 포함되어 있었다), 범위 확장이 아니다.**
- **2026-11-08 (Stage 2 착수 전)** — **D8 정정**: primary 단일성 보장의 직렬화 앵커를 **조합 라우트 행 → 콘텐츠 행**(`CmsContentRepository.getForUpdate(cntOid)` 재사용)으로 바꿨다. 조합 라우트 행 잠금만으로는 기존 행이 없는 조합에서 상대의 미커밋 행이 보이지 않아 승인된 수락 조건 7을 만족할 수 없다. 잠금 순서는 "콘텐츠 행 → 라우트 행" 고정. **파생 규칙 2건**(콘텐츠 존재 필수 → `DATA_NOT_FOUND`, 라우트·콘텐츠 회사 정합 → `ACCESS_DENIED`)을 함께 확정했다. 신규 파일·DBML·공개 API 변경 없음. **작업지시자 승인 완료(2026-11-08).**
- **2026-11-08 (Stage 3 착수 전)** — Stage 3 허용 파일 목록에 `CmsRouteService.java` · `CmsRouteRepository.java` · `CmsRouteJPARepository.java` · `CmsRouteJPAdapterRepository.java` 를 추가했다. `resolve` SPI 선언과 해석 조회(`findByCompOidAndCntPath` 등)는 Stage 2 에서 미룬 항목이므로 Stage 3 에서 함께 처리해야 한다. **Stage 3 의 허용 파일 15개 + 신규 테스트 3개로 확정**, 그 외 범위 변경 없음.
- **2026-11-08 (Stage 3 착수 중)** — Stage 3 이 `DefaultCmsRouteService` 에 `CmsContentService` 를 주입하면서 Stage 2 테스트 2개(`DefaultCmsRouteServiceTest` · `CmsRouteConcurrencyIntegrationTest`)의 생성자 호출이 깨진다. **호환 오버로드(4인자 + `@Autowired` 5인자)를 두는 대신**, Stage 3 허용 범위에 위 2개 파일을 추가해 **생성자 호출 인자만** 수정한다(테스트 assertion·케이스·이름 불변). 이유: 호환 오버로드는 `cmsContentService` 이 `null` 인 부분 초기화 빈을 남겨 `resolve` 호출 시 NPE 위험이 있고, Spring 주입 대상도 모호해진다. 최종 허용 범위 = 소스 15개 + 신규 테스트 3개 + Stage 2 테스트 2개(수정) = **20개 파일**, 커밋 1건.
- **2026-11-08 (Stage 4 착수 전)** — Stage 4 검증 명령에서 **관리자 서버 `:now-mvc-server:now-admin-mvc-server:test` 를 제외**한다(작업지시자 승인). 그 결과 실제 SDL 스키마 빌딩 검증과 관리자 서버 잔존 실패 기준선은 이번 작업에서 확정되지 않으며, **최종 결과보고서의 잔여 위험·미해결 항목으로 명시**한다.

## 2. 단계 설계 (4단계)

| Stage | 제목 | 산출물 | 주요 검증 | 커밋 |
| --- | --- | --- | --- | --- |
| 1 | 경로·로케일 정규화 규칙 고정 + 엔티티 제약 반영 | `CmsRoutePath` 정정 · `CmsRouteGuard` 신규 · `CmsRouteEntity` 제약 · 단위 테스트 | cmm·service-default 컴파일 + 정규화/검증 단위 테스트 | Stage 1 |
| 2 | 등록·수정·비활성화·기본 라우트 단일성·중복 차단 | 서비스 SPI/구현체 · persistence SPI/파생 쿼리 · 중복/동시성 통합 테스트 | service-default·persistence-jpa 컴파일 + 서비스/DB 통합 테스트 | Stage 2 |
| 3 | 경로 해석(resolve) + 공개 계약 | `CmsRoute.ResolveResult` · `resolve` 서비스 구현 · GraphQL(SDL·컨트롤러) · `CmsRouteInterService` · UI 쿼리 등록 | 컨트롤러·Inter 계약 테스트 + 해석 통합 테스트 | Stage 3 |
| 4 | 회귀 검증 · 문서 현행화 · 최종 결과보고서 | GLOSSARY 정정 · 스키마 기준 테스트 · 전체 회귀 · 최종 보고서 | now-cms 전체 + 관리자 서버 계약 테스트 기준선 · `graphify update .` | Stage 4 |

> 단계 간 의존: Stage 2 → 3 은 `resolve` SPI(`CmsRouteService.resolve`)를 Stage 2 에서 선언만 하고 구현을 Stage 3 에서 한다. Stage 4 는 Stage 1~3 산출물에 의존한다.

---

### Stage 1 — 경로·로케일 정규화 규칙 고정 + 엔티티 제약 반영

**목적**: §5.6.1·§5.6.2 정규화 규칙을 **코드와 테스트로 고정**하고, DBML 의 UNIQUE/index 가 실제 DB 에 반영되는 상태를 만든다.

**변경 파일 (소유권 단일)**

| 계층 | 파일 | 변경 내용 |
| --- | --- | --- |
| cmm | `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/util/CmsRoutePath.java` | ① 처리 순서를 GLOSSARY §5.6.1 8단계로 정정(percent-decode 를 query/fragment 제거보다 **앞으로** 이동) ② `URLDecoder` 를 **path 전용 percent-decode**로 교체해 `+` 를 공백으로 바꾸지 않게 함(부수: `%2B` → `+` 정상 복원) ③ `..` 를 **세그먼트 단위 해석**으로 교체(직전 세그먼트 제거, 루트 초과 시 루트 고정) ④ JavaDoc 을 실제 순서에 맞게 갱신 |
| service-default | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsRouteGuard.java` | **신규.** `normalizeAndValidatePath`(정규화 + 최대 300자 + null/빈 값 → `DATA_VALIDATE_ERROR`), `normalizeAndValidateLocale`(정규화 + 최대 10자 + language tag 검증), `validatePrimaryYn`(`CmsConst.RoutePrimary.isValid`), `assertRouteOwned`. **JPA 를 참조하지 않는다** |
| persistence-jpa | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsRouteEntity.java` | `@Table` 에 `uniqueConstraints = @UniqueConstraint(name="uq_now_cms_route_comp_locale_path", columnNames={"comp_oid","cnt_locale","cnt_path"})` 와 `indexes = @Index(name="idx_now_cms_route_comp_cnt_locale_primary", columnList="comp_oid,cnt_oid,cnt_locale,primary_yn")` 반영 (D20) |
| 테스트 | `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/util/CmsRoutePathTest.java` | **신규.** 정규화 8단계 고정 테스트 |
| 테스트 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/util/CmsRouteGuardTest.java` | **신규.** 검증 규칙 단위 테스트 |

**검증 항목 (수락 조건 1~5, 13)
- `/한글` ≡ `/%ED%95%9C%EA%B8%80` (동일 경로로 정규화)
- `/a+b` → `/a+b` (`+` 보존), `%2B` → `+`
- `/a/../b` → `/b`, `/a/../../b` → `/b`, `/../x` → `/x`
- `//a//b` → `/a/b`, `/a/` → `/a`, `/` → `/` (루트 유지)
- `http://host/a?x=1#f` → `/a` (스킴·authority·query·fragment 제거)
- `/a%3Fb` → `/a` — 정규화 순서가 **percent-decode → query/fragment 제거** 이므로, 디코딩된 `?` 는 query 로 판정되어 제거된다(GLOSSARY §5.6.1 순서를 그대로 따른 결과)
- `ko_KR` → `ko-kr`, `KO` → `ko`, `""`·`1ko`·`-ko`·`ko-` 거부, 10자 초과 거부, 빈 경로 거부(루트 아님)
- H2 스키마에 `uq_now_cms_route_comp_locale_path` UNIQUE 와 `idx_now_cms_route_comp_cnt_locale_primary` index 가 생성됨

**검증 명령 (정확한 명령)**
```bash
./gradlew :now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.util.CmsRoutePathTest"
./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.util.CmsRouteGuardTest"
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-persistence-jpa:compileJava
```
- 금지: `:now-cm:now-cm-gen:test` 전체 실행 · 루트 `build`/`test` · 기존 GenTest 재실행

**단계 보고서**: `aiworks/working/2026_11/task_m100_100_stage1.md`
**커밋**: `feat(cms): #100 Stage 1 라우팅 정규화 규칙 고정 + 엔티티 제약 반영` (승인된 파일만 stage)

---

### Stage 2 — 등록·수정·비활성화·기본 라우트 단일성·중복 차단

**목적**: `now_cms_route` 저장 경로에 §5.6.2·§5.6.3·§5.6.5 규칙을 적용한다.

**변경 파일**

| 계층 | 파일 | 변경 내용 |
| --- | --- | --- |
| service | `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsRouteService.java` | SPI 추가: `disable(String compOid, String oid)`, `enable(String compOid, String oid)`. **`resolve` 는 Stage 3 에서 추가**한다(반환 타입 `CmsRoute.ResolveResult` 가 Stage 3 에서 생성되므로 Stage 2 에서는 컴파일 불가) |
| service-default | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java` | `add`/`edit` 에 정규화·검증·중복 사전 검사·**`primary_yn` 기본 `'N'` 강제**·기존 primary demote 적용. `disable`/`enable` 추가(`item_status` 전환, `CmsRoute.Event.EDIT` 발행 + data) |
| service-default | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsRouteGuard.java` | 중복 판정 보조(동일 `(comp_oid, cnt_locale, cnt_path)` 존재 확인)·상태 전이 검증 추가 |
| persistence | `now-cms/now-cms-persistence/src/main/java/com/nowone/cms/persistence/CmsRouteRepository.java` | SPI 추가: `findByPath(compOid, cntLocale, cntPath)`, `findByCompOidAndCntOidAndCntLocale(compOid, cntOid, cntLocale)`, `findPrimaryForUpdate(compOid, cntOid, cntLocale)`(잠금), `findByCompOidAndCntPath(compOid, cntPath)` |
| persistence-jpa | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsRouteJPARepository.java` | 위 파생 쿼리 구현. `findPrimaryForUpdate` 는 `@Lock(PESSIMISTIC_WRITE)` |
| persistence-jpa | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsRouteJPAdapterRepository.java` | SPI 구현 + `DataIntegrityViolationException` → `ALREADY_REGISTERED_VALUE` 변환 |
| 테스트 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/DefaultCmsRouteServiceTest.java` | **신규.** add/edit/disable/enable/primary demote/중복 거부 |
| 테스트 | `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsRouteConstraintTest.java` | **신규.** H2 UNIQUE 위반 → `ALREADY_REGISTERED_VALUE` |
| 테스트 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsRouteConcurrencyIntegrationTest.java` | **신규.** 동시 `'Y'` 등록 1건만 성공 · 동시 중복 등록 1건만 성공 |

**핵심 규칙 (구현 기준)**
1. 저장 직전 `cnt_path` 는 `CmsRoutePath.normalizePath` 결과, `cnt_locale` 은 `normalizeLocale` 결과다.
2. 신규 라우트의 `primary_yn` 은 **명시 `'Y'` 요청이 아니면 `'N'`** 으로 저장한다 (DBML default `'Y'` 무시).
3. `'Y'` 요청 시 **대상 콘텐츠 행을 먼저 `PESSIMISTIC_WRITE` 로 잠근다**(`CmsContentRepository.getForUpdate`). 콘텐츠가 없으면 `DATA_NOT_FOUND`, 콘텐츠의 `compOid` 가 다르면 `ACCESS_DENIED`. 이어서 동일 `(comp_oid, cnt_oid, cnt_locale)` 의 기존 `'Y'` 행을 잠글(`oid` 오름차순) 뒤 `'N'` 으로 내리고 신규를 `'Y'` 로 저장한다. **잠금 순서는 항상 "콘텐츠 행 → 라우트 행"** (데드락 방지).
4. 중복은 서비스 사전 검사 + DB UNIQUE 이중 방어. DB 위반은 `ALREADY_REGISTERED_VALUE` 로 변환한다.
5. `disable` 은 `item_status='DISABLED'`, `enable` 은 `'ENABLED'` 로 전환한다(라우트 행 자체를 잠근다). 경로 점유는 유지된다.
6. 목록 조회는 `ENABLED`/`DISABLED` 를 포함하고 `TRASHED`/`DELETED` 를 제외한다.

**검증 항목 (수락 조건 6~10)
- 동일 `(comp_oid, cnt_locale, cnt_path)` 2차 등록 거부 · 동시 등록 1건만 성공
- `'Y'` 등록 시 기존 `'Y'` 가 `'N'` 으로 변경 · 동시 `'Y'` 등록 후 `'Y'` 1건
- 신규 라우트 기본 `primary_yn='N'` · `'Y'`/`'N'` 외 값 거부
- 비활성 라우트는 해석 대상 제외(Stage 3에서 검증)·같은 경로 재등록 거부·재활성화 가능

**검증 명령**
```bash
./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.impl.DefaultCmsRouteServiceTest" --tests "com.nowone.cms.service.impl.CmsRouteConcurrencyIntegrationTest"
./gradlew :now-cms:now-cms-persistence-jpa:test --tests "com.nowone.cms.persistence.jpa.CmsRouteConstraintTest"
./gradlew :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-service-default:compileJava
```

**단계 보고서**: `aiworks/working/2026_11/task_m100_100_stage2.md`
**커밋**: `feat(cms): #100 Stage 2 라우트 저장 규칙·기본 라우트 단일성·중복 차단 구현`

---

### Stage 3 — 경로 해석(resolve) + 공개 계약

**목적**: §5.6.4 해석 규칙을 구현하고 GraphQL·InterService 로 공개한다.

**변경 파일**

| 계층 | 파일 | 변경 내용 |
| --- | --- | --- |
| cmm | `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsRoute.java` | `ResolveResult` 중첩 타입 신규(route + content) |
| service | `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsRouteService.java` | `resolve(String compOid, String locale, String path)` **선언**(Stage 2 에서 SPI 를 뺀 것을 복구) |
| service-default | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java` | `resolve` 구현: 정규화 → locale 지정 시 exact match → 없으면 `(comp_oid, cnt_path)` 중 `primary_yn='Y'` 우선 → 없으면 `item_status='ENABLED'` 중 먼저 등록된 것. 해석된 route 의 `cnt_oid` 로 `CmsContentService.getLiveContent` 호출, 없거나 `DELETED` 면 해석 실패 |
| persistence | `now-cms/now-cms-persistence/src/main/java/com/nowone/cms/persistence/CmsRouteRepository.java` | `findByCompOidAndCntPath(compOid, cntPath)` + `findPrimaryByCompOidAndCntPath(compOid, cntPath)` 추가 (Stage 2 에서 미사용이라 미룬 해석 조회) |
| persistence-jpa | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsRouteJPARepository.java` | 위 해석 조회 파생 쿼리 (등록 순 정렬 포함) |
| persistence-jpa | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsRouteJPAdapterRepository.java` | 위 SPI 구현 |
| graphql-service | `now-cms/now-cms-graphql-service/src/main/java/com/nowone/cms/graphql/service/CmsRouteGqlService.java` | `resolve` 위임 선언 |
| graphql-service-default | `now-cms/now-cms-graphql-service-default/src/main/java/com/nowone/cms/graphql/service/impl/DefaultCmsRouteGqlService.java` | 동일 |
| graphql-controller | `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/CmsRouteQueryGqlController.java` | `resolve` 매핑 추가 (`CmsContentQueryGqlController.revisions` 패턴 준용) |
| graphql-controller | `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/CmsRouteMutationGqlController.java` | `disable` / `enable` 매핑 추가 |
| SDL | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.route.graphqls` | `type CmsRouteResolveResult { route: CmsRoute, content: CmsContent }` 추가 · `CmsRouteQuery.resolve(locale: String, path: String!): CmsRouteResolveResult` · `CmsRouteMutation.disable(oid: String!): CmsRoute` / `enable(oid: String!): CmsRoute` |
| inter | `now-cms/now-cms-inter/src/main/java/com/nowone/cms/inter/CmsRouteInterService.java` | **신규.** `CmsRoute.ResolveResult resolve(String compOid, String locale, String path)` (cmm 의 타입만 참조) |
| inter-default | `now-cms/now-cms-inter-default/src/main/java/com/nowone/cms/inter/impl/DefaultCmsRouteInterService.java` | **신규.** `CmsRouteService` 위임 구현 |
| WebUI JS | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/cms/cms.route.gql.query.js` | 해석 쿼리 1건 + `disable`/`enable` mutation 등록. **`dist/` 번들 재생성 금지** |
| 테스트 | `now-cms/now-cms-graphql-service-default-controller/src/test/java/com/nowone/cms/graphql/controller/CmsRouteGqlControllerTest.java` | **신규.** SDL 계약 테스트 |
| 테스트 | `now-cms/now-cms-inter-default/src/test/java/com/nowone/cms/inter/impl/DefaultCmsRouteInterServiceTest.java` | **신규.** Inter 계약 위임 테스트 |
| 테스트 | `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/CmsRouteResolveIntegrationTest.java` | **신규.** 해석 순서·비활성 제외·콘텐츠 부재 처리 |

**핵심 규칙 (구현 기준)**
1. 해석은 `item_status='ENABLED'` 인 라우트만 사용한다.
2. 해석 순서는 §5.6.4 의 4단계를 **그대로** 따른다.
3. 해석 결과 content 는 **live 리비전**으로 채운다(확정 (나)).
4. `compOid` 는 **필수**다(확정 (사)). 부재 시 `DATA_VALIDATE_ERROR`.
5. `locale` 이 없으면 exact match 를 시도하지 않고 primary/먼저 등록된 경로로 넘어간다.

**검증 항목 (수락 조건 10~12)
- exact match 우선 → primary 우선 → 먼저 등록된 ENABLED 순서 검증
- 비활성 라우트는 해석되지 않음
- 해석된 콘텐츠가 없거나 `DELETED` 면 해석 실패
- GraphQL SDL ↔ 컨트롤러 바인딩 일치, `CmsRouteResolveResult` 타입 존재
- InterService 위임 결과가 서비스 결과와 동일

**검증 명령**
```bash
./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.impl.CmsRouteResolveIntegrationTest"
./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests "com.nowone.cms.graphql.controller.CmsRouteGqlControllerTest"
./gradlew :now-cms:now-cms-inter-default:test --tests "com.nowone.cms.inter.impl.DefaultCmsRouteInterServiceTest"
./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava
```

**단계 보고서**: `aiworks/working/2026_11/task_m100_100_stage3.md`
**커밋**: `feat(cms): #100 Stage 3 경로 해석 API와 공개 계약(GraphQL·InterService) 구현`

---

### Stage 4 — 회귀 검증 · 문서 현행화 · 최종 결과보고서

**목적**: 전체 회귀로 회귀 없음을 입증하고, 문서를 현행화하고, 최종 결과보고서를 작성한다.

**변경 파일**

| 대상 | 내용 |
| --- | --- |
| `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsContentSchemaBaselineTest.java` | `now_cms_route` 대응 케이스 추가(컬럼·NN·default·UNIQUE·index) |
| `now-cms/GLOSSARY.md` §5.6 | §5.6.4 의 "기존 `CmsRouteResolveResult` 유지" 전제 정정(신규 정의 사실 반영) · §5.6.1 정규화 순서를 구현 순서에 맞게 명확화 · §5.6.3 구현 근거 명시 |
| `aiworks/working/2026_11/task_m100_100_stage4.md` | 단계별 완료보고서 |
| `aiworks/report/2026_11/task_m100_100_report.md` | 최종 결과보고서 |
| `aiworks/todos/2026_11/todo_20261108.md` | #100 행 최종 상태 갱신 |

**검증 항목 (수락 조건 13~17)
- `now_cms_route` H2 스키마 ↔ DBML 1:1 대응
- now-cms 전체 테스트 **기준선 113건 + 신규 통과, 실패 0**
- 관리자 서버 계약 테스트 잔존 실패가 **기준선과 동일**(Stage 1 첫 검증에서 기준선 확정)
- 계층 경계: 서비스 계층의 JPA 직접 의존 없음 · persistence 가 규칙 판단하지 않음 · 가드가 JPA 참조하지 않음
- 멀티테넌트: `comp_oid` 가 격리 목적의 무분별 추가 조건으로 쓰이지 않음
- 소스 변경 후 `graphify update .` 실행(그래프는 git 비추적이므로 커밋 대상 아님)

**검증 명령**
```bash
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-inter-default:test :now-cms:now-cms-graphql-service-default-controller:test
graphify update .
```
- 금지: `:now-cm:now-cm-gen:test` 전체 실행 · 루트 `build`/`test` · `now-cm-webui` `dist/` 번들 커밋
- **2026-11-08 (작업지시자 승인) — 관리자 서버 `:now-mvc-server:now-admin-mvc-server:test` 는 Stage 4 허용 범위에서 제외**한다. 따라서 실제 SDL 스키마 빌딩 검증과 잔존 실패 기준선은 **Stage 4 에서 확정되지 않고 최종 보고서의 잔여 위험으로 기록**된다.

**단계 보고서**: `aiworks/working/2026_11/task_m100_100_stage4.md`
**커밋**: `docs(cms): #100 Stage 4 회귀·문서 현행화와 최종 결과보고서`

## 3. 파일 소유권과 병렬성

- 본 작업은 **단일 구현자(fixer)** 가 순차 수행한다. 4개 Stage 는 의존 관계가 있어 **병렬 구현하지 않는다**.
- Stage 1·2·3 은 소스 파일이 서로 겹치지 않으나, `CmsRouteGuard`·`DefaultCmsRouteService`·`CmsRouteService`·`CmsRouteRepository` 이 여러 Stage 에 걸치므로 **동시 작업 금지**.
- Stage 별 커밋을 즉시 만들어 롤백 단위를 확보한다.

## 4. 커밋 규칙

- 각 Stage 는 **승인된 파일만** `git add` 하여 커밋한다. 스코프 밖 파일이 섞이면 커밋하지 않고 보고한다.
- 커밋 메시지 형식: `feat(cms): #100 Stage N <요약>` / `docs(cms): #100 Stage N <요약>`
- **push·merge·PR/MR·태그·Issue 종료는 수행하지 않는다**(각각 별도 승인 대상).
- `local/task100` 는 원격에 push 하지 않는다.

## 5. 롤백 계획

- Stage 1~4 는 각각 커밋 단위로 되돌릴 수 있다(스키마 변경 없음 → DDL 롤백 불필요).
- Stage 1 의 `CmsRouteEntity` 제약 반영을 되돌리면 H2 스키마 UNIQUE 가 사라진다. 되돌린 상태에서는 DB UNIQUE 이중 방어 검증이 불가능하므로 **Stage 2 이후로 되돌리지 않는다**(되돌릴 경우 Stage 2·3 통합 테스트도 함께 되돌린다).
- 운영 DB·운영 스키마·운영 데이터는 변경하지 않는다. 운영 DDL 반영은 별도 승인 대상이며 이번 범위에 없다.
- 복구 시 `reset --hard` 를 사용하지 않고, `git revert` 또는 단계 커밋 역적용으로 되돌린다. 사용자 변경 파일을 `checkout --` 으로 버리지 않는다.

## 6. 위험 관리 (구현 시 준수)

1. `CmsRoutePath` 정정(D3·D4)이 `now-cms-cmm` 공통 위치이므로 **호출자 전수 확인** 후 수정한다. 현재 호출자는 0건이므로 즉시 영향은 없으나, #105 예정 도메인이 재사용하므로 규칙을 JavaDoc 으로 고정한다.
2. 정규화 순서 변경은 **기존 저장 데이터**와의 호환 문제로 이어질 수 있다. 현행 route 데이터는 신규 도메인이라 운영 데이터가 없다는 점을 확인하고, Stage 1 보고서에 명시한다.
3. `primary_yn` demote 는 반드시 **row lock 후** 수행한다. 락 없이 조회→수정하면 동시 `'Y'` 가 2건 남는다.
4. `DataIntegrityViolationException` 은 다른 제약 위반과 구분 없이 던져지므로, **route 저장 경로에서만** `ALREADY_REGISTERED_VALUE` 로 변환한다(다른 서비스 코드의 예외 매핑을 바꾸지 않는다).
5. `now-cm-webui` `dist/` 재생성·`spotlessApply` 범위 밖 재포맷 → 실행 후 `git checkout --` 로 복원하고 `git status` 로 확인한다.

## 7. 승인 요청 항목

1. **구현계획서 v1 승인** — 4단계 구성·각 단계 파일 범위·검증 명령·커밋 규칙·롤백 계획.
2. **Stage 1 소스 수정·커밋 허용 범위 지정** — 허용 파일: `CmsRoutePath.java`, `CmsRouteGuard.java`(신규), `CmsRouteEntity.java`, 신규 테스트 2개. 허용 명령: §Stage 1 의 컴파일·테스트 3개. 허용 커밋: Stage 1 커밋 1건.
3. **다음 게이트** — Stage 1 완료 보고(커밋 해시·검증 결과·잔존 위험) 후 단계별 승인을 요청한다.
4. **미승인 사항 유지** — push·merge·PR·태그·Issue 종료·`now-cm-webui` `dist/` 번들 반영은 각자 별도 승인 대상이며 이번 승인 범위에 포함되지 않는다.
