# CMS 콘텐츠 워크플로우·리뷰 이력 구현 구현계획서

## 1. 작업 식별과 승인 경계

- 이슈: [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task99` (기준 HEAD `9d1961808`)
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_99.md` v1 (2026-11-07, 미커밋)
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`
- Task Tiering: **Full Task (HIGH)** — 5단계. 매 단계 완료 시 승인 요청 후 다음 단계 진입.

### 1.1 승인 이력

| 시각(확인 기준) | 승인 내용 | 대상 | 범위 |
| --- | --- | --- | --- |
| 2026-11-07 | 작업지시자 `승인` (사용자 대화 메시지) | `aiworks/plans/2026_11/task_m100_99.md` v1 | 수행계획 승인 + **구현계획서 작성 허가**. 수행계획 §3.4 미확정 5건은 **기본안 적용**(§1.2). **소스 수정·커밋 승인은 포함되지 않음** |

- 위 승인은 **수행계획 승인**이다. **구현계획 승인, 소스 수정 승인, Stage별 승인, 최종 승인, merge·push·Issue 종료 승인은 각각 별개**로 받는다.
- `source_change` 승인 항목은 **아직 PENDING**이다. Stage 1 착수는 본 구현계획서 승인과 함께 "Stage 1 소스 수정·커밋 허용" 범위가 명시된 경우에만 시작한다.

### 1.2 수행계획 §3.4 미확정 사항의 확정 (기본안 적용)

| # | 항목 | 기본안 | 이번 확정 |
| --- | --- | --- | --- |
| (가) | D10 `now_cms_content_review` DBML 정합 | DBML 에 `update_user` / `update_time` 추가 | **DBML 에 2줄 추가한다.** 엔티티는 `AbstractEntity` 상속을 유지하고 **코드 변경이 없다.** 다른 12개 CMS 테이블과 형태를 맞춘다. §2.1 참조 |
| (나) | D8 리뷰 operation SDL 루트 배치 | `cmsContent` Mutation | **`cmsContent` Mutation 에 3개를 둔다.** `CmsContentReviewMutation` 타입과 `extend type Mutation { cmsContentReview }` 를 **통째로 제거**한다. §2.6 참조 |
| (다) | D11 역할 기반 권한 범위 | #107 로 미룬다 | **#99 는 로그인 사용자 식별 + 소유권 검증 + 자기 승인 금지까지** 구현한다. 역할 기반 권한과 `now-am` 연동은 #107 |
| (라) | `APPROVE` 시 `draftRevOid` null 사전 검사 | 명시적 사전 검사 추가 | **명시적 사전 검사를 추가한다.** `draft_rev_oid` 가 없으면 `DATA_VALIDATE_ERROR` 로 거부한다. §2.4 참조 |
| (마) | `REJECT` 상태 갱신 경로 | `repository.edit(...)` 재사용 | **`repository.edit(...)` 를 재사용한다.** 전용 persistence 메서드를 추가하지 않는다. §2.3 참조 |

## 2. 구현 원칙과 목표 계약

### 2.1 데이터 모델 대응 (DBML ↔ 코드)

1. **DBML 변경은 `now_cms_content_review` 1개 테이블의 2줄뿐이다.** `docs/db/dbml/cms.dbml` v1.4 의 `now_cms_content_review` 에 `update_user` / `update_time` 을 추가한다. 그 외 스키마는 **변경하지 않는다.**
   - 근거: `CmsContentReviewEntity extends AbstractEntity` → `AbstractEditEntity` 로부터 `update_user` / `update_time` 이 매핑되고 `prePersist` 가 `updateTime` 을 채운다. 운영 `ddl-auto: create` 환경이라 런타임 문제는 없지만 **DBML ↔ 엔티티 대응이 어긋난 상태**이며 Issue #99 의 공통 완료 조건에 어긋난다.
   - `now_cms_content_review` 의 나머지 컬럼(`oid` `comp_oid` `cnt_oid` `review_type` `reviewer_oid` `feedback` `from_status` `to_status` `item_status` `delete_user` `delete_time` `insert_user` `insert_time`)과 Index `(comp_oid, cnt_oid, insert_time)`, FK `cnt_oid → now_cms_cnt.oid` · `comp_oid → now_corp_company.oid` 는 **그대로 둔다.**
2. **GenTest 를 재실행하지 않고 소스를 재생성하지 않는다**(`source-generation-workflow.md` §5·§7).
3. **검증 fun 트**: `AbstractJPAAdapter.resolvePath()` 는 `root.get(column)` 으로 **Entity 속성**을 찾는다. 리뷰 이력의 `review_type` `from_status` `to_status` 는 Entity 속성이 있으므로 **검색 필터로 쓸 수 있다.** UI `itemsInfo` 에서 이 3개 항목의 `filter` 를 유지한다.
4. **저장 계약**: `now_cms_content_review` 는 **insert 만 한다.** `update_user` / `update_time` 컬럼이 존재하더라도 값을 갱신하지 않는다(`@DynamicUpdate` + 불변 행). `item_status` 는 `ENABLED` 로 고정한다.

### 2.2 리뷰 액션 규칙 계약 (D1 · D5 · D6)

1. `CmsConst.ReviewType` 에 **액션별 규칙 맵**을 추가한다. 기존 `CmsConst.ContentStatus.ALLOWED_TRANSITIONS` 와 **별개의 엄격한 맵**이다.

   | `review_type` | 필요한 이전 상태 | 결과 상태 | `draft_rev_oid` | `live_rev_oid` |
   | --- | --- | --- | --- | --- |
   | `SUBMIT` | `DRAFT` | `REVIEW` | 유지 | 유지 |
   | `APPROVE` | `REVIEW` | `PUBLISHED` | 유지 | `draft_rev_oid` 로 전환 |
   | `REJECT` | `REVIEW` | `DRAFT` | 유지 | 유지 |

   - `PUBLISHED → DRAFT` 전이는 "새 작업 시작" 이므로 `REJECT` 로 쓸 수 없다. `REJECT` 는 반드시 `REVIEW` 에서만 수행한다.
   - 일반 전이 맵에는 `REVIEW → ARCHIVED` 가 있지만 **리뷰로는 불가능**하다. 두 맵을 분리하는 것이 이 맵의 존재 이유다.
2. `CmsContentGuard` 에 **리뷰 규칙 검증 3종**을 추가한다. 기존 가드와 동일하게 **상태 기계 규칙만 판단하고 JPA 를 참조하지 않는다.**

   | 메서드 | 판단 | 실패 시 |
   | --- | --- | --- |
   | `assertReviewActionAllowed(reviewType, currentStatus)` | 액션의 필요 이전 상태와 현재 상태 일치 | `CmException(INVALID_STATUS, {"cntStatus"})` |
   | `assertNotSelfReview(content, reviewerOid)` | `APPROVE` / `REJECT` 에서 리뷰어 == `owner_user_oid` 이면 거부 | `CmException(ACCESS_DENIED, {"reviewerOid"})` |
   | `assertFeedbackRequired(reviewType, feedback)` | `REJECT` 는 `feedback` 이 공백이면 거부 | `CmException(DATA_VALIDATE_ERROR, {"feedback"})` |

3. **자기 승인 금지의 범위**: `SUBMIT` 은 작성자 본인이 수행하므로 허용한다. `APPROVE` / `REJECT` 만 금지한다.
4. `CmsConst.WebhookEventType.CONTENT_SUBMITTED` / `CONTENT_APPROVED` / `CONTENT_REJECTED` 상수는 **재사용만 하고** 웹훅 전달은 하지 않는다(§2.8 D13).

### 2.3 상태·포인터 전이 계약 (D4 · §1.2-(마))

1. `CmsContentService` 에 3개 메서드를 추가한다.

   ```java
   CmsContent.DTO submitReview(String compOid, String oid, String reviewerOid);
   CmsContent.DTO approveReview(String compOid, String oid, String reviewerOid, String feedback);
   CmsContent.DTO rejectReview(String compOid, String oid, String reviewerOid, String feedback);
   List<CmsContentReview.DTO> listReviews(String compOid, String cntOid);
   ```

   - `reviewerOid` 는 **서버 소유 값**이므로 컨트롤러가 로그인 사용자 OID 를 넘긴다. 서비스가 로그인 컨텍스트를 읽지 않는다.
   - `listReviews` 는 **소유권 검증 후** 이력을 반환한다(§2.7-2).
2. `DefaultCmsContentService` 의 리뷰 처리 순서 (하나의 서비스 트랜잭션)

   | 순서 | 처리 | 실패 시 |
   | --- | --- | --- |
   | 1 | 콘텐츠 행 **비관적 잠금** 조회 (`repository.getForUpdate(oid)`) | `DATA_NOT_FOUND` |
   | 2 | 소유권 검증 (`assertOwned`) | `ACCESS_DENIED` |
   | 3 | 액션의 **필요 이전 상태** 검증 (`assertReviewActionAllowed`) — **잠금 획득 이후** | `INVALID_STATUS` |
   | 4 | 자기 승인 검사 (`assertNotSelfReview`) | `ACCESS_DENIED` |
   | 5 | `REJECT` 피드백 필수 검사 (`assertFeedbackRequired`) | `DATA_VALIDATE_ERROR` |
   | 6 | `APPROVE` 만 `draft_rev_oid` 존재 사전 검사 | `DATA_VALIDATE_ERROR` |
   | 7 | 상태 전환 (아래 표) | - |
   | 8 | **리뷰 이력 1건 insert** (같은 트랜잭션) | 롤백 |
   | 9 | 이벤트 발행 (`CmsContent.Event` · `CmsContentReview.Event`) | 커밋 후 발행 |

3. 상태 전환 구현

   | 액션 | 구현 | 포인터 |
   | --- | --- | --- |
   | `SUBMIT` | `repository.edit(before.toBuilder().cntStatus(REVIEW).updateUser(reviewerOid).build())` | `draft_rev_oid` · `live_rev_oid` 불변 |
   | `REJECT` | `repository.edit(before.toBuilder().cntStatus(DRAFT).updateUser(reviewerOid).build())` | `draft_rev_oid` · `live_rev_oid` 불변 |
   | `APPROVE` | **`publishRevision(compOid, oid, before.getDraftRevOid())` 재사용** | `live_rev_oid` ← `draft_rev_oid`, `cnt_status = PUBLISHED` |

   - `publishRevision` 은 `canPublish(current)`(= `isAllowedTransition(current, PUBLISHED)`) 로 **이미 `REVIEW` 에서만 true** 다. 3번 단계의 엄격한 맵 검사와 이중으로 맞물린다.
   - `publishRevision` 은 내부에서 `repository.getForUpdate` 를 다시 호출한다. 같은 트랜잭션·같은 행이므로 재entrant 하다. `CmsContent.Event.EDIT` 은 `publishRevision` 이 **한 번만** 발행한다(리뷰 경로에서 추가 발행하지 않는다).
   - `publishRevision` 은 호출자의 트랜잭션에 참여하므로 **상태 전환과 이력 insert 가 같은 트랜잭션**에 있다.
4. **이력 insert 경로**: `DefaultCmsContentService` 가 `CmsContentReviewRepository.add(...)` 를 직접 호출한다. 리비전 precedent(`DefaultCmsContentService.save()` → `revisionRepository.add(...)`)와 동일하다. OID 발급과 `CmsContentReview.Event.ADD` 발행도 콘텐츠 서비스가 담당한다.
5. **포인터 소유권** (기존 #94 규칙 유지)

   | 값 | 변경 주체 | 규칙 |
   | --- | --- | --- |
   | `draft_rev_oid` | 콘텐츠 저장 경로만 | 리뷰 경로는 **변경하지 않는다** |
   | `live_rev_oid` | `APPROVE`(= 발행 전환) 만 | `SUBMIT` · `REJECT` 는 변경하지 않는다 |
   | `cnt_status` | 서버 결정 | `SUBMIT` → `REVIEW`, `REJECT` → `DRAFT`, `APPROVE` → `PUBLISHED` |
   | `owner_user_oid` | 서버 결정 | 리뷰는 **변경하지 않는다** (작성자 보존) |

### 2.4 서버 소유 값 경계 (D3)

1. 리뷰 operation 은 **전용 입력 타입 `CmsContentReviewRequest` 를 새로 정의**한다. **스칼라 인자 형태가 아니다.** (2026-11-07 탐색 보고서로 정정)

   ```graphql
   input CmsContentReviewRequest {
       cntOid: String!
       feedback: String
   }

   type CmsContentMutation {
       add(input: CmsContentInput): CmsContent
       edit(input: CmsContentInput): CmsContent
       remove(oid: String!): CmsContent
       submitReview(request: CmsContentReviewRequest!): CmsContent
       approveReview(request: CmsContentReviewRequest!): CmsContent
       rejectReview(request: CmsContentReviewRequest!): CmsContent
   }
   ```

   - **정정 근거 ① — 현행 UI 계약**: `now-cm-webui` 의 `base/ui/cm/cm.cms.js:258-259` 가 `variables = {request: Object.assign({cntOid: row.oid}, values)}` 로 변수를 만든다. 즉 **단일 `request` 객체**에 `cntOid` 와 `feedback` 을 담는 형태가 이미 계약이다.
   - **정정 근거 ② — `feedback` 필수 규칙**: `cm.cms.js:270` 이 `rejectReview` 의 spec 을 `'feedback!'` (필수), `submitReview`/`approveReview` 를 `'feedback'` (선택) 로 구분한다.
   - **정정 근거 ③ — 과거 구현의 동일 계약**: 폐기된 구현의 dist 잔재 `now-cm-webui/.../dist/js/nowjs.infos.min.js:77,79,80` 이 `mutation submitReviewCmsContent($request: CmsContentReviewRequest!) { cmsContent { item: submitReview(request: $request) { ... } } }` 형태다. **구버전은 참고용이며 구현 근거는 아니지만, 현행 UI가 같은 계약을 요구한다는 증거**로만 인용한다.
   - **왜 `CmsContentReviewInput`(테이블 미러)을 쓰지 않는가**: 그 타입은 `reviewerOid` `fromStatus` `toStatus` 를 필드로 갖는다. `CmsContentReviewRequest` 는 `cntOid` 와 `feedback` **만** 갖기 때문에 **서버 소유 값을 스키마 수준에서 담을 수 없다.** D3 이 계약으로 보장된다.
   - `feedback` 의 필수성은 **서비스 계층 가드**가 최종 판정한다(§2.2). SDL 은 `rejectReview` 도 `feedback: String` 을 쓴다(입력 타입을 나누지 않는다).
2. `reviewerOid` · `fromStatus` · `toStatus` 는 **GraphQL 입력에 존재하지 않는다.** 서버가 계산한다.
3. 컨트롤러는 `CmsContentGraphQlInput.actor(loggedInfoService)` 로 `Actor(company, user)` 를 얻어 서비스에 넘긴다. `Actor` 는 `package-private` record 이므로 `CmsContentGraphQlInput` 에 리뷰 명령 빌더를 추가해 같은 파일 안에서 조립한다.
4. `feedback` 는 컨트롤러가 값을 그대로 넘기고 **필수 판정은 서비스(가드)** 가 한다.
5. `CmsContentReview.DTO` 의 `reviewerOid` `fromStatus` `toStatus` 는 **서버 계산값으로만 채운다.** `Input.toDTO()` 로부터 오는 값은 사용하지 않는다.

### 2.5 동시성·원자성 계약 (D7)

1. **직렬화**: 리뷰 operation 은 콘텐츠 행을 `PESSIMISTIC_WRITE` 로 잠근 **뒤에** 현재 `cnt_status` 를 읽는다. 잠그지 않고 읽으면 동시 `SUBMIT` 2건이 모두 성공해 이력이 2건 생긴다.
   - 잠금 조회는 `CmsContentRepository.getForUpdate(oid)` 를 **재사용**한다. persistence SPI 에 새 메서드를 추가하지 않는다.
2. **원자성**: 상태 전환과 이력 insert 가 같은 `@Transactional` 경계에 있다. 이력 insert 가 실패하면 상태 변경이 함께 롤백되고, 상태 갱신이 실패하면 이력이 남지 않는다.
3. **중복 제출**: 같은 콘텐츠에 동시 `SUBMIT` 2건 → 1건만 성공, 나머지는 `INVALID_STATUS`.
4. **동시 승인/반려**: 같은 콘텐츠에 동시 `APPROVE` / `REJECT` → 1건만 성공, 나머지는 `INVALID_STATUS`.

### 2.6 insert-only 계약 (D8 · §1.2-(나))

1. **리비전 precedent 를 그대로 따른다** (`DefaultCmsContentRevisionService` + `cms.contentrevision.graphqls` + `cms.contentrevision.gql.query.js`).

   | 계층 | 조치 | 근거 |
   | --- | --- | --- |
   | service | `DefaultCmsContentReviewService.add` / `edit` / `remove` → `CmException(UNSUPPORTED_OPERATION)` | 리비전 서비스와 동일 |
   | SDL | `type CmsContentReviewMutation` **과** `extend type Mutation { cmsContentReview: CmsContentReviewMutation }` 를 **제거**한다. `extend type Query { cmsContentReview: CmsContentReviewQuery }` 는 유지 | 리비전 SDL 이 `CmsContentRevisionMutation` 을 갖지 않는 것과 동일. GraphQL 타입은 필드가 1개 이상이어야 하므로 `add` / `edit` / `remove` 만 남기는形态는 불가능하다 |
   | 컨트롤러 | `CmsContentReviewMutationGqlController` 를 **자체 구현**으로 교체해 `add` / `edit` / `remove` 매핑을 제거한다. `AbstractBaseMutationGqlController` 상속을 끊는다 | SDL 에 필드가 없으면 공통 베이스의 `@SchemaMapping` 이 매핑되지 않는다. #98 이 `CmsContentMutationGqlController` 를 자체 구현으로 바꾼 것과 동일 |
   | WebUI JS | `cms.contentreview.gql.query.js` 에서 `addCmsContentReview` / `editCmsContentReview` / `removeCmsContentReview` **등록을 제거**하고 사유를 주석으로 남긴다 | 리비전 JS 가 같은 형태. **제거하지 않으면 `CmsGraphqlSchemaTest.webuiQueries_shouldValidateAgainstCmsSchema` 가 SDL 미정의 필드 오류로 신규 실패한다.** SDL 변경과 **같은 Stage** 에서 처리한다 |

2. **화면 영향 확인 결과**: `now-cm-webui` 의 CMS 화면(`base/ui/cm/cm.cms.js:19`)은 `CmsContentReview` 을 `history` 집합으로 분류해 **읽기 전용**으로 취급한다(조회 쿼리 `list` 만 사용, add/edit/remove 버튼 없음). 따라서 JS mutation 등록 제거는 CMS 화면을 깨뜨리지 않는다. 리비전과 동일하게 `base/pagejs/cms/admin.cms.contentreview.js` 는 남겨 둔다.
3. **유일한 쓰기 경로**: 리뷰 이력은 `DefaultCmsContentService` 의 리뷰 operation 3개가 `CmsContentReviewRepository.add(...)` 로 만드는 **한 경로**뿐이다. 규칙 없는 insert 경로는 없다.

### 2.7 공개 계약 (D9 · D14)

1. **SDL** `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/`
   - `cms.content.graphqls`
     - `input CmsContentReviewRequest` 를 **신규 정의**한다(§2.4-1).
     - `CmsContentMutation` 에 `submitReview` / `approveReview` / `rejectReview` 3개를 추가한다(§2.4-1).
     - `CmsContentQuery` 에 **`reviews(cntOid: String!): [CmsContentReview]`** 를 추가한다. 리비전 조회 `revisions(cntOid: String!): [CmsContentRevision]` 와 **대칭**이다.
   - `cms.contentreview.graphqls` : `type CmsContentReviewMutation` 과 `extend type Mutation { cmsContentReview: CmsContentReviewMutation }` 를 제거한다(§2.6). `extend type Query { cmsContentReview: CmsContentReviewQuery }` 는 유지한다.
2. **리뷰 이력 조회 경로** (2026-11-07 탐색 보고서로 추가 — 이전 계획에서 누락 was)

   | 계층 | 추가 내용 |
   | --- | --- |
   | persistence | `CmsContentReviewRepository.listByContent(String cntOid)` — **SPI 신규 메서드 1건** |
   | persistence-jpa | `CmsContentReviewJPARepository.findByCntOidOrderByInsertTimeAsc(String cntOid)` |
   | persistence-jpa | `CmsContentReviewJPAdapterRepository.listByContent(String cntOid)` — 리비전 어댑터의 `listByContent` 와 동일 구조 |
   | service | `CmsContentReviewService.listByContent(String cntOid)` |
   | service | `CmsContentService.listReviews(String compOid, String cntOid)` — 소유권 검증 후 위임 |
   | graphql-service | `CmsContentGqlService.listReviews(String compOid, String cntOid)` |
   | graphql-controller | `CmsContentQueryGqlController.reviews(@Argument("cntOid") String cntOid)` — `revisions` 매핑과 동일 구조 |

   - **필요성 근거**: `now-cms/GLOSSARY.md` §9.2 "리뷰 이력은 별도 업무 계약이며 #94에서 구현 완료로 취급하지 않는다." + Issue #99 완료 조건 "리뷰 API와 UI/GraphQL 계약이 일치한다." 읽기 경로가 없으면 이력이 **쓰기 전용**이 되어 계약이 성립하지 않는다.
   - **정정**: 이전 계획은 "persistence SPI 신규 메서드 0건"이라 적었으나, 콘텐츠 단위 이력 조회는 `now_cms_cnt_rev` 와 동일하게 전용 메서드를 사용해야 한다. **SPI 신규 메서드는 1건**으로 정정한다.
3. **GqlService** `CmsContentGqlService` + `DefaultCmsContentGqlService` : 3개 mutation operation + `listReviews` 위임. 서비스 계층으로 그대로 위임하며 규칙 판단은 하지 않는다.
4. **컨트롤러** `CmsContentMutationGqlController` : `@SchemaMapping(field = "submitReview")` 등 3개를 추가한다. 기존 `add` / `edit` / `remove` 구현 패턴을 그대로 따른다.
5. **UI JS** `now-cm/now-cm-webui/.../base/info/cms/`
   - `cms.content.gql.query.js` : 리뷰 쿼리 3개와 `reviewsCmsContent` 를 등록한다. `gqlFactory` 표준 패턴을 쓴다.
     - mutation: `gqlFactory.mutation(action, inputType)` 는 인자를 **2개**만 받으므로 `request` 형태를 만들 수 없다. `removeMutation(arg, param)` 와 같은 **수동 쿼리 문자열**로 작성한다(§2.7.5.1).
     - query: `gqlFactory` 에 `list` 외의 형태가 없으므로 `reviews` 도 수동 쿼리 문자열로 작성한다.
   - `cms.contentreview.gql.query.js` : mutation 3개 등록을 제거한다(§2.6).
   - `dist/` 번들은 **재생성하지 않는다.**

   ##### 2.7.5.1 등록할 쿼리 형태

   ```javascript
   const cmsContentReviewProps = `
       oid
       compOid
       cntOid
       reviewType
       reviewerOid
       feedback
       fromStatus
       toStatus
       insertTime
   `;

   innerJS.gql.setQuery('submitReviewCmsContent', {
       "operationName": "submitReviewCmsContent",
       "query": `mutation submitReviewCmsContent($request: CmsContentReviewRequest!) {
           cmsContent {
               item: submitReview(request: $request) { ${cmsContentProps} }
           }
       }`
   });
   // approveReviewCmsContent / rejectReviewCmsContent 동일 구조

   innerJS.gql.setQuery('reviewsCmsContent', {
       "operationName": "reviewsCmsContent",
       "query": `query reviewsCmsContent($cntOid: String!) {
           cmsContent {
               reviews(cntOid: $cntOid) { ${cmsContentReviewProps} }
           }
       }`
   });
   ```

6. **화면(버튼·패널)은 #107 범위**다. `cm.cms.js:270` 의 `spec` 매핑에 `submitReview` / `approveReview` / `rejectReview` 키가 이미 있고, `cm.cms.js:30-31` 이 상태에 따라 버튼을 노출한다. **단, `cm.cms.js:251-253` 의 `reviews`/`revisions` 액션은 쿼리 미등록(`revisionsCmsContent`·`reviewsCmsContent` 모두 base JS 에 없음)과 응답 형태 불일치로 이미 깨져 있다.** 이 화면 배선 수정은 **#107 범위**이며 #99 는 서버 계약과 쿼리 등록까지만 제공한다.

### 2.8 계층 규칙과 이벤트

1. 서비스 계층이 `JpaRepository` 에 직접 의존하지 않는다. 잠금·조회 쿼리는 `persistence-jpa` 내부에 둔다.
2. 도메인 규칙(액션 필요 이전 상태·자기 승인·피드백 필수)은 `service-default` 의 `CmsContentGuard` 에 모은다. `persistence` 는 저장만 담당한다.
3. `now-cms-persistence` SPI 는 **`CmsContentReviewRepository.listByContent(String cntOid)` 1건만** 추가한다(§2.7-2). 그 외에는 `CmsContentRepository.getForUpdate` 와 `CmsContentReviewRepository.add` (← `CmRepository` 기본 제공) 로 충분하다.
4. `now-cm` 공통 모듈(`now-cm-webui` 의 CMS JS 제외)은 **수정하지 않는다.**
5. **이벤트**: `APPROVE` 는 `publishRevision` 이 발행하는 `CmsContent.Event.EDIT` 1건, `SUBMIT` / `REJECT` 는 `CmsContent.Event.EDIT` 1건을 발행한다. 모든 액션은 `CmsContentReview.Event.ADD` 1건을 발행한다. **웹훅 브로드캐스트는 하지 않는다**(GLOSSARY §5.4.9 · §15 질문 27번, 웹훅 전달은 #106).
   - `CmsContentReviewEventListener` 는 **Spring 빈으로 등록되어 있지 않다**(GLOSSARY §14 공백 12 와 같은 계열). 따라서 이번에 발행하는 리뷰 이벤트의 소비자는 아직 없다. **리스너 등록은 별도 승인 대상**이며 #99 범위가 아니다.
6. **권한 경로**: `now-cm-graphql-controller` 의 `GqlSchemaMappingAspect` 가 `@SchemaMapping` 별로 `"GQL:" + typeName + "." + field` 권한 경로를 만든다. 이번에 추가되는 경로는 `GQL:CmsContentMutation.submitReview` · `approveReview` · `rejectReview` 이고, 리뷰 조회는 `GQL:CmsContentQuery.reviews` 다.
   - `now-am` 의 `DefaultAmAccessChecker.check` 는 **리소스가 등록되지 않으면 통과**시킨다. 지금 시드에는 `CMS:MANAGE:ANY` 화면 단위 권한 1건만 있어 리뷰 전용 권한은 사실상 동작하지 않는다. **역할 기반 권한은 D11 에 따라 #107 범위**이며, 이때 위 경로 문자열이 권한 리소스 등록의 기준이 된다.

## 3. 단계별 구현 설계 (5단계)

### Stage 1 — 리뷰 규칙 계층 (`now-cms-cmm` · `service-default` 가드)

| 항목 | 내용 |
| --- | --- |
| 목표 | 리뷰 액션의 엄격한 규칙(필요 이전 상태·자기 승인·피드백 필수)을 상수와 가드에 세운다 |
| 변경 파일 | `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/constant/CmsConst.java` |
| | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsContentGuard.java` |
| | 테스트: `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/util/CmsContentGuardTest.java` |
| 세부 | ① `CmsConst.ReviewType` 에 `ReviewRule` 중첩 타입과 액션별 규칙 맵 추가(§2.2 표) ② `CmsContentGuard` 에 검증 3종 추가(§2.2 표). JPA 참조 금지 유지 ③ `CmsContentGuardTest` 에 신규 테스트: 액션별 필요 이전 상태 일치/불일치, 일반 전이 맵(`REVIEW → ARCHIVED`)이 리뷰로는 거부되는지, 엄격한 맵이 일반 맵과 별개인지, 자기 승인 금지(SUBMIT 허용 / APPROVE·REJECT 거부), `REJECT` 피드백 필수 |
| 검증 | `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test` |
| 산출물 | `aiworks/working/2026_11/task_m100_99_stage1.md` |
| 완료 조건 | 규칙이 테스트로 고정됨. cmm·service-default 모듈 테스트 통과. 기존 가드 동작 변화 없음 |

### Stage 2 — 서비스 리뷰 operation · 이력 insert-only

| 항목 | 내용 |
| --- | --- |
| 목표 | 리뷰 operation 3개를 서비스 계층에 구현하고 리뷰 이력을 insert-only 로 만든다 |
| 변경 파일 | `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsContentService.java` |
| | `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsContentReviewService.java` (`listByContent` 추가 + JavaDoc) |
| | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java` (3 operation + `listReviews` + `CmsContentReviewRepository` 주입) |
| | `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentReviewService.java` (`listByContent` + `add`/`edit`/`remove` 차단) |
| | `now-cms/now-cms-persistence/src/main/java/com/nowone/cms/persistence/CmsContentReviewRepository.java` (`listByContent` 추가 — **SPI 신규 1건**) |
| | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/repository/CmsContentReviewJPARepository.java` (`findByCntOidOrderByInsertTimeAsc` 추가) |
| | `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsContentReviewJPAdapterRepository.java` (`listByContent` 구현) |
| | 테스트: `DefaultCmsContentServiceTest` · 신규 `DefaultCmsContentReviewServiceTest` · `CmsContentTransactionIntegrationTest` |
| 세부 | ① `CmsContentService` 에 3 operation + `listReviews` 선언(§2.3-1) ② `DefaultCmsContentService` 에 3 operation 구현(§2.3-2 처리 순서). `CmsContentReviewRepository` 를 생성자 주입으로 추가하고 **생성자 파라미터 이름은 클래스 이름의 첫 글자만 소문자로 바꾼 형태**를 지킨다(`cmsContentReviewRepository`) ③ `DefaultCmsContentReviewService.add`/`edit`/`remove` → `UNSUPPORTED_OPERATION`, `listByContent` 구현 ④ `CmsContentReviewRepository.listByContent` + JPA 리포지토리 파생 쿼리 + 어댑터 구현 — 리비전 어댑터의 `listByContent` 와 동일 구조 ⑤ 테스트: 액션별 정상 전이, 잘못된 이전 상태 거부, 자기 승인 거부, `REJECT` 피드백 누락 거부, `from_status`/`to_status`/`reviewer_oid` 가 **서버 계산값**인지, 이력 insert 실패 시 상태 롤백, 동시 `SUBMIT`/`APPROVE`/`REJECT` 직렬화, `add`/`edit`/`remove` 차단, `listReviews` 의 소유권 검증과 시간순 반환 |
| 검증 | `./gradlew :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test` |
| 산출물 | `aiworks/working/2026_11/task_m100_99_stage2.md` |
| 완료 조건 | 3 operation + `listReviews` 동작. insert-only 차단. 원자성·직렬화 증명. persistence SPI 신규는 `listByContent` **1건뿐** |

### Stage 3 — 공개 계약 (SDL · GqlService · 컨트롤러 · UI 쿼리)

| 항목 | 내용 |
| --- | --- |
| 목표 | GraphQL 계약에 리뷰 operation 3개를 추가하고 리뷰 이력의 직접 쓰기 경로를 SDL·컨트롤러·JS 에서 제거한다 |
| 변경 파일 | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.content.graphqls` |
| | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.contentreview.graphqls` |
| | `now-cms/now-cms-graphql-service/src/main/java/com/nowone/cms/graphql/service/CmsContentGqlService.java` |
| | `now-cms/now-cms-graphql-service-default/src/main/java/com/nowone/cms/graphql/service/impl/DefaultCmsContentGqlService.java` |
| | `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/CmsContentMutationGqlController.java` |
| | `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/CmsContentQueryGqlController.java` (`reviews` 매핑) |
| | `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/CmsContentGraphQlInput.java` (리뷰 명령 빌더) |
| | `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/CmsContentReviewMutationGqlController.java` (자체 구현으로 교체) |
| | `now-cm/now-cm-webui/.../base/info/cms/cms.content.gql.query.js` (리뷰 쿼리 3개 + `reviewsCmsContent` 등록) |
| | `now-cm/now-cm-webui/.../base/info/cms/cms.contentreview.gql.query.js` (mutation 3개 등록 제거) |
| | 테스트: `now-cms/now-cms-graphql-service-default-controller/src/test/java/com/nowone/cms/graphql/controller/CmsContentGqlControllerTest.java` |
| 세부 | ① SDL(§2.7-1) — `input CmsContentReviewRequest` 신규, `CmsContentMutation` 에 3개, `CmsContentQuery` 에 `reviews` ② GqlService 위임 3개 + `listReviews` ③ 컨트롤러 3 operation — `CmsContentGraphQlInput.actor(...)` 로 회사·사용자를 얻어 서비스에 넘긴다 ④ `CmsContentQueryGqlController.reviews` — `revisions` 매핑과 동일 구조 ⑤ `CmsContentReviewMutationGqlController` 자체 구현 교체 — `AbstractBaseMutationGqlController` 상속을 끊고 `add`/`edit`/`remove` 매핑을 제거한다 ⑥ UI JS 등록·제거(§2.7-5) ⑦ 테스트: SDL ↔ 컨트롤러 계약 일치, `request` 입력에 `reviewerOid`/`fromStatus`/`toStatus` 를 담을 경로가 없음, `rejectReview` 의 `feedback` 필수, `reviews` 조회 |
| 검증 | `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` + `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.cms.graphql.CmsContentGraphQlContractTest" --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` + `node scripts/export-cms-queries.cjs` |
| 부작용 처리 | 관리자 서버 테스트가 `now-cm-webui` 의 `dist/js/nowjs.*.min.js` 8개를 재생성한다 → **실행 후 `git checkout --` 로 HEAD 복원.** `spotlessApply` 도 범위 밖 파일을 자동 재포맷하므로 동일하게 복원 |
| 산출물 | `aiworks/working/2026_11/task_m100_99_stage3.md` |
| 완료 조건 | SDL ↔ 컨트롤러 일치. `webuiQueries_shouldValidateAgainstCmsSchema` 가 **신규 실패 없이** 통과 상태. `CmsContentReviewMutation` 타입과 Mutation 루트 잔존 0건. `CmsContentReviewRequest` 정의 존재. `dist/` 재생성 0건 |

### Stage 4 — DBML 정합 · 영속성 스키마 기준

| 항목 | 내용 |
| --- | --- |
| 목표 | `now_cms_content_review` 의 DBML 과 엔티티 매핑을 일치시키고 기준 테스트로 고정한다 |
| 변경 파일 | `docs/db/dbml/cms.dbml` (`now_cms_content_review` 에 `update_user` / `update_time` 추가) |
| | `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsContentSchemaBaselineTest.java` |
| 세부 | ① DBML 2줄 추가 — `now_cms_cnt_rev` 의 감사 컬럼 주석과 같은 형태(`VARCHAR(50)` / `BIGINT`)로 쓴다 ② `CmsContentSchemaBaselineTest` 에 `now_cms_content_review` 케이스 추가 — H2 스키마의 컬럼 수·널 가능성·`update_user`/`update_time` 존재를 확인하고 DBML 선언과 대조한다 ③ `CmsContentSchemaBaselineTest` 의 기존 주석(「알려진 갭 2: item_status 는 DBML not null <> 공통 AbstractEntity nullable. #94 범위 밖」)은 `9d1961808` 으로 해소됐으므로 **현행화한다** ④ **시드 호환 확인**: `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-cms-data.sql:138` 의 `now_cms_content_review` INSERT 는 **명시적 컬럼 목록**(`oid, comp_oid, cnt_oid, review_type, reviewer_oid, feedback, from_status, to_status, item_status, delete_user, delete_time, insert_user, insert_time`)을 쓰므로 nullable 컬럼 2줄 추가에 영향이 없다. 관리자 서버 기동 시 시드 로딩이 성공하는지 확인한다 |
| 검증 | `./gradlew :now-cms:now-cms-persistence-jpa:test` |
| 산출물 | `aiworks/working/2026_11/task_m100_99_stage4.md` |
| 완료 조건 | DBML ↔ 엔티티 대응 확인. `persistence-jpa` 테스트 통과. **DBML 변경은 2줄 외 없음**. 시드 로딩 실패 0건 |

### Stage 5 — 통합·회귀·문서

| 항목 | 내용 |
| --- | --- |
| 목표 | 전체 회귀를 돌리고 문서를 현행화한다 |
| 변경 파일 | `now-cms/GLOSSARY.md` (§5.5 · §5.2) |
| | `aiworks/report/2026_11/task_m100_99_report.md` (신규) |
| | `aiworks/todos/2026_11/todo_20261107.md` 갱신 |
| 세부 | ① now-cms 전체 테스트 ② 관리자 서버 계약 + 스키마 테스트 — **잔존 실패가 기준선과 동일하고 신규 실패 0건**인지 확인(R6 기준선 재확인) ③ `node scripts/export-cms-queries.cjs` — 등록 쿼리 수 확인 ④ `graphify update .` ⑤ `now-cms/GLOSSARY.md` §5.5 를 구현 결과에 맞게 현행화하고, §5.2 의 `REVIEW` 진입·승인·반려 서술을 실제 동작과 맞춘다 ⑥ 최종 결과보고서 작성 |
| 검증 | §4 전체 검증 표 |
| 산출물 | `aiworks/working/2026_11/task_m100_99_stage5.md` + `aiworks/report/2026_11/task_m100_99_report.md` |
| 완료 조건 | §4 의 검증 표가 모두 PASS 또는 사유가 명시됨. 최종 보고서 작성 완료 |

## 4. 검증 계획

| 명령 | 대상 | 기대 결과 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test` | Stage 1 | 리뷰 규칙 테스트 통과 |
| `./gradlew :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test` | Stage 2 | 3 operation · `listReviews` · 원자성 · 동시성 · insert-only 차단 통과 |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | Stage 3 | GraphQL 계약 통과 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.cms.graphql.CmsContentGraphQlContractTest" --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` | Stage 3·5 | 계약 7건 통과. 스키마는 **기존 실패와 동일**하고 신규 실패 0건 |
| `node scripts/export-cms-queries.cjs` | Stage 3·5 | exit 0, 등록 쿼리 수 확인 |
| `./gradlew :now-cms:now-cms-persistence-jpa:test` | Stage 4 | 리뷰 테이블 스키마 대응 통과 |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | Stage 5 | **기준선 81건 전부 통과 + 신규 통과, 실패 0** |
| `git diff --check` / `git status --short` | 매 단계 | 공백 오류 없음. 부작용 파일 복원 확인 |

### 4.1 회귀 판정 기준

- now-cms 테스트는 **기준선 81건이 전부 통과**해야 한다. 신규 실패가 1건이라도 있으면 회귀다.
- 관리자 서버 `CmsGraphqlSchemaTest` 는 **기준선을 먼저 재확인**한다. `9d1961808` 이 `hrGroup` 참조를 고쳤으므로 `webuiQueries_shouldValidateAgainstCmsSchema` 는 **통과할 가능성이 높고** 잔존 실패는 `cmsSchema_shouldDeclareContentDomainOperations` **1건**으로 줄어들 수 있다.
  - **Stage 3 첫 실행에서 실제 기준선을 고정해 보고서에 기록한다.** 실패 내용이 기준선과 달라져야 하며, **테스트를 축소해 통과시키지 않는다.**
  - `cmsSchema_shouldDeclareContentDomainOperations` 는 #101~#106 operation 부재로 **여전히 실패한다.** #99 완료 후에도 실패가 남는 것이 정상이다.
- `now-cm-webui` `dist/` 번들은 재생성하지 않는다. 재생성된 경우 HEAD 로 복원하고 보고서에 남긴다.

## 5. 위험 관리와 롤백

| 위험 | 대응 |
| --- | --- |
| SDL 에서 `CmsContentReviewMutation` 을 제거하는데 JS 등록을 남겨 스키마 검증 테스트가 신규 실패 | **SDL 제거와 JS 등록 제거를 같은 Stage(Stage 3)에** 처리한다. Stage 완료 조건에 "신규 실패 0건" 을 명시 |
| `CmsContentReviewMutation` 타입을 제거하면 Mutation 루트가 사라져 SDL 이 깨진다 | 리비전 precedent 그대로 `extend type Mutation { cmsContentReview: ... }` **까지** 제거한다. Query 루트는 유지한다. `CmsGraphqlSchemaTest.cmsSchema_shouldDeclareRootEntries` 의 루트 목록에 `cmsContentReview` 는 **포함되어 있지 않다**(`cmsContent` `cmsRoute` `cmsContentPubEvent` `cmsBoard` `cmsContentBoard` `cmsTaxon` `cmsContentTaxon` `cmsContentMediaRef` `cmsPreviewToken` `cmsWebhook` `cmsWebhookEvent`) — 회귀 없음 |
| `publishRevision` 내부 호출이 프록시를 거치지 않아 트랜잭션이 끊긴다 | 리뷰 operation 자신이 `@Transactional` 이고 그 안에서 호출한다. 같은 트랜잭션 경계에 있다. **원자성 테스트로 고정** |
| `APPROVE` 가 `REVIEW` 이외 상태에서 성공 | 3번 단계(엄격한 맵) + `publishRevision` 의 `canPublish` **이중** 검사. 양쪽 다 테스트로 고정 |
| `publishRevision` 이 `CmsContent.Event.EDIT` 를 발행해 이벤트가 중복된다 | 리뷰 경로에서는 `CmsContent.Event` 를 추가로 발행하지 않는다. `APPROVE` 는 `publishRevision` 의 1건, `SUBMIT`/`REJECT` 는 리뷰 경로의 1건 |
| `DefaultCmsContentService` 생성자에 `CmsContentReviewRepository` 가 추가되어 기존 테스트가 깨진다 | Stage 2 에서 `DefaultCmsContentServiceTest` 를 함께 갱신한다. Stage 완료 조건에 "테스트 통과" 를 명시 |
| **정정** — persistence SPI 신규 메서드가 1건(`CmsContentReviewRepository.listByContent`) 늘었다 | 이전 계획의 "SPI 신규 0건" 을 정정한다. 리비전 이력(`listByContent`)과 동일한 패턴이므로 구조적 위험은 없다. Stage 2 완료 조건에 "SPI 신규는 1건뿐" 을 명시 |
| **정정** — GraphQL 입력이 스칼라 인자에서 `request: CmsContentReviewRequest!` 로 바뀐다 | 현행 UI(`cm.cms.js:258-259`)와 폐기 구현의 dist 잔재(`nowjs.infos.min.js:77,79,80`)가 **둘 다** `request` 객체 계약을 요구한다. 현행 UI 계약을 따르지 않으면 화면이 깨진다. `CmsContentReviewRequest` 가 `reviewerOid`/`fromStatus`/`toStatus` 를 담을 수 없어 D3 이 오히려 강화된다 |
| **정정** — 리뷰 이력 조회(`reviews`)가 계획에 빠져 있었다 | GLOSSARY §9.2 "리뷰 이력은 별도 업무 계약이며 #94에서 구현 완료로 취급하지 않는다." 읽기 경로가 없으면 이력이 쓰기 전용이 되어 Issue #99 완료 조건 "리뷰 API와 UI/GraphQL 계약이 일치한다" 를 만족하지 못한다. §2.7-2 에 경로 전체를 추가했다 |
| `now_cms_content_review` 의 `update_user` / `update_time` 추가가 운영 DDL 영향을 준다 | **이번 작업은 DDL 을 만들지 않는다.** 운영 반영은 별도 승인 절차다 |
| `spotlessApply` · 관리자 서버 테스트의 부작용으로 범위 밖 파일 변경 | 실행 후 `git checkout --` 로 HEAD 복원. `git status --short` 로 확인하고 보고서에 기록 |
| 테스트 부작용 | `:now-cm:now-cm-gen:test` 전체 실행·루트 `build`/`test` **금지**. GenTest 재실행 금지 |

### 5.1 롤백 원칙

- 승인된 **단계 커밋 단위**로만 되돌린다. `reset --hard` 로 작업 트리를 버리지 않는다.
- 사용자 원본 파일이나 무관한 변경을 `revert` 하지 않는다. `9d1961808` 커밋은 **건드리지 않는다.**
- DBML 변경이 §2.1 의 2줄뿐이므로 스키마 롤백이 필요하지 않다. 코드 롤백은 단계 커밋 역적용으로 충분하다.
- merge · push · PR · 태그 · Issue 종료는 각각 별도 승인을 받는다.

## 6. 이번 구현 결과 및 승인 요청

- **지금까지**: Issue #99 조회, `local/task99` 브랜치 생성(기준 `9d1961808`), 오늘 할 일 갱신, 수행계획 v1 작성, 수행계획 승인 기록, 현행 소스 정적 조사, 구현계획서 v1 작성, **코드 전수 조사 에이전트 보고서 대조로 3건 정정**(§2.4 입력 계약 · §2.7-2 리뷰 이력 조회 · §2.8 persistence SPI 1건).
- **미실행**: 소스 수정, GenTest, 커밋·push·merge·Issue 종료. 빌드·테스트는 소스 수정 전이라 **미실행**.
- **현재 상태**: `IMPL_PLAN_DRAFTED`. 승인 항목은 수행계획만 `APPROVED`, 나머지는 `PENDING`.

### 6.1 정정 요약 (탐색 보고서 대조 결과)

| # | 항목 | 이전 계획 | 정정 후 | 근거 |
| --- | --- | --- | --- | --- |
| 1 | GraphQL 입력 계약 | 스칼라 인자 `submitReview(oid: String!)` | **`request: CmsContentReviewRequest!`** (신규 입력 타입, `cntOid` + `feedback` 만) | `cm.cms.js:258-259` 가 `{request: {cntOid, ...values}}` 를 만든다. `cm.cms.js:270` 이 `rejectReview` 에 `feedback!`. 폐기 구현 dist 잔재 `nowjs.infos.min.js:77,79,80` 도 동일 |
| 2 | 리뷰 이력 조회 | **누락** | **`CmsContentQuery.reviews(cntOid: String!): [CmsContentReview]`** + 서비스·SPI·어댑터 경로 | GLOSSARY §9.2 "리뷰 이력은 별도 업무 계약이며 #94에서 구현 완료로 취급하지 않는다" + Issue #99 완료 조건 |
| 3 | persistence SPI | 신규 0건 | **신규 1건** (`CmsContentReviewRepository.listByContent`) | 콘텐츠 단위 이력 조회는 `now_cms_cnt_rev` 와 동일하게 전용 메서드를 쓴다 |

### 요청할 승인

1. **구현계획서 v1 승인** — §2 목표 계약(리뷰 규칙 · 상태·포인터 전이 · 서버 소유 값 · 동시성·원자성 · insert-only · 공개 계약), §3 의 5단계 구성, §4 검증 계획, §5 위험 대응을 승인해 주십시오.
2. **Stage 1 소스 수정·커밋 허용 범위 명시** — Stage 1 은 아래 3개 파일만 포함합니다. 이 범위 안의 소스 수정과 커밋을 허용해 주십시오.
   - `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/constant/CmsConst.java`
   - `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/util/CmsContentGuard.java`
   - `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/util/CmsContentGuardTest.java`
3. **§1.2 미확정 5건 확정 확인** — (가) DBML 에 `update_user`/`update_time` 추가 / (나) 리뷰 operation 은 `cmsContent` Mutation, `CmsContentReviewMutation` 타입·Mutation 루트 제거 / (다) 역할 기반 권한은 #107 / (라) `draft_rev_oid` null 사전 검사 추가 / (마) `REJECT` 는 `repository.edit` 재사용. 다른 지시가 있으면 반영합니다.
4. **§6.1 정정 3건 확인** — GraphQL 입력 계약(`request` 객체), 리뷰 이력 조회(`reviews`) 추가, persistence SPI 1건 추가. 이 정정으로 Stage 2·3 의 변경 파일 수가 늘어난다.
5. **R6 기준선 재확인 허용** — Stage 3 첫 검증에서 `:now-mvc-server:now-admin-mvc-server:test` 를 실행해 잔존 실패 기준선을 고정하려고 합니다. 이 실행은 `now-cm-webui` `dist/js/nowjs.*.min.js` 8개를 재생성하므로 **실행 직후 `git checkout --` 로 복원**하고 복원 사실을 보고서에 남깁니다. **Stage 3 착수와 함께 허용해 주십시오.**
