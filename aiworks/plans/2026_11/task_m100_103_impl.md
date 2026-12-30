# CMS 분류 체계·콘텐츠 분류 매핑 구현 구현계획서

## 1. 승인 상태와 본 문서의 위치

- 수행계획서: [task_m100_103.md](task_m100_103.md) v1 — **승인 완료(2026-11-09)**. 확정 사항은 수행계획서 §11 에 기록한다.
- 구현계획서: 본 문서 v1 — **승인 대기**.
- Issue: [#103](https://github.com/NowOne/now-msa/issues/103) / 마일스톤 `V1.0.0` (= `m100`) / 브랜치 `local/task103` (기준 `8ddbe9e26` = `local/devel`)
- 작업 유형 / 위험도: `NEW_FEATURE` + `DATABASE` + `ARCHITECTURE` + `TEST` / `HIGH`
- Task Tiering: **Full Task (HIGH)** — 4단계로 나누고 **매 Stage 완료 시마다 승인**을 받는다.
- 실행 모드: **INTERACTIVE**. 각 Stage 는 개별 승인을 받아 진행한다.
- Task Tiering 규칙에 따라 **소스 수정·커밋은 Stage 1 승인 후부터** 수행한다.

### 1.1 확정된 설계 결정 (수행계획서 §11)

| # | 확정 내용 |
|---|---|
| D1 | `now_cms_taxon` 은 **저장형**(`full_path` + `node_depth` + `sort_order`). DBML 과 엔티티에 이미 존재하므로 **문서( GLOSSARY §5.8 · `CmsConst.Taxon`)만 현행화**한다 |
| D2 | 순환 방지는 `full_path` prefix 비교(O(1)) |
| D3 | 형제 정렬은 `sort_order` 컬럼 |
| D4 | `full_path` 는 OID 구조 경로 |
| D5 | `node_depth` 는 **DBML 을 `INT` 로 정정**(사용자가 이미 반영·Stage 1 에서 승계). 엔티티 `Integer` 와 정합되어 **JPA 컬럼 재선언 불필요 · `now-cm` 무수정** |
| D6 | slug 유일성은 서비스 사전 검사만. DB UNIQUE 추가 없음 |
| D7 | `taxon_type` 은 길이 30 이내 자유 입력. 화이트리스트 없음 |
| D8 | 매핑 `rev_oid` 는 실제 리비전이어야 한다 (`DATA_NOT_FOUND` / `ACCESS_DENIED`) |
| D9 | 매핑 중복 차단 · `DISABLED` 해제 · 멱등 재연결 |
| D10 | 분류 변경은 콘텐츠를 재작성하지 않는다 |
| D11 | 단일 tenant 처리 |
| D12 | GraphQL `listByParent`·`listTree` + 매핑 `connect`·`unlink`·`reorder`·`listByTaxon` |
| D13 | `CmsTaxonTree`·`CmsTaxonPath` 는 미사용(Stage 1 에서 참조 정리) |
| D14 | `CmsTaxonGuard`·`CmsContentTaxonGuard` 규칙 계층 신설 |
| D15 | 저장형 prefix 조회 + DFS 전위 순회(게시판 재사용) |
| D16 | 대상 분류 row lock 으로 직렬화 |
| D17 | CMS 서버 `dbquery` 기존 리소스 사용 |

### 1.2 Stage 1 착수 전 확정 필요 항목

**`full_path` 길이 (수행계획서 §11.3)** — 기본안 **(a) DBML 을 `VARCHAR(500)` 으로 정정**한다.

- 근거: `now_cms_board.full_path` 는 DBML `VARCHAR(500)` = 엔티티 `length=500` 로 이미 정합. taxon 만 1000 이다. 최대 깊이 16 × OID 29자(`NOW`+base32 26) × 구분자 1 = **최대 480자**로 500 안에 들어온다. "DBML 을 코드에 맞춘다"는 D5 정정과 일관되고 `now-cm` 무수정이다.
- (a) 채택 시 Stage 1 에서 `docs/db/dbml/cms.dbml` 의 `now_cms_taxon.full_path` → `VARCHAR(500)`, `CmsConst.Taxon.MAX_FULL_PATH_LENGTH` → 500, `CmsTaxonTreePath` 의 길이 기준 → 500 을 함께 반영한다.
- (b) 원하면 taxon 엔티티 `full_path` 재선언(`length=1000`)으로 전환하며 **JPA 재선언 우선 동작을 Stage 1 에서 실증**해야 한다. 이 경우 D5 를 재승인한다.

## 2. 단계 구성 (4단계)

| Stage | 제목 | 산출물 | 핵심 검증 |
| --- | --- | --- | --- |
| **1** | 스키마 정합 + 규칙 계층 + 분류 트리 서비스 | DBML 정합, `CmsTaxonGuard`·`CmsContentTaxonGuard`, `DefaultCmsTaxonService` 규칙, `listByParent`·`listTree`, persistence 조회 | H2 DDL 컬럼·인덱스, 순환 거부, 경로·깊이 재계산, slug 중복 |
| **2** | 콘텐츠-분류 매핑 서비스 | `DefaultCmsContentTaxonService` 의 `connect`·`unlink`·`reorder`·`listByTaxon`, persistence 조회 | 리비전 귀속 검증, 중복·멱등 재연결, 정렬 결정성, 재작성 비발생 |
| **3** | GraphQL 계약 + UI 쿼리 | SDL operation, gql 서비스·컨트롤러, UI JS 쿼리 등록 | SDL↔컨트롤러 1:1, 관리자 서버 스키마 테스트 |
| **4** | 문서 현행화 + 회귀 검증 + 최종 보고 | GLOSSARY §5.8 현행화, `CmsConst` 정정, 회귀, 최종 결과보고서 | now-cms 회귀, `spotlessCheck`, `graphify update .` |

Stage 4 는 소스 변경이 최소하고 최종 정리 성격이므로 **3단계 완료 후 한 번에** 처리한다. 승인 요청은 Stage 마다 한다.

## 3. Stage 1 — 스키마 정합 + 규칙 계층 + 분류 트리 서비스

### 3.1 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `docs/db/dbml/cms.dbml` | ① **사용자 미커밋 변경 승계**: `now_cms_taxon.node_depth` · `now_cms_board.node_depth` `BIGINT → INT` (원저자 변경, 되돌리지 않음). ② `now_cms_taxon.full_path` → `VARCHAR(500)` (§1.2 (a) 채택 시) |
| `now-cms/now-cms-cmm/.../constant/CmsConst.java` | `CmsConst.Taxon` 클래스 주석을 **저장형 기준**으로 현행화(U2). `MAX_FULL_PATH_LENGTH` → 500 (§1.2 (a)). `PATH_SEPARATOR` 유지 |
| `now-cms/now-cms-cmm/.../util/CmsTaxonTreePath.java` | 길이 기준을 500 으로 정합. 저장 경로 검증 규칙(세그먼트 50자·공백 금지·중복 금지) 유지 |
| `now-cms/now-cms-cmm/.../util/CmsTaxonPath.java` | D13 — 슬러그 표시 경로가 더 필요 없으므로 **삭제**. 참조 0건임을 커밋 전에 재확인한다 |
| `now-cms/now-cms-cmm/.../dto/CmsTaxonTree.java` | D13 — 조회 시 계산 트리 DTO 이며 참조 0건. **삭제**. `TreeUtil`·`PathNode` 참조도 함께 정리한다 |
| `now-cms/now-cms-persistence/.../CmsTaxonRepository.java` | slug 중복 조회 `Optional<CmsTaxon.DTO> findByTaxonTypeAndTaxonSlug(String taxonType, String taxonSlug)` · 자손 prefix 조회 `List<CmsTaxon.DTO> findDescendantsByFullPathStartingWith(String fullPathPrefix)` |
| `now-cms/now-cms-persistence-jpa/.../entity/CmsTaxonEntity.java` | DBML 인덱스 4종 `@Index` 선언 반영 (`CmsBoardEntity` 와 동일 패턴). `full_path`·`node_depth` 는 D5 정정으로 상속 매핑이 DBML 과 정합되므로 **재선언하지 않는다** |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsTaxonJPARepository.java` | slug 중복 조회 쿼리 · 자손 prefix 조회 쿼리 추가 |
| `now-cms/now-cms-persistence-jpa/.../CmsTaxonJPAdapterRepository.java` | 위 쿼리 어댑터 구현 |
| `now-cms/now-cms-service-default/.../util/CmsTaxonGuard.java` | **신규** — slug 길이·`taxon_type` 길이·`taxon_name` 길이·`taxon_code` 길이·깊이 상한 검증 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsTaxonService.java` | slug 중복 검사(조합 기준) · 깊이 상한 검증 · `listByParent(parentOid)` · `listTree(rootOid)` 추가. `changeParentOrder`·`changeUseYn` 는 기존 base 위임 유지 |
| `now-cms/now-cms-service/.../CmsTaxonService.java` | `listByParent`·`listTree` 선언 |
| `now-cms/now-cms-persistence-jpa/src/test/.../CmsTaxonSchemaBaselineTest.java` | **신규** — H2 DDL 컬럼 타입·길이·인덱스 검증 |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsTaxonServiceTest.java` | **신규** — 순환 거부·경로·깊이 재계산·slug 중복·멱등·깊이 상한 |
| `now-cms/now-cms-cmm/src/test/.../CmsTaxonTreePathTest.java` | **신규** — 저장 경로 검증 규칙 |

### 3.2 규칙 상세

**slug 중복 검사 (D6)** — 조합 기준 `(comp_oid, taxon_type, taxon_slug)`. D11(단일 tenant)에 따라 `comp_oid` 는 **저장 속성**이며 스코핑에 쓰지 않는다. 따라서 실제 검사 기준은 **`(taxon_type, taxon_slug)`** 이다.

- `taxon_slug` 가 null/공백이면 검사를 건너뛴다.
- 자기 자신은 중복이 아니다(수정 시 자기 제외).
- 중복 시 `ALREADY_REGISTERED_VALUE` (`taxonSlug`).
- 조회 쿼리는 `taxon_type` + `taxon_slug` 로 `findByTaxonTypeAndTaxonSlug` 를 사용하고, 서비스에서 `comp_oid` 가 다르면 중복이 아니므로 **단일 tenant 전제에서 그대로 중복으로 판정**한다.

> **주의**: `comp_oid` 를 스코핑에 쓰지 않으므로 같은 slug 를 다른 회사가 쓸 수 없다는 보장은 없다. 이는 D11(단일 tenant)의 필연적 결과이며 잔여 위험으로 보고한다.

**깊이 상한 (D4)** — 최대 깊이 16. `CmsConst.Taxon.MAX_TREE_DEPTH` 상수 사용. 게시판(§5.7)이 `CmsBoardGuard.validateDepth(fullPath)` 로 검증하는 것과 동일 패턴이다.

- 추가 시 `processAdd` 결과의 `nodeDepth` 로 검증한다.
- 이동 시 `processChangeParentOrder` 의 `onCheck` 에서 검증한다. 게시판의 자손 MAX_DEPTH 사전 검증(카운트 조회) 패턴을 그대로 따른다.

**`listByParent(parentOid)` (D15)** — `findByParentOid(normalizedParent)` 로 직계 자식을 조회한다. `parentOid` 가 null/공백이면 루트.

**`listTree(rootOid)` (D15)** — 게시판(`DefaultCmsBoardService.listTree`)와 **동일한 알고리즘**을 사용한다.

1. `rootOid` 가 null/공백이면 `listByParent(null)` 로 루트 목록을 얻고, 아니면 해당 분류 1건을 루트로 삼는다.
2. 루트의 `fullPath` 로 자손을 prefix 조회한다(`findDescendantsByFullPathStartingWith`).
3. `parentOid` 로 묶어 형제 목록을 만든다.
4. DFS 전위 순회로 평탄화한다. 형제 정렬은 `sortOrder` → `oid` 오름차순(게시판과 동일).

**순환 방지 (D2)** — `processChangeParentOrder` → base `validateTreeMove` 가 이미 자기 참조·자손 지정을 거부한다(`full_path` prefix 기반). 게시판과 **동일한 베이스 구현**이므로 별도 코드를 쓰지 않는다. 게시판과 달리 게시판의 `move` 는 `changeParentOrder` 로 위임하지만, 분류는 `changeParentOrder` 자체가 공개 계약이므로 그대로 쓴다.

### 3.3 Stage 1 검증

| 명령 | 판정 |
| --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test` | 신규 테스트 + 기존 전부 통과, 실패 0 |
| `./gradlew :now-cms:now-cms-service-default:spotlessCheck` | 통과 |
| H2 DDL 확인 | `now_cms_taxon` 의 `node_depth` 가 `integer`, `full_path` 가 `varchar(500)` 이고 인덱스 4종이 생성됨을 `CmsTaxonSchemaBaselineTest` 로 확인 |

- **`CmsTaxonPath`·`CmsTaxonTree` 삭제 전 참조 0건 재확인**을 한다. `grep` 결과가 0이 아니면 삭제를 보류하고 보고한다.
- `:now-cm:now-cm-gen:test` 전체 실행 · 루트 `build`/`test` 는 **금지**한다.

## 4. Stage 2 — 콘텐츠-분류 매핑 서비스

### 4.1 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-persistence/.../CmsContentTaxonRepository.java` | `Optional<CmsContentTaxon.DTO> findByCntOidAndRevOidAndTaxonOid(String cntOid, String revOid, String taxonOid)` · `List<CmsContentTaxon.DTO> findByCntOidAndRevOid(String cntOid, String revOid)` · `List<CmsContentTaxon.DTO> findActiveByTaxonOid(String taxonOid)` |
| `now-cms/now-cms-persistence-jpa/.../entity/CmsContentTaxonEntity.java` | DBML 인덱스 3종 `@Index` 선언 반영 |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsContentTaxonJPARepository.java` | 위 쿼리 추가 |
| `now-cms/now-cms-persistence-jpa/.../CmsContentTaxonJPAdapterRepository.java` | 위 쿼리 어댑터 구현 |
| `now-cms/now-cms-service-default/.../util/CmsContentTaxonGuard.java` | **신규** — `rev_oid` 필수 · 정렬 값 음수 금지 · 필수값 검증 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsContentTaxonService.java` | `connect`·`unlink`·`reorder`·`listByTaxon` 구현. `add`·`edit`·`remove` 는 도메인 operation 으로 위임(게시판 매핑과 동일) |
| `now-cms/now-cms-service/.../CmsContentTaxonService.java` | `connect`·`unlink`·`reorder`·`listByTaxon` 선언 |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentTaxonServiceTest.java` | **신규** — 리비전 귀속·중복·멱등 재연결·정렬 결정성·재작성 비발생 |

### 4.2 규칙 상세

게시판 매핑(`DefaultCmsContentBoardService`)을 **모델로 그대로 따른다.**

| operation | 시그니처 | 동작 |
| --- | --- | --- |
| `connect` | `(String cntOid, String revOid, String taxonOid, Long sortOrder)` | 콘텐츠 잠금(`getForUpdate`) → 리비전 검증 → 분류 검증 → 기존 매핑 조회. `ENABLED` 면 `ALREADY_REGISTERED_VALUE`, `DISABLED` 면 **같은 행을 재활성화**(멱등 connect), 없으면 신규 생성 |
| `unlink` | `(String cntOid, String revOid, String taxonOid)` | 물리 삭제 없이 `item_status='DISABLED'` 전환 |
| `reorder` | `(String cntOid, String revOid, String taxonOid, Long sortOrder)` | 단건 정렬 값 수정. `sortOrder` 필수·음수 금지 |
| `listByTaxon` | `(String taxonOid)` | 분류의 활성 매핑을 정렬 값·등록 시각·OID 오름차순으로 조회 |

**리비전 귀속 검증 (D8)**

1. `rev_oid` 는 필수다. 없으면 `REQUIRED_ERROR`.
2. `CmsContentRevisionRepository` 로 해당 리비전을 조회한다. 없으면 `DATA_NOT_FOUND` (`revOid`).
3. 리비전의 `cntOid` 가 `cntOid` 와 다르면 `ACCESS_DENIED` (`revOid`).
4. 콘텐츠 자체가 없으면 `DATA_NOT_FOUND` (`cntOid`).

**분류 검증 (D8 + 게시판 매핑 대응)**

- 분류가 없으면 `DATA_NOT_FOUND` (`taxonOid`).
- 분류가 `ENABLED` 가 아니면 `INVALID_STATUS` (`itemStatus`). (게시판 매핑이 활성 게시판을 요구하는 것과 동일)

**재작성 비발생 (D10)** — 매핑 쓰기는 `now_cms_cnt_taxon` 만 변경한다. `now_cms_cnt` 의 `live_rev_oid`·`cnt_status` 를 읽거나 쓰지 않는다. Stage 2 테스트에서 분류 변경·매핑 변경 후 두 값과 리비전 수가 불변임을 재조회로 확인한다.

**정렬 (D9)** — `sort_order` 는 콘텐츠·리비전 범위에서 결정적이다. `connect` 에 `sortOrder` 가 없으면 기존 값을 유지하고, 신규면 0. `listByTaxon` 결과는 `sortOrder` → `insertTime` → `oid` 오름차순이다.

### 4.3 Stage 2 검증

| 명령 | 판정 |
| --- | --- |
| `./gradlew :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test` | 신규 + 기존 통과, 실패 0 |
| `./gradlew :now-cms:now-cms-service-default:spotlessCheck` | 통과 |

- `now-cms` 전체 회귀는 Stage 4 에서 수행한다.

## 5. Stage 3 — GraphQL 계약 + UI 쿼리

### 5.1 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-mvc-server/now-admin-mvc-server/.../graphqlall/cms/cms.taxon.graphqls` | `CmsTaxonQuery` 에 `listByParent(parentOid: String): [CmsTaxon]` · `listTree(rootOid: String): [CmsTaxon]` 추가 |
| `now-mvc-server/now-admin-mvc-server/.../graphqlall/cms/cms.contenttaxon.graphqls` | `CmsContentTaxonQuery` 에 `listByTaxon(taxonOid: String!): [CmsContentTaxon]` 추가. `CmsContentTaxonMutation` 에 `connect(cntOid: String!, revOid: String!, taxonOid: String!, sortOrder: Long): CmsContentTaxon` · `unlink(cntOid: String!, revOid: String!, taxonOid: String!): CmsContentTaxon` · `reorder(cntOid: String!, revOid: String!, taxonOid: String!, sortOrder: Long!): CmsContentTaxon` 추가 |
| `now-cms/now-cms-graphql-service/.../CmsTaxonGqlService.java`·`CmsContentTaxonGqlService.java` | operation 선언 |
| `now-cms/now-cms-graphql-service-default/.../DefaultCmsTaxonGqlService.java`·`DefaultCmsContentTaxonGqlService.java` | 위임 구현 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsTaxonQueryGqlController.java`·`CmsContentTaxonMutationGqlController.java`·`CmsContentTaxonQueryGqlController.java` | `@SchemaMapping` 매핑 |
| `now-cm/now-cm-webui/.../base/info/cms/cms.taxon.gql.query.js`·`cms.contenttaxon.gql.query.js` | 신규 쿼리 등록 |
| `now-cms/now-cms-graphql-service-default-controller/src/test/.../CmsTaxonGqlControllerTest.java` | **신규** — SDL↔컨트롤러 매핑 검증 |

### 5.2 규칙 상세

- **게시판 매핑 GraphQL 계약과 대칭**으로 명명한다(`connect`·`unlink`·`reorder`·`listByTaxon`).
- SDL 변경은 **공개 GraphQL 계약 변경**이므로 Stage 3 승인 범위에 포함된다.
- `CmsGraphqlSchemaTest` 의 잔존 실패 1건(`issue` operation 부재, #106 범위 밖)은 **baseline 과 동일**해야 한다. 신규 실패가 생기면 Stage 3 을 통과로 볼 수 없다.
- **UI `dist/` 번들은 재생성하지 않는다.** (AGENTS.md 금지 항목)
- 관리자 서버 테스트는 `now-cm-webui` 의 `dist/js/nowjs.*.min.js` 8개를 재생성하는 부작용이 있으므로, 실행 후 `git checkout -- now-cm/now-cm-webui/` 로 복원한다.

### 5.3 Stage 3 검증

| 명령 | 판정 |
| --- | --- |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | 통과, 실패 0 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*CmsGraphqlSchemaTest*"` | 잔존 실패가 baseline 1건과 동일, 신규 실패 0 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test` | 잔존 실패가 baseline 과 동일 |

## 6. Stage 4 — 문서 현행화 + 회귀 검증 + 최종 보고

### 6.1 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/GLOSSARY.md` | §5.8.1(저장형 컬럼 존재·형제 정렬 `sort_order`) · §5.8.2(경로·깊이 저장 방식) · §5.8.3(순환 방지 prefix 비교·row lock) · §5.8.4(slug 유일성) · §5.8.5(`taxon_type`) · §5.8.6(매핑 규칙) · §5.8.7(재작성 정책) · §5.8.8(조회 계약) 현행화. §13 검증 기록 · §14 계약 공백 · §15 미결 질문(Q12 slug UNIQUE) 갱신 |
| `now-cms/GLOSSARY.md` §5.7 | 게시판 절은 변경하지 않는다. 단 `now_cms_board.node_depth` 의 DBML 타입 정정을 §5.7.8 에 한 줄 기록한다 |
| `aiworks/plans/2026_11/task_m100_103.md` · `_impl.md` | 진행 기록 반영 |
| `aiworks/working/2026_11/task_m100_103_stage{1..4}.md` | 단계별 완료보고서 |
| `aiworks/report/2026_11/task_m100_103_report.md` | 최종 결과보고서 |
| `aiworks/todos/2026_11/todo_20261109.md` | #103 행 최종 상태 갱신 |

### 6.2 Stage 4 검증 (최종)

| 명령 | 판정 |
| --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default:test :now-cms:now-cms-graphql-service-default-controller:test` | **전부 통과, 실패 0**. 기준선 261건 + 신규 통과 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*CmsGraphqlSchemaTest*"` | 잔존 실패 baseline 1건과 동일, 신규 실패 0 |
| `./gradlew :now-cms:now-cms-cmm:spotlessCheck :now-cms:now-cms-persistence-jpa:spotlessCheck :now-cms:now-cms-service-default:spotlessCheck :now-cms:now-cms-graphql-service-default:spotlessCheck :now-cms:now-cms-graphql-service-default-controller:spotlessCheck` | 통과 |
| `git status --short` | `now-cm-webui` `dist/` 변경 없음 |
| `graphify update .` | 실행 후 그래프 갱신. **설치되어 있으면** 실행하고, 없으면 "미실행"으로 보고 |

## 7. 검증 경로 요약 (수락 조건 ↔ Stage ↔ 명령)

| 수락 조건 | Stage | 검증 |
| --- | --- | --- |
| 1 DBML↔엔티티↔코드 정합 | 1 | `CmsTaxonSchemaBaselineTest` (H2 DDL) |
| 2 GLOSSARY §5.8 현행화 | 4 | 정적 대조 + §13 검증 기록 |
| 3 순환 방지 | 1 | `DefaultCmsTaxonServiceTest` — 자기 참조·자손 지정 거부, DB 무변경 |
| 4 경로·깊이 자손 재계산 | 1 | 동일 테스트 — 이동 후 자손 `fullPath`·`nodeDepth` 일관, 깊이 초과 롤백 |
| 5 동일 부모 멱등 | 1 | 동일 테스트 |
| 6 slug 유일성 | 1 | 동일 테스트 — `ALREADY_REGISTERED_VALUE`, `taxon_type` 별 허용, null 스킵 |
| 7 `taxon_type` 규칙 | 1 | `CmsTaxonGuard` 단위 테스트 |
| 8 리비전 귀속 | 2 | `DefaultCmsContentTaxonServiceTest` — `DATA_NOT_FOUND`·`ACCESS_DENIED` |
| 9 중복·멱등 재연결 | 2 | 동일 테스트 |
| 10 매핑 정렬 결정성 | 2 | 동일 테스트 |
| 11 재작성 비발생 | 2 | 동일 테스트 — `liveRevOid`·`cntStatus`·리비전 수 불변 |
| 12 트리 조회 결정성 | 1 | `listByParent` 직계성 · `listTree` DFS 전위 · 형제 `sortOrder`→`oid` |
| 13 계층 계약 일치 | 3 | `CmsTaxonGqlControllerTest` + SDL↔컨트롤러 1:1 |
| 14 회귀 없음 | 4 | now-cms 전체 + 관리자 서버 |
| 15 절차 준수 | 전체 | diff 검토, 승인 이력 |
| 16 금지 명령 미실행 | 전체 | 실행 명령 목록 기록 |

## 8. 위험 및 복구

- **Stage 1 의 `CmsTaxonPath`·`CmsTaxonTree` 삭제**는 참조 0건 확인 후에만 한다. 참조가 있으면 삭제하지 않고 보고한다.
- **`full_path` 길이 결정(§1.2)** 이 (a)/(b) 에 따라 Stage 1 파일 목록이 달라진다. (a) 채택이 기본안이다.
- **slug 동시 중복**(D6)과 **매핑 동시 중복**(D9)은 DB UNIQUE 부재로 완전 방어가 불가하다. 최종 보고서의 잔여 위험으로 기록한다.
- 롤백 단위 = Stage 커밋. `reset --hard` 로 되돌리지 않고 `git revert` 를 쓴다.
- `spotlessApply` 실행 후 범위 밖 파일 변경을 `git checkout --` 로 복원한다.
- 관리자 서버 테스트 후 `now-cm-webui` `dist/` 재생성분을 `git checkout -- now-cm/now-cm-webui/` 로 복원한다.

## 9. 승인 요청

- **구현계획서 v1 승인**을 요청한다. 승인 범위는 §2 단계 구성(4단계) · §3~§6 각 Stage 의 변경 파일과 검증 명령 · §7 검증 경로 · §8 위험·복구다.
- **Stage 1 소스 수정·커밋 허용 범위**를 함께 지정해 달라. Stage 1 은 §3.1 의 파일만 변경하고 커밋한다. **사용자 미커밋 DBML 변경(`node_depth` `BIGINT → INT`)의 승계가 포함된다.**
- §1.2 `full_path` 길이 결정이 (a) DBML 500 정합으로 확정되는지 함께 지시해 달라. (b) 를 원하면 D5 재승인이 필요하다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후 별도 승인 항목이다.
