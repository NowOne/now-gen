# CMS GraphQL·WebUI 콘텐츠 관리 화면 구현 계획서

- GitHub 이슈: [#83](https://github.com/NowOne/now-msa/issues/83)
- 브랜치: `local/task83`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_83.md` (승인 완료)
- 단계 수: 5단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | GraphQL 스키마 정합화 | 관리자 서버 엔티티별 13파일 SSOT 유지, CMS 서버 GraphQL 제거 |
| 2 | 관리자 URL 매핑 + 권한 리소스 | `cfg.template.mappings.xml` CMS 항목, 기존 메뉴 권한 연결 |
| 3 | tenant 주입 + 도메인 operation 계약 | pagejs 13종 tenant 고정, gql.query.js 도메인 operation 등록 |
| 4 | 트리·복합 화면 + 검증/i18n | Board/Taxon 트리, 연결 화면, validate, locale 키 |
| 5 | 검증·보고 및 문서 반영 | 자동 정합성 검증, GLOSSARY.md, 보고서, todo |

---

## 단계 1: GraphQL 스키마 정합화 + CMS 서버의 GraphQL 제거

### 1.1 아키텍처 변경 (작업지시자 지시)

작업 중 `now-cms-webmvc-server`가 GraphQL을 구동할 필요가 없음이 확인되었다.
이 서버는 standalone boot app(9201 포트)이고 실제 컨트롤러는 3종이다.

- `CmsPreviewTokenPublicController` — 미리보기 공개 검증 (`/api/cms/preview/validate`)
- `HttpWebhookDeliverer` — 웹훅 전달 어댑터
- `FlmMediaValidator` — 미디어 검증 어댑터

→ **GraphQL을 제거하고 persistence repository만 호출하도록 변경한다.**

**제거 항목**

| 대상 | 처리 |
| --- | --- |
| `spring-boot-starter-graphql` | 의존 제거 |
| `graphql-java-extended-scalars` | 의존 제거 |
| `now-cm-graphql`, `now-cm-graphql-service`, `now-cm-graphql-controller` | 의존 제거 |
| `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller` | 의존 제거 |
| `spring-graphql-test` | 의존 제거 |
| `GraphQlConfig.java` | 삭제 |
| `GraphQlDataFetcherExceptionResolver.java` | 삭제 |
| `application.yml` graphql 블록 (`/graphql`, `/gpiq`, `schema.locations`) | 제거 |
| `application.yml` logging `org.springframework.graphql: debug` | 제거 |
| `src/main/resources/graphqlall/` 디렉터리 | 전체 삭제 |

### 1.2 SSOT 이동 — 엔티티별 13개 파일 유지

- **SSOT**: `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/`
- `now-cms-webmvc-server`의 `cms.graphqls` 내용을 이 디렉터리의 13개 파일로 나눈다.
- **단일 파일로 합치지 않는다.** (작업지시자 지시 — 「각 graphql 파일별 볼 수 있게」)

**파일별 배정**

| 파일 | 담당 타입 | 루트 진입점 |
| --- | --- | --- |
| `cms.content.graphqls` | `CmsContent`, `CmsContentInput`, `CmsContentPageResult`, `CmsContentDraft`, `CmsContentQuery`, `CmsContentMutation` | `cmsContent` |
| `cms.contentrevision.graphqls` | `CmsContentRevision`, `CmsContentRevisionInput` | 없음 |
| `cms.contentreview.graphqls` | `CmsContentReview`, `CmsContentReviewRequest` | 없음 |
| `cms.route.graphqls` | `CmsRoute`, `CmsRouteInput`, `CmsRouteResolveResult`, `CmsRoutePageResult`, `CmsRouteQuery`, `CmsRouteMutation` | `cmsRoute` |
| `cms.taxon.graphqls` | `CmsTaxon`, `CmsTaxonTree`, `CmsTaxonInput`, `CmsTaxonPageResult`, `CmsTaxonQuery`, `CmsTaxonMutation` | `cmsTaxon` |
| `cms.contenttaxon.graphqls` | `CmsContentTaxon`, `CmsContentTaxonInput`, `CmsContentTaxonPageResult`, `CmsContentTaxonQuery`, `CmsContentTaxonMutation` | `cmsContentTaxon` |
| `cms.board.graphqls` | `CmsBoard`, `CmsBoardInput`, `CmsBoardPageResult`, `CmsBoardQuery`, `CmsBoardMutation` | `cmsBoard` |
| `cms.contentboard.graphqls` | `CmsContentBoard`, `CmsContentBoardInput`, `CmsContentBoardPageResult`, `CmsContentBoardQuery`, `CmsContentBoardMutation` | `cmsContentBoard` |
| `cms.contentmediaref.graphqls` | `CmsContentMediaRef`, `CmsContentMediaRefInput`, `CmsContentMediaRefPageResult`, `CmsContentMediaRefQuery`, `CmsContentMediaRefMutation` | `cmsContentMediaRef` |
| `cms.contentpubevent.graphqls` | `CmsContentPubEvent`, `CmsContentPubEventInput`, `CmsContentPubEventPageResult`, `CmsContentPubEventQuery`, `CmsContentPubEventMutation` | `cmsContentPubEvent` |
| `cms.previewtoken.graphqls` | `CmsPreviewToken`, `CmsPreviewTokenInput`, `CmsPreviewTokenIssued`, `CmsPreviewTokenPageResult`, `CmsPreviewTokenQuery`, `CmsPreviewTokenMutation` | `cmsPreviewToken` |
| `cms.webhook.graphqls` | `CmsWebhook`, `CmsWebhookInput`, `CmsWebhookPageResult`, `CmsWebhookQuery`, `CmsWebhookMutation` | `cmsWebhook` |
| `cms.webhookevent.graphqls` | `CmsWebhookEvent`, `CmsWebhookEventInput`, `CmsWebhookEventPageResult`, `CmsWebhookEventQuery`, `CmsWebhookEventMutation` | `cmsWebhookEvent` |

**리비전·리뷰에 루트 진입점이 없는 이유**

- 리비전·리뷰는 소속 콘텐츠를 경유해 조회한다. (`CmsContentQuery.revisions(cntOid)` / `reviews(cntOid)`)
- `CmsContentRevisionQuery`/`CmsContentReviewQuery` 그룹 타입과 대응 컨트롤러는 존재하지만 루트 진입점이 없다.
  - 이 상태는 #74/#75부터 원래如此였다. (`git log -S` 로 확인)
  - §15 질문으로 등록한다.

### 1.3 타입 형태 통일

- 기존 `CmsContentResult`(totalCount: Int) → `CmsContentPageResult`(page/size/totalPages/totalCount: Long)로 교체.
- 근거: WebUI의 `listWithPage`가 쓰는 `DataTableInfo`가 `totalCount`를 Long으로 다룬다.

### 1.4 검증

- `:now-cms:now-cms-webmvc-server:build` (spotless 포함) 성공
- `:now-mvc-server:now-admin-mvc-server:compileJava` 성공
- CMS 회귀 테스트 통과
- **스키마 조립 테스트** (`CmsGraphqlSchemaTest`) — 13개 파일을 합쳐 `SchemaParser`로 파싱한다.
  - 타입 중복 정의, 알 수 없는 타입 참조가 있으면 이 시점에 드러난다.
  - 도메인 operation 존재 여부와 루트 진입점 존재 여부를 검증한다.
- **정합성 자동 검증 스크립트** (`scripts/verify-cms-webui.sh`):
  1. 엔티티별 스키마 파일 13종이 모두 존재하는가
  2. 기준 외의 스키마 파일이 없는가
  3. `now-cms-webmvc-server`에 스키마 사본이 없는가
  4. operation·type 정의
  5. 루트 `extend type Query` / `extend type Mutation` 연결
  6. gql.query.js가 호출하는 모든 operation이 스키마에 존재하는가
  7. 화면이 쓰는 도메인 operation이 gql.query.js에 등록되어 있는가
  8. URL 매핑 ↔ template ↔ pagejs 1:1 대응
  9. info 파일의 setInfo 이름 규칙
  10. CMS pagejs의 tenant 고정

---

## 단계 2: 관리자 URL 매핑 정합화

### 2.1 매핑 파일 위치 (정정)

- **읽히는 파일**: `now-mvc-server/now-admin-mvc-server/src/main/resources/config/cfg.template.mappings.xml`
  - `CommonSettingConfig`가 `@PropertySource("classpath:config/cfg.template.mappings.xml")`로 읽는다.
- **읽히지 않는 파일**: `now-mvc-server/now-admin-mvc-msa-server/src/main/resources/config/nowone.template.mappings.xml`
  - 옛 파일이다. msa-server에 남아 있으나 참조되지 않는다. **수정 대상이 아니다.**

### 2.2 URL 해석 규칙

`AbstractTemplateHttpService.getPageId()`가 `prefix.tpl`(`ttpl.admin.`) + URL 경로 조각을 합친다.

```
/adm/cms-content  →  cms-content  →  ttpl.admin.cms-content
```

`getPath(basePath, request)`는 `basePath`(`/adm`) 뒤 문자열을 취한다.

### 2.3 수정 항목 2건

CMS 매핑은 이미 12건이 등록돼 있다. 다음 2건만 어긋나 있다.

| 문제 | 수정 |
| --- | --- |
| `ttpl.admin.cms-content-taxon` **부재** | `<entry key="ttpl.admin.cms-content-taxon">admin/adminCmsContentTaxon</entry>` 와 `.js` 항목 추가 |
| `ttpl.admin.cms-preview-token.js` **경로 오류** | `admin.cms.contentpreviewtoken.js` → `admin.cms.previewtoken.js` |

### 2.4 권한 리소스 — 메뉴 중복 없이 화면 권한 연결

`now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-am-data.sql`의
`now_am_resource`에 CMS 메뉴 13종이 **이미 등록**되어 있다.

| oid | res_id | res_name | res_url |
| --- | --- | --- | --- |
| `res_menu_0060` | `cms` | CMS 관리 | (루트) |
| `res_menu_0061` | `cmscontent` | 콘텐츠 관리 | `/adm/cms-content` |
| `res_menu_0062` | `cmsboard` | 게시판 | `/adm/cms-board` |
| `res_menu_0063` | `cmscontentboard` | 콘텐츠 게시판 연결 | `/adm/cms-content-board` |
| `res_menu_0064` | `cmscontentmediaref` | 콘텐츠 미디어 참조 | `/adm/cms-content-media-ref` |
| `res_menu_0065` | `cmscontentpubevent` | 콘텐츠 발행 이벤트 | `/adm/cms-content-pub-event` |
| `res_menu_0066` | `cmscontentreview` | 콘텐츠 검토 | `/adm/cms-content-review` |
| `res_menu_0067` | `cmscontentrevision` | 콘텐츠 개정본 | `/adm/cms-content-revision` |
| `res_menu_0068` | `cmscontenttaxon` | 콘텐츠 분류 연결 | `/adm/cms-content-taxon` |
| `res_menu_0069` | `cmspreviewtoken` | 미리보기 토큰 | `/adm/cms-preview-token` |
| `res_menu_0070` | `cmsroute` | 콘텐츠 경로 | `/adm/cms-route` |
| `res_menu_0071` | `cmstaxon` | 콘텐츠 분류 | `/adm/cms-taxon` |
| `res_menu_0072` | `cmswebhook` | 웹훅 | `/adm/cms-webhook` |
| `res_menu_0073` | `cmswebhookevent` | 웹훅 이벤트 | `/adm/cms-webhook-event` |

- URL이 매핑 키와 일치한다. URL을 새로 정할 필요가 없다.
- 메뉴 URL 등록만으로 접근 제어 적용을 입증하지 않는다.
- 기존 메뉴의 `client001`을 접근 검사기 기본값 `client0001`과 일치시키고, CMS 화면 관리 권한·해시를 연결한다. 메뉴 행은 추가하지 않는다.
- 실제 JPA 엔티티에서 생성한 격리 H2 스키마에 메뉴 시드를 실행하고 기존 `DefaultAmAccessChecker`의 허용/거부를 검증한다. 이 테스트는 HTTP 보안 필터와 운영 DB 마이그레이션까지 입증하지 않는다.
  - **버튼 단위 권한은 §15 질문으로 남긴다.** (작업지시자 결정 3)

### 2.5 검증

- 매핑 XML 파싱 성공
- 매핑 키 ↔ template 파일 ↔ pagejs 파일의 1:1 대응 (검증 스크립트 6번 항목)

---

## 단계 3: tenant 주입 + 도메인 operation 계약

### 3.1 pagejs tenant 고정 (13종 공통)

AM/FLM 표준 패턴을 CMS pagejs 13종에 적용한다.

```js
const companyOid = innerJS.web.getCompOid();

let cmsContentGrid = innerJS.ui.BaseUiUtil.getPageGrid({
    entity: 'CmsContent',
    wrapSel: cmsContentGridSel,
    toUiInfo: {
        formUnchangedList: ['compOid'],
        fixedColumnList: [
            {column: "compOid", keyword: companyOid, opType: "EQUAL"}
        ],
        initEditValues: {
            compOid: companyOid
        }
    }
});
```

- `fixedColumnList` — 검색 결과가 현재 회사로 한정된다.
- `initEditValues` — 입력 폼에 `compOid`가 자동 채워진다.
- `formUnchangedList` — 수정 시 `compOid`가 변경되지 않는다.
- **결정: `compOid`를 필터 입력에서 제거한다.** `cms.*.ui.info.js`의 `itemsInfo`에서 `compOid`의 `filter`를 없앤다.
  - 근거: 고정 조건과 사용자 입력이 겹치면 조건 충돌이 생긴다.

### 3.2 gql.query.js 도메인 operation 등록

CMS gql.query.js 13종에 SSOT operation 중 화면에서 쓰는 것을 등록한다.

**`cms.content.gql.query.js`** — 추가:
| operation | 종류 | 용도 |
| --- | --- | --- |
| `getCmsContentByTenant` | query | tenant 범위 단건 조회 |
| `listCmsContentRevisions` | query | 콘텐츠의 리비전 이력 |
| `listCmsContentReviews` | query | 콘텐츠의 리뷰 이력 |
| `addCmsContentWithRevision` | mutation | 리비전 포함 작성 |
| `editCmsContentWithRevision` | mutation | 리비전 포함 수정 |
| `submitCmsContentReview` | mutation | 리뷰 제출 |
| `approveCmsContentReview` | mutation | 리뷰 승인 |
| `rejectCmsContentReview` | mutation | 리뷰 반려 |

**`cms.contentpubevent.gql.query.js`** — 추가: `schedule`/`publishNow`/`cancel`/`unpublish`/`requeue` mutation, `listByContent`/`due` query

**`cms.route.gql.query.js`** — 추가: `disable`/`enable`/`setPrimary` mutation, `listByContent`/`primary`/`resolve` query

**`cms.taxon.gql.query.js`** — 추가: `disable`/`enable`/`move` mutation, `listByParent`/`listByType`/`listTree` query

**`cms.board.gql.query.js`** — 추가: `disable`/`enable`/`move`/`setDefault` mutation, `listByParent`/`listTree` query

**`cms.contentboard.gql.query.js`** — 추가: `connect`/`unlink`/`setPrimary`/`reorder` mutation, `listByBoard`/`listByContent`/`getPrimary` query

**`cms.contenttaxon.gql.query.js`** — 추가: `connect`/`unlink`/`reorder` mutation, `listByContent`/`listByRevision`/`listByTaxon` query

**`cms.contentmediaref.gql.query.js`** — 추가: `disable`/`enable`/`reorder` mutation, `listByContent`/`listByField`/`listByMedia`/`listByRevision` query

**`cms.previewtoken.gql.query.js`** — 추가: `issue`/`revoke` mutation, `listByContent` query

**`cms.webhook.gql.query.js`** — 추가: `disable`/`enable` mutation

**`cms.webhookevent.gql.query.js`** — 추가: `retry` mutation, `listByWebhook`/`listByStatus` query

**`cms.contentrevision.gql.query.js`**, **`cms.contentreview.gql.query.js`** — `cmsContent.revisions/reviews(cntOid)` 경유 읽기 전용 목록. 전용 CRUD 루트는 추가하지 않는다. 화면의 콘텐츠 선택·목록 호출도 이 계약에 맞춰 연결한다.

### 3.3 gql.query.js 작성 규칙

기존 파일의 패턴을 따른다.

```js
const cmsContentProps = `
    oid
    compOid
    ...
`;

// 팩토리 생성
const cmsContentGql = innerJS.gql.gqlFactory('cmsContent', cmsContentProps);

// Query 등록
innerJS.gql.setQuery('getCmsContent', {
    "operationName": "getCmsContent",
    "query": cmsContentGql.get('$oid: String!', 'oid: $oid')
});
```

**도메인 operation은 팩토리에 없으므로 수동으로 작성한다.** (AM의 `changeParentOrderAmResource` 패턴 참고)

```js
var submitCmsContentReview = `mutation submitCmsContentReview($oid: String!) {
    cmsContent {
        item: submitReview(oid: $oid) {
            ${cmsContentProps}
        }
    }
}`;

innerJS.gql.setQuery('submitCmsContentReview', {
    "operationName": "submitCmsContentReview",
    "query": submitCmsContentReview
});
```

- **결정**: 입력 인자가 있는 operation은 스키마의 실제 인자 시그니처를 그대로 따른다. 구현 단계에서 SSOT 스키마와 대조한다.

### 3.4 상태별 버튼 분기

`getButtonConfig`으로 행 버튼을 상태에 따라 분기한다.

- 콘텐츠: `DRAFT` → 제출/미리보기, `REVIEW` → 승인/반려, `PUBLISHED` → 발행 해제
- 라우트: `ENABLED` → 비활성화, `DISABLED` → 활성화
- 분류/게시판: 동일
- 미리보기 토큰: `ENABLED` → 폐기
- 웹훅: `ENABLED` → 비활성화, `DISABLED` → 활성화

**결정**: 버튼은 `aria-label`을 갖는다 (접근성).

### 3.5 검증

- 정적 검사: `now-cm-webui`의 Closure Compiler 통과 (JS 문법 오류 검출)
- gql.query.js에 등록된 operation이 SSOT 스키마에 존재하는지 자동 대조
- 화면이 쓰는 도메인 operation이 gql.query.js에 등록됐는지 자동 대조
- `node scripts/export-cms-queries.cjs`로 실제 팩토리와 등록 코드를 실행하고, `CmsGraphqlSchemaTest`에서 모든 추출 문서를 GraphQL Java Validator로 검증한다. Node.js가 필요하며 추가 패키지는 설치하지 않는다.
- 문서 검증은 resolver 실행, 화면 이벤트 연결, 서버 tenant·권한 검증을 대체하지 않는다.

---

## 단계 4: 트리·복합 화면 + 검증/i18n

### 4.1 트리 화면 (분류·게시판)

`getPageTree`를 사용한다.

```js
let cmsTaxonTree = innerJS.ui.BaseUiUtil.getPageTree({
    uiType: 'WubtreeInfo',
    entity: 'CmsTaxon',
    wrapSel: cmsTaxonTreeWrapSel,
    toUiInfo: {
        controlbutton: true,
        formUnchangedList: ['compOid'],
        fixedColumnList: [
            {column: "compOid", keyword: companyOid, opType: "EQUAL"}
        ],
        initEditValues: {
            compOid: companyOid
        }
    }
});
```

- **필요한 것**: `cms.taxon.ui.info.js` / `cms.board.ui.info.js`에 트리 구성(`WubtreeInfo` 계열) 추가.
- `listTree` operation으로 트리 데이터를 공급한다.
- template은 `ui/cmTree :: ui-content (...)`을 사용한다.

### 4.2 복합 화면 (콘텐츠↔분류, 콘텐츠↔게시판)

좌측 콘텐츠 목록 + 우측 분류/게시판 트리(또는 목록) + 연결 상태.

- template: `ui/cmGrid` + `ui/cmTree`(또는 `ui/cmSelectTree`) 조합
- 연결 행위: `connect` / `unlink` / `setPrimary` / `reorder`
- **결정**: 연결 상태를 시각화한다. 분류/게시판 노드에 연결 개수를 표시하거나, 연결된 항목을 별도 목록으로 보여준다.

### 4.3 validate 규칙 보강

현재 CMS info의 validate 규칙은 `oid`/`compOid`/`cntType`/`cntStatus`/`cntTitle`/`ownerUserOid`/`itemStatus`의 required만 있다.

- **결정**:
  - `compOid` — 서버 소유 값이므로 클라이언트 required 검증에서 **제외**
  - `oid` — add 시 자동 생성되므로 required **제외** (`createHidden({add: 'disable'})`)
  - `itemStatus` — 서버가 `ENABLED`로 강제하므로 클라이언트 입력에서 **제외**
  - `cntStatus` — 서버가 상태 전이로 관리하므로 클라이언트 입력에서 **제외**
  - 화면에서 실제로 입력하는 필드만 required 유지 (`cntTitle`, `cntType`, `ownerUserOid` 등)
- 길이·enum 규칙은 서버 규칙과 같은 값을 화면 validate에 반영한다.

### 4.4 i18n 키 추가

CMS 도메인 키를 locale 파일에 추가한다.

- 기존 키: `domain.cmsContent.*` 등
- **필요 위치**: `now-cm/now-cm-webui/.../base/locales/message_ko.js`, `message_en.js`
- **확인 필요**: 현재 CMS 키가 어디에 정의돼 있는지 확인 후 같은 파일에 추가한다.

### 4.5 반응형·접근성 점검

- 공통 fragment(`cmGrid`/`cmTree`/`cmDualListBox`)를 그대로 사용해 반응형 확보
- 커스텀 버튼에 `aria-label` 부여
- 복합 화면에서 좌/우 영역이 좁은 화면에서 겹치지 않는지 확인

### 4.6 검증

- Closure Compiler 통과
- 정적 검사 스크립트 통과

---

## 단계 5: 검증·보고 및 문서 반영

### 5.1 정합성 자동 검증

`scripts/verify-cms-webui.sh` (또는 동등한 Gradle 태스크)를 추가한다.

검증 항목:

| # | 검증 항목 | 방법 |
| --- | --- | --- |
| 1 | 엔티티별 스키마 파일 13종이 모두 존재하는가 | 파일 존재 확인 |
| 2 | 기준 외의 스키마 파일이 없는가 | 디렉터리 목록 비교 |
| 3 | `now-cms-webmvc-server`에 스키마 사본이 없는가 | 파일 탐색 (`bin/`, `build/` 제외) |
| 4 | operation·type 정의가 존재하는가 | 스키마 파싱 |
| 5 | 루트 Query/Mutation에 모든 그룹 타입이 연결되어 있는가 | `extend type` 파싱 → 반환 타입 대조 |
| 6 | gql.query.js가 호출하는 모든 operation이 스키마에 존재하는가 | `setQuery` 블록 파싱 → 실제 operation 추출 → SSOT 탐색 |
| 7 | 화면이 쓰는 도메인 operation이 gql.query.js에 등록되어 있는가 | SSOT operation ↔ 등록 쿼리 대조 |
| 8 | URL 매핑 키 ↔ template ↔ pagejs 1:1 | 파일 존재 확인 |
| 9 | info 파일의 `setInfo` 이름이 `entity+'Grid'`/`+'Validate'` 규칙을 만족 | JS 등록 이름 추출 → 규칙 대조 |
| 10 | CMS pagejs가 tenant를 고정하는가 | `getCompOid`/`fixedColumnList`/`initEditValues` 정적 검사 |

### 5.2 컴파일·테스트

- `./gradlew :now-cm:now-cm-webui:processResources` (Closure Compiler — JS 문법 오류 검출)
- `./gradlew :now-mvc-server:now-admin-mvc-server:compileJava`
- `./gradlew :now-mvc-server:now-admin-mvc-server:test`
- CMS 회귀 테스트 673개
- `:now-cm:now-cm-gen:test` 전체 실행 금지

### 5.3 문서 반영

- `now-cms/GLOSSARY.md`
  - §9.4 WebMVC 보강 — 화면 3유형(Grid/Tree/복합), tenant 고정 규칙, 스키마 SSOT와 배포본 관계
  - §11.1 행위별 권한 범위 확정 — 화면 URL 단위 제어 + 서버 상태 전이 방어
  - §11.2 권한 원칙 보강
  - §15 신규 질문 — 버튼 단위 권한(action) 도입 여부, now_am_resource 시드 적재 위치, 분류/게시판 트리 lazy loading 전략, 복합 화면 연결 상태 표현 방식
- `aiworks/working/2026_10/task_m100_83_stage1.md` 단계별 완료보고서 → 승인 요청
- `aiworks/report/2026_10/task_m100_83_report.md` 최종 결과보고서
- `aiworks/todos/2026_10/todo_20261026.md` #83 갱신
- `git commit`과 `gh issue close 83`은 각각 작업지시자 승인 후 수행
