# CMS 콘텐츠 DTO 평탄화 및 add/edit 계약 복구 Stage 3 완료보고서

## 1. 작업 식별·승인 상태

| 항목 | 내용 |
| --- | --- |
| Issue | [#98](https://github.com/NowOne/now-msa/issues/98) `[CMS] 콘텐츠 DTO 평탄화 및 add/edit 계약 복구` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task98` (HEAD `0c3633ebb` 기준) |
| 현재 단계 | `STAGE_IMPLEMENTING` (stage 3) → 완료 후 `STAGE_REVIEW_PENDING` |
| 승인 상태 | 수행계획 v1 · 구현계획 v1 · Stage 1 · Stage 2 · **Stage 3 소스 수정·커밋 허용** 모두 APPROVED |
| 이전 커밋 | `6700172ee` (Stage 1) · `0c3633ebb` (Stage 2) |

## 2. Stage 목표

두 가지를 함께 처리한다.

1. **읽기 경로**: 단건 조회가 작업중 리비전의 본문·SEO 로 채워지고, InterService 에 서비스중 리비전 경로가 생긴다.
2. **GraphQL 계약 교체**: SDL·컨트롤러·GraphQL 서비스·cmm 타입·UI 를 단일 `CmsContent.DTO` 계약으로 통일하고, 구형 결합 타입을 완전히 제거한다.

## 3. 읽기 경로 변경

### 3.1 `DefaultCmsContentService`

| 메서드 | 변경 |
| --- | --- |
| `get(String oid)` | **신규 오버라이드**. `AbstractCmService.get` 을 호출한 뒤 `draftRevOid` 로 리비전을 찾아 9개 필드를 채운다. draft 리비전이 없으면 메타만 돌려준다 |
| `getContent(compOid, oid)` | 소유권 검증 후 **draft 리비전**으로 채운다 |
| `getLiveContent(compOid, oid)` | **신규**. 소유권 검증 후 **live 리비전**으로 채운다. 아직 게시되지 않았으면 본문이 채워지지 않은 메타만 돌려준다 |
| `findOwnedContent` / `findDraftRevision` | **신규 private**. 소유권 검증과 draft 리비전 조회를 분리해 중복을 없앤다 |

- 목록 조회(`list` / `listWithPage` / `count` / `countAll`)는 **채우지 않는다.** `applyRevision()` 을 호출하지 않으므로 리비전 조회 자체가 발생하지 않는다.
- `applyRevision()` 는 Stage 2 에서 만든 **단일 채움 지점**을 그대로 재사용한다. 저장·단건 조회·live 조회 세 경로가 같은 변환을 쓴다.
- `getLiveContent` 을 `CmsContentService` 에 선언해 규칙을 서비스 계층에 모았다. InterService 는 위임만 한다.

### 3.2 InterService

| 메서드 | 변경 |
| --- | --- |
| `CmsContentInterService.getLiveContent(compOid, oid)` | **신규**. 공개 렌더링 경로 |
| `DefaultCmsContentInterService.getLiveContent` | `CmsContentService.getLiveContent` 에 위임 |

관리자 편집 화면은 `getContent` (draft), 공개 사이트는 `getLiveContent` (live) 를 쓴다. **단일 DTO 에 두 포인터를 섞지 않는다.**

## 4. GraphQL 계약 교체 변경

### 4.1 SDL — `cms.content.graphqls`

| 대상 | 변경 |
| --- | --- |
| `type CmsContent` | 9개 필드 추가 (`bodyFormat` `cntBody` `metaJson` `seoTitle` `seoDescription` `canonicalUrl` `robots` `ogImageMediaOid` `changeNote`) |
| `input CmsContentInput` | 동일 9개 필드 추가 |
| `input CmsContentDraftInput` | **제거** |
| `type CmsContentMutation` | `addWithRevision` / `editWithRevision` → **`add(input: CmsContentInput!)`** / **`edit(input: CmsContentInput!)`** |
| `type CmsContentQuery` | 유지 (`get` `list` `listWithPage` `count` `countAll` `revisions`) |

### 4.2 컨트롤러·서비스

| 파일 | 변경 |
| --- | --- |
| `CmsContentMutationGqlController` | `addWithRevision` / `editWithRevision` → `@SchemaMapping(field="add")` / `(field="edit")`. `CmsContent.Input` 을 받고 `cmsContentGqlService.add` / `edit` 호출 |
| `CmsContentGraphQlInput` | `createCommand` / `updateCommand` 가 `CmsContent.Input` 을 받아 `CmsContent.DTO` 를 돌려준다. 서버 소유 값(회사·사용자·감사값)을 주입하고 상태·서비스중 포인터·`item_status` 는 거부 |
| `CmsContentGqlService` / `DefaultCmsContentGqlService` | `saveWithRevision` **제거**. `add` / `edit` 는 `GqlService` 기본 경로 사용 |
| `CmsContent.java` (cmm) | `DraftInput` / `DraftDTO` **제거** |

### 4.3 `draftRevOid` 의 최종 의미

| 경로 | `draftRevOid` | 비고 |
| --- | --- | --- |
| 최초 저장 `add` | **존재하면 거부** | 새 콘텐츠에는 선행 draft 가 없다 |
| 수정 `edit` | **기대값으로 허용** | 편집 시작 시점의 작업중 리비전. 동시 수정 충돌 검사에만 쓰인다. 저장 결과는 서버가 결정한다 |

### 4.4 UI

| 파일 | 변경 |
| --- | --- |
| `cms.content.gql.query.js` | props 에 9개 필드 추가. `addWithRevisionCmsContent` / `editWithRevisionCmsContent` → **`addCmsContent` / `editCmsContent`** 로 교체. `cmsContentGql.mutation('add')` / `mutation('edit')` 표준 패턴 사용 (`gqlFactory.mutation` 의 기본 입력 타입이 `CmsContentInput!`) |
| `cms.content.ui.info.js` | `CmsContentValidate` 에 `cntBody` required 추가. `itemsInfo` 에 9개 항목 추가 — `cntBody` / `metaJson` 은 textarea, 나머지는 text. **9개 항목 모두 `filter` 미지정** (검색은 Entity 속성 기준이라 `now_cms_cnt` 에 대응 컬럼이 없음) |
| `cms.contentrevision.gql.query.js` | 주석의 `cmsContent.addWithRevision/editWithRevision` → `cmsContent.add/edit` 로 갱신 |

`now-cm-webui` 의 `dist/` 번들은 **재생성하지 않았다.**

## 5. 검증 결과

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 02:56 | `compileJava` 9개 모듈 | BUILD SUCCESSFUL |
| 2026-11-07 02:58 | now-cms 5개 모듈 `test` | **BUILD SUCCESSFUL — 81건 통과, 실패 0** (기준선 70건 + 신규 11건) |
| 2026-11-07 03:00 | `:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest --tests CmsGraphqlSchemaTest` | 계약 **7건 통과**. 스키마는 **기준선과 동일한 기존 실패 2건** |
| 2026-11-07 03:01 | `node scripts/export-cms-queries.cjs` | exit 0, 등록 쿼리 **79건** (변경 없음) |
| 2026-11-07 03:02 | `spotlessApply` 8개 모듈 | 범위 밖 파일 5개 재포맷 → **HEAD 복원** |
| 2026-11-07 03:05 | now-cms 5개 모듈 `--rerun-tasks` 재실행 | BUILD SUCCESSFUL (1m 49s) |
| 2026-11-07 03:05 | `git diff --check` | PASS (exit 0) |

### 5.1 관리자 서버 스키마 테스트 실패 2건 — 기준선 대조

| 테스트 | 기준선 | Stage 3 | 동일 여부 |
| --- | --- | --- | --- |
| `webuiQueries_shouldValidateAgainstCmsSchema` | hrGroup 미정의 쿼리 **4건** (`changeParentOrderCmsBoard` `changeUseYnCmsBoard` `changeParentOrderCmsTaxon` `changeUseYnCmsTaxon`) | **동일 4건** | ✅ 동일. 신규 `addCmsContent` / `editCmsContent` 는 스키마 검증에 **통과**했다 |
| `cmsSchema_shouldDeclareContentDomainOperations` | 첫 누락 = `addWithRevision` (#74 계열) | 첫 누락 = `submitReview` (#75 계열) | ✅ 같은 테스트, 같은 사유 계열(#75~#82 operation 부재). #98 이 추가한 `add(input: CmsContentInput!)` / `edit(input: CmsContentInput!)` 단언은 **루프 앞에 배치해 먼저 검증된다** |

**신규 실패 0건.** 이 테스트를 축소해 통과시키지 않았다.

### 5.2 테스트 변경·추가

| 파일 | 변경 |
| --- | --- |
| `CmsContentDtoTest` | 8 → **5건**. 구형 `DraftInput` 계약 테스트 4건 제거(타입 자체가 삭제됨), 대신 `DTO`/`Input` 의 리비전 대응 필드가 **정확히 9개**이고 `versionNo`·`cntOid` 가 없음을 반사 API 로 고정하는 불변 테스트 추가 |
| `DefaultCmsContentServiceTest` | 18 → **22건**. 단건 조회 본문 채움 · 소유권 검증 조회 · 목록 조회는 본문 미채움 · live 경로 · 미게시 시 본문 없음 추가. 구형 경로 테스트 제거 |
| `CmsContentGqlControllerTest` | 12 → **14건**. `add` / `edit` 기준으로 전면 재작성. 최초 저장에 `draftRevOid` 존재 시 거부 · 수정에서 기대값 보존 추가 |
| `DefaultCmsContentInterServiceTest` | 6 → **7건**. `getLiveContent` 위임 검증 추가 |
| `CmsContentGraphQlContractTest` (관리자 서버) | 6 → **7건**. SDL 계약 변경 반영 |
| `CmsGraphqlSchemaTest` (관리자 서버) | `addWithRevision` / `editWithRevision` 단언을 `add(input: CmsContentInput!)` / `edit(input: CmsContentInput!)` 로 교체 |

## 6. 변경 파일 (21개)

| 계층 | 파일 |
| --- | --- |
| cmm | `CmsContent.java` (구형 타입 제거) |
| service | `CmsContentService.java` (`getLiveContent` 추가, `saveWithRevision` 제거) |
| service-default | `DefaultCmsContentService.java` (`get` 오버라이드, `getLiveContent`, `findOwnedContent`, `findDraftRevision`) |
| inter | `CmsContentInterService.java` (`getLiveContent` 추가) |
| inter-default | `DefaultCmsContentInterService.java` |
| graphql-service | `CmsContentGqlService.java` (`saveWithRevision` 제거) |
| graphql-service-default | `DefaultCmsContentGqlService.java` |
| graphql-controller | `CmsContentMutationGqlController.java`, `CmsContentGraphQlInput.java` |
| SDL | `now-admin-mvc-server/.../graphqlall/cms/cms.content.graphqls` |
| WebUI JS | `cms.content.gql.query.js`, `cms.content.ui.info.js`, `cms.contentrevision.gql.query.js` |
| 테스트 | `CmsContentDtoTest`, `DefaultCmsContentServiceTest`, `CmsContentGqlControllerTest`, `DefaultCmsContentInterServiceTest`, `CmsContentGraphQlContractTest`, `CmsGraphqlSchemaTest` |

## 7. 위험·미해결 사항

1. **관리자 화면 저장 기능 복구**: `addCmsContent` / `editCmsContent` 가 공통 그리드 표준 이름으로 등록되어 **저장 버튼이 다시 동작한다.** 단, 실제 화면 동작(E2E)은 검증하지 않았다. 브라우저 세션이 필요한 검증이다.
2. **`get(oid)` 에 소유권 검증이 없다**: 공통 베이스 `AbstractBaseQueryGqlController.get` → `service.get(oid)` 경로이며 CMS만의 소유권 검증을 넣지 않았다. 공통 13개 aggregate 가 공유하는 경로라 CMS만 다르게 하면 정합성이 깨진다. Schema-per-Tenant 격리가 실제로 막아 주는지는 운영 검증이 필요하다(별도 이슈).
3. **목록 조회 본문 미채움 유지**: 관리자 화면의 목록에서 본문을 보려면 단건 조회가 필요하다. 화면 UX 결정은 별도 이슈.
4. **미해결 (이번 Stage 범위 밖)**: `item_status` NOT NULL 갭(`now-cm` 공통) · 이벤트 리스너 빈 등록 · `CmsGraphqlSchemaTest` 의 #75~#82 단언(폐기된 이슈 번호 정리) · `now-cms/GLOSSARY.md` 의 #77·#80·#83 참조 정리.

## 8. Skill Router 결과

```yaml
phase: STAGE_N
classification:
  taskTypes: [NEW_FEATURE, ARCHITECTURE, REFACTOR, TEST]
  risk: HIGH
  rationale: '공개 GraphQL SDL·컨트롤러 계약 교체와 InterService 계약 추가'
selectedSkills:
  - name: tdd
    phase: STAGE_N
    reason: '읽기 경로(단건 채움/목록 미채움/live)와 입력 위거부를 테스트로 고정'
    verifiedInstalled: true
  - name: java-coding-standards
    phase: STAGE_N
    reason: '명시적 타입·JavaDoc 필수·Palantir 포맷 준수'
    verifiedInstalled: true
  - name: code-review
    phase: STAGE_REVIEW
    reason: '공개 계약 변경·구형 타입 제거 누락·검색 필터 함정 검토'
    verifiedInstalled: true
requiredChecks:
  - 'now-cms 5개 모듈 회귀 81건 통과'
  - '관리자 서버 계약 7건 통과 + 잔존 실패 2건 기준선 동일'
  - 'export-cms-queries 79건 정상'
  - '구형 타입/operation 잔여 참조 0건'
  - '범위 밖 spotless 재포맷 복원 확인'
approvalGate: STAGE_APPROVAL
missingSkills: []
notes:
  - 'Router 출력은 제안이며 승인 증거가 아님'
```

## 9. 구형 계약 잔여 참조 검사

`addWithRevision` `editWithRevision` `CmsContentDraftInput` `DraftInput` `DraftDTO` `saveWithRevision` 를 전체 소스에서 검색한 결과 **추적 소스 기준 0건**이다. 남은 히트는 빌드 산출물(`bin/` `build/`) 사본뿐이며 git 추적 대상이 아니다.

## 10. 다음 단계 진입 조건

Stage 4 (통합·회귀·문서)에 진입하려면:

1. 본 Stage 3 결과에 대한 작업지시자 승인
2. Stage 4 범위: now-cms 전체 회귀 재실행 · 관리자 서버 계약·스키마 테스트 · `export-cms-queries` · `graphify update .` · `now-cms/GLOSSARY.md` 현행화(§5.2.1 저장 경로 · §5.3.3 포인터 · §9 공개 계약) · 최종 결과보고서 작성

## 11. 이번 Stage 결과 및 요청할 승인

- **수행**: 읽기 경로(`get` 오버라이드 · `getContent` draft 채움 · `getLiveContent` 신규 · InterService 위임) · GraphQL 계약 교체(SDL 9개 필드 + `add`/`edit` · `CmsContentDraftInput`·`addWithRevision`·`editWithRevision` 제거 · 컨트롤러·GraphQL 서비스·`CmsContentGraphQlInput` 재작성) · `CmsContent.java` 구형 타입 제거 · UI JS 3개 갱신.
- **검증**: now-cms 5개 모듈 **81건 통과, 실패 0**. 관리자 서버 계약 **7건 통과**, 스키마는 **기준선과 동일한 기존 실패 2건**(신규 실패 0건). `export-cms-queries` 79건. `git diff --check` PASS. 범위 밖 파일 5개 재포맷은 HEAD 복원.
- **미실행**: `graphify update .` (Stage 4), 관리자 화면 실제 브라우저 E2E, push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING`.

### 요청할 승인

1. **Stage 3 결과 승인** — 읽기 경로 규칙(단건만 채움 · draft/live 분리) · GraphQL 계약 교체 · 구형 타입 완전 제거를 확인해 주십시오.
2. **Stage 4 소스 수정·커밋 허용** — 범위는 `now-cms/GLOSSARY.md` 와 `docs/` 산출물(Stage 4 보고서 · 최종 결과보고서 · todo 갱신)로 한정합니다. `graphify update .` 산출물은 git 비추격이라 커밋 대상이 아닙니다.
