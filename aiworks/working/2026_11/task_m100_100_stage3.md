# CMS 다국어 라우팅 구현 Stage 3 완료보고서

## 1. 작업 식별·승인 상태

- Issue: GitHub `NowOne/now-msa` [#100](https://github.com/NowOne/now-msa/issues/100) `[CMS] 다국어 라우팅 구현` · 마일스톤 `V1.0.0`(플랫폼 번호 2, 문서 식별자 `m100`)
- 작업 브랜치: `local/task100` (기준 `c0b0aa424` = `devel` = `origin/devel`)
- Stage: **3 / 4** — 경로 해석(resolve) + 공개 계약
- 승인 상태: 구현계획서 v1 APPROVED · Stage 3 소스 수정·커밋 허용 범위 **APPROVED**(2026-11-08, `계획서 그대로 허용`)
  - 최종 허용 범위: 소스 15개 + 신규 테스트 3개 + **Stage 2 테스트 2개(수정)** = 20개 파일, 커밋 1건.
  - 실제 변경: **허용 19개 소스·테스트 파일 + 문서 2개**. 허용 범위 초과 0건.
- 직전 Stage: Stage 1·2 **APPROVED**(커밋 `1587a9a41` · `540ab5b1d`)
- 본 Stage 진행 중 **설계 정정 3건**(§4)을 승인 범위 안에서 확정했다.

## 2. Stage 목표

1. `now-cms/GLOSSARY.md` §5.6.4 의 해석 규칙을 구현한다(활성 exact → 활성 primary → 최초 등록 활성 라우트).
2. 해석 결과를 route + content 로 함께 담는 공개 타입을 만들고, GraphQL·InterService 로 노출한다.
3. `disable`/`enable` 을 공개 GraphQL operation 으로 노출한다.
4. 해석이 **읽기 전용**이고 잠금 순서를 뒤집지 않음을 보장한다.

## 3. 변경 내용

### 3.1 `CmsRoute.ResolveResult` (cmm)

- `CmsRoute` 안에 중첩 정적 타입 `ResolveResult` 추가. 필드는 `route`(CmsRoute.DTO) · `content`(CmsContent.DTO).
- `CmsContent` 도 `now-cms-cmm` 의 `com.nowone.cms.cmm.dto` 에 있으므로 **의존성 변경 없이** 컴파일된다.

### 3.2 해석 조회 SPI (persistence)

```java
List<CmsRoute.DTO> findByCompOidAndCntPath(String compOid, String cntPath);
List<CmsRoute.DTO> findPrimaryByCompOidAndCntPath(String compOid, String cntPath);
```
- JPA 쿼리: `findByCompOidAndCntPathOrderByInsertTimeAscOidAsc`, `findByCompOidAndCntPathAndPrimaryYnOrderByInsertTimeAscOidAsc`.
- **상태와 무관하게** 경로 점유를 조회하고(해석 대상 판정은 서비스가 `ENABLED` 로 거른다), 정렬은 `insertTime` 오름차순·`oid` 오름차순 — "먼저 등록된 것" 규칙의 근거다.
- Stage 2 의 목록 상태 필터(`getSpecification` 재정의)는 해석 조회에 적용하지 않는다(목록 API 규칙과 분리).

### 3.3 `resolve` 서비스 구현

`CmsRouteService.resolve(String compOid, String locale, String path)` 추가. `DefaultCmsRouteService.resolve` 의 순서:

1. `compOid` 비면 `DATA_VALIDATE_ERROR` + `{"compOid"}` (확정 (사)).
2. `CmsRouteGuard.normalizeAndValidatePath(path)` — 정규화 실패(빈 경로·300자 초과)도 `DATA_VALIDATE_ERROR`.
3. `locale` 이 있으면 `normalizeAndValidateLocale` 후 `(comp_oid, cnt_locale, cnt_path)` exact match 조회. **`ENABLED` 가 아니면 해석 대상이 아니므로 넘어간다.**
4. exact match 없음 → `(comp_oid, cnt_path)` 중 `primary_yn='Y'` · `ENABLED` 우선.
5. 그다음 → `(comp_oid, cnt_path)` 중 `ENABLED` 중 **먼저 등록된 것**.
6. 해석된 route 의 `cnt_oid` 로 `CmsContentService.getLiveContent(compOid, cntOid)` (확정 (나): live 리비전).
7. **해석 실패는 `null` 반환**: route 미해석 · 콘텐츠 부재(`DATA_NOT_FOUND` → null 로 변환) · 콘텐츠 `DELETED`. **`ACCESS_DENIED`(타 회사 콘텐츠)는 권한 오류로 보존**한다 — 회사 불일치는 보안 경계다.
8. 성공 시 `new CmsRoute.ResolveResult(route, content)`.

- `@Transactional(readOnly = true)` — **읽기 전용이며 잠금을 잡지 않는다.** Stage 2 의 저장 경로(콘텐츠 행 → 라우트 행)와 잠금 순서가 충돌하지 않는다.
- `DefaultCmsRouteService` 생성자는 **5인자 1개**(`IdGenerator, CmsRouteRepository, CmsContentRepository, CmsContentService, EventPublisher`)다. 호환 오버로드는 두지 않았다(§4).

### 3.4 공개 계약

**GraphQL SDL** (`cms.route.graphqls`):
```graphql
type CmsRouteResolveResult {
    route: CmsRoute
    content: CmsContent
}
# CmsRouteQuery
resolve(locale: String, path: String!): CmsRouteResolveResult
# CmsRouteMutation
disable(oid: String!): CmsRoute
enable(oid: String!): CmsRoute
```
- 루트 타입(`extend type Query { cmsRoute: CmsRouteQuery }` 등)은 **미변경**. 확정 (카)에 따라 이 파일에만 추가했다.

**컨트롤러**:
- `CmsRouteQueryGqlController.resolve(@Argument("locale"), @Argument("path"))` — 회사는 부모 클래스의 `currentCompOid()`.
- `CmsRouteMutationGqlController.disable(@Argument("oid"))` / `enable(@Argument("oid"))` — `@SchemaMapping(field = "disable"/"enable")`, 기존 `add`/`edit`/`remove` 매핑 유지.
- `CmsRouteGqlService` · `DefaultCmsRouteGqlService` 에 `resolve`·`disable`·`enable` 위임 추가.

**InterService**:
- `now-cms-inter` 에 `CmsRouteInterService` 신규 — `CmsRoute.ResolveResult resolve(String compOid, String locale, String path)` (확정 (다): 해석 결과 전체 노출). 이 모듈은 `now-cms-cmm` 만 참조하므로 cmm 타입만 노출한다.
- `now-cms-inter-default` 에 `DefaultCmsRouteInterService` 구현체 — `CmsRouteService` 위임.

**WebUI JS** (`cms.route.gql.query.js`):
- `resolveCmsRoute` · `disableCmsRoute` · `enableCmsRoute` **등록만** 추가(화면은 #107 범위). 기존 `innerJS.gql.setQuery` 패턴을 그대로 따랐다. **`dist/` 번들 미생성.**

### 3.5 테스트

| 파일 | 건수 | 내용 |
| --- | --- | --- |
| `CmsRouteResolveIntegrationTest` (신규) | 15 | 실제 H2 + 실제 JPAdapter + 실제 서비스. locale 지정 exact 일치 · locale 미지정 시 primary 우선 · primary 없으면 최초 등록 활성 선택 · `DISABLED` 미해석 · 경로 없으면 null · 콘텐츠 부재/`DELETED` 면 null · route+content 동봉 · `compOid` 누락 시 `DATA_VALIDATE_ERROR` |
| `CmsRouteGqlControllerTest` (신규) | 6 | SDL 텍스트 계약 + `@SchemaMapping`/`@Argument` 반사 확인 + `ArgumentCaptor` 위임 확인 |
| `DefaultCmsRouteInterServiceTest` (신규) | 3 | 위임 인자·결과 전달 확인 |
| `DefaultCmsRouteServiceTest` (수정) | 7 | **생성자 인자 추가만** 변경 (assertion·케이스·이름 불변) |
| `CmsRouteConcurrencyIntegrationTest` (수정) | 4 | **생성자 인자 추가만** 변경. 콘텐츠 서비스 mock 은 호출 시 즉시 실패하도록 구성해 해석 경로 의존이 없음을 명시 |

## 4. 설계 정정 3건 (승인 범위 안에서 확정)

1. **Stage 3 허용 파일에 `CmsRouteService`·`CmsRouteRepository`·`CmsRouteJPARepository`·`CmsRouteJPAdapterRepository` 추가** — Stage 2 에서 미룬 `resolve` SPI 선언과 해석 조회(`findByCompOidAndCntPath` 등)를 Stage 3 에서 함께 처리해야 한다.
2. **생성자 호환 오버로드 기각** — `CmsContentService` 주입으로 Stage 2 테스트 2개의 4인자 생성자 호출이 깨졌다. 4인자 호환 오버로드 + `@Autowired` 5인자 대신 **Stage 2 테스트 2개를 허용 범위에 추가**해 생성자 호출만 수정했다. 이유: 호환 오버로드는 `cmsContentService` 이 `null` 인 부분 초기화 빈을 남겨 `resolve` 호출 시 NPE 위험이 있고, Spring 주입 대상도 모호해진다. 최종적으로 **생성자는 5인자 1개**다.
3. **GraphQL 테스트 전략 변경** — Spring GraphQL 런타임 바인딩 테스트는 `spring-web` 부재로 실패했다. **build.gradle 변경은 승인하지 않았고**(허용 범위 밖), 지시된 3중 검증(SDL 텍스트 + 컨트롤러 반사 + mock 위임)으로 전환했다. 실제 SDL 로드·스키마 빌딩 검증은 **관리자 서버 `CmsGraphqlSchemaTest`** 가 담당하며 Stage 4 에서 실행한다.
   - SDL 파일 경로는 저장소 루트를 상향 탐색해 결정적으로 해석하며, 루트를 찾지 못하면 조용히 건너뛰지 않고 실패시킨다.

## 5. 검증 결과

Orchestrator 가 **직접 재실행**해 확인한 값이다.

| # | 명령 | 종료 코드 | 결과 |
| --- | --- | --- | --- |
| 1 | `./gradlew :now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.impl.CmsRouteResolveIntegrationTest"` | `0` | **15건 통과 · 실패 0** |
| 2 | `./gradlew :now-cms:now-cms-graphql-service-default-controller:test --tests "com.nowone.cms.graphql.controller.CmsRouteGqlControllerTest"` | `0` | **6건 통과 · 실패 0** |
| 3 | `./gradlew :now-cms:now-cms-inter-default:test --tests "com.nowone.cms.inter.impl.DefaultCmsRouteInterServiceTest"` | `0` | **3건 통과 · 실패 0** |
| 4 | `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-service:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava :now-cms:now-cms-service-default:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava` | `0` | 10개 모듈 컴파일 성공 |
| 5 (회귀) | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-inter-default:test :now-cms:now-cms-graphql-service-default-controller:test` | `0` | cmm **16** · service-default **98** · persistence-jpa **21** · inter-default **10** · graphql-controller **26** = **171건 통과 · 실패 0** |
| 6 | `graphify update .` | `0` | 44,847 노드 · 107,528 엣지 (Stage 2 대비 +92 노드). `graphify-out/` 비추적이라 커밋 대상 아님 |

- JUnit XML `tests`/`failures`/`errors` 속성으로 건수를 직접 확인했다.
- **미실행**: `:now-cm:now-cm-gen:test` 전체 · 루트 `build`/`test` · `spotlessApply` · `:now-mvc-server:now-admin-mvc-server:test` · GenTest 재실행 · push·merge·Issue 종료.

## 6. 변경 파일

| 구분 | 파일 |
| --- | --- |
| 수정 | `now-cms/now-cms-cmm/.../dto/CmsRoute.java` (`ResolveResult` 추가) |
| 수정 | `now-cms/now-cms-service/.../CmsRouteService.java` (`resolve` 선언) |
| 수정 | `now-cms/now-cms-service-default/.../impl/DefaultCmsRouteService.java` (`resolve` 구현 · 5인자 생성자) |
| 수정 | `now-cms/now-cms-persistence/.../CmsRouteRepository.java` (해석 조회 SPI 2건) |
| 수정 | `now-cms/now-cms-persistence-jpa/.../repository/CmsRouteJPARepository.java` (정렬 포함 파생 쿼리) |
| 수정 | `now-cms/now-cms-persistence-jpa/.../CmsRouteJPAdapterRepository.java` (SPI 구현) |
| 수정 | `now-cms/now-cms-graphql-service/.../CmsRouteGqlService.java` · `...-default/.../DefaultCmsRouteGqlService.java` |
| 수정 | `now-cms/now-cms-graphql-service-default-controller/.../CmsRouteQueryGqlController.java` · `CmsRouteMutationGqlController.java` |
| 신규 | `now-cms/now-cms-inter/.../CmsRouteInterService.java` · `now-cms/now-cms-inter-default/.../impl/DefaultCmsRouteInterService.java` |
| 수정 | `now-mvc-server/now-admin-mvc-server/.../graphqlall/cms/cms.route.graphqls` |
| 수정 | `now-cm/now-cm-webui/.../cms.route.gql.query.js` (등록만) |
| 신규 테스트 | `CmsRouteResolveIntegrationTest` · `CmsRouteGqlControllerTest` · `DefaultCmsRouteInterServiceTest` |
| 수정 테스트 | `DefaultCmsRouteServiceTest` · `CmsRouteConcurrencyIntegrationTest` (생성자 인자만) |
| 문서 | `aiworks/plans/2026_11/task_m100_100_impl.md`(정정 기록) · `aiworks/working/2026_11/task_m100_100_stage3.md`(본 보고서) |

- 커밋: `feat(cms): #100 Stage 3 경로 해석 API와 공개 계약(GraphQL·InterService) 구현`

## 7. 위험·미해결 사항

1. **실제 Spring GraphQL 바인딩은 아직 검증되지 않았다.** SDL 텍스트·반사·mock 위임 수준에서만 확인했다. 실제 스키마 빌딩·리졸버 바인딩은 **Stage 4 의 관리자 서버 `CmsGraphqlSchemaTest` 실행 결과**로 확인해야 한다. 그 테스트는 클래스패스에서 CMS SDL 전체를 읽어 스키마를 만든다.
2. **`CmsRouteResolveResult` 는 GraphQL 전용 타입이고 Java 타입은 `CmsRoute.ResolveResult` 다.** 두 이름이 다른 것은 GLOSSARY §5.6.4 의 요구사항을 그대로 따른 것이며, GLOSSARY 문구(§"기존 타입 유지")는 Stage 4 에서 현행화한다.
3. **live 리비전이 없으면 본문 없는 메타 콘텐츠로 해석된다.** `getLiveContent` 의 기존 계약(포인터가 없으면 본문 미채움)이며, 테스트로 고정했다. 공개 렌더링 관점에서 "발행 전 콘텐츠가 메타로 해석되는지"는 운영 확인 대상이다.
4. **`edit` 는 라우트 행을 잠그지 않는다**(Stage 2 잔여). `disable`/`enable` 은 잠근다.
5. **운영 DB collation·MySQL InnoDB 잠금 동작은 미검증**이다(H2 입증 기준).
6. **Graphify 가 `.graphqls` 를 그래프에 포함하지 못한다**(521개 파일 미포함). SDL 계약은 그래프가 아니라 SDL 텍스트·스키마 테스트로 검증해야 한다.
7. **관리자 서버 스키마 테스트 잔존 실패 기준선**은 Stage 4 에서 재확인한다(#101~#106 operation 부재).

## 8. Skill Router 결과

| Workflow 단계 | 선택된 Skill | 선택 이유 | 상태 |
| --- | --- | --- | --- |
| STAGE_3 | `java-coding-standards` | 명시적 타입·JavaDoc·Palantir 포맷(허용 파일만) | 적용 완료 |
| STAGE_3 | `tdd` | 해석 순서·비활성 제외·부재 처리·계약 위임을 24건으로 고정 | 적용 완료(해석 15 · GraphQL 6 · Inter 3) |
| STAGE_3 | `diagnosing-bugs` | Spring GraphQL 런타임 부재로 실패한 테스트를 계약 검증으로 전환 | 적용 완료 |
| STAGE_3 | `hyper-waterfall` | 허용 범위 준수·검증 증거 기록·단계 보고 | 적용 완료 |
| — | `code-review` · `simplify` | Stage 4 후보 | 미실행 |

- 누락 Skill 없음. Router 출력은 제안이며 승인 증거가 아니다.

## 9. 다음 단계 진입 조건

Stage 4(회귀 검증 · 문서 현행화 · 최종 결과보고서)로 진입하려면 **Stage 3 승인이 필요**하다. Stage 4 는 아래를 포함한다.

- `CmsContentSchemaBaselineTest` 에 `now_cms_route` 대응 케이스 추가(컬럼·NN·default·UNIQUE·index)
- `now-cms/GLOSSARY.md` §5.6 현행화: §5.6.4 의 "기존 `CmsRouteResolveResult` 유지" 전제 정정 · §5.6.1 정규화 순서를 구현 순서에 맞게 명확화 · §5.6.3 구현 근거(콘텐츠 행 잠금) 명시
- **관리자 서버 `:now-mvc-server:now-admin-mvc-server:test` 실행**으로 스키마 테스트 기준선 재확인 + 실제 SDL 스키마 빌딩 검증(Stage 3 의 잔여 위험 1)
- now-cms 5모듈 전체 회귀 + `export-cms-queries` 쿼리 수 확인
- `graphify update .` 최종 갱신
- 최종 결과보고서 `aiworks/report/2026_11/task_m100_100_report.md` 작성 + `aiworks/todos/2026_11/todo_20261108.md` 갱신

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: Stage 3 허용 범위 안에서 경로 해석·공개 계약(GraphQL·InterService)·UI 쿼리 등록을 구현하고 신규 테스트 24건을 추가했다.
- **검증**: 6개 명령 전부 종료 코드 0. 신규 **24건 통과**, 5모듈 회귀 **171건 통과**, 실패 0.
- **설계 정정 3건**(§4): Stage 3 허용 파일 4개 추가 · 생성자 5인자 1개로 통일 · GraphQL 테스트를 계약 검증으로 전환. **build.gradle 변경 0건 · 신규 파일은 승인 목록 안에서만** 생성.
- **미실행**: GenTest 실행, 루트 `build`/`test`, `spotlessApply`, 관리자 서버 테스트, push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING` (stage 3/4). `current_stage` 승인 `PENDING`.

### 요청할 승인

1. **Stage 3 결과 승인** — §3 변경 내용·§4 설계 정정 3건·§5 검증 결과·§7 위험을 검토해 승인해 주신다.
2. **Stage 4 소스 수정·커밋 허용 범위 지정** — 기본안: 구현계획서 `aiworks/plans/2026_11/task_m100_100_impl.md` Stage 4 표대로(스키마 기준 테스트 추가 · GLOSSARY 현행화 · 관리자 서버 테스트 실행 · 회귀 · 최종 보고서, 커밋 1건). **관리자 서버 테스트 실행이 Stage 4 허용 범위에 포함되는지**를 함께 지정해 주신다(실행 시 `now-cm-webui` `dist/` 8개가 재생성되므로 복원 절차를 함께 적용한다).
3. **미승인 사항 유지** — push·merge·PR·태그·Issue 종료·`now-cm-webui` `dist/` 번들 반영은 별도 승인 대상이며 이번 승인 범위에 포함되지 않는다.
