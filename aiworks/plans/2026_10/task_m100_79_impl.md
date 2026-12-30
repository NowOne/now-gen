# CMS 분류 체계·콘텐츠 분류 매핑 구현 계획서

- GitHub 이슈: [#79](https://github.com/NowOne/now-msa/issues/79)
- 브랜치: `local/task79`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_79.md` (승인 완료)
- 단계 수: 5단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | 분류 계약·트리 유틸 및 persistence 기반 | `CmsConst.Taxon`, `CmsTaxonTree`, `CmsTaxonPath`, SPI/Entity/Repository/Adapter |
| 2 | 서비스 도메인 규칙(트리·순환 방지·리비전 검증) | `CmsTaxonService`, `CmsContentTaxonService`, `DefaultCmsTaxonService`, `DefaultCmsContentTaxonService` |
| 3 | GraphQL·InterService·REST 계약 연결 | graphql service/controller, inter, persistence-rest, `cms.graphqls` |
| 4 | 테스트 및 검증 | 단위·통합·컨트롤러 테스트 + 회귀 |
| 5 | 단계별·최종 보고서 및 문서 반영 | `GLOSSARY.md`, 보고서, todo 갱신 |

---

## 단계 1: 분류 계약·트리 유틸 및 persistence 기반

### 1.1 `now-cms-cmm`

- `CmsConst`에 `Taxon` 중첩 클래스 추가.
  - `MAX_NAME_LENGTH = 250`, `MAX_SLUG_LENGTH = 250`, `MAX_CODE_LENGTH = 60`, `MAX_TYPE_LENGTH = 30`
  - `MAX_TREE_DEPTH = 16`
  - `PATH_SEPARATOR = "/"`
- `CmsTaxonTree` DTO 신규 (`now-cms-cmm/dto`).
  - 필드: `oid`, `compOid`, `taxonType`, `taxonCode`, `taxonName`, `taxonSlug`, `parentOid`, `depth` (Long), `path` (String), `children` (List)
  - `com.nowone.cm.tree.PathNode` 구현: `getId()`→oid, `getParentId()`→parentOid, `getTitle()`→taxonName, `addChild(PathNode)`, `getChildren()`, `clearChildren()`
  - `TreeUtil.toTreeList`가 `PathNode`를 조작하므로 `addChild`/`getChildren`는 가변 리스트를 다룬다.
- `CmsTaxonPath` 유틸 신규 (`now-cms-cmm/util`).
  - `buildPath(List<String> segments)` — `/`로 연결한 경로 문자열
  - `resolveDepth(String path)` — 경로 세그먼트 수
  - `isSelfReference(String oid, String parentOid)`
  - `MAX_TREE_DEPTH` 상한 검증 helper

### 1.2 `now-cms-persistence` (SPI)

`CmsTaxonRepository`에 다음을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listAll(compOid)` | tenant 범위 전체 분류 |
| `listByParent(compOid, parentOid)` | 직계 자식 조회 (null이면 루트) |
| `listByType(compOid, taxonType)` | 타입별 조회 |
| `existsBySlug(compOid, taxonType, taxonSlug, excludeOid)` | slug 중복 사전 검사 |
| `getForUpdate(compOid, oid)` | row lock 조회 |

`CmsContentTaxonRepository`에 다음을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | 콘텐츠 범위 활성 매핑 |
| `listByRevision(compOid, cntOid, revOid)` | 리비전 범위 활성 매핑 |
| `listByTaxon(compOid, taxonOid)` | 분류 범위 활성 매핑 |
| `existsByMapping(compOid, cntOid, revOid, taxonOid, excludeOid)` | 중복 사전 검사 |
| `getForUpdate(compOid, oid)` | row lock 조회 |

### 1.3 `now-cms-persistence-jpa`

- `CmsTaxonEntity`에 DBML 인덱스 반영.
  - `@Index(name="idx_now_cms_taxon_comp_type_slug", columnList="comp_oid,taxon_type,taxon_slug")`
  - `@Index(name="idx_now_cms_taxon_comp_parent", columnList="comp_oid,parent_oid")`
  - `@Index(name="idx_now_cms_taxon_comp_status", columnList="comp_oid,item_status")`
- `CmsContentTaxonEntity`에 DBML 인덱스 반영.
  - `@Index(name="idx_now_cms_cnt_taxon_comp_rev_sort", columnList="comp_oid,cnt_oid,rev_oid,sort_order")`
  - `@Index(name="idx_now_cms_cnt_taxon_comp_taxon_sort", columnList="comp_oid,taxon_oid,sort_order")`
  - `@Index(name="idx_now_cms_cnt_taxon_comp_status", columnList="comp_oid,item_status")`
- `CmsTaxonJPARepository`에 다음을 추가한다.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllByCompOid` (정렬: taxonCode, taxonName, taxonSlug, oid)
  - `findAllByCompOidAndParentOid` (parentOid null이면 루트)
  - `findAllByCompOidAndTaxonType`
  - `countByCompOidAndTaxonTypeAndTaxonSlug`
- `CmsContentTaxonJPARepository`에 다음을 추가한다.
  - `findByCompOidAndOidForUpdate`
  - `findAllActiveByCompOidAndCntOid`
  - `findAllActiveByCompOidAndCntOidAndRevOid`
  - `findAllActiveByCompOidAndTaxonOid`
  - `countByCompOidAndCntOidAndRevOidAndTaxonOid`
- `CmsTaxonJPAdapterRepository`/`CmsContentTaxonJPAdapterRepository`에 SPI 구현 추가.

### 1.4 검증

- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava`
- Entity 인덱스와 DBML 대조
- Repository 쿼리의 tenant 조건 포함 여부 검토

---

## 단계 2: 서비스 도메인 규칙

### 2.1 `now-cms-service`

`CmsTaxonService`에 다음 operation을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByParent(compOid, parentOid)` | 직계 자식 조회 (null이면 루트) |
| `listTree(compOid, rootOid)` | 트리 조회 (`CmsTaxonTree` 목록, DFS pre-order) |
| `listFlat(compOid)` | 평면 조회 (`depth`/`path` 계산 포함) |
| `listByType(compOid, taxonType)` | 타입별 조회 |
| `disable(compOid, oid)` | 비활성화 |
| `enable(compOid, oid)` | 활성화 |
| `move(compOid, oid, parentOid)` | 부모 이동 (순환 검사 포함) |

`CmsContentTaxonService`에 다음 operation을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | 콘텐츠 범위 활성 매핑 |
| `listByRevision(compOid, cntOid, revOid)` | 리비전 범위 활성 매핑 |
| `listByTaxon(compOid, taxonOid)` | 분류 범위 활성 매핑 |
| `connect(compOid, cntOid, revOid, taxonOid, sortOrder)` | 매핑 생성 |
| `unlink(compOid, cntOid, revOid, taxonOid)` | 매핑 해제 (DISABLED 전환) |
| `reorder(compOid, cntOid, revOid, taxonOid, sortOrder)` | 정렬 순서 변경 |

### 2.2 `now-cms-service-default`

`DefaultCmsTaxonService` 구현:

**`add`**
1. 필수값 검증 (`compOid`, `taxonName`).
2. slug 중복 검사 (`existsBySlug`) → 중복이면 `ALREADY_REGISTERED_VALUE`.
3. 부모 검증: 부모가 있으면 tenant 일치(`ACCESS_DENIED`), `item_status='ENABLED'`(`INVALID_STATUS`).
4. 저장.

**`edit`**
1. 기존 행 조회 (없으면 `DATA_NOT_FOUND`).
2. slug 중복 검사(자기 자신 제외).
3. 부모 변경 판정 → 변경 시 `move` 경유.
4. 저장.

**`move(compOid, oid, parentOid)`**
1. 대상 `getForUpdate`로 row lock 조회.
2. 자기 참조(`parentOid == oid`) → `INVALID_STATUS`.
3. 새 부모 조회 → tenant 일치·활성 상태 검증.
4. **순환 검사**: 대상에서 부모 방향으로 올라가며 조상 OID 집합을 구성하고, 새 부모 OID가 그 집합에 있으면 `INVALID_STATUS`.
5. `parent_oid` 갱신.

**`listTree(compOid, rootOid)`**
1. tenant 범위 전체 분류를 `listAll`로 조회.
2. `CmsTaxonTree`로 변환.
3. `TreeUtil.toTreeList`로 트리 조립. 사이클이 있으면 catch 후 **사이클 노드를 루트로 강등**한 뒤 재시도.
4. DFS pre-order로 평탄화하고 형제 정렬(§5.6 규칙: `taxon_code` → `taxon_name` → `taxon_slug` → `oid`) 적용.
5. 각 노드에 `depth`/`path` 계산.

**`listFlat(compOid)`**
1. `listAll` 조회 → `CmsTaxonTree` 변환.
2. `depth`/`path` 계산. (부모 체인을 따라 계산)

**`disable`/`enable`**: `item_status` 전환.

`DefaultCmsContentTaxonService` 구현:

**`connect`**
1. 필수값 검증 (`compOid`, `cntOid`, `revOid`, `taxonOid`).
2. 콘텐츠 조회 → 미존재 `DATA_NOT_FOUND`, tenant 불일치 `ACCESS_DENIED`.
3. 리비전 조회 (`revisionRepository.listByContent`) → 미존재 `DATA_NOT_FOUND`, tenant/콘텐츠 불일치 `ACCESS_DENIED`.
4. 분류 조회 → 미존재 `DATA_NOT_FOUND`, tenant 불일치 `ACCESS_DENIED`.
5. 중복 검사 (`existsByMapping`) → 활성 중복이면 `ALREADY_REGISTERED_VALUE`.
6. 비활성 매핑이 있으면 재활성화, 없으면 신규 생성(`sort_order` 기본 0).

**`unlink`**: 매핑 조회 → `item_status='DISABLED'` 전환.

**`reorder`**: 매핑 조회 → `sort_order` 갱신.

### 2.3 검증

- `./gradlew :now-cms:now-cms-service:compileJava :now-cms:now-cms-service-default:compileJava`
- 서비스 단위 테스트:
  - slug 중복 거부, 필수값 누락, 길이 초과
  - 부모 tenant 불일치·비활성·자기 참조·**자손(순환) 거부**
  - 이동 시 `parent_oid` 갱신, 이동이 콘텐츠 상태에 영향을 주지 않음
  - 트리 조립: DFS pre-order, 형제 정렬 규칙, `depth`/`path` 계산, 고아 노드 처리, DB 사이클 방어 처리
  - 매핑: 리비전 미존재, 다른 콘텐츠의 리비전, tenant 불일치(분류·콘텐츠·리비전), 중복 거부, 해제 후 재연결, 정렬 변경

---

## 단계 3: GraphQL·InterService·REST 계약 연결

### 3.1 GraphQL

- `CmsTaxonGqlService`에 operation 추가:
  - `get(compOid, oid)`, `listByParent(compOid, parentOid)`, `listTree(compOid, rootOid)`, `listFlat(compOid)`, `listByType(compOid, taxonType)`
  - `disable(compOid, oid)`, `enable(compOid, oid)`, `move(compOid, oid, parentOid)`
- `CmsContentTaxonGqlService`에 operation 추가:
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `listByRevision(compOid, cntOid, revOid)`, `listByTaxon(compOid, taxonOid)`
  - `connect(compOid, cntOid, revOid, taxonOid, sortOrder)`, `unlink(compOid, cntOid, revOid, taxonOid)`, `reorder(compOid, cntOid, revOid, taxonOid, sortOrder)`
- `DefaultCmsTaxonGqlService`/`DefaultCmsContentTaxonGqlService`에 구현 (서비스 위임).
- `CmsTaxonQueryGqlController`/`CmsTaxonMutationGqlController`에 필드 매핑 추가.
- `CmsContentTaxonQueryGqlController`/`CmsContentTaxonMutationGqlController`에 필드 매핑 추가.
  - tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입. `comp_oid` 클라이언트 입력은 무시.
- `cms.graphqls`에 `CmsTaxon`/`CmsTaxonTree`/`CmsContentTaxon` 타입, input, query/mutation/pageResult 타입과
  `Query.cmsTaxon`/`Query.cmsContentTaxon`/`Mutation.cmsTaxon`/`Mutation.cmsContentTaxon` 연결 추가.

### 3.2 InterService

- `CmsContentInterService`에 다음 capability 추가:
  - `listTaxons(compOid, cntOid)`
  - `listTaxonsByRevision(compOid, cntOid, revOid)`
  - `listTaxonContents(compOid, taxonOid)`
  - `getTaxonTree(compOid, rootOid)`
- `DefaultCmsContentInterService`에 구현 (서비스 위임).

### 3.3 persistence REST

- `CmsTaxonRestRepository`에 SPI 구현 추가, `CmsTaxonRestRepositoryController`에 대응 endpoint 쌍 추가.
- `CmsContentTaxonRestRepository`에 SPI 구현 추가, `CmsContentTaxonRestRepositoryController`에 대응 endpoint 쌍 추가.

### 3.4 검증

- controller/inter delegation 테스트
- `./gradlew :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-webmvc-server:compileJava`

---

## 단계 4: 테스트 및 검증

### 4.1 테스트 작성

- `CmsTaxonPathTest` (`now-cms-cmm`) — 경로 조립·깊이 계산·자기 참조·깊이 상한.
- `DefaultCmsTaxonServiceTest` (`now-cms-service-default`) — 트리 규칙·순환 방지·정렬·depth/path 계산.
- `DefaultCmsContentTaxonServiceTest` (`now-cms-service-default`) — 리비전 검증·중복 방지·해제/재연결·정렬.
- `CmsTaxonPersistenceTest` (`now-cms-persistence-jpa`) — tenant 범위 조회·타입별 조회·직계 자식·row lock·중복 검사.
- `CmsTaxonGqlControllerTest` (`now-cms-graphql-service-default-controller`) — 서버 소유 tenant 주입.
- `DefaultCmsContentInterServiceTest` (`now-cms-inter-default`) — 분류 capability 위임 추가.

### 4.2 회귀 검증

- 기존 CMS 테스트 전체 수행(#74~#78 회귀 확인).
- `git diff --check`
- `graphify update .`

### 4.3 명령

- 13개 모듈 `compileJava`
- `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test`

`:now-cm:now-cm-gen:test` 전체 실행 금지.

---

## 단계 5: 보고서 및 문서 반영

- `now-cms/GLOSSARY.md`에 확정된 분류 트리·매핑 정책을 반영한다.
  - §5.8 분류(Taxon) 트리와 콘텐츠 분류 매핑 신설.
  - §13.2 검증 표에 `Taxon` 행 추가.
  - §15 미결정 질문 추가(고아 분류 처리, slug 중복 DB 강제 부재, 분류 slug 유일성 계약).
- `aiworks/working/2026_10/task_m100_79_stage{N}.md` 단계별 완료보고서 작성 → 승인 요청.
- `aiworks/report/2026_10/task_m100_79_report.md` 최종 결과보고서 작성.
- `aiworks/todos/2026_10/todo_20261026.md` #79 상태 갱신.
- `git commit`과 `gh issue close 79`은 각각 작업지시자 승인 후 수행한다.
