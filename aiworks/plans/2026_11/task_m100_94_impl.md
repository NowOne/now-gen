# CMS 콘텐츠 메타·리비전·draft/live 포인터 구현 구현계획서

## 1. 작업 식별과 승인 경계

- 이슈: [#94](https://github.com/NowOne/now-msa/issues/94) `[CMS] 콘텐츠 메타·리비전·작업중/서비스중 포인터 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task94` (기준 `local/devel@8037d45dd`)
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_94.md` v1 (2026-11-06)
- 시스템 날짜: `2026-11-06` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261106`

### 1.1 승인 이력

| 시각(확인 기준) | 승인 내용 | 대상 | 범위 |
| --- | --- | --- | --- |
| 2026-11-06 | 작업지시자 `승인` (사용자 대화 메시지) | `aiworks/plans/2026_11/task_m100_94.md` v1 | 수행계획 승인 + 구현계획서 작성 허가. **소스 수정·커밋 승인은 포함되지 않음** |

- 위 승인은 수행계획 승인이다. **구현계획 승인, 소스 수정 승인, Stage별 승인, 최종 승인, merge·push·Issue 종료 승인은 각각 별개**로 받는다.
- 수행계획 §5.3의 UI·공통 모듈 범위 선택지(선택 A/B)는 사용자가 별도 지정을 하지 않았으므로, **계획서가 명시한 기본안인 선택 A**(`now-cm-webui` JS 최소 호환 수정 + `dist/` 번들 미재생성)를 적용한다. Stage 4 착수 전에 이 기본안이 맞지 않으면 그 자리에서 범위를 되묻는다.
- `source_change` 승인 항목은 **아직 PENDING**이다. Stage 1 착수는 본 구현계획서 승인과 함께 "Stage 1 소스 수정·커밋 허용" 범위가 명시된 경우에만 시작한다.

### 1.2 이번 실행에서 새로 확인한 사실 (계획 승인 이후 조사)

1. **기준선 실패**: `:now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` 실행 결과 **4건 중 2건 실패** (기존 실패, #94와 무관).
   - `webuiQueries_shouldValidateAgainstCmsSchema` FAILED — 원인은 `changeUseYnCmsBoard`, `changeParentOrderCmsTaxon`, `changeUseYnCmsTaxon` 3개 UI 쿼리가 `hrGroup` Mutation 필드를 참조하는데 조립된 스키마에 `hrGroup` 루트가 없음. **Board/Taxon/HR 도메인 영역이며 #94 범위 밖**이다.
   - `cmsSchema_shouldDeclareContentDomainOperations` FAILED — 첫 누락이 `addWithRevision`(#74 계열). #94가 `addWithRevision`/`editWithRevision`을 SDL에 선언하면 이 단언의 #94 항목은 충족되지만 #75~#82 operation이 여전히 없어 **테스트 전체는 계속 실패**한다. 이 테스트를 축소해 통과시키지 않는다.
   - 통과: `cmsSchema_shouldAssembleFromPerEntityFiles`, `cmsSchema_shouldDeclareRootEntries`.
   - → Stage 5에서 **"기존 실패 2건과 동일한 실패만 남고 신규 실패가 없다"** 를 회귀 판정 기준으로 삼는다.
2. `DefaultAmAccessChecker.check`는 **미등록 리소스 URL이면 통과**한다(`now-am/now-am-inter-default/.../DefaultAmAccessChecker.java` L48-51). 따라서 신규 GraphQL operation 경로(`GQL:CmsContentMutation.addWithRevision`)에 대한 **AM 권한 시드 변경이 필요 없다**.
3. `now-cm-webui` 그리드 쓰기 쿼리 이름은 `cm.ui.common.js` L897의 `'add' + entityName` 규칙으로 결정된다. 즉 `addCmsContent` 등록을 제거하면 관리자 CMS 콘텐츠 화면의 저장 기능이 동작하지 않게 된다. → §2.6에서 처리 방침을 확정한다.
4. 저장소에는 `@DataJpaTest`/`@SpringBootTest` 기반 JPA 통합 테스트 선례가 없고, 공용 테스트 헬퍼도 없다. H2를 쓰는 유일한 선례는 `now-admin-mvc-server`의 `CmsMenuAccessTest`(Hibernate `Configuration` + `buildSessionFactory()` + `jdbc:h2:mem:` + `hbm2ddl.auto=create-drop`)이다.
5. `AbstractJPAAdapter.add(D)`는 **OID를 생성하지 않는다**(`now-cm-data-jpa` L580-588). OID 발급은 서비스의 `newOid()` 책임이며, CMS 어댑터의 `edit(D)`는 `getEntity` + `updateToEntity` 부분 수정 패턴을 이미 사용한다.
6. `CmsContentEventListener` / `CmsContentRevisionEventListener`는 **어디에도 빈으로 등록되어 있지 않다**(`CmsBeanConfig`에는 주석 처리된 `CmsRouteEventListener`만 존재).
7. **검증 명령이 추적 파일을 변경한다.** `now-cm/now-cm-webui/build.gradle` L260 `processResources.dependsOn minifyJS` 때문에, 기준선 테스트 실행으로 `dist/js/nowjs.*.min.js` 8개 파일이 재생성되어 working tree에 diff가 발생했다(185 insertions / 231 deletions). 작업 시작 시점에는 clean이었다. **작업이 아니라 빌드 부작용이므로 HEAD 상태로 복원했고**, 이후 모든 검증에 §5.4의 복원 절차를 적용한다.

## 2. 구현 원칙과 목표 계약

### 2.1 데이터 모델 대응 (DBML ↔ 엔티티)

1. **DBML은 변경하지 않는다.** `docs/db/dbml/cms.dbml` v1.4가 목표 스키마이며, `source-generation-workflow.md` §5에 따라 기존 엔티티의 기능 개발은 직접 수정으로 처리한다. **GenTest를 재실행하지 않고, 소스를 재생성하지 않는다.**
2. `CmsContentEntity`에 DBML의 복합 인덱스 4종을 `@Table(indexes = ...)`로 반영한다.
   - `idx_now_cms_cnt_comp_type_status_update_time` (comp_oid, cnt_type, cnt_status, update_time)
   - `idx_now_cms_cnt_comp_status_update_time` (comp_oid, cnt_status, update_time)
   - `idx_now_cms_cnt_comp_owner_update_time` (comp_oid, owner_user_oid, update_time)
   - `idx_now_cms_cnt_comp_title` (comp_oid, cnt_title)
3. `CmsContentRevisionEntity`에 DBML의 제약·인덱스를 반영한다.
   - `@UniqueConstraint(name = "uq_now_cms_cnt_rev_cnt_oid_version_no", columnNames = {"cnt_oid", "version_no"})`
   - `idx_now_cms_cnt_rev_comp_cnt_insert_time` (comp_oid, cnt_oid, insert_time)
   - `body_format` 기본값 `HTML` (DBML `default: 'HTML'`)은 **서비스 계층**에서 채운다(엔티티 `@Column` default 는 DDL 생성 용도이며, 지금은 JPA 스키마 생성으로 DDL을 만들지 않으므로 서비스 기본값이 실제 DB에 반영되는 경로다).
4. 물리 FK는 만들지 않는다. DBML도 `now_cms_cnt_rev.cnt_oid`에 FK를 정의하지 않고 주석으로만 참조를 기술한다. 리비전→콘텐츠 소속 정합성은 **서비스 계층 업무 검증**으로 막고, 그 사실을 단계 보고서와 대응표에 남긴다.
5. `now_cms_cnt.cnt_status` 기본값 `DRAFT`, `now_cms_cnt_rev.body_format` 기본값 `HTML`는 서버가 결정한다.

### 2.2 저장 계약 (메타 + 리비전 원자 저장)

1. 콘텐츠 저장 단위는 **"콘텐츠 메타 1건 + 새 리비전 1건"** 이다. 리비전 없는 콘텐츠 저장은 존재하지 않는다.
2. `now-cms-cmm`의 `CmsContentDraft`(2026-11-03 #94 Stage 1 산출물, 리버트에서 살아남음)를 **그대로 재사용한다.** 새로 만들지 않는다.
   - `toDTO(compOid, userOid)`가 회사·소유자·감사값·포인터·버전번호를 복사하지 않고, `expectedDraftRevOid`만 보존한다.
   - `CmsContentDraftTest`(4개)가 이미 이 계약을 검증한다. Stage 1에서 이 테스트를 **그대로 통과**시켜 회귀 근거로 사용한다.
3. 서비스 명령(`CmsContentDraft.DTO`)을 받아 아래를 **하나의 서비스 트랜잭션** 안에서 처리한다.

| 순서 | 처리 | 실패 시 |
| --- | --- | --- |
| 1 | 명령·회사·사용자 값 검증 | `DATA_VALIDATE_ERROR` |
| 2 | 콘텐츠 OID 유무로 최초 저장/수정 분기 | - |
| 3 | 수정: 콘텐츠 행 **비관적 잠금** 조회 후 소유권·상태 검증 | `DATA_NOT_FOUND` / `ACCESS_DENIED` / `INVALID_STATUS` |
| 4 | 버전 번호 할당 (`max(version_no) + 1`, 잠금 안에서) | - |
| 5 | 리비전 insert (OID·버전·감사값은 서버 결정) | UNIQUE 위반 시 롤백 |
| 6 | `draft_rev_oid` 이동 + 메타 갱신 (같은 트랜잭션) | 롤백 |
| 7 | 이벤트 발행 (`CmsContent.Event`, `CmsContentRevision.Event`) | 커밋 후 발행 |

4. **원자성**: 5~6이 같은 트랜잭션이므로 리비전 insert 실패 시 포인터·메타가 이전 상태로 롤백된다. **저장에 실패하면 버전 번호도 소비되지 않는다**(할당이 롤백되므로 다음 저장이 같은 번호를 다시 얻는다). 이 성질을 Stage 5에서 실제 DB로 검증한다.
5. 서비스 계층은 `JpaRepository`에 직접 의존하지 않는다(`architecture.md` §Implementation Rules). 잠금·조회 쿼리는 `persistence-jpa` 내부에 두고, 서비스는 `now-cms-persistence` SPI만 호출한다.

### 2.3 버전 할당·동시성·충돌 정책

1. **버전 할당**: 콘텐츠 행을 `PESSIMISTIC_WRITE`로 잠근 상태에서 `max(version_no) + 1`을 읽어 할당한다. 최초 저장은 1이다.
2. **최종 방어선**: DB UNIQUE `uq_now_cms_cnt_rev_cnt_oid_version_no`. DB 제약 위반은 도메인 오류로 변환해 서비스 계층에서 `ALREADY_REGISTERED_VALUE` 계열로 수렴시킨다(오류 코드 결정은 Stage 2에서 확정·기록).
3. **JVM 내부 락만으로는 다중 인스턴스 경합을 방어하지 못한다.** 따라서 DB 잠금 + DB UNIQUE 조합을 사용하고, JVM 락을 유일한 수단으로 삼지 않는다.
4. **동시 수정 충돌**: 편집을 시작한 시점의 draft 식별자(`expectedDraftRevOid`)를 입력으로 받고, 잠금 후 현재 `draft_rev_oid`와 다르면 충돌로 거부한다. 오류는 `CmException("draftRevisionConflict", CmErrorCode.DATA_VALIDATE_ERROR, ...)`로 수렴시키고 메시지 인자에 기대/실제 값을 담는다.
5. **낙관적 락(`@Version`) 도입은 하지 않는다.** DBML에 버전 컬럼이 없고, 이를 추가하면 모델 변경 승인이 필요하다. 필요해지면 그 시점에 별도 승인을 요청한다.

### 2.4 draft/live 포인터 소유권과 상태 전이

| 값 | 변경 주체 | 규칙 |
| --- | --- | --- |
| `draft_rev_oid` | 콘텐츠 저장 경로만 | 저장 성공 시 새 리비전 OID로 이동. 일반 메타 edit으로는 변경 불가. |
| `live_rev_oid` | **발행 전환 전용 operation만** | 일반 저장 경로에서는 절대 변경하지 않는다. |
| `cnt_status` | 서버 결정 | 최초 저장 = `DRAFT`. 일반 저장 시 현재 상태가 `DRAFT`/`PUBLISHED`일 때 `DRAFT`로 내린다(새 작업 시작). `REVIEW`/`ARCHIVED`/삭제된 콘텐츠 저장은 거부. |
| `item_status` | 삭제 경로만 | 콘텐츠 삭제는 **논리 삭제**(`item_status = 'DELETED'`). `draft_rev_oid`·`live_rev_oid`·리비전 이력은 보존한다. |

1. 상태 전이 기준은 `now-cms/GLOSSARY.md` §5.2와 `CmsConst.ContentStatus.ALLOWED_TRANSITIONS`를 따른다. **자기 자신으로의 전이(DRAFT→DRAFT)는 전이 맵에 없으므로**, "저장 후 상태를 DRAFT로 내린다"는 규칙은 `현재 상태 == DRAFT || ALLOWED_TRANSITIONS가 DRAFT를 허용`으로 판정한다. 전이 맵을 임의로 확장하지 않는다.
2. **발행 전환 계약** `publishRevision(oid, liveRevOid)`:
   - 콘텐츠 행을 잠금으로 조회하고, 대상 리비전이 **해당 콘텐츠 소속**(`cnt_oid` 일치)·**동일 회사**인지 검증한다. 위반 시 `ACCESS_DENIED`.
   - `live_rev_oid` 갱신과 `cnt_status = PUBLISHED` 갱신이 **같은 트랜잭션 경계**에 있어야 한다(GLOSSARY §5.3.3).
   - 상태 전이는 `CmsConst.ContentStatus.isAllowedTransition(from, PUBLISHED)`를 따른다 → **`REVIEW`에서만** 게시된다.
   - **알려진 한계**: 리뷰 이력 기능(#75)이 `7cf8bac1f` 소스 초기화로 제거되어 현재 코드에는 `REVIEW` 상태에 도달하는 경로가 없다. 따라서 이 operation의 계약·트랜잭션 경계·검증은 구현·테스트하되, **실제 발행 시나리오 end-to-end는 별도 이슈(#75 복구) 이후 가능**하다는 사실을 Stage 3·5 보고서와 최종 보고서에 명시한다. #94는 상태 전이 규칙을 임의 완화하지 않는다.
3. 일반 GraphQL로 발행 Mutation을 제공하지 않는다. 발행 전환은 예약 발행 워커(별도 이슈)가 호출하는 **신뢰된 내부 operation**으로 둔다.

### 2.5 입력·서버 소유 값 경계

1. 모든 외부 입력은 `CmsContentDraft.toDTO(compOid, userOid)`를 거쳐야 한다. 이 변환이 **회사·소유자·감사 사용자·포인터·리비전 OID·버전 번호·상태·item_status·시간값**을 서버 소유 값으로 치환하거나 버린다.
2. GraphQL 진입점에서는 추가로 다음을 **거부**한다(값이 존재할 경우).
   - `content.compOid` ≠ 로그인 회사 → `ACCESS_DENIED`
   - `content.ownerUserOid` ≠ 로그인 사용자 → `ACCESS_DENIED`
   - `content.draftRevOid` / `content.liveRevOid` / `content.cntStatus` / `content.itemStatus` 존재 → `DATA_VALIDATE_ERROR`
   - `revision.oid` / `revision.cntOid` / `revision.versionNo` / `revision.itemStatus` 존재 → `DATA_VALIDATE_ERROR`
   - 감사 필드(`insertUser`/`updateUser`/`loginOid`/`insertTime`/`updateTime`/`deleteUser`/`deleteTime`) 존재 → `DATA_VALIDATE_ERROR`
3. 서버가 결정하는 값: 콘텐츠 OID(최초 저장 시), 리비전 OID, `version_no`, `cnt_status`, `item_status`, `body_format` 기본값, `comp_oid`, `owner_user_oid`, 감사 사용자·시각.
4. 필수 값 검증(서비스 책임): `cnt_type`, `cnt_title`, `cnt_body`는 필수. `revision.cnt_title`이 없으면 `content.cnt_title`로 채우고, 둘 다 없으면 `DATA_VALIDATE_ERROR`. `cnt_summary`은 비어도 된다.

### 2.6 공개 계약 (GraphQL · InterService · UI 최소 호환)

#### 2.6.1 GraphQL SDL

`now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/` 에서 2개 파일을 수정한다.

1. `cms.content.graphqls`
   - `input CmsContentDraftInput { content: CmsContentInput, revision: CmsContentRevisionInput, expectedDraftRevOid: String }` **신설**
   - `type CmsContentMutation` → `addWithRevision(input: CmsContentDraftInput!): CmsContent`, `editWithRevision(input: CmsContentDraftInput!): CmsContent`, `remove(oid: String!): CmsContent` 로 교체. **일반 `add`/`edit`는 제거**한다(리비전 없는 저장 경로 차단).
   - `type CmsContentQuery` → `revisions(cntOid: String!): [CmsContentRevision]` **추가**. `get`/`list`/`listWithPage`/`count`/`countAll`은 유지.
2. `cms.contentrevision.graphqls`
   - `type CmsContentRevisionMutation` **삭제**하고 `extend type Mutation { cmsContentRevision: CmsContentRevisionMutation }` 도 삭제한다.
   - `type CmsContentRevisionQuery` 와 `extend type Query { cmsContentRevision: ... }` 는 유지(읽기 전용 이력 조회).
   - `input CmsContentRevisionInput` 은 `CmsContentDraftInput.revision` 으로 사용되므로 유지한다.

#### 2.6.2 GraphQL 컨트롤러

1. `CmsContentMutationGqlController`
   - `AbstractBaseMutationGqlController` **상속을 중단**한다. 상속이 제공하는 `add`/`edit` `@SchemaMapping`은 SDL에서 제거된 필드를 가리키므로, 스키마에 없는 필드 매핑이 남지 않도록 자체 구현으로 교체한다.
   - `@SchemaMapping(typeName = "CmsContentMutation")` 메서드로 `addWithRevision`/`editWithRevision`/`remove`를 구현한다.
   - `@MutationMapping(name = "cmsContent")` 게이트는 유지한다.
   - 서버 소유 값 주입·위조 검사는 `CmsContentGraphQlInput` 헬퍼(신규, 동일 패키지)로 분리한다. `CmScopedHelper.ctx()`로 회사·스키마를, `LoggedInfoService.loginUser()`로 사용자를 얻고, `CmScopedHelper`의 `getSchemaId()`가 비어 있으면 거부한다.
2. `CmsContentRevisionMutationGqlController` — **파일 삭제**. SDL에서 `CmsContentRevisionMutation` 타입을 제거하므로 대응 컨트롤러도 제거한다.
3. `CmsContentQueryGqlController` — `AbstractBaseQueryGqlController` 상속을 유지하고 `revisions` 매핑만 추가한다.
4. `CmsContentRevisionQueryGqlController` — 변경 없음(읽기 전용).

#### 2.6.3 InterService

`now-cms-inter` / `now-cms-inter-default`는 Gradle 모듈로만 존재하고 `src/`가 없다. 다음을 **신규 작성**한다.

- `CmsContentInterService` (now-cms-inter): 콘텐츠 단건 조회, 작업중 리비전 조회, 서비스중 리비전 조회, 리비전 이력 조회를 회사 OID 범위로 공개한다.
- `DefaultCmsContentInterService` (now-cms-inter-default): `CmsContentService` / `CmsContentRevisionService`에 위임한다. JPA Entity·Repository를 노출하지 않는다.

#### 2.6.4 UI 최소 호환 (`now-cm-webui`)

1. `cms.contentrevision.gql.query.js` — `addCmsContentRevision` / `editCmsContentRevision` / `removeCmsContentRevision` 등록을 **제거**한다. SDL에서 해당 필드가 사라졌으므로 남기면 `CmsGraphqlSchemaTest.webuiQueries_shouldValidateAgainstCmsSchema`가 신규 실패를 낸다.
2. `cms.content.gql.query.js` — `addCmsContent` / `editCmsContent` 등록을 제거하고, `addWithRevisionCmsContent` / `editWithRevisionCmsContent`를 추가한다. 생성은 공통 팩토리의 `mutation(action, inputType)`을 사용한다(`gql.cm.js` L245-252).
   - `cmsContentGql.mutation('addWithRevision', 'CmsContentDraftInput!')`
   - `cmsContentGql.mutation('editWithRevision', 'CmsContentDraftInput!')`
   - `removeCmsContent` 는 유지한다.
3. **관리자 CMS 콘텐츠 화면의 저장 기능은 이번 작업 범위 밖**이다. 위 2번으로 generic 그리드(`cm.ui.common.js` L897의 `'add' + entityName` 규칙)가 찾는 `addCmsContent`이 없어지므로, 해당 화면의 쓰기 버튼은 동작하지 않게 된다. 이는 **의도된 결과**이며, 화면 재작성은 후속 UI 이슈로 기록한다. `now-cm-webui`의 `dist/` 번들은 **재생성하지 않는다**(기존 번들 재생성으로 기존 UI 등록이 사라질 수 있는 위험이 확인된 이력이 있다).
4. `now-cm-webui` 변경은 원본 JS 2개 파일에만 한정한다. 공통 라이브러리(`gql.cm.js`, `cm.ui.common.js`)와 템플릿은 수정하지 않는다.

### 2.7 이벤트·논리 삭제

1. `DefaultCmsContentService`는 저장 성공 후 `CmsContent.Event(ADD/EDIT)`를, `DefaultCmsContentRevisionService` 경유 없이 콘텐츠 저장 경로에서 `CmsContentRevision.Event(ADD)`를 발행한다. 이벤트 발행은 트랜잭션 커밋 뒤 리스너가 받도록 `@TransactionalEventListener(AFTER_COMMIT)` 구조를 그대로 사용한다.
2. `CmsContentEventListener` / `CmsContentRevisionEventListener`는 **현재 빈 등록이 없다.** #94가 이벤트 계약을 새로 도입하지 않으므로, 별도 빈 등록은 이번 단계에서 추가하지 않는다. 등록이 없다는 사실을 Stage 3 보고서에 기록한다(무단 등록은 런타임 이력을 바꾸므로 별도 승인 대상).
3. 콘텐츠 삭제는 논리 삭제다. `CmsContentJPAdapterRepository.remove(D)`의 물리 삭제 경로를 콘텐츠에 대해서는 `item_status='DELETED'` 갱신으로 교체한다. 리비전 행은 물리 삭제하지 않는다.

## 3. 변경 파일·모듈 범위

### 3.1 수정 대상 (예상)

| 모듈 | 파일 | 변경 성격 |
| --- | --- | --- |
| now-cms-cmm | `CmsContentDraft.java` | **변경 없음**(재사용) |
| now-cms-persistence | `CmsContentRepository.java` | 잠금 조회·포인터 갱신 SPI 추가 |
| now-cms-persistence | `CmsContentRevisionRepository.java` | 버전 조회·이력 조회 SPI 추가 |
| now-cms-persistence-jpa | `entity/CmsContentEntity.java` | 인덱스 4종 반영 |
| now-cms-persistence-jpa | `entity/CmsContentRevisionEntity.java` | UNIQUE·인덱스 반영 |
| now-cms-persistence-jpa | `repository/CmsContentJPARepository.java` | 비관적 잠금 조회 추가 |
| now-cms-persistence-jpa | `repository/CmsContentRevisionJPARepository.java` | 이력·최대 버전 조회 추가 |
| now-cms-persistence-jpa | `CmsContentJPAdapterRepository.java` | 잠금 조회·논리 삭제 반영 |
| now-cms-persistence-jpa | `CmsContentRevisionJPAdapterRepository.java` | 이력·버전 조회 구현 |
| now-cms-service | `CmsContentService.java` | 저장·이력·발행 전환 operation 추가 |
| now-cms-service | `CmsContentRevisionService.java` | 이력 조회 operation 추가, 직접 쓰기 차단 |
| now-cms-service-default | `impl/DefaultCmsContentService.java` | 저장 규칙·버전 할당·포인터·발행 전환 구현 |
| now-cms-service-default | `impl/DefaultCmsContentRevisionService.java` | append-only 차단 구현 |
| now-cms-service-default | `impl/CmsContentGuard.java` (신규) | 상태 전이·포인터 소유권·소유권 검증 헬퍼 |
| now-cms-inter | `inter/CmsContentInterService.java` (신규) | 공개 capability 계약 |
| now-cms-inter-default | `inter/impl/DefaultCmsContentInterService.java` (신규) | 서비스 위임 구현 |
| now-cms-graphql-service | `CmsContentGqlService.java` | 저장·이력 operation 추가 |
| now-cms-graphql-service | `CmsContentRevisionGqlService.java` | 이력 조회 operation 추가 |
| now-cms-graphql-service-default | `impl/DefaultCmsContentGqlService.java`, `impl/DefaultCmsContentRevisionGqlService.java` | 위임 구현 |
| now-cms-graphql-service-default-controller | `controller/CmsContentMutationGqlController.java` | 자체 매핑으로 교체, 위조 검사 연결 |
| now-cms-graphql-service-default-controller | `controller/CmsContentGraphQlInput.java` (신규) | 입력 위조 검사 헬퍼 |
| now-cms-graphql-service-default-controller | `controller/CmsContentQueryGqlController.java` | `revisions` 매핑 추가 |
| now-cms-graphql-service-default-controller | `controller/CmsContentRevisionMutationGqlController.java` | **삭제** |
| now-mvc-server | `.../graphqlall/cms/cms.content.graphqls`, `cms.contentrevision.graphqls` | SDL 계약 변경 |
| now-cm-webui | `.../base/info/cms/cms.content.gql.query.js`, `cms.contentrevision.gql.query.js` | 쿼리 등록 최소 호환 |

### 3.2 신규 테스트 파일 (예상)

| 모듈 | 파일 | 검증 대상 |
| --- | --- | --- |
| now-cms-persistence-jpa | `src/test/.../jpa/CmsJpaTestSupport.java` (신규) | H2 + Hibernate SessionFactory 테스트 기반 (저장소 유일 선례 `CmsMenuAccessTest` 방식) |
| now-cms-persistence-jpa | `src/test/.../jpa/CmsContentRevisionConstraintTest.java` (신규) | `(cnt_oid, version_no)` UNIQUE 위반, 인덱스 반영 확인 |
| now-cms-persistence-jpa | `src/test/.../jpa/CmsContentRepositoryLockTest.java` (신규) | 행 잠금 조회, 동시 저장 시 버전 중복 없음 |
| now-cms-service-default | `src/test/.../impl/DefaultCmsContentServiceTest.java` (신규) | 최초/후속 저장, draft 이동, live 보호, 충돌 거부, 논리 삭제 |
| now-cms-service-default | `src/test/.../impl/CmsContentTransactionIntegrationTest.java` (신규) | 부분 실패 시 롤백, 실패 후 버전 번호 미소비 |
| now-cms-inter-default | `src/test/.../impl/DefaultCmsContentInterServiceTest.java` (신규) | 위임·오류 전파 |
| now-cms-graphql-service-default-controller | `src/test/.../controller/CmsContentGqlControllerTest.java` (신규) | 위조 입력 거부, 서버 소유 값 강제 |
| now-admin-mvc-server | `src/test/.../CmsContentGraphQlContractTest.java` (신규) | SDL↔컨트롤러 계약(선택) |

### 3.3 제외 범위 (재확인)

- DBML 변경, GenTest 재실행, 소스 재생성, 운영 DDL·데이터 마이그레이션
- 예약 발행 워커·발행 이벤트 서비스·리뷰 이력·라우팅·웹훅·미디어·게시판·분류 기능 구현
- `now-cm` 공통 라이브러리(`gql.cm.js`, `cm.ui.common.js`) 수정, `now-cm-webui` `dist/` 번들 재생성, 템플릿·화면 개편
- AM 권한 시드 변경(신규 GQL 경로는 미등록 시 통과하므로 불필요)
- merge, push, PR, 태그, Issue 본문 수정·종료

## 4. 단계별 구현·검증 계획 (5단계)

각 Stage는 **승인 후 착수**하고, 완료 시 `aiworks/working/2026_11/task_m100_94_stage{N}.md` 작성 + 단계 커밋 후 **별도 승인**을 받는다. 승인 없이 다음 Stage로 진행하지 않는다.

### Stage 1 — 계약·입력 경계와 기준 증거 확보

- **목적**: 재사용 계약을 고정하고 저장 기준 증거를 먼저 확보한다. 소스 변경은 최소다.
- **작업**
  1. `CmsContentDraft` / `CmsContentDraftTest`가 그대로 유효한지 확인하고, `CmsContentDraft.DTO`와 `CmsContent.DTO`·`CmsContentRevision.DTO`의 필드 계약을 Stage 보고서에 명시한다.
  2. `CmsConst.ContentStatus` 전이 맵과 "자기 전이" 판정 규칙을 코드에 반영할 helper 위치(`CmsContentGuard`)를 확정한다.
  3. `now-cms-persistence-jpa`에 **H2 테스트 기반**(`CmsJpaTestSupport`)만 먼저 만든다. 이 단계에서 스키마 생성·엔티티 매핑이 실제로 올라가는지 확인한다.
  4. 기준 실패 기준선을 문서화한다: `CmsGraphqlSchemaTest` 4건 중 2건 실패(§1.2-1).
- **검증**: `:now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.dto.CmsContentDraftTest"` 통과, `:now-cms:now-cms-persistence-jpa:test` 로 H2 스키마 생성 확인.
- **보고**: `aiworks/working/2026_11/task_m100_94_stage1.md`
- **커밋**: Stage 1 산출물 + 보고서.

### Stage 2 — 영속성 계약과 DB 제약·잠금·버전 할당

- **작업**
  1. 엔티티 인덱스·UNIQUE 반영(§2.1).
  2. `CmsContentJPARepository`에 `@Lock(PESSIMISTIC_WRITE)` 잠금 조회, `CmsContentRevisionJPARepository`에 이력 조회와 최대 버전 조회.
  3. persistence SPI 확장(`CmsContentRepository`, `CmsContentRevisionRepository`)과 JPA 어댑터 구현.
  4. 콘텐츠 어댑터 `remove(D)`를 논리 삭제(`item_status='DELETED'`)로 교체.
  5. 테스트: `CmsContentRevisionConstraintTest`(UNIQUE 위반), `CmsContentRepositoryLockTest`(잠금·동시 저장 시 버전 중복 없음).
- **검증**: `:now-cms:now-cms-persistence-jpa:test` 전체(신규 테스트 포함) 통과, `:now-cms:now-cms-persistence:compileJava`, `:now-cms:now-cms-persistence-jpa:compileJava`.
- **주의**: UNIQUE 위반이 어떤 예외로 surfaced 되는지(Hibernate `ConstraintViolationException` 계열) 실측해 기록하고, 서비스 계층 오류 변환에 필요한 정보를 Stage 2 보고서에 남긴다.
- **커밋**: Stage 2 산출물 + 보고서.

### Stage 3 — 도메인 규칙·원자성·발행 전환

- **작업**
  1. `CmsContentService` / `CmsContentRevisionService` operation 추가, `CmsContentGuard` 구현.
  2. `DefaultCmsContentService.saveWithRevision(...)` 구현(§2.2 표 그대로). 최초 저장/수정 분기, 버전 할당, draft 이동, live 보존, 충돌 거부, 필수값 검증, 서버 소유 값 결정.
  3. `DefaultCmsContentService.publishRevision(oid, liveRevOid)` 구현(§2.4-2). 호출자 트랜잭션에 참여하도록 `Propagation`을 확인·기록한다.
  4. `DefaultCmsContentRevisionService`의 `add`/`edit`/`remove`를 `UNSUPPORTED_OPERATION`으로 차단해 append-only를 보장한다.
  5. 리비전 저장은 콘텐츠 저장 경로에서만 수행한다(리비전 서비스의 쓰기 API를 거치지 않는다).
  6. 테스트: `DefaultCmsContentServiceTest`(단위), `CmsContentTransactionIntegrationTest`(부분 실패 롤백·버전 미소비·동시 저장 충돌).
- **검증**: `:now-cms:now-cms-service-default:test` 통과, `:now-cms:now-cms-service:compileJava`.
- **보고**: §5.3.3 원자성 경계, §2.4-2의 `REVIEW` 도달 불가 한계를 반드시 명시.
- **커밋**: Stage 3 산출물 + 보고서.

### Stage 4 — 공개 계약 연결 (GraphQL · InterService · SDL · UI 최소 호환)

- **작업**
  1. SDL 2개 파일 변경(§2.6.1), `CmsContentDraftInput` 신설.
  2. `CmsContentMutationGqlController` 자체 매핑으로 교체, `CmsContentGraphQlInput` 신규 작성, `CmsContentQueryGqlController`에 `revisions` 추가, `CmsContentRevisionMutationGqlController` 삭제.
  3. GraphQL service/default에 저장·이력 operation 연결.
  4. `now-cms-inter` / `now-cms-inter-default`에 InterService 계약·구현 신규 작성(모듈 `src/` 생성 포함).
  5. `now-cm-webui` JS 2개 파일 최소 호환(§2.6.4). `dist/` 재생성 금지.
  6. 테스트: `CmsContentGqlControllerTest`(위조 입력 거부), `DefaultCmsContentInterServiceTest`(위임·오류), `CmsContentGraphQlContractTest`(SDL↔컨트롤러 계약, 관리자 서버 모듈).
- **검증**: now-cms graphql·inter 모듈 compile, `:now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` 실행, `node scripts/export-cms-queries.cjs` 로 쿼리 추출 확인, `node scripts/test-cms-page.cjs` 는 화면 E2E이므로 **미실행**(환경 의존).
- **회귀 판정**: `CmsGraphqlSchemaTest` 결과가 **기준선(4건 중 2건 실패)과 동일**해야 한다. 신규 실패가 생기면 Stage 4에서 원인을 제거한다.
- **커밋**: Stage 4 산출물 + 보고서.

### Stage 5 — 통합·동시성·회귀 검증과 문서 현행화

- **작업**
  1. Stage 2~4 테스트를 한 묶음으로 실행해 회귀를 확인한다.
  2. 동시 저장 시나리오를 실제 DB에서 재현해 커밋된 버전 집합이 중복·누락 없이 순차임을 확인한다(§2.3).
  3. 부분 실패 시 3개 상태(메타·리비전·포인터)가 모두 이전 값으로 롤백되는지 재조회로 확인한다.
  4. `now-cms/GLOSSARY.md`의 #94 관련 서술을 현행 코드에 맞게 갱신한다. GLOSSARY §5.3.3이 언급하는 `CmsContentRepository.publishLiveRevision`와 실제 시그니처를 일치시키고, `CmsContentDraft`·`expectedDraftRevOid`·발행 전환 상태 전이(`REVIEW` 필요)를 명시한다. CMS 전체 문서를 일괄 수정하지 않는다.
  5. `graphify update .` 실행 후 산출물 변화를 기록한다.
  6. 최종 결과보고서(`aiworks/report/2026_11/task_m100_94_report.md`) 작성.
- **검증**: §5의 전체 명령. 미실행 항목은 사유를 남기고 통과로 보고하지 않는다.
- **커밋**: Stage 5 산출물 + 보고서. **최종 승인 전 merge·push·Issue 종료는 하지 않는다.**

## 5. 검증 명령과 실행 안전성

### 5.1 컴파일 (소스를 쓰지 않는 명령)

```powershell
./gradlew :now-cms:now-cms-cmm:compileJava
./gradlew :now-cms:now-cms-persistence:compileJava
./gradlew :now-cms:now-cms-persistence-jpa:compileJava
./gradlew :now-cms:now-cms-service:compileJava
./gradlew :now-cms:now-cms-service-default:compileJava
./gradlew :now-cms:now-cms-inter:compileJava
./gradlew :now-cms:now-cms-inter-default:compileJava
./gradlew :now-cms:now-cms-graphql-service:compileJava
./gradlew :now-cms:now-cms-graphql-service-default:compileJava
./gradlew :now-cms:now-cms-graphql-service-default-controller:compileJava
./gradlew :now-mvc-server:now-admin-mvc-server:compileJava
```

### 5.2 테스트 (생성 테스트를 포함하지 않는 대상만)

```powershell
# Stage 1
./gradlew :now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.dto.CmsContentDraftTest"
# Stage 2
./gradlew :now-cms:now-cms-persistence-jpa:test
# Stage 3
./gradlew :now-cms:now-cms-service-default:test
# Stage 4
./gradlew :now-cms:now-cms-inter-default:test
./gradlew :now-cms:now-cms-graphql-service-default-controller:test
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.cms.graphql.CmsContentGraphQlContractTest"
# Node 검증 (쿼리 추출·구문)
node scripts/export-cms-queries.cjs
```

### 5.3 금지 명령

- `:now-cm:now-cm-gen:test` 전체 실행 (**금지**)
- 루트 `build` / `test` (생성 테스트 포함 가능)
- 기존 GenTest 재실행
- `now-cm-webui` `dist/` 번들 생성 스크립트 실행

### 5.4 실행 안전성 메모

- **검증 명령이 추적 파일을 변경한다 (실측 확인).** `now-cm/now-cm-webui/build.gradle` L260의 `processResources.dependsOn minifyJS` 때문에, `now-cm-webui` 리소스를 처리하는 **모든 Gradle 태스크가 추적 중인 `dist/js/nowjs.*.min.js` 번들을 재생성**한다.
  - 2026-11-06T21:55 기준선 테스트(`:now-mvc-server:now-admin-mvc-server:test`) 실행 시 8개 dist 파일에 diff가 발생했다(185 insertions / 231 deletions, `nowjs.infos.min.js` 축소). **이 번들 변경은 작업이 아니라 빌드 부작용**이며, `source-generation-workflow.md` §7.1 "검증 명령은 소스를 변경하지 않아야 한다"에 어긋난다.
  - **완화 조치(매 검증 시 반드시 적용)**:
    1. 검증 명령 실행 직후 `git status --short`로 `dist/js/` 변경 여부를 확인한다.
    2. 변경이 있으면 **작업 시작 시점의 HEAD 상태로 복원**한다(`git checkout -- "now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/dist/js/"`).
    3. 복원 사실과 diff 규모를 Stage 보고서에 **부작용으로 명시**한다. 숨기지 않는다.
    4. 복원 전에 사용자가 해당 파일을 수정했으면(작업 시작 시점에 이미 dirty) 복원하지 않고 보고한다.
  - `dist/` 번들은 **어떤 경우에도 커밋하지 않는다**(§2.6.4).
- `now-cms-persistence-jpa`·`now-cms-service-default`·`now-cms-inter-default`·`now-cms-graphql-service-default-controller`의 테스트 의존성(`spring-boot-starter-test`, `spring-boot-starter-data-jpa`, `h2`)은 **이미 선언되어 있다**. 신규 의존성 추가가 필요하면 그 시점에 승인 요청한다.
- 테스트는 `jdbc:h2:mem:` 인메모리 DB를 사용하며 운영 DB·운영 스키마에 연결하지 않는다. H2의 잠금·UNIQUE 동작이 운영 DB와 동일하다고 단정하지 않는다.
- 저장소 코드 작성 규칙을 따른다: `var` 금지, 인터페이스 메소드마다 한국어 설명, Palantir Java Format, 생성자 주입 객체는 클래스명 첫 글자만 소문자로 바꾼 이름.

## 6. 검증 책임·커밋·롤백·기존 변경 보존

### 6.1 책임 분담

| 검증 영역 | 책임 | 증거 |
| --- | --- | --- |
| 도메인 규칙·포인터·충돌 | 서비스 단위 테스트 | `DefaultCmsContentServiceTest` 결과 |
| DB 제약·버전 중복·원자성 | JPA 통합 테스트 | `CmsContentRevisionConstraintTest`, `CmsContentRepositoryLockTest`, `CmsContentTransactionIntegrationTest` |
| GraphQL 계약·위조 입력 거부 | 컨트롤러·관리자 서버 계약 테스트 | `CmsContentGqlControllerTest`, `CmsContentGraphQlContractTest`, `CmsGraphqlSchemaTest` 회귀 기준선 비교 |
| InterService 위임 | inter-default 테스트 | `DefaultCmsContentInterServiceTest` |
| 스키마·UI 정합 | Node 쿼리 추출 + SDL 파싱 | `node scripts/export-cms-queries.cjs`, `CmsGraphqlSchemaTest` |
| 회귀 판정 | 기준선 비교 | Stage 5에서 §1.2-1 기준선과 신규 실패 0건 |

### 6.2 커밋

- Stage 단위 커밋 + 해당 Stage 보고서를 같은 브랜치에 커밋한다.
- **커밋은 Stage 완료 보고 후 별도 승인을 받아 수행한다.** 승인 없이 커밋하지 않는다.
- `local/task94`는 원격 push하지 않는다. `local/devel`·`devel` push는 별도 승인 대상이다.

### 6.3 롤백·기존 변경 보존

- DBML을 바꾸지 않으므로 스키마 롤백이 필요 없다. 코드 롤백은 Stage 커밋 단위 역적용으로 충분하다.
- `aiworks/todos/2026_11/todo_20261106.md`는 **사용자 미추적 파일**이다. 내용을 덮어쓰지 않고 #94 행만 갱신한다.
- 사용자 변경을 `reset`/`revert`/`checkout --` 하지 않는다. 승인된 Stage 커밋만 되돌린다.
- 물리 삭제된 리비전은 없다(논리 삭제만). 되돌릴 데이터가 없다.

### 6.4 알려진 한계 (Stage 5에서 재확인)

1. `REVIEW` 상태 도달 경로가 없어 발행 전환의 end-to-end 시나리오는 입증하지 못한다(#75 복구 필요).
2. `CmsContentEventListener` / `CmsContentRevisionEventListener`는 빈으로 등록되어 있지 않아 이벤트 이력은 기록되지 않는다. #94가 이를 등록하지 않는다.
3. 멀티테넌트는 Schema-per-Tenant이므로, `compOid` 비교만으로 테넌트 격리를 입증하지 않는다. 운영 다중 스키마 격리는 별도 이슈 영역이다.
4. H2 검증 결과를 운영 DB 동작과 동일시하지 않는다.
5. 관리자 CMS 콘텐츠 화면의 쓰기 기능은 #94 이후 동작하지 않는다(§2.6.4). 후속 UI 이슈 대상이다.
6. `CmsGraphqlSchemaTest`의 기존 실패 2건은 #94로 해소되지 않는다(#75~#82 operation 부재, HR 스키마 부재).

## 7. 다음 승인 게이트

- 본 구현계획서 v1 승인 → Stage 1 착수 및 **Stage 1 소스 수정·커밋 허용** 범위를 함께 지정한다.
- Stage 1~4는 각 Stage 완료 보고 후 **별도 승인**을 받는다.
- Stage 5 완료 후 최종 결과보고서 승인을 별도로 받는다.
- merge·push·Issue 종료는 최종 승인 이후에도 **별도 승인**이 필요하다.
