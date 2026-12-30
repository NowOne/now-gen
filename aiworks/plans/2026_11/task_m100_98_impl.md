# CMS 콘텐츠 DTO 평탄화 및 add/edit 계약 복구 구현계획서

## 1. 작업 식별과 승인 경계

- 이슈: [#98](https://github.com/NowOne/now-msa/issues/98) `[CMS] 콘텐츠 DTO 평탄화 및 add/edit 계약 복구`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task94` (기준 HEAD `87570fff5` → #98 커밋이 이 위에 쌓임)
- 승인된 수행계획서: `aiworks/plans/2026_11/task_m100_98.md` v1 (2026-11-07, 커밋 `4780a0b29`)
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`
- Task Tiering: **Full Task (HIGH)** — 5단계. 매 단계 완료 시 승인 요청 후 다음 단계 진입.

### 1.1 승인 이력

| 시각(확인 기준) | 승인 내용 | 대상 | 범위 |
| --- | --- | --- | --- |
| 2026-11-07 | 작업지시자 `승인` (사용자 대화 메시지) | `aiworks/plans/2026_11/task_m100_98.md` v1 | 수행계획 승인 + **구현계획서 작성 허가**. §3.4 미확정 3건은 기본안 적용. **소스 수정·커밋 승인은 포함되지 않음** |

- 위 승인은 **수행계획 승인**이다. **구현계획 승인, 소스 수정 승인, Stage별 승인, 최종 승인, merge·push·Issue 종료 승인은 각각 별개**로 받는다.
- `source_change` 승인 항목은 **아직 PENDING**이다. Stage 1 착수는 본 구현계획서 승인과 함께 "Stage 1 소스 수정·커밋 허용" 범위가 명시된 경우에만 시작한다.

### 1.2 수행계획 §3.4 미확정 사항의 확정

| # | 항목 | 기본안 | 이번 확정 |
| --- | --- | --- | --- |
| (가) | 목록 조회의 본문 채우기 | 채우지 않는다 | **채우지 않는다** (기본안 채택). `list` / `listWithPage` / `count` / `countAll` 은 본문 필드를 채우지 않는다 |
| (나) | GraphQL 컨트롤러 구조 | 미정 | **자체 구현 유지**. 공통 베이스 `AbstractBaseMutationGqlController` 상속은 `remove` 매핑이 중복되고 서버 소유 값 강제 지점이 흩어진다. `CmsContentMutationGqlController` 가 `add` / `edit` / `remove` 을 직접 `@SchemaMapping` 으로 선언한다 |
| (다) | `addWithRevision` / `editWithRevision` | 제거 | **제거한다** (기본안 채택). `CmsContentDraftInput` SDL 타입도 함께 제거한다. #94 산출물이 미push·미merge 로 미공개이므로 공개 호환성 부담이 없다 |

## 2. 구현 원칙과 목표 계약

### 2.1 데이터 모델 대응 (DBML ↔ 코드)

1. **DBML은 변경하지 않는다.** `docs/db/dbml/cms.dbml` v1.4 가 목표 스키마이며, `source-generation-workflow.md` §5 에 따라 기존 엔티티의 기능 개발은 **직접 수정**으로 처리한다. **GenTest 를 재실행하지 않고, 소스를 재생성하지 않는다.**
2. `CmsContent.DTO` 의 **9개 추가 필드에는 대응 DB 컬럼이 없다.** 이들은 `now_cms_cnt_rev` 에서 읽어와 서비스 계층이 채운다.
   - `now_cms_cnt` 대응: `draft_rev_oid` `live_rev_oid` `cnt_type` `cnt_status` `cnt_title` `cnt_summary` `owner_user_oid` + AbstractEntity 9종
   - `now_cms_cnt_rev` 대응(추가 9개): `body_format` `cnt_body` `meta_json` `seo_title` `seo_description` `canonical_url` `robots` `og_image_media_oid` `change_note`
3. **어댑터 경계**: `CmsContentJPAdapterRepository` 의 `convertToEntity` / `convertToDTO` / `updateToEntity` 는 9개 필드를 **쓰지도 읽지도 않는다.** 이 사실을 어댑터에 JavaDoc 로 고정한다. 채움은 `service-default` 책임이다.
4. **검색 함정**: `AbstractJPAAdapter.resolvePath()` 는 `root.get(column)` 으로 **Entity 속성**을 찾는다. 9개 필드는 Entity 속성이 없으므로 **검색 필터로 쓸 수 없다.** UI `itemsInfo` 에 `filter` 를 지정하지 않고, `CmsContentSchemaBaselineTest` 로 대응표가 깨지지 않았음을 확인한다.
5. `now_cms_cnt_rev.cnt_title` / `cnt_summary` 는 **이력 스냅샷**이다. 저장 시 메타와 같은 값으로 기록되지만, 과거 리비전의 값은 메타와 다를 수 있으므로 `CmsContentRevision.DTO` 는 그대로 유지한다.

### 2.2 DTO 계약 (평탄화의 경계)

1. `CmsContent.DTO` (불변) / `CmsContent.Input` (변경 가능) 에 다음 **9개만** 추가한다.

   | 필드 | 타입 | 출처 | 용도 |
   | --- | --- | --- | --- |
   | `bodyFormat` | `String` | `now_cms_cnt_rev.body_format` | 본문 포맷 (`HTML`/`MARKDOWN`/`JSON`) |
   | `cntBody` | `String` | `now_cms_cnt_rev.cnt_body` | 본문 (`not null`) |
   | `metaJson` | `String` | `now_cms_cnt_rev.meta_json` | 메타 JSON |
   | `seoTitle` | `String` | `now_cms_cnt_rev.seo_title` | SEO 제목 |
   | `seoDescription` | `String` | `now_cms_cnt_rev.seo_description` | SEO 설명 |
   | `canonicalUrl` | `String` | `now_cms_cnt_rev.canonical_url` | 정규 URL |
   | `robots` | `String` | `now_cms_cnt_rev.robots` | robots 메타 |
   | `ogImageMediaOid` | `String` | `now_cms_cnt_rev.og_image_media_oid` | OG 이미지 미디어 |
   | `changeNote` | `String` | `now_cms_cnt_rev.change_note` | 변경 메모 |

2. **추가하지 않는 값과 이유**

   | 값 | 이유 |
   | --- | --- |
   | `cntTitle` / `cntSummary` | `now_cms_cnt` 와 필드명이 겹친다. **메타 값으로 유지**한다. 저장 경로가 두 값에 같은 값을 기록하므로 D2 정합성이 성립한다 |
   | `versionNo` | 서버가 발급하는 파생값. 클라이언트가 보낼 이유가 없다 |
   | `cntOid` | 자기참조(콘텐츠 자신의 OID). 의미가 없다 |
   | `revisionOid` / `revisionVersionNo` 등 | `draftRevOid` 로 충분하다. 새 필드를 늘리지 않는다 |

3. `CmsContent.DraftInput` / `CmsContent.DraftDTO` 를 **제거**한다. `DraftInput.toDTO(compOid, userOid)` 가 하던 "서버 소유 값 강제"는 API 계층(`CmsContentGraphQlInput`)로 이동한다.
4. `CmsContent.Input.toDTO()` 는 9개 필드를 포함해 그대로 복사하되, **서버 소유 값은 복사하지 않는다.** 서버 소유 값 강제는 API 계층에서 수행한다(§2.4).

### 2.3 쓰기 계약 (`add` / `edit` = 항상 새 리비전 1건)

1. `CmsContentService.add(CmsContent.DTO)` / `edit(CmsContent.DTO)` 를 **실제 구현**으로 복구한다. `CmService.add(DTO)` / `edit(DTO)` 공통 계약을 그대로 지킨다.
2. 저장 단위는 **"메타 1건 + 새 리비전 1건"** 이다. `now_cms_cnt_rev` 의 `cnt_body` / `version_no` / `cnt_title` / `comp_oid` 가 모두 `not null` 이므로 **리비전 없는 콘텐츠 저장은 존재하지 않는다.**
3. 처리 순서 (하나의 서비스 트랜잭션)

   | 순서 | 처리 | 실패 시 |
   | --- | --- | --- |
   | 1 | 명령 검증 (회사·소유자·`cntType`·`cntTitle`·`cntBody`) | `DATA_VALIDATE_ERROR` |
   | 2 | 최초 저장 / 수정 분기 (`oid` 유무) | - |
   | 3 | 수정: 콘텐츠 행 **비관적 잠금** 조회 → 소유권·상태·동시 수정 검증 | `DATA_NOT_FOUND` / `ACCESS_DENIED` / `INVALID_STATUS` / `draftRevisionConflict` |
   | 4 | 버전 번호 할당 (`max(version_no) + 1`, 잠금 안에서) | - |
   | 5 | 리비전 insert (OID·버전·회사·감사값은 서버 결정) | UNIQUE 위반 시 롤백 |
   | 6 | 메타 갱신 + `draft_rev_oid` 이동 (같은 트랜잭션) | 롤백 |
   | 7 | 이벤트 발행 (`CmsContent.Event` ADD/EDIT, `CmsContentRevision.Event` ADD) | 커밋 후 발행 |

4. **원자성**: 5~6 이 같은 트랜잭션이므로 리비전 insert 실패 시 포인터·메타가 이전 상태로 롤백된다. **저장에 실패하면 버전 번호도 소비되지 않는다.**
5. **제목·요약 단일화**: 평탄화로 리비전 입력과 메타 입력이 같은 필드가 되므로 `resolveTitle` / `resolveSummary` 의 "리비전 우선, 없으면 메타" 규칙이 사라진다. 메타 `cntTitle` / `cntSummary` 를 **그대로** 메타 행과 리비전 스냅샷 양쪽에 기록한다.
6. **포인터 소유권** (기존 #94 규칙 유지)

   | 값 | 변경 주체 | 규칙 |
   | --- | --- | --- |
   | `draft_rev_oid` | 콘텐츠 저장 경로만 | 저장 성공 시 새 리비전 OID 로 이동 |
   | `live_rev_oid` | **발행 전환 전용 operation 만** | 일반 저장 경로는 변경하지 않는다 |
   | `cnt_status` | 서버 결정 | 최초 저장 = `DRAFT`. 일반 저장 시 `DRAFT` / `PUBLISHED` 에서만 `DRAFT` 로 내린다 |
   | `owner_user_oid` | 서버 결정 | 최초 저장 = 로그인 사용자. **수정은 기존 소유자를 보존**한다 |
   | `item_status` | 삭제 경로만 | 논리 삭제 (`DELETED`), 리비전 이력·포인터 보존 |

7. **버전 할당·동시성·충돌 정책**은 #94 에서 확립한 것을 그대로 사용한다 (비관적 잠금 + `max+1` + DB UNIQUE 3중). 낙관적 락(`@Version`)은 도입하지 않는다.
8. `saveWithRevision(CmsContent.DraftDTO)` 는 **제거**한다. `add` / `edit` 가 유일한 쓰기 진입점이다.

### 2.4 입력·서버 소유 값 경계

1. GraphQL 진입점은 `CmsContentGraphQlInput` 이 신뢰된 `compOid`·사용자 OID를 서버 소유 값으로 주입한다.
2. **거부 대상**(값이 존재하면 `DATA_VALIDATE_ERROR`)

   | 대상 | 이유 |
   | --- | --- |
   | `cntStatus` | 서버 결정 |
   | `liveRevOid` | 발행 전환 전용 operation 만 변경 |
   | `itemStatus` | 서버 결정 |
   | `versionNo` 계열 | 서버 발급 파생값 |
   | 감사 필드(`insertUser`/`updateUser`/`insertTime`/`updateTime`/`deleteUser`/`deleteTime`/`loginOid`) | 서버 결정 |
   | `ownerUserOid` (수정 시) | 서버 결정. 최초 저장 시 로그인 사용자와 다르면 `ACCESS_DENIED` |
   | `compOid` (로그인 회사와 다르면) | `ACCESS_DENIED` |
   | `draftRevOid` (**최초 저장 시**) | 새 콘텐츠에는 선행 draft 가 없다 |

3. **허용하되 의미가 제한된 값**: `draftRevOid` 는 **수정 시 "편집 시작 시점의 기대값"** 으로만 쓴다. 저장 후 값은 서버가 새 리비전 OID 로 덮어쓴다. 입력의 `draftRevOid` 를 그대로 저장하지 않는다.
4. 서버가 결정하는 값: 콘텐츠 OID(최초 저장), 리비전 OID, `version_no`, `cnt_status`, `item_status`, `body_format` 기본값(`HTML`), `comp_oid`, `owner_user_oid`, 감사 사용자·시각, `draft_rev_oid`의 저장 결과값.
5. 필수 값 검증(서비스 책임): `cntType`, `cntTitle`, `cntBody`. `cntSummary` 은 비어도 된다.

### 2.5 읽기 계약 (단건만 채운다)

1. `get(oid)` — **단건**은 draft 리비전의 9개 필드를 채운다. 관리자 조회·편집 화면이 한 번의 호출로 완성된다.
   - 구현 위치: `DefaultCmsContentService.get(String oid)` 오버라이드. `AbstractCmService.get` 은 `final` 이 아니므로 오버라이드 가능하다.
   - `getContent(compOid, oid)` 도 같은 규칙을 적용한다(소유권 검증 후 채움).
2. `list` / `listWithPage` / `count` / `countAll` — **채우지 않는다.** N+1 방지와 `cnt_body` TEXT 로딩 비용 회피.
3. **InterService `getLiveContent(compOid, oid)` 신설** — **live 리비전**으로 채운 `CmsContent.DTO` 를 반환한다. 공개 렌더링 경로다.
4. 기존 `getContent` / `getLiveRevision` / `getDraftRevision` / `listRevisions` 는 **그대로 유지**한다. 리비전 원본 접근 경로로 여전히 유효하다.
5. **draft 와 live 를 한 DTO 에 섞지 않는다.** `getContent`/`get` 은 draft, `getLiveContent` 는 live.

### 2.6 공개 계약 (GraphQL · UI)

#### 2.6.1 GraphQL SDL — `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.content.graphqls`

1. `type CmsContent` 에 9개 필드 추가. `input CmsContentInput` 에 9개 필드 추가.
2. `input CmsContentDraftInput` **제거**.
3. `type CmsContentMutation` →
   ```
   add(input: CmsContentInput!): CmsContent
   edit(input: CmsContentInput!): CmsContent
   remove(oid: String!): CmsContent
   ```
   `addWithRevision` / `editWithRevision` **제거**.
4. `type CmsContentQuery` 는 유지 (`get` `list` `listWithPage` `count` `countAll` `revisions`).

#### 2.6.2 GraphQL 컨트롤러 — `CmsContentMutationGqlController`

1. `addWithRevision` / `editWithRevision` → `add` / `edit` 로 교체. `@SchemaMapping(field = "add")` / `(field = "edit")`.
2. `remove` 은 유지한다. 서버 소유 값 주입(회사·사용자)을 위해 `CmsContentGraphQlInput.actor(logged)` 를 사용한다.
3. `CmsContentGraphQlInput`:
   - `createCommand(Input, Actor)` / `updateCommand(Input, Actor)` 추가 — `DraftInput` 대신 `CmsContent.Input` 을 받는다.
   - `draftRevOid` 를 `absent(...)` 목록에서 제거하고, `updateCommand` 에서는 기대값으로 보존, `createCommand` 에서는 부재 확인.
   - `cntStatus` `liveRevOid` `itemStatus` 감사값은 계속 거부.

#### 2.6.3 GraphQL 서비스 — `CmsContentGqlService` / `DefaultCmsContentGqlService`

- `saveWithRevision(DraftDTO)` 제거. `add(CmsContent.DTO)` / `edit(CmsContent.DTO)` 는 `CmService` 기본 경로로 충분하므로 **추가 선언이 필요 없다.** (`GqlService` → `CmService` 상속)

#### 2.6.4 UI — `now-cm/now-cm-webui`

1. `cms.content.gql.query.js`
   - `cmsContentProps` 에 9개 필드 추가.
   - `addWithRevisionCmsContent` / `editWithRevisionCmsContent` → `addCmsContent` / `editCmsContent` 로 교체.
   - 표준 패턴 사용: `cmsContentGql.mutation('add')` / `cmsContentGql.mutation('edit')`. `gql.cm.js` 의 `gqlFactory.mutation(action, inputType = '${capsDomain}Input!')` 기본값이 `CmsContentInput!` 이므로 인자 생략이 맞다.
2. `cms.content.ui.info.js`
   - `CmsContentValidate` 규칙에 `cntBody` required 추가.
   - `CmsContentGrid.itemsInfo` 에 9개 필드의 input·view 항목 추가. **`filter` 를 지정하지 않는다**(검색 불가).
   - `cntBody` 는 textarea 계열 위젯을 사용한다.
3. `now-cm-webui` 의 `dist/` 번들은 **재생성하지 않는다.** 번들 반영은 별도 승인 작업이다.

### 2.7 계층 규칙

1. 서비스 계층이 `JpaRepository` 에 직접 의존하지 않는다(`architecture.md` §Implementation Rules). 잠금·조회 쿼리는 `persistence-jpa` 내부에 둔다.
2. 도메인 규칙(상태 전이·소유권·포인터 소유권·서버 소유 값 강제)은 `service-default` 의 `CmsContentGuard` 에 모은다. `persistence` 는 저장만 담당한다.
3. `now-cms-persistence` SPI 는 **새 메서드를 추가하지 않는다.** draft 리비전 단건 조회는 `CmsContentRevisionRepository.get(oid)` (`CmRepository` 기본 제공) 로 충분하다.
4. `now-cm` 공통 모듈(`now-cm-webui` 제외)은 **수정하지 않는다.**

## 3. 단계별 구현 설계 (5단계)

### Stage 1 — DTO 경계 정합 (`now-cms-cmm`)

| 항목 | 내용 |
| --- | --- |
| 목표 | `CmsContent.DTO` / `Input` 에 9개 필드를 추가하고 `DraftInput` / `DraftDTO` 를 제거한다 |
| 변경 파일 | `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsContent.java` |
| | `now-cms/now-cms-cmm/src/test/java/com/nowone/cms/cmm/dto/CmsContentDraftTest.java` → `CmsContentDtoTest.java` 로 이름·내용 변경 |
| 세부 | ① `DTO`·`Input` 에 9개 필드 + JavaDoc(출처 컬럼 명시) 추가 ② `Input.toDTO()` 갱신 ③ `DraftInput` / `DraftDTO` 제거 ④ `CmsContentDraftTest` 를 `CmsContent.DTO` / `Input` 기준으로 재작성(9개 필드 round-trip, `DraftInput` 없음 확인) |
| 검증 | `:now-cms:now-cms-cmm:compileJava` + `:now-cms:now-cms-cmm:test` |
| 산출물 | `aiworks/working/2026_11/task_m100_98_stage1.md` |
| 완료 조건 | cmm 모듈 테스트 통과. `DraftInput`·`DraftDTO` 잔여 참조 0건 |

### Stage 2 — 쓰기 경로 (서비스·가드·영속성)

| 항목 | 내용 |
| --- | --- |
| 목표 | `add` / `edit` 를 실제 구현으로 복구하고 `saveWithRevision` 을 제거한다 |
| 변경 파일 | `now-cms/now-cms-service/.../CmsContentService.java` |
| | `now-cms/now-cms-service-default/.../impl/DefaultCmsContentService.java` |
| | `now-cms/now-cms-service-default/.../util/CmsContentGuard.java` |
| | `now-cms/now-cms-persistence-jpa/.../CmsContentJPAdapterRepository.java` |
| | 테스트: `DefaultCmsContentServiceTest` · `CmsContentGuardTest` · `CmsContentTransactionIntegrationTest` |
| 세부 | ① `CmsContentService` 에 `saveWithRevision` 제거, `add` / `edit` 에 "항상 새 리비전 1건" 규칙을 JavaDoc 으로 명시 ② `DefaultCmsContentService.add` / `edit` 구현(§2.3 처리 순서) — 기존 `saveWithRevision` 의 잠금·버전 할당·이벤트 로직을 재사용 ③ `CmsContentGuard.validateSaveCommand(CmsContent.DTO)` 로 변경, `resolveTitle` / `resolveSummary` 제거 ④ `CmsContentJPAdapterRepository` 에 "9개 필드는 대응 컬럼이 없고 서비스 계층이 채운다" JavaDoc 추가 ⑤ 테스트 갱신: `add` / `edit` 가 리비전 1건 + 포인터 이동을 만드는지, 동시 저장이 직렬화되는지, 부분 실패 롤백 + 버전 미소비가 유지되는지, `(cnt_oid, version_no)` UNIQUE · `version_no` NOT NULL 위반이 DB 에서 차단되는지 |
| 검증 | `:now-cms:now-cms-service-default:test` + `:now-cms:now-cms-persistence-jpa:test` |
| 산출물 | `aiworks/working/2026_11/task_m100_98_stage2.md` |
| 완료 조건 | 쓰기 규칙 테스트 전체 통과. `saveWithRevision` 잔여 참조 0건. `UNSUPPORTED_OPERATION` 차단이 `add` / `edit` 에 남아 있지 않음 |

### Stage 3 — 읽기 경로 (단건 draft 채움 + InterService live)

| 항목 | 내용 |
| --- | --- |
| 목표 | 단건 조회가 draft 리비전으로 채워지고, InterService 에 live 경로가 생긴다 |
| 변경 파일 | `now-cms/now-cms-service-default/.../impl/DefaultCmsContentService.java` (`get` · `getContent` 오버라이드) |
| | `now-cms/now-cms-inter/.../CmsContentInterService.java` (`getLiveContent` 추가) |
| | `now-cms/now-cms-inter-default/.../impl/DefaultCmsContentInterService.java` |
| | 테스트: `DefaultCmsContentServiceTest` · `DefaultCmsContentInterServiceTest` |
| 세부 | ① `DefaultCmsContentService.get(String oid)` 오버라이드 — `draftRevOid` 로 리비전을 조회해 9개 필드 채움. draft 리비전이 없으면 메타만 반환 ② `getContent(compOid, oid)` 도 동일 규칙 ③ `CmsContentInterService.getLiveContent(compOid, oid)` 추가 — 소유권 검증 후 live 리비전으로 채움. live 가 없으면 본문 미채움 ④ 테스트: `get` 에 본문이 있고 `list` / `listWithPage` 에 본문이 **없음**을 각각 확인. `getLiveContent` 가 live 본문을 반환하고 draft 와 다른지 확인. 미게시 시 본문이 채워지지 않음을 확인 |
| 검증 | `:now-cms:now-cms-service-default:test` + `:now-cms:now-cms-inter-default:test` |
| 산출물 | `aiworks/working/2026_11/task_m100_98_stage3.md` |
| 완료 조건 | 단건/목록 채우기 규칙이 테스트로 고정됨. InterService 5종 계약 성립 |

### Stage 4 — 공개 계약 연결 (GraphQL SDL·컨트롤러·UI)

| 항목 | 내용 |
| --- | --- |
| 목표 | GraphQL 과 UI 가 새 계약을 사용하고 관리자 화면 저장이 되살아난다 |
| 변경 파일 | `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.content.graphqls` |
| | `now-cms/now-cms-graphql-service-default-controller/.../CmsContentMutationGqlController.java` |
| | `now-cms/now-cms-graphql-service-default-controller/.../CmsContentGraphQlInput.java` |
| | `now-cms/now-cms-graphql-service/.../CmsContentGqlService.java` |
| | `now-cms/now-cms-graphql-service-default/.../impl/DefaultCmsContentGqlService.java` |
| | `now-cm/now-cm-webui/.../info/cms/cms.content.gql.query.js` |
| | `now-cm/now-cm-webui/.../info/cms/cms.content.ui.info.js` |
| | 테스트: `CmsContentGqlControllerTest` |
| 세부 | ① SDL 개정(§2.6.1) ② 컨트롤러 `add` / `edit` 교체, `CmsContentGraphQlInput` 의 `createCommand` / `updateCommand` 신설과 `draftRevOid` 기대값 처리(§2.6.2) ③ GraphQL 서비스에서 `saveWithRevision` 제거 ④ UI JS 표준 복원 + props 확장(§2.6.4) ⑤ UI `itemsInfo` 에 9개 필드 추가(`filter` 없음), `cntBody` textarea ⑥ 테스트: `add` / `edit` 입력 위조(상태·포인터·감사값) 거부, 최초 저장에서 `draftRevOid` 존재 시 거부, 수정에서 기대값 충돌 시 거부 |
| 검증 | `:now-cms:now-cms-graphql-service-default-controller:test` + `:now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.cms.graphql.CmsContentGraphQlContractTest"` + `node scripts/export-cms-queries.cjs` |
| 부작용 처리 | 관리자 서버 테스트가 `now-cm-webui` 의 `dist/js/nowjs.*.min.js` 8개를 재생성한다 → **실행 후 `git checkout --` 로 HEAD 복원.** `spotlessApply` 도 범위 밖 파일을 자동 재포맷하므로 동일하게 복원 |
| 산출물 | `aiworks/working/2026_11/task_m100_98_stage4.md` |
| 완료 조건 | SDL ↔ 컨트롤러 계약 일치. UI 쿼리 등록 정상. 등록 쿼리 수 확인. `CmsContentDraftInput` 잔여 참조 0건 |

### Stage 5 — 통합·회귀·문서

| 항목 | 내용 |
| --- | --- |
| 목표 | 전체 회귀를 돌리고 문서를 현행화한다 |
| 변경 파일 | `now-cms/GLOSSARY.md` (§5.2.1 · §5.3.3 · §9) |
| | `aiworks/report/2026_11/task_m100_98_report.md` (신규) |
| | `aiworks/todos/2026_11/todo_20261107.md` 갱신 |
| 세부 | ① now-cms 전체 테스트 ② 관리자 서버 계약 + 스키마 테스트 — **잔존 실패 2건이 기준선과 동일하고 신규 실패 0건**인지 확인 ③ `node scripts/export-cms-queries.cjs` ④ `graphify update .` ⑤ `now-cms/GLOSSARY.md` 현행화 — 저장 경로·DTO 경계·포인터 규칙을 새 계약에 맞게 갱신 ⑥ 최종 결과보고서 작성 |
| 검증 | §4 전체 검증 표 |
| 산출물 | `aiworks/working/2026_11/task_m100_98_stage5.md` + `aiworks/report/2026_11/task_m100_98_report.md` |
| 완료 조건 | §4 의 검증 표가 모두 PASS 또는 사유가 명시됨. 최종 보고서 작성 완료 |

## 4. 검증 계획

| 명령 | 대상 | 기대 결과 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test` | Stage 1 | DTO 9개 필드 round-trip 통과 |
| `./gradlew :now-cms:now-cms-service-default:test` | Stage 2·3 | 쓰기 규칙·읽기 규칙·동시성·롤백 통과 |
| `./gradlew :now-cms:now-cms-persistence-jpa:test` | Stage 2 | UNIQUE · NOT NULL 위반 차단 확인 |
| `./gradlew :now-cms:now-cms-inter-default:test` | Stage 3 | `getLiveContent` 계약 통과 |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | Stage 4 | 입력 위조 거부·계약 통과 |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | Stage 5 | **70건 이상 통과, 실패 0** (기준선 70건) |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.cms.graphql.CmsContentGraphQlContractTest" --tests "com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest"` | Stage 4·5 | 계약 6건 통과. 스키마는 **기존 실패 2건과 동일**하고 신규 실패 0건 |
| `node scripts/export-cms-queries.cjs` | Stage 4·5 | exit 0, 등록 쿼리 수 확인 |
| `git diff --check` / `git status --short` | 매 단계 | 공백 오류 없음. 부작용 파일 복원 확인 |

### 4.1 회귀 판정 기준

- now-cms 테스트는 **기준선 70건이 전부 통과**해야 한다. 신규 실패가 1건이라도 있으면 회귀다.
- 관리자 서버 `CmsGraphqlSchemaTest` 의 **기존 실패 2건**(`webuiQueries_shouldValidateAgainstCmsSchema` — hrGroup 미정의 쿼리 4건, `cmsSchema_shouldDeclareContentDomainOperations` — #75~#82 operation 부재)은 **이번 작업 범위 밖**이며, 실패 내용이 달라지지 않아야 한다. 이 테스트를 축소해 통과시키지 않는다.
- `now-cm-webui` `dist/` 번들은 재생성하지 않는다. 재생성된 경우 HEAD 로 복원하고 보고서에 남긴다.

## 5. 위험 관리와 롤백

| 위험 | 대응 |
| --- | --- |
| `cntTitle` / `cntSummary` 를 실수로 9개에 추가 | Stage 1 리뷰에서 필드 목록 대조. 테스트로 "DTO 9개 필드만 리비전 필드" 확인 |
| `add` / `edit` 복구로 리비전 없는 저장 경로가 열림 | 항상 리비전을 만드는 규칙을 구현하고, 리비전 insert 실패 시 롤백을 테스트로 고정 |
| 9개 필드가 Entity 로 흘러가 검색 오류 | 어댑터 JavaDoc 고정 + UI `itemsInfo` 에 `filter` 미지정 + 스키마 대응표 테스트 |
| `get` 이 본문을 채우면서 목록 경로에 영향 | 단건 전용으로 제한하고 목록 응답에 본문이 없음을 테스트로 확인 |
| `draftRevOid` 허용이 서버 소유 값 원칙을 깨움 | 기대값으로만 사용하고 저장 값은 서버가 덮어쓰는 것을 테스트로 고정 |
| `addWithRevision` 제거로 기존 UI 호출 파손 | UI JS 를 같은 Stage 안에서 함께 갱신. `export-cms-queries.cjs` 로 등록 확인 |
| `spotlessApply` · 관리자 서버 테스트의 부작용으로 범위 밖 파일 변경 | 실행 후 `git checkout --` 로 HEAD 복원. `git status --short` 로 확인하고 보고서에 기록 |
| 테스트 부작용 | `:now-cm:now-cm-gen:test` 전체 실행·루트 `build`/`test` **금지**. GenTest 재실행 금지 |

### 5.1 롤백 원칙

- 승인된 **단계 커밋 단위**로만 되돌린다. `reset --hard` 로 작업 트리를 버리지 않는다.
- 사용자 원본 파일이나 무관한 변경을 `revert` 하지 않는다. #94 커밋(`8dfd3401f` ~ `87570fff5`)은 **건드리지 않는다.**
- DBML 을 바꾸지 않으므로 스키마 롤백이 필요 없다. 코드 롤백은 단계 커밋 역적용으로 충분하다.
- merge · push · PR · 태그 · Issue 종료는 각각 별도 승인을 받는다.

## 6. 이번 구현 결과 및 승인 요청

- **지금까지**: Issue #98 등록, 수행계획 v1 작성·커밋(`4780a0b29`), 수행계획 승인 기록, 구현계획서 v1 작성.
- **미실행**: 소스 수정, GenTest, 커밋·push·merge·Issue 종료. 빌드·테스트는 소스 수정 전이라 **미실행**.
- **현재 상태**: `IMPL_PLAN_DRAFTED`. 승인 항목은 수행계획만 `APPROVED`, 나머지는 `PENDING`.

### 요청할 승인

1. **구현계획서 v1 승인** — §2 목표 계약(DTO 9개 필드 · `add`/`edit` 규칙 · 읽기 규칙 · SDL/UI 계약), §3 의 5단계 구성, §4 검증 계획, §5 위험 대응을 승인해 주십시오.
2. **Stage 1 소스 수정·커밋 허용 범위 명시** — Stage 1 은 `now-cms-cmm` 의 `CmsContent.java` 와 `CmsContentDraftTest` → `CmsContentDtoTest` 변경만 포함합니다. 이 범위 안의 소스 수정과 커밋을 허용해 주십시오.
3. **§1.2 미확정 3건 확정 확인** — (가) 목록 본문 미채움 / (나) 컨트롤러 자체 구현 유지 / (다) `addWithRevision`·`editWithRevision` 제거. 다른 지시가 있으면 반영합니다.
