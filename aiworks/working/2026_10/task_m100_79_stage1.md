# CMS 분류 체계·콘텐츠 분류 매핑 구현 단계 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#79](https://github.com/NowOne/now-msa/issues/79) `[CMS] 분류 체계·콘텐츠 분류 매핑 구현`
- 브랜치: `local/task79`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_79.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_79_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: 분류 계약·트리 유틸 및 persistence 기반

**`now-cms-cmm`**

- `CmsConst`에 `Taxon` 중첩 클래스 추가.
  - `MAX_NAME_LENGTH = 250`, `MAX_SLUG_LENGTH = 250`, `MAX_CODE_LENGTH = 60`, `MAX_TYPE_LENGTH = 30`
  - `MAX_TREE_DEPTH = 16`, `PATH_SEPARATOR = "/"`
- `CmsTaxonTree` DTO 신규 (`now-cms-cmm/dto`).
  - 필드: `oid`, `compOid`, `taxonType`, `taxonCode`, `taxonName`, `taxonSlug`, `parentOid`, `depth` (Long), `path` (String), `children` (List)
  - `com.nowone.cm.tree.PathNode` 구현 — `getId()`→oid, `getParentId()`→parentOid, `getTitle()`→taxonName, `addChild`, `getChildren`, `clearChildren`
  - `TreeUtil`이 `addChild`/`clearChildren`로 자식 목록을 직접 조작하므로 자식 목록은 가변 리스트를 사용한다.
- `CmsTaxonPath` 유틸 신규 (`now-cms-cmm/util`).
  - `buildPath(segments)`, `resolveDepth(path)`, `getLastSegment(path)`, `isSelfReference(oid, parentOid)`, `isTooDeep(depth)`

**`now-cms-persistence` (SPI)**

`CmsTaxonRepository`에 6종 추가:
`get`, `listAll`, `listByParent`, `listByType`, `existsBySlug`, `getForUpdate`.

`CmsContentTaxonRepository`에 6종 추가:
`get`, `listByContent`, `listByRevision`, `listByTaxon`, `existsByMapping`, `getForUpdate`.

**`now-cms-persistence-jpa`**

- `CmsTaxonEntity`에 DBML 인덱스 3종 반영 (신규).
  - `idx_now_cms_taxon_comp_type_slug` (`comp_oid,taxon_type,taxon_slug`)
  - `idx_now_cms_taxon_comp_parent` (`comp_oid,parent_oid`)
  - `idx_now_cms_taxon_comp_status` (`comp_oid,item_status`)
- `CmsContentTaxonEntity`에 DBML 인덱스 3종 반영 (신규).
  - `idx_now_cms_cnt_taxon_comp_rev_sort` (`comp_oid,cnt_oid,rev_oid,sort_order`)
  - `idx_now_cms_cnt_taxon_comp_taxon_sort` (`comp_oid,taxon_oid,sort_order`)
  - `idx_now_cms_cnt_taxon_comp_status` (`comp_oid,item_status`)
- `CmsTaxonJPARepository`에 쿼리 5종 추가.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllByCompOid` (정렬: taxonCode → taxonName → taxonSlug → oid, null은 마지막)
  - `findAllByCompOidAndParentOid` (parentOid null이면 루트)
  - `findAllByCompOidAndTaxonType`
  - `countByCompOidAndTaxonTypeAndTaxonSlug`
- `CmsContentTaxonJPARepository`에 쿼리 6종 추가.
  - `findByCompOidAndOidForUpdate`, `findAllActiveByCompOidAndCntOid`, `findAllActiveByCompOidAndCntOidAndRevOid`, `findAllActiveByCompOidAndTaxonOid`, `countByCompOidAndCntOidAndRevOidAndTaxonOid`
- `CmsTaxonJPAdapterRepository`/`CmsContentTaxonJPAdapterRepository`에 SPI 구현 추가.

### 단계 2: 서비스 도메인 규칙

**`now-cms-service`**

`CmsTaxonService`에 8종 operation 추가:
`get`, `listByParent`, `listTree`, `listFlat`, `listByType`, `disable`, `enable`, `move`.

`CmsContentTaxonService`에 7종 operation 추가:
`get`, `listByContent`, `listByRevision`, `listByTaxon`, `connect`, `unlink`, `reorder`.

**`now-cms-service-default`**

`DefaultCmsTaxonService` 전면 재작성.
- `add`: 필수값·길이 검증 → slug 중복 검사 → 부모 검증(tenant 일치·활성 상태) → 저장.
- `edit`: 기존 행 조회 → slug 중복 검사(자기 자신 제외) → 부모 변경 판정 → 변경 시 `move` 경유 후 나머지 필드 병합 → 저장.
- `move(compOid, oid, parentOid)`: 대상 `getForUpdate` row lock → 자기 참조 거부 → 부모 tenant·활성 검증 → **자손 지정 순환 거부** → `parent_oid` 갱신.
- `listTree`: tenant 전체를 읽어 `TreeUtil`로 조립 → DFS pre-order 평탄화 → `depth`/`path` 계산.
  - **DB에 사이클이 이미 들어간 데이터가 있어도 조회가 실패하지 않도록**, `TreeUtil`의 사이클 예외를 catch하고 사이클 노드를 부모가 없는 루트로 강등한 뒤 재조립한다.
- `listFlat`: 평면 목록으로 각 항목의 계산된 깊이와 경로 포함.
- `disable`/`enable`: `item_status` 전환. 하위 분류는 일괄 비활성화하지 않는다.

`DefaultCmsContentTaxonService` 전면 재작성.
- `connect`: 콘텐츠·리비전·분류 존재 및 tenant 일치 검증 → 기존 매핑 조회 → 활성 중복이면 `ALREADY_REGISTERED_VALUE`, 비활성 상태면 재활성화 → 없으면 신규 생성.
  - **리비전 검증**: `revisionRepository.listByContent`에서 `rev_oid`를 찾고, 없으면 `DATA_NOT_FOUND`, `comp_oid`/`cnt_oid`가 다르면 `ACCESS_DENIED`.
- `unlink`: `item_status='DISABLED'` 전환(물리 삭제 아님).
- `reorder`: `sort_order` 갱신.

### 단계 3: GraphQL·InterService·REST 계약 연결

**GraphQL**

- `CmsTaxonGqlService`에 8종 operation, `CmsContentTaxonGqlService`에 7종 operation 추가.
- `DefaultCmsTaxonGqlService`/`DefaultCmsContentTaxonGqlService`에 서비스 위임 구현.
- `CmsTaxonQueryGqlController`: `getByTenant`, `listByParent`, `listTree`, `listFlat`, `listByType` 추가.
- `CmsTaxonMutationGqlController`: `disable`, `enable`, `move` 추가.
- `CmsContentTaxonQueryGqlController`: `getByTenant`, `listByContent`, `listByRevision`, `listByTaxon` 추가.
- `CmsContentTaxonMutationGqlController`: `connect`, `unlink`, `reorder` 추가.
  - `inputToDTO`가 클라이언트가 보낸 `comp_oid`를 로그인 사용자의 tenant OID로 **덮어쓴다**.
- `cms.graphqls`에 `CmsTaxon`/`CmsTaxonTree`/`CmsTaxonInput`/`CmsContentTaxon`/`CmsContentTaxonInput`/`CmsTaxonPageResult`/`CmsContentTaxonPageResult`/`CmsTaxonQuery`/`CmsTaxonMutation`/`CmsContentTaxonQuery`/`CmsContentTaxonMutation` 타입과 `Query`/`Mutation` 연결 추가.

**InterService**

- `CmsContentInterService`에 분류 capability 4종 추가.
  - `listTaxons(compOid, cntOid)`, `listTaxonsByRevision(compOid, cntOid, revOid)`, `listTaxonContents(compOid, taxonOid)`, `getTaxonTree(compOid, rootOid)`
- `DefaultCmsContentInterService` 생성자 시그니처가 9개 인자로 변경되었다 (`CmsTaxonService`, `CmsContentTaxonService` 추가).

**persistence REST**

- `CmsTaxonRestRepository`에 SPI 구현 6종, Controller에 endpoint 6쌍 추가.
- `CmsContentTaxonRestRepository`에 SPI 구현 6종, Controller에 endpoint 6쌍 추가.

### 단계 4: 테스트 및 검증

- `CmsTaxonPathTest` 신규. 15개 테스트 — 경로 조립·깊이 계산·마지막 세그먼트·자기 참조·깊이 상한.
- `DefaultCmsTaxonServiceTest` 신규. 34개 테스트.
  - 조회: tenant 스코프 전달, 무효 범위, 타입별 조회.
  - 트리 조회: DFS pre-order, **`depth`/`path` 계산**, slug 없으면 OID 사용, 서브트리 조회, 알 수 없는 루트, **DB에 사이클이 있을 때 방어적 처리**, 평면 조회.
  - 등록: 루트/자식 생성, 필수값 누락, slug 중복, 비활성 부모, 부모 미존재, 이름 길이 초과.
  - 이동: `parent_oid` 갱신, 루트 이동, 자기 참조 거부, **자손 지정 순환 거부**, 대상 미존재, 비활성 부모, tenant 불일치.
  - 활성/비활성, 수정(중복 slug 거부, 이름 변경).
- `DefaultCmsContentTaxonServiceTest` 신규. 21개 테스트.
  - 조회 4종, 연결(생성·정렬 기본값·중복 거부·비활성 재활성화·콘텐츠/리비전/분류 미존재·**다른 콘텐츠의 리비전 거부**·**리비전 tenant 불일치 거부**·분류 tenant 불일치·필수값), 해제 3종, 정렬 3종.
- `CmsTaxonPersistenceTest` 신규. 16개 테스트.
  - tenant 범위 조회, `listAll` 정렬 규칙, 루트/직계 자식, 타입별, slug 중복(자기 자신 제외·다른 타입 허용), row lock.
  - 매핑: 활성만 조회, 비활성 제외, 리비전 범위, `sort_order` 정렬, 분류 범위, 중복 검사, row lock.
- `CmsTaxonGqlControllerTest` 신규. 17개 테스트 — 분류 query 5종·mutation 3종, 콘텐츠-분류 query 4종·mutation 3종의 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시.
- `DefaultCmsContentInterServiceTest` 수정 — 생성자 변경 반영, 분류 capability 6종 위임 검증 추가. 19개 테스트.

### 문서 갱신

- `now-cms/GLOSSARY.md`에 §5.8 분류(Taxon) 트리와 콘텐츠 분류 매핑 신설.
  - 5.8.1 게시판 트리와 다른 구조적 제약 (비교표)
  - 5.8.2 경로·깊이 계산
  - 5.8.3 순환 방지
  - 5.8.4 slug 중복과 유일성 계약
  - 5.8.5 분류 타입 `taxon_type`
  - 5.8.6 콘텐츠-분류 매핑 `now_cms_cnt_taxon`
  - 5.8.7 분류 변경과 콘텐츠 재작성 간 정책
  - 5.8.8 트리 조회
- §13.2 검증 표에 `Taxon` 행 추가.
- §15 미결정 질문 12~15번 신규 등록(slug UNIQUE 부재, slug 유일성 계약, 고아 분류, 경로·깊이 컬럼 추가 여부).

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsTaxonTree.java`(신규), `CmsTaxonPath.java`(신규) |
| persistence | `CmsTaxonRepository.java`, `CmsContentTaxonRepository.java` |
| persistence-jpa | `CmsTaxonEntity.java`, `CmsContentTaxonEntity.java`, `CmsTaxonJPARepository.java`, `CmsContentTaxonJPARepository.java`, `CmsTaxonJPAdapterRepository.java`, `CmsContentTaxonJPAdapterRepository.java` |
| persistence-rest | `CmsTaxonRestRepository.java`, `CmsContentTaxonRestRepository.java` |
| persistence-rest-controller | `CmsTaxonRestRepositoryController.java`, `CmsContentTaxonRestRepositoryController.java` |
| service | `CmsTaxonService.java`, `CmsContentTaxonService.java` |
| service-default | `DefaultCmsTaxonService.java`, `DefaultCmsContentTaxonService.java` |
| graphql | `CmsTaxonGqlService.java`, `CmsContentTaxonGqlService.java`, `DefaultCmsTaxonGqlService.java`, `DefaultCmsContentTaxonGqlService.java`, query/mutation controller 4종, `cms.graphqls` |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| 테스트 | `CmsTaxonPathTest`, `DefaultCmsTaxonServiceTest`, `DefaultCmsContentTaxonServiceTest`, `CmsTaxonPersistenceTest`, `CmsTaxonGqlControllerTest`, `DefaultCmsContentInterServiceTest` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 13개 모듈 `compileJava` 성공:

`now-cms-cmm`, `now-cms-persistence`, `now-cms-persistence-jpa`, `now-cms-persistence-rest`, `now-cms-persistence-rest-controller`, `now-cms-service`, `now-cms-service-default`, `now-cms-inter`, `now-cms-inter-default`, `now-cms-graphql-service`, `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller`, `now-cms-webmvc-server`

### 4.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsTaxonPathTest` | 15 tests 성공 |
| `DefaultCmsTaxonServiceTest` | 34 tests 성공 |
| `DefaultCmsContentTaxonServiceTest` | 21 tests 성공 |
| `CmsTaxonPersistenceTest` | 16 tests 성공 |
| `CmsTaxonGqlControllerTest` | 17 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 19 tests 성공 (기존 13 + 분류 6) |
| **#79 소계** | **109 tests** (신규 클래스 103 + InterService 추가 6) |
| `CmsBoardPathTest` (#78 회귀) | 28 tests 성공 |
| `DefaultCmsBoardServiceTest` (#78 회귀) | 34 tests 성공 |
| `DefaultCmsContentBoardServiceTest` (#78 회귀) | 24 tests 성공 |
| `CmsBoardPersistenceTest` (#78 회귀) | 21 tests 성공 |
| `CmsBoardGqlControllerTest` (#78 회귀) | 18 tests 성공 |
| `CmsRoutePathTest` (#76 회귀) | 18 tests 성공 |
| `DefaultCmsRouteServiceTest` (#76 회귀) | 34 tests 성공 |
| `CmsRoutePersistenceTest` (#76 회귀) | 10 tests 성공 |
| `CmsRouteGqlControllerTest` (#76 회귀) | 7 tests 성공 |
| `CmsContentPubEventWorkerTest` (#77 회귀) | 8 tests 성공 |
| `DefaultCmsContentPubEventServiceTest` (#77 회귀) | 29 tests 성공 |
| `CmsContentPubEventPersistenceTest` (#77 회귀) | 10 tests 성공 |
| `CmsContentPubEventGqlControllerTest` (#77 회귀) | 9 tests 성공 |
| `CmsPubEventKeyTest` (#77 회귀) | 8 tests 성공 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 tests 성공 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 tests 성공 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 tests 성공 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 tests 성공 |
| **합계** | **414 tests 성공** (#79 신규 109개, 기존 회귀 305개) |

### 4.3 기타

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- **`now_cms_taxon`에 slug UNIQUE 제약이 없다.** DBML의 `idx_now_cms_taxon_comp_type_slug`는 비유일 인덱스이므로 서비스 사전 검사만으로 중복을 막는다. 동시 요청이 들어오면 중복이 생길 수 있다. GLOSSARY.md §15 질문 12번으로 등록했다.
- **분류 트리에 경로·깊이 컬럼이 없다.** 깊이·경로와 자손 조회는 tenant 전체를 읽어 메모리에서 계산한다. 분류 규모가 커지면 조회 비용이 선형으로 증가한다. GLOSSARY.md §15 질문 15번으로 등록했다.
- **고아 분류 처리 정책 미확정**: 부모가 비활성화되면 자식은 고아가 되지만 승격하지 않는다. §15 질문 14번.
- **`now_cms_cnt_taxon`에도 UNIQUE 제약이 없다.** 중복 매핑은 서비스 사전 검사만으로 막는다. §15 질문 12번과 같은 성격의 한계다.
- **분류 slug는 타입별로만 유일**하다. `taxon_code`가 실제 유일키인지, slug가 URL 식별자인지 미확정. §15 질문 13번.
- now-am 권한 resource/action 문자열이 아직 확정되지 않았다(#75~#78과 동일). 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 문자열 연동은 후속 보안 이슈에서 처리한다.
- 실제 다중 인스턴스 동시 이동 스레드 테스트는 추가하지 않았다. 동시성 방어는 row lock 메커니즘과 단위 테스트 수준까지만 검증했다.
- 분류의 물리 삭제 시 하위 분류·매핑의 처리 정책은 이번 이슈 범위에서 정책화하지 않았다.
- CMS WebUI 분류 관리 화면은 이슈 #83 범위다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
