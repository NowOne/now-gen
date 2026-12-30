# CMS 콘텐츠 워크플로우·리뷰 이력 구현 최종 결과보고서

## 1. 작업 식별

| 항목 | 값 |
| --- | --- |
| 이슈 | [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현` |
| Provider / 프로젝트 | `github` / `NowOne/now-msa` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 브랜치 | `local/task99` (기준 `9d1961808`) |
| 작성일 | 2026-11-07 |
| Task Tiering | **Full Task (HIGH)** — 5단계, 매 단계 승인 |
| 현재 상태 | `FINAL_APPROVED` — **최종 승인 완료(2026-11-07)**. **merge·push·Issue #99 종료 완료**(§12) |

## 2. 목표와 결과 요약

`DRAFT → REVIEW → PUBLISHED → ARCHIVED` 워크플로우의 **리뷰 축**을 구현한다. `submitReview` / `approveReview` / `rejectReview` 세 행위가 콘텐츠 상태 전이와 **불변 리뷰 이력**(`now_cms_content_review`) insert 를 하나의 트랜잭션으로 묶고, 허용되지 않은 전이·자기 승인·피드백 누락·동시 승인/반려·중복 제출을 모두 거부한다.

| 목표 | 결과 |
| --- | --- |
| 리뷰 액션 3종 구현 | ✅ `CmsContentService` + GraphQL `cmsContent` Mutation |
| 리뷰 이력을 불변으로 | ✅ `CmsContentReviewService` 의 `add`/`edit`/`remove` 차단 + SDL Mutation 루트 제거 |
| 서버가 이력 값을 계산 | ✅ `from_status`/`to_status`/`reviewer_oid` 서버 계산, 입력 타입에 필드 없음 |
| 원자성·동시성 | ✅ 이력 insert 실패 시 상태 롤백, 동시 제출이 이력 1건만 |
| 이력 조회 경로 | ✅ `cmsContent.reviews(cntOid)` |
| DBML ↔ 엔티티 대응 | ✅ `cms.dbml` v1.5, 2줄 추가 |

## 3. 구현 내용

### 3.1 리뷰 액션 규칙 계층 (Stage 1)

`CmsConst.ReviewType` 에 액션별 규칙 맵과 보조 판정을 추가했다.

| `review_type` | 필요한 이전 상태 | 결과 상태 | 서비스중 포인터 이동 |
| --- | --- | --- | --- |
| `SUBMIT` | `DRAFT` | `REVIEW` | 없음 |
| `APPROVE` | `REVIEW` | `PUBLISHED` | `draft_rev_oid` 로 전환 |
| `REJECT` | `REVIEW` | `DRAFT` | 없음 |

이 맵은 `CmsConst.ContentStatus.ALLOWED_TRANSITIONS` 와 **별개**다. 일반 맵은 `REVIEW → ARCHIVED` 를 허용하지만 리뷰로는 수행할 수 없다. `CmsContentGuard` 에 검증 3종(`assertReviewActionAllowed` · `assertNotSelfReview` · `assertFeedbackRequired`)을 추가했다. 가드는 상태 기계 규칙만 판단하고 JPA 를 참조하지 않는다.

### 3.2 서비스 리뷰 operation · 이력 insert-only (Stage 2)

`DefaultCmsContentService` 의 리뷰 처리 순서:

| 순서 | 처리 | 실패 시 |
| --- | --- | --- |
| 1 | 콘텐츠 행 **비관적 잠금** 조회 | `DATA_NOT_FOUND` |
| 2 | 소유권 검증 | `ACCESS_DENIED` |
| 3 | 액션의 필요 이전 상태 — **잠금 이후** | `INVALID_STATUS` |
| 4 | 자기 승인 검사 | `ACCESS_DENIED` |
| 5 | `REJECT` 피드백 필수 | `DATA_VALIDATE_ERROR` |
| 6 | `APPROVE` 만 작업중 리비전 존재 사전 검사 | `DATA_VALIDATE_ERROR` |
| 7 | 상태 전환 | — |
| 8 | **리뷰 이력 1건 insert** (같은 트랜잭션) | 롤백 |
| 9 | 이벤트 발행 | 커밋 후 |

- `APPROVE` 는 기존 `publishRevision` 을 **재사용**한다. 이미 `canPublish`(=`REVIEW` 에서만 true) 검사 + `assertRevisionBelongsTo` + `live_rev_oid`·`cnt_status=PUBLISHED` 원자 갱신을 수행한다. 이벤트도 한 번만 발행한다.
- 이력 행은 `reviewRepository.add(...)` 로 직접 저장한다 — 리비전 precedent 와 동일하다.
- `DefaultCmsContentReviewService.add`/`edit`/`remove` 는 `UNSUPPORTED_OPERATION` 으로 차단된다. **유일한 쓰기 경로는 리뷰 operation** 이다.

### 3.3 공개 계약 (Stage 3)

```graphql
input CmsContentReviewRequest {
    cntOid: String!
    feedback: String
}

type CmsContentMutation {
    add(input: CmsContentInput!): CmsContent
    edit(input: CmsContentInput!): CmsContent
    remove(oid: String!): CmsContent
    submitReview(request: CmsContentReviewRequest!): CmsContent
    approveReview(request: CmsContentReviewRequest!): CmsContent
    rejectReview(request: CmsContentReviewRequest!): CmsContent
}

type CmsContentQuery {
    ...
    revisions(cntOid: String!): [CmsContentRevision]
    reviews(cntOid: String!): [CmsContentReview]
}
```

- **리뷰 이력의 Mutation 루트는 없다.** `type CmsContentReviewMutation` 과 `extend type Mutation { cmsContentReview }` 를 제거했다. GraphQL 타입은 필드가 1개 이상이어야 하므로 `add`/`edit`/`remove` 만 남기는 것은 불가능했고, 리비전과 동일하게 루트째 제거했다.
- `CmsContentReviewRequest` 는 `CmmDTO.Input` 을 상속하지 않는다. 서버 소유 값 필드가 없어 **스키마 수준에서 위조가 불가능**하다.
- `CmsContentReviewMutationGqlController` 는 **삭제**했다(남길 매핑이 없다).

### 3.4 UI 쿼리 정합 (Stage 3 + R7)

| 파일 | 변경 |
| --- | --- |
| `cms.content.gql.query.js` | 리뷰 mutation 쿼리 3개 등록 (`request` 변수 형태) |
| `cms.contentreview.gql.query.js` | 리뷰 mutation 3개 등록 제거, `reviewsCmsContent` 등록 |
| `cms.contentrevision.gql.query.js` | `revisionsCmsContent` 등록 (#98 잔재 누락 보완) |
| `cm.cms.js` | 이력 대화상자가 `response.revisions` / `response.reviews` 를 읽도록 변경 |

`gqlFactory.mutation` 은 `input` 변수만 만들기 때문에 리뷰 쿼리는 수동 쿼리 문자열로 작성했다. 화면 계약 정합은 **API 계약(SDL 필드 이름)이 기준**이다.

### 3.5 DBML 정합 (Stage 4)

`docs/db/dbml/cms.dbml` **v1.4 → v1.5**. `now_cms_content_review` 에 `update_user` / `update_time` 2줄을 추가했다.

- `CmsContentReviewEntity` 가 `AbstractEntity` → `AbstractEditEntity` 상속으로 이미 매핑하고 `prePersist` 가 채우는 두 컬럼이 **실제 JPA 스키마에는 존재한다.** DBML 에만 없었던 것이 문제였다.
- **불변성은 애플리케이션 규칙**이다. 리비전 테이블도 append-only 이면서 같은 두 컬럼을 갖는다.
- `CmsContentReviewGenTest` 선언도 동기화해 **DBML ↔ GenTest 일치**를 확보했다. **GenTest 는 실행하지 않았다.**
- **DDL 은 만들지 않았다.**

## 4. 변경 파일 요약 (38개)

| 영역 | 파일 수 | 대표 변경 |
| --- | --- | --- |
| `now-cms-cmm` | 2 | `CmsConst` 규칙 맵, `CmsContent.ReviewRequest` 신규 |
| `now-cms-service` | 2 | `CmsContentService` 리뷰 4종, `CmsContentReviewService` insert-only 계약 |
| `now-cms-service-default` | 3(+2 테스트) | 리뷰 operation 3종 구현, `add`/`edit`/`remove` 차단, 가드 검증 3종 |
| `now-cms-persistence` / `-jpa` | 3(+1 테스트) | `listByContent` 경로, JPA 쿼리, 스키마 기준 테스트 |
| `now-cms-graphql-service` / `-default` / `-default-controller` | 5(+1 테스트) | 위임 4종, 컨트롤러 매핑 4종, 리뷰 컨트롤러 삭제 |
| `now-cm-webui` | 5 | CMS JS 4개 + `cm.cms.js` 1개 (`dist/` 재생성 없음) |
| `now-cm-gen` | 1 | `CmsContentReviewGenTest` 선언 동기화 |
| `now-admin-mvc-server` | 3(+1 테스트) | SDL 2개, 계약 테스트 1개 |
| `docs` | 8 | DBML 1개, 계획 2개, 단계 보고 5개, todo 1개 |

## 5. 검증 결과

### 5.1 테스트

| 명령 | 결과 |
| --- | --- |
| now-cms 5모듈 | **113건 통과 / 실패 0** (착수 시점 81건 → 신규 32건) |
| `:now-cms:now-cms-graphql-service-default-controller:test` | `CmsContentGqlControllerTest` 6건 신규 포함 통과 |
| `:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest` | **11건 통과 / 실패 0** (착수 시점 7건 → 신규 4건) |
| `:now-admin-mvc-server:test --tests CmsGraphqlSchemaTest` | 4건 중 **3건 통과 · 1건 실패** |
| `node scripts/export-cms-queries.cjs` | exit 0, **81건** |
| `node .opencode/skills/dbml-gen/scripts/dbml-sync.mjs diff` (CMS 13개) | **11개 일치**, 2개는 기존 드리프트(§8-3) |
| `graphify update .` | 40,945 nodes · 103,125 edges · 2,436 communities (git 비추적) |
| `git diff --check` | PASS |

### 5.2 검증한 주장

| 주장 | 증거 |
| --- | --- |
| 허용되지 않은 상태 전이가 거부된다 | `ContentStatus.isAllowedTransition(REVIEW, ARCHIVED) == true` 이지만 리뷰 `REJECT` 로는 거부됨을 테스트로 고정 |
| 모든 리뷰 행위가 사용자·시각·이전/이후 상태와 함께 남는다 | 이력 행의 `review_type`·`reviewer_oid`·`from_status`·`to_status` 단언 |
| 서버가 이력 값을 계산한다 | 요청 값이 아니라 서버 계산값임을 캡처로 확인. 입력 타입에 해당 필드가 **없음**(리플렉션) |
| 자기 승인이 금지된다 | `APPROVE`/`REJECT` + 동일 사용자 → `ACCESS_DENIED`. `SUBMIT` 은 허용 |
| `REJECT` 피드백이 필수다 | 공백·`null` → `DATA_VALIDATE_ERROR` |
| 동시 승인/반려·중복 제출이 직렬화된다 | 2스레드 동시 제출 → 성공 ≤ 1, 이력 ≤ 1, 두 값이 같음 |
| 상태 변경과 이력 insert 가 원자적이다 | 이력 insert 를 PK 충돌로 유도 → 상태가 `DRAFT` 로 롤백됨을 재조회 |
| 리뷰 이력이 insert-only 다 | 서비스 `add`/`edit`/`remove` 차단 + SDL Mutation 타입·루트·컨트롤러 제거 + JS 등록 제거 |
| GraphQL 계약이 일치한다 | SDL↔컨트롤러 1:1, 입력 타입 필드 2개, 관리자 서버 계약 11건, 스키마 테스트에서 3 operation 요구 해소 |
| DBML ↔ 엔티티 대응 | `now_cms_content_review` H2 스키마 컬럼 15개·널 가능성 기준 테스트 + `dbml-sync` 일치 |

### 5.3 R6 — 관리자 서버 스키마 테스트 기준선 변화

| 테스트 | #99 착수 | #99 완료 |
| --- | --- | --- |
| `cmsSchema_shouldAssembleFromPerEntityFiles` | 통과 | 통과 |
| `webuiQueries_shouldValidateAgainstCmsSchema` | **실패** (hrGroup 미정의 쿼리 4건) | **통과** ✅ |
| `cmsSchema_shouldDeclareRootEntries` | 통과 | 통과 |
| `cmsSchema_shouldDeclareContentDomainOperations` | 실패 (첫 누락 `submitReview`) | 실패 — 첫 누락이 **`resolve`** 로 이동 |

- 잔존 실패가 **2건 → 1건**으로 줄었다. 남은 1건은 **#101~#106 operation 부재** 때문이며 #99 범위 밖이다.
- **테스트를 축소해 통과시키지 않았다.** 실패 내용을 대신 줄이는 변경은 하지 않았다.

## 6. 커밋 이력 (9건)

| 커밋 | 내용 |
| --- | --- |
| `cc56d71c2` | docs(cms): #99 수행계획서와 구현계획서 작성 |
| `1dd4c845c` | feat(cms): #99 Stage 1 리뷰 액션 규칙 계층 구현 |
| `99eaa03f3` | docs(cms): #99 Stage 1 완료 기록 |
| `4863e6b7f` | feat(cms): #99 Stage 2 서비스 리뷰 operation·이력 insert-only 구현 |
| `da16dd2b7` | docs(cms): #99 Stage 2 완료 기록 |
| `5be0b1da0` | feat(cms): #99 Stage 3 리뷰 공개 계약(GraphQL·UI 쿼리) 구현 |
| `c659e9806` | docs(cms): #99 Stage 3 완료 기록 |
| `cdebf202d` | fix(cms): #99 Stage 3 R7 처리 — CMS 화면 이력 대화상자 계약 정합 |
| `f9c997c99` | feat(cms): #99 Stage 4 DBML 정합 — 리뷰 이력 감사 컬럼 대응 |

- 브랜치: `local/task99` — **미push·미merge**.

## 7. 계획 대비 조정한 사항 (3건)

| # | 항목 | 조정 | 사유 |
| --- | --- | --- | --- |
| 1 | `CmsContentGraphQlContractTest` | 승인 목록 밖이지만 함께 갱신 | 테스트가 `cms.contentreview.graphqls` 를 조립하지 않아 `CmsContentReview` 타입 미정의로 스키마 빌드가 실패했다(1차 실행에서 7건 전부 실패). 공개 계약의 검증 코드이며 직접 귀결이다. **Stage 3 보고서 §4.1** |
| 2 | `CmsContentReviewMutationGqlController` | 삭제(계획은 "자체 구현으로 교체") | SDL 에서 Mutation 타입과 루트를 모두 제거해 남길 매핑이 없다. 리비전 선례와 동일 |
| 3 | `CmsContentReviewGenTest` | 승인 목록 밖이지만 함께 갱신 | DBML 변경의 직접 귀결. `dbml-sync diff` 가 `[ADD] update_user`/`[ADD] update_time` 2건을 검출했다. **Stage 4 보고서 §4.1** |

추가로 **Stage 4 계획의 오류 가설을 정정**했다. Stage 4 계획은 "`9d1961808` 이 `item_status` 갭을 해소했다"고 적었으나 틀렸다. `@NotNull` 은 Bean Validation 런타임 검증이고 DDL 의 `nullable` 를 바꾸지 않는다. 실제 코드 주석과 GLOSSARY 를 사실대로 고쳤다. (§4.2, GLOSSARY §14-10)

## 8. 미해결 사항 (8건)

1. **역할 기반 권한 미도입.** 리뷰 승인/반려에 now-am 리소스가 없어 `GqlSchemaMappingAspect` 가 만든 `GQL:CmsContentMutation.approveReview` 등 경로가 통과된다. → #107
2. **CMS 화면의 리뷰 이력 탭이 콘텐츠별로 필터되지 않는다.** 탭은 범용 `listCmsContentReview`(`list(searchParam)`)를 호출하는데 `cntOid` 변수를 담지 않는다. → #107
3. **CMS 13개 테이블 중 2개의 기존 DBML↔GenTest 드리프트.** `now_cms_taxon`(타입·길이), `now_cms_board`(타입). #85·#87 유래의 기존 문제이며 범위 밖이다.
4. **`CmsContentEventListener`·`CmsContentRevisionEventListener`·`CmsContentReviewEventListener` 가 Spring 빈 미등록.** 이벤트 이력이 기록되지 않는다. 별도 승인 대상.
5. **`item_status` DDL nullable 갭.** `now-cm` 공통 `AbstractEntity` 수정이 필요해 범위 밖이다.
6. **관리자 화면 브라우저 E2E 미수행.** 쿼리 등록과 응답 형태 대조까지만 확인했다. → #107
7. **GraphQL 실제 요청 실행 E2E 미수행.** SDL 파싱·컨트롤러 매핑·스키마 검증까지만 확인했다. → #108
8. **`now_cms_content_review` 운영 DDL 반영 미확인.** DBML v1.5 반영 절차가 별도로 필요하다.

## 9. 산출물

| 종류 | 경로 |
| --- | --- |
| 수행계획서 | `aiworks/plans/2026_11/task_m100_99.md` v1 |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_99_impl.md` v1 |
| 단계 보고 | `aiworks/working/2026_11/task_m100_99_stage1.md` ~ `stage5.md` |
| 최종 보고 | `aiworks/report/2026_11/task_m100_99_report.md` (본 문서) |
| 도메인 SSOT | `now-cms/GLOSSARY.md` §5.2 · §5.5 · §5.5.1 · §9.2 · §13.2 · §14 · §15 |
| 데이터 모델 | `docs/db/dbml/cms.dbml` v1.5 |

## 10. 다음 작업 인수인계

- **#101(예약 발행·발행 이벤트 워커)** — `APPROVE` 가 `publishRevision` 을 재사용하고 `REVIEW` 도달 경로가 생겼으므로 **발행 전환의 end-to-end 시나리오를 이제 검증할 수 있다.** `publishRevision` 이 `canPublish`(=`REVIEW` 전용) 검사를 이미 갖고 있어 확정된 규칙과 일치한다.
- **#107(GraphQL·WebUI 화면)** — 리뷰 버튼·이력 탭·권한 배제. `cm.cms.js` 의 `actions()` 이 이미 `submitReview`/`approveReview`/`rejectReview` 를 상태에 따라 노출하고 `spec` 매핑에 `rejectReview` 의 `feedback!` 가 들어 있다.
- **#108(통합 실행 서버·운영 검증)** — 실제 GraphQL 요청 실행과 브라우저 E2E.
- **#102~#106** — `cmsSchema_shouldDeclareContentDomainOperations` 의 잔존 실패 1건이 그쪽 operation 들에서 해소된다.

## 11. 통합 계획 (승인 대기)

| 순서 | 작업 |
| --- | --- |
| 1 | `git checkout local/devel` → `git merge local/task99 --no-ff` |
| 2 | 통합 브랜치에서 now-cms 5모듈 회귀 재실행 |
| 3 | `git checkout devel` → `git merge local/devel --no-ff` |
| 4 | `git push origin devel` |
| 5 | Issue #99 코멘트(구현·검증·잔여 한계·통합 상태) → `gh issue close 99 --reason completed` |

`local/task99` 와 `local/devel` 은 로컬 전용이다. `devel` 만 push 한다.

## 12. 통합 결과 (2026-11-07, 최종 승인 후 수행)

### 12.1 승인 근거

작업지시자 메시지 **`승인`** (2026-11-07) 로 최종 결과보고서 승인과 merge·push·Issue #99 종료가 함께 승인되었다.

### 12.2 수행 내역

| 순서 | 작업 | 결과 |
| --- | --- | --- |
| 1 | `git checkout local/devel` → `git merge local/task99 --no-ff` | 머지 커밋 `21679d46e` |
| 2 | 통합 브랜치에서 now-cms 5모듈 회귀 재실행 | **113건 통과 / 실패 0** |
| 3 | 관리자 서버 계약 + 스키마 테스트 재실행 | 계약 **11건 통과**. 스키마 **3건 통과 · 1건 실패**(잔존, #101~#106 operation 부재). `dist/` 재생성 8개 → HEAD 복원 |
| 4 | `node scripts/export-cms-queries.cjs` | exit 0, **81건** |
| 5 | `git checkout devel` → `git merge local/devel --no-ff` | 머지 커밋 `e828c6def` |
| 6 | `git push origin devel` | `9d1961808..e828c6def` 반영 성공 |
| 7 | Issue #99 코멘트 → `gh issue close 99 --reason completed` | `state=CLOSED`, `stateReason=COMPLETED` |

### 12.3 통합 후 브랜치 상태

| 브랜치 | 위치 | 상태 |
| --- | --- | --- |
| `devel` / `origin/devel` | `e828c6def` | **동기화 완료** |
| `local/devel` | `21679d46e` | 로컬 전용. `devel` 로 반영됨 |
| `local/task99` | `3abde4b7b` + 통합 기록 커밋 | 로컬 전용. 작업 추적용 |
| `local/task98` / `local/task94` | `93ff737a3` / `8d1388804` | 로컬 전용. `local/task99` 에 의해 대체됨 |

`local/task*` 과 `local/devel` 은 원격 push 하지 않는다. `devel` 만 push 했다.

### 12.4 통합 커밋 구성 (10건)

| 커밋 | 내용 |
| --- | --- |
| `9d1961808` | (기준) `AbstractEntity` itemStatus `@NotNull` · CMS 트리 쿼리 루트 정정 · 생성 템플릿 변수화 |
| `cc56d71c2` | 수행계획서 + 구현계획서 |
| `1dd4c845c` | Stage 1 리뷰 액션 규칙 계층 |
| `99eaa03f3` | Stage 1 완료 기록 |
| `4863e6b7f` | Stage 2 서비스 리뷰 operation · 이력 insert-only |
| `da16dd2b7` | Stage 2 완료 기록 |
| `5be0b1da0` | Stage 3 공개 계약 (GraphQL · UI 쿼리) |
| `c659e9806` | Stage 3 완료 기록 |
| `cdebf202d` | Stage 3 R7 처리 — CMS 화면 이력 대화상자 계약 정합 |
| `f9c997c99` | Stage 4 DBML 정합 (v1.5) |
| `3abde4b7b` | Stage 5 통합·회귀·문서 현행화 + 최종 결과보고서 |
| `21679d46e` | Merge local/task99 |
| `e828c6def` | Merge local/devel |
