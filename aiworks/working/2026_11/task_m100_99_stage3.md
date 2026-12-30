# CMS 콘텐츠 워크플로우·리뷰 이력 구현 Stage 3 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task99`
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_99.md` v1 (2026-11-07)
- 승인된 구현계획서: `aiworks/plans/2026_11/task_m100_99_impl.md` v1 (2026-11-07)
- 이번 Stage: **Stage 3 — 공개 계약 (SDL · GqlService · 컨트롤러 · UI 쿼리)**
- 승인 근거: 사용자 대화 메시지 `승인` (2026-11-07, Stage 2 승인 및 Stage 3 착수 지시)
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`

## 2. Stage 목표

GraphQL 공개 계약에 리뷰 operation 3종과 리뷰 이력 조회를 추가하고, 리뷰 이력의 직접 쓰기 경로(SDL Mutation 루트 · 컨트롤러 · UI 쿼리)를 제거한다.

## 3. 변경 내용

### 3.1 SDL — `cms.content.graphqls`

```graphql
# 리뷰 요청 입력.
# 리뷰 처리자와 이전·결과 상태는 서버가 현재 상태에서 계산하므로 이 입력에는 담지 않는다.
input CmsContentReviewRequest {
    cntOid: String!
    feedback: String
}

type CmsContentQuery {
    ...
    revisions(cntOid: String!): [CmsContentRevision]
    reviews(cntOid: String!): [CmsContentReview]
}

type CmsContentMutation {
    add(input: CmsContentInput!): CmsContent
    edit(input: CmsContentInput!): CmsContent
    remove(oid: String!): CmsContent
    submitReview(request: CmsContentReviewRequest!): CmsContent
    approveReview(request: CmsContentReviewRequest!): CmsContent
    rejectReview(request: CmsContentReviewRequest!): CmsContent
}
```

- **입력 타입은 `request` 객체 하나**다. 현행 UI(`cm.cms.js:258-259`)와 폐기 구현의 dist 잔재가 요구하는 계약과 일치한다.
- `CmsContentReviewRequest` 에는 `cntOid` 와 `feedback` **만** 있다. `reviewerOid` · `fromStatus` · `toStatus` 는 **스키마 수준에서 담을 수 없다.**

### 3.2 SDL — `cms.contentreview.graphqls`

- `type CmsContentReviewMutation` 과 `extend type Mutation { cmsContentReview: ... }` 를 **제거**했다. `extend type Query { cmsContentReview: CmsContentReviewQuery }` 는 유지한다.
- GraphQL 타입은 필드가 1개 이상이어야 하므로 `add`/`edit`/`remove` 만 남기는 것은 불가능했다. 리비전 precedent(`CmsContentRevisionMutation` 없음)와 동일하다.
- `input CmsContentReviewInput` 은 생성기 산출물로 **남겨 둔다**. 리비전의 `CmsContentRevisionInput` 과 같은 처리이며, 이를 받는 operation 이 없으므로 위조 경로가 되지 않는다.

### 3.3 도메인 입력 — `CmsContent.ReviewRequest` (신규, `now-cms-cmm`)

`CmmDTO.Input` 을 **상속하지 않는** 평범한 클래스로 정의했다. 서버 소유 값 필드가 아예 없어서 위조가 구조적으로 불가능하다.

| 필드 | 설명 |
| --- | --- |
| `cntOid` | 대상 콘텐츠 OID |
| `feedback` | 리뷰 피드백. 반려 시 필수 |

### 3.4 GraphQL 서비스 계층

- `CmsContentGqlService` / `DefaultCmsContentGqlService` : `submitReview` · `approveReview` · `rejectReview` · `listReviews` 위임 추가. 규칙 판단은 하지 않는다.

### 3.5 컨트롤러

| 컨트롤러 | 변경 |
| --- | --- |
| `CmsContentMutationGqlController` | `@SchemaMapping(field="submitReview"/"approveReview"/"rejectReview")` 3개 추가. `CmsContentGraphQlInput.actor(...)` 로 회사·사용자를 얻어 서비스에 넘긴다 |
| `CmsContentQueryGqlController` | `@SchemaMapping(field="reviews")` 추가. `revisions` 와 동일 구조 |
| `CmsContentGraphQlInput` | `requireReviewRequest(...)` 추가 — `cntOid` 가 없으면 `DATA_VALIDATE_ERROR` |
| `CmsContentReviewMutationGqlController` | **파일 삭제** |

- **컨트롤러 삭제에 대한 계획 대비 조정**: 구현계획은 "자체 구현으로 교체"를 골랐으나, SDL 에서 Mutation 루트와 타입을 모두 제거했으므로 **남길 매핑이 하나도 없다.** 삭제한 것이 계획을 충실히 반영한 결과다. 리비전 선례(`CmsContentRevisionMutationGqlController` 삭제)와 동일하다.

### 3.6 UI 쿼리 (`now-cm-webui`, `base/` 만 — `dist/` 재생성 없음)

- `cms.content.gql.query.js` : 리뷰 mutation 쿼리 3개 등록. `gqlFactory.mutation` 은 `input` 변수만 만들기 때문에 **수동 쿼리 문자열**로 작성했다.
  ```javascript
  innerJS.gql.setQuery('submitReviewCmsContent', {
      "operationName": "submitReviewCmsContent",
      "query": `mutation submitReviewCmsContent($request: CmsContentReviewRequest!) {
          cmsContent {
              item: submitReview(request: $request) { ${cmsContentProps} }
          }
      }`
  });
  ```
- `cms.contentreview.gql.query.js` : `addCmsContentReview` · `editCmsContentReview` · `removeCmsContentReview` **등록 제거**하고 사유를 주석으로 남겼다. `reviewsCmsContent` 를 등록했다(리뷰 props 가 이미 있는 파일이라 중복 정의가 없다).

### 3.7 테스트

| 파일 | 변경 |
| --- | --- |
| `CmsContentGqlControllerTest` | 신규 **6건** — 서버 소유 값 전달, 피드백 전달, 요청 누락 거부, `cntOid` 누락 거부, 미로그인 거부, **리뷰 입력 타입에 서버 소유 값 필드가 없음**(리플렉션 검증) |
| `CmsContentGraphQlContractTest` | SDL 조립 소스에 `cms.contentreview.graphqls` 추가, mutation 필드 집합 갱신, 신규 **4건** — 리뷰 계약 추가, 요청 입력은 `cntOid`·`feedback` 만, 리뷰 직접 쓰기 계약 제거, 리뷰 직접 쓰기 컨트롤러 제거 |

## 4. 구현계획서 대비 조정 사항 (2건)

### 4.1 승인 파일 목록 밖 파일 변경 — `CmsContentGraphQlContractTest` (1건)

- **사유**: 이 테스트는 `cms.content.graphqls` + `cms.contentrevision.graphqls` **만** 조립한다. `reviews(cntOid): [CmsContentReview]` 가 `CmsContentReview` 를 참조하므로 **참조 타입을 선언한 SDL 파일을 함께 조립하지 않으면 스키마 빌드가 실패**했고, 그 결과 7개 테스트가 전부 실패했다(1차 실행에서 확인).
- **조치**: SDL 조립 소스에 `cms.contentreview.graphqls` 를 추가하고, 새 계약에 맞는 단언으로 갱신했다.
- **판단**: 이번 Stage 의 승인은 "공개 계약(SDL·컨트롤러·UI 쿼리)"에 대한 것이고, 이 파일은 그 공개 계약의 검증 코드다. 승인 범위 밖의 무관한 변경이 아니므로 함께 처리했다. **승인 요청에서 명시한다.**

### 4.2 `CmsContentReviewMutationGqlController` 삭제 (계획 대비 조정)

- 계획은 "자체 구현으로 교체"였으나 SDL 에서 Mutation 타입과 루트를 모두 제거했으므로 남길 매핑이 없다. **삭제**로 확정했다(§3.5).

## 5. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **PASS** | now-cms 5모듈 **112건 통과 / 실패 0** (Stage 2 종료 시점 106 + 신규 6) |
| `node scripts/export-cms-queries.cjs` | **PASS** | exit 0, 등록 쿼리 **80건** (기준선 79 − 리뷰 mutation 3 + 리뷰 4) |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.cms.graphql.CmsContentGraphQlContractTest" --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` | **기준선 확인** | 계약 테스트 **11건 통과 / 실패 0** (기존 7 + 신규 4). 스키마 테스트 4건 중 **3건 통과 · 1건 실패** |
| `spotlessApply` (5개 모듈, 2회 실행) | **PASS** | Stage 3 대상 파일은 재실행 시 변하지 않는다. 범위 밖 2개 파일(`CmsContentRevision.java` · `CmsContentRevisionQueryGqlController.java`)은 HEAD 복원 |
| 포맷 적용 후 재검증 | **PASS** | now-cms 5모듈 BUILD SUCCESSFUL |
| `git diff --check` | **PASS** | 공백 오류 0건 |

### 5.1 R6 — 관리자 서버 스키마 테스트 기준선 재확인 (핵심 결과)

| 테스트 | #99 착수 시점 | Stage 3 완료 시점 |
| --- | --- | --- |
| `cmsSchema_shouldAssembleFromPerEntityFiles` | 통과 | 통과 |
| `webuiQueries_shouldValidateAgainstCmsSchema` | **실패** (hrGroup 미정의 쿼리 4건) | **통과** ✅ |
| `cmsSchema_shouldDeclareRootEntries` | 통과 | 통과 |
| `cmsSchema_shouldDeclareContentDomainOperations` | 실패 (첫 누락 `submitReview`) | 실패 — **첫 누락이 `resolve` 로 변경** (`submitReview`·`approveReview`·`rejectReview` 는 해소) |

- **잔존 실패가 2건 → 1건으로 줄었다.** `webuiQueries_shouldValidateAgainstCmsSchema` 는 `9d1961808` 의 hrGroup 정정으로 통과했고, 이번 Stage 의 JS 등록 제거로도 깨지지 않았다.
- 남은 1건은 **#101~#106 operation 부재** 때문이며 #99 범위 밖이다. 잔존 실패를 줄이려고 테스트를 수정하지 않았다.
- **부작용 처리**: 관리자 서버 테스트 실행 시 `now-cm-webui` `dist/js/nowjs.*.min.js` 8개가 재생성되었다 → **실행 후 `git checkout --` 로 HEAD 복원**했다(2회 실행 모두).

### 5.2 미실행

- `graphify update .` — Stage 5 에서 일괄 수행 예정
- GenTest · `:now-cm:now-cm-gen:test` · 루트 `build`/`test` — 금지 규칙
- 관리자 화면 브라우저 E2E — #107 범위

## 6. 변경 파일 (13개)

| 파일 | 변경 내용 |
| --- | --- |
| `now-mvc-server/.../graphqlall/cms/cms.content.graphqls` | `input CmsContentReviewRequest` 신규, `CmsContentQuery.reviews` 추가, `CmsContentMutation` 에 리뷰 3개 추가 (+14줄) |
| `now-mvc-server/.../graphqlall/cms/cms.contentreview.graphqls` | `CmsContentReviewMutation` 타입과 Mutation 루트 제거 (-13줄) |
| `now-mvc-server/.../src/test/.../CmsContentGraphQlContractTest.java` | SDL 조립 소스 추가, 계약 단언 갱신·신규 4건 (+67줄) — **승인 목록 밖 파일(§4.1)** |
| `now-cms/now-cms-cmm/.../dto/CmsContent.java` | `CmsContent.ReviewRequest` 신규 (+25줄) |
| `now-cms/now-cms-graphql-service/.../CmsContentGqlService.java` | 리뷰 3종 + `listReviews` 선언 (+42줄) |
| `now-cms/now-cms-graphql-service-default/.../DefaultCmsContentGqlService.java` | 리뷰 3종 + `listReviews` 위임 (+54줄) |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentMutationGqlController.java` | 리뷰 3개 매핑 추가 (+52줄) |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentQueryGqlController.java` | `reviews` 매핑 추가 (+12줄) |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentGraphQlInput.java` | `requireReviewRequest` 추가 (+17줄) |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentReviewMutationGqlController.java` | **삭제** (-77줄) |
| `now-cms/now-cms-graphql-service-default-controller/src/test/.../CmsContentGqlControllerTest.java` | 신규 6건 (+104줄) |
| `now-cm/now-cm-webui/.../base/info/cms/cms.content.gql.query.js` | 리뷰 mutation 쿼리 3개 등록 (+28줄) |
| `now-cm/now-cm-webui/.../base/info/cms/cms.contentreview.gql.query.js` | 리뷰 mutation 3개 등록 제거, `reviewsCmsContent` 등록 |

- `dist/` 번들은 재생성하지 않았다(2회 실행 후 모두 HEAD 복원).
- 범위 밖 spotless 재포맷 2개 파일은 HEAD 복원하여 커밋 대상에서 제외했다.

## 7. 위험·미해결 사항

1. ~~**`revisionsCmsContent` 쿼리가 base JS 에 없다.**~~ → **해소** (§11 R7 처리). 등록 후 CMS 화면의 리비전 이력·리뷰 이력 대화상자가 실제 SDL 모양으로 동작한다.
2. ~~**화면 응답 형태 불일치가 남아 있다.**~~ → **해소** (§11 R7 처리). `cm.cms.js` 가 `response.revisions` / `response.reviews` 를 읽도록 정리했다.
3. **역할 기반 권한은 여전히 동작하지 않는다.** `GqlSchemaMappingAspect` 가 `GQL:CmsContentMutation.submitReview` 등 권한 경로를 만들지만 리소스 등록이 없어 통과된다. D11 에 따라 #107 범위.
4. **`CmsContentReviewEventListener` 는 Spring 빈 미등록.** 리뷰 이벤트의 소비자가 없다. 기존 공백(GLOSSARY §14 항목 12)과 같은 계열이며 범위 밖.
5. **관리자 서버 기동 E2E 를 수행하지 않았다.** SDL 파싱·컨트롤러 매핑·스키마 검증까지만 확인했다. 실제 요청 실행은 #108 범위다.
6. **일반 관리자 서버 테스트 전체를 돌리지 않았다.** `CmsContentGraphQlContractTest` 와 `CmsGraphqlSchemaTest` 만 실행했다. 나머지 테스트는 이번 SDL 변경의 영향을 받지 않는다(리뷰 SDL 외 참조 없음).
7. **리뷰 이력 탭의 목록 필터는 아직 없다.** CMS 화면의 이력 탭은 `listCmsContentReview`(범용 `list(searchParam)`)를 호출하는데 `cntOid` 변수를 담지 않아 콘텐츠별로 필터되지 않는다. 이 탭은 #107 화면 정리 대상이다.

## 8. Skill Router 결과

```yaml
phase: STAGE_N
issue: 99
milestone: m100
classification:
  taskTypes: [NEW_FEATURE, ARCHITECTURE, TEST]
  risk: HIGH
  rationale: '공개 GraphQL 계약 변경(신규 operation 3개 + 타입·루트 제거)이라 HIGH 유지'
approvedScope: 'Stage 3 — SDL 2개 · GqlService 2개 · 컨트롤러 4개 · UI JS 2개 + 테스트 2종'
selectedSkills:
  - name: java-coding-standards
    phase: STAGE_N
    reason: '명시적 타입·JavaDoc·Palantir 포맷 준수'
    verifiedInstalled: true
  - name: code-review
    phase: STAGE_N (자기 점검)
    reason: 'SDL↔컨트롤러↔JS 3자 계약 정합성을 점검'
    verifiedInstalled: true
  - name: hyper-waterfall
    phase: STAGE_N
    reason: '단계 승인 게이트와 보고서 작성'
    verifiedInstalled: true
requiredChecks:
  - '관리자 서버 계약 테스트 11건 통과'
  - 'export-cms-queries 80건 정상 등록'
  - '잔존 실패 1건이 #101~#106 operation 부재 때문임 확인'
  - 'dist/ 재생성 0건'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'CmsContentGraphQlContractTest 는 승인 파일 목록 밖이지만 SDL 변경의 직접 귀결로 함께 갱신했다(§4.1)'
```

## 9. 다음 단계 진입 조건

Stage 4 착수 조건(구현계획서 §3 Stage 4):

1. Stage 3 승인
2. Stage 4 소스 수정·커밋 허용 범위 지정 (예정: `docs/db/dbml/cms.dbml` · `CmsContentSchemaBaselineTest`)
3. D10 기본안(DBML 에 `update_user`/`update_time` 2줄 추가) 재확인

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: SDL 에 `CmsContentReviewRequest` 입력·리뷰 operation 3개·`reviews` 조회 추가, `CmsContentReviewMutation` 타입과 Mutation 루트 제거, `CmsContent.ReviewRequest` 도메인 입력 신설, GraphQL 서비스 위임 4종, 컨트롤러 매핑 4종 추가, 리뷰 직접 쓰기 컨트롤러 삭제, UI 쿼리 3개 등록·3개 제거·1개 추가, 테스트 신규 10건(컨트롤러 6 + 계약 4), **R6 기준선 재확인**.
- **검증**: now-cms **112건 통과 / 실패 0**. 관리자 서버 계약 **11건 통과**. 스키마 테스트는 **잔존 실패 1건**(기준선 2건에서 1건으로 개선, 남은 실패는 #101~#106 operation 부재). `export-cms-queries` 80건. `git diff --check` PASS.
- **미실행**: `graphify update .`(Stage 5), GenTest, `dist/` 재생성(복원 완료), 커밋·push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`.

## 11. R7 처리 (작업지시자 승인 후 보정)

작업지시자가 **"모두 승인"** 으로 Stage 3 승인·승인 범위 확장·Stage 4 범위·**R7 처리**를 함께 승인했다. R7(§7.1·§7.2)은 #99 안에서 처리했다.

### 11.1 문제

CMS 화면(`base/ui/cm/cm.cms.js`)의 이력 대화상자가 두 경로로 깨져 있었다.

| 경로 | 문제 |
| --- | --- |
| 리비전 이력 | `revisionsCmsContent` 쿼리가 base JS 에 **등록돼 있지 않아** `now.gql.getQuery` 가 예외를 던졌다(#98 잔재) |
| 리뷰 이력 | 쿼리 등록이 없어 같은 예외. 추가로 화면이 `response.list` 를 기대하지만 SDL 필드 이름은 `reviews` 다 |

화면 코드는 `gql.cm.js` 의 `processResponse` 가 `response.data[varEntityName]` 만 벗겨낸다는 사실과 어긋나 있었다. 벗겨낸 뒤의 키는 SDL 필드 이름(`revisions` / `reviews`)이고, 화면은 `response.result.list` / `response.list` 를 읽고 있었다.

### 11.2 처리 — SDL 모양을 기준으로 화면을 맞춘다

**API 계약이 기준**이다(GLOSSARY §9.2 "schema, controller, DTO/Input 매핑은 하나의 계약을 이루어야 하며, 어느 한쪽만 수동으로 변경하지 않는다"). 화면을 SDL 에 맞췄다.

| 파일 | 변경 |
| --- | --- |
| `base/info/cms/cms.contentrevision.gql.query.js` | `revisionsCmsContent` 등록. `cmsContent { revisions(cntOid: $cntOid) { ... } }` — 리비전 props 가 이미 있는 파일이라 중복 정의가 없다 |
| `base/ui/cm/cm.cms.js` | 이력 대화상자가 `response.revisions` / `response.reviews` 를 읽도록 변경. 쓰지 않던 `searchParam` 변수 전달도 제거 |
| `base/info/cms/cms.contentreview.gql.query.js` | `reviewsCmsContent` 은 Stage 3 에서 이미 `cmsContent { reviews(cntOid: $cntOid) { ... } }` 로 등록돼 있어 **수정 없음** |

- 별칭(alias) 으로 응답 키를 바꾸는 대신 **SDL 필드 이름 그대로** 쓰고 화면을 맞췄다.
- 등록 쿼리 수 **80건 → 81건**.

### 11.3 보정 후 검증

| 명령 | 결과 |
| --- | --- |
| `node scripts/export-cms-queries.cjs` | exit 0, **81건** |
| `:now-admin-mvc-server:test --tests "…CmsContentGraphQlContractTest" --tests "…CmsGraphqlSchemaTest"` | 계약 **11건 통과 / 실패 0**. 스키마 **3건 통과 · 1건 실패**(첫 누락 `resolve`, #101~#106 범위 밖). `webuiQueries_shouldValidateAgainstCmsSchema` 는 81개 쿼리 전부 검증 **통과** |
| `dist/` 재생성 | 2회 → 모두 HEAD 복원 |

### 11.4 여전히 남는 것 (#107 대상)

- **리뷰 이력 탭의 목록 필터**: CMS 화면의 이력 탭은 `listCmsContentReview`(범용 `list(searchParam)`)를 호출하는데 `cntOid` 변수를 담지 않아 콘텐츠별로 필터되지 않는다. 탭 자체를 다루는 화면 정리(#107)와 함께 처리한다.
- **역할 기반 권한**, **`CmsContentReviewEventListener` 빈 등록**, **관리자 화면 브라우저 E2E** — §7 의 3·4·5 참조.


### 요청할 승인

1. **Stage 3 승인** — §3 변경 내용과 §5 검증 결과(잔존 실패 1건으로 개선)를 승인해 주십시오.
2. **승인 범위 확장에 대한 확인** — `CmsContentGraphQlContractTest` 가 승인 파일 목록 밖이지만 SDL 변경의 직접 귀결로 함께 갱신했다(§4.1). 이 변경을 Stage 3 범위에 포함해 주십시오.
3. **Stage 4 소스 수정·커밋 허용 범위 명시** — `docs/db/dbml/cms.dbml` 의 `now_cms_content_review` 2줄 추가와 `CmsContentSchemaBaselineTest` 케이스 추가.
4. **R7 확인** — `revisionsCmsContent` 쿼리 미등록과 화면 응답 형태 불일치가 남아 있다(#107 대상). #99 에서 함께 처리할지 #107 로 미룰지 지정해 주십시오.
