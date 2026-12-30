# CMS 게시판 트리·콘텐츠 매핑 구현 단계 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#78](https://github.com/NowOne/now-msa/issues/78) `[CMS] 게시판 트리·콘텐츠 매핑 구현`
- 브랜치: `local/task78`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_78.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_78_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: 게시판 상태·트리 경로 계약 및 persistence 기반

**`now-cms-cmm`**

- `CmsConst`에 `BoardDefault` 중첩 클래스 추가. (`Y`/`N`, `isValid`, `isDefault`)
- `CmsConst`에 `BoardPrimary` 중첩 클래스 추가. (콘텐츠-게시판 매핑 대표 여부, `Y`/`N`, `isValid`, `isPrimary`)
- `CmsConst`에 `BoardTree` 중첩 클래스 추가.
  - `MAX_DEPTH = 8`, `MAX_FULL_PATH_LENGTH = 500`, `MAX_NAME_LENGTH = 250`, `MAX_SLUG_LENGTH = 250`, `MAX_CODE_LENGTH = 60`, `MAX_TYPE_LENGTH = 30`, `MAX_DESC_LENGTH = 1000`, `PATH_SEPARATOR = "/"`
- `CmsBoardPath` 유틸 신규 (순수 함수).
  - `buildRootPath(oid)` → `"/" + oid`
  - `buildFullPath(parentFullPath, oid)` → 부모 경로 + `"/"` + oid (중복 구분자 방지)
  - `resolveDepth(fullPath)` → 세그먼트 수 - 1
  - `getRootOid(fullPath)` → 첫 세그먼트
  - `isDescendantPath(candidate, ancestor)` → prefix + 구분자 경계까지 비교하는 자손 판정
  - `isSelfReference(oid, parentOid)`, `isTooDeep(fullPath)`, `isValidFullPath(fullPath)`

**`now-cms-persistence` (SPI)**

`CmsBoardRepository`에 8종 추가:

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByParent(compOid, parentOid)` | 직계 자식 조회 (null이면 루트) |
| `listByFullPathPrefix(compOid, prefix)` | 하위 트리 일괄 조회 |
| `listDefault(compOid)` | 기본 게시판 조회 |
| `existsBySlug(compOid, boardType, boardSlug, excludeOid)` | slug 중복 사전 검사 |
| `countDefault(compOid)` | 기본 게시판 건수 |
| `getForUpdate(compOid, oid)` | row lock 조회 |
| `clearDefault(compOid, excludeOid)` | 기본 게시판 일괄 해제 |

`CmsContentBoardRepository`에 8종 추가:
`get`, `listByContent`, `listByBoard`, `findPrimary`, `existsByMapping`, `getForUpdate`, `clearPrimary`, `countPrimary`.

**`now-cms-persistence-jpa`**

- `CmsBoardEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_board_comp_type_slug", columnNames={"comp_oid","board_type","board_slug"})`
  - `@Index` 5종: `idx_now_cms_board_comp_parent`, `idx_now_cms_board_comp_status`, `idx_now_cms_board_comp_default`, `idx_now_cms_board_owner`
- `CmsContentBoardEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_cnt_board_comp_cnt_board", columnNames={"comp_oid","cnt_oid","board_oid"})`
  - `@Index` 2종: `idx_now_cms_cnt_board_comp_board_sort`, `idx_now_cms_cnt_board_comp_cnt_primary`
- `CmsBoardJPARepository`에 7종 쿼리 추가.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllByCompOidAndParentOid` (parentOid null이면 루트)
  - `findAllByCompOidAndFullPathStartingWith`
  - `findAllDefaultByCompOid`, `countByCompOidAndBoardTypeAndBoardSlug`, `countDefaultByCompOid`
  - `clearDefault` (`@Modifying`)
- `CmsContentBoardJPARepository`에 8종 쿼리 추가.
  - `findByCompOidAndOidForUpdate`, `findAllActiveByCompOidAndCntOid`, `findAllActiveByCompOidAndBoardOid`, `findAllActivePrimaryByCompOidAndCntOid`, `countByCompOidAndCntOidAndBoardOid`, `countPrimaryByCompOidAndCntOid`, `clearPrimary`
- `CmsBoardJPAdapterRepository`/`CmsContentBoardJPAdapterRepository`에 SPI 구현 추가.

### 단계 2: 서비스 도메인 규칙

**`now-cms-service`**

`CmsBoardService`에 8종 operation 추가:
`get`, `listByParent`, `listTree`, `getDefault`, `disable`, `enable`, `setDefault`, `move`.

`CmsContentBoardService`에 8종 operation 추가:
`get`, `listByContent`, `listByBoard`, `getPrimary`, `connect`, `unlink`, `setPrimary`, `reorder`.

**`now-cms-service-default`**

`DefaultCmsBoardService` 전면 재작성.
- `add`: 필수값 검증 → slug 중복 검사 → 부모 검증(tenant 일치·활성 상태) → `full_path`/`node_depth` 계산 → 깊이/경로 유효성 검증 → `default_yn='Y'`면 기존 기본 게시판 해제 → 저장.
- `edit`: 기존 행 조회 → slug 중복 검사(자기 자신 제외) → 부모 변경 여부 판정 → 변경 시 `move` 경유 후 나머지 필드 병합 → 저장. 부모가 안 바뀌면 `full_path`/`node_depth`를 기존 값으로 유지한다(서버 소유 값).
- `move(compOid, oid, parentOid)`: 대상 `getForUpdate` row lock → 자기 참조 거부 → 부모 tenant·활성 상태 검증 → **자손을 부모로 지정하는 순환 거부**(경로 prefix 판정) → 대상 경로·깊이 갱신 → **자손 전체의 경로·깊이 재계산**.
- `setDefault`: `ENABLED` 확인 → `clearDefault`로 기존 기본 게시판 해제 → `default_yn='Y'` 지정.
- `disable`/`enable`: `item_status` 전환. 하위 게시판은 일괄 비활성화하지 않는다.
- `listTree`: `full_path` prefix로 하위 트리를 한 번에 조회 → 애플리케이션에서 트리 조립 → **DFS pre-order** 평탄화. 형제 정렬은 `sort_order` → `insert_time` → `oid` 순.

`DefaultCmsContentBoardService` 전면 재작성.
- `connect`: 콘텐츠·게시판 존재 및 tenant 일치 검증 → 기존 매핑 조회 → 활성 상태면 `ALREADY_REGISTERED_VALUE`, 비활성 상태면 **재활성화**(idempotent) → 없으면 신규 생성 → `primary_yn='Y'`면 `clearPrimary` 후 지정.
- `unlink`: `item_status='DISABLED'` 전환(물리 삭제 아님).
- `setPrimary`: `clearPrimary` 후 `primary_yn='Y'` 지정.
- `reorder`: `sort_order` 갱신.
- 모든 tenant 경계 위반은 `ACCESS_DENIED`, 상태 위반은 `INVALID_STATUS`, 중복은 `ALREADY_REGISTERED_VALUE`.

### 단계 3: GraphQL·InterService·REST 계약 연결

**GraphQL**

- `CmsBoardGqlService`에 8종 operation, `CmsContentBoardGqlService`에 8종 operation 추가.
- `DefaultCmsBoardGqlService`/`DefaultCmsContentBoardGqlService`에 서비스 위임 구현.
- `CmsBoardQueryGqlController`: `getByTenant`, `listByParent`, `listTree`, `getDefault` 추가.
- `CmsBoardMutationGqlController`: `disable`, `enable`, `setDefault`, `move` 추가.
- `CmsContentBoardQueryGqlController`: `getByTenant`, `listByContent`, `listByBoard`, `getPrimary` 추가.
- `CmsContentBoardMutationGqlController`: `connect`, `unlink`, `setPrimary`, `reorder` 추가.
  - `inputToDTO`가 클라이언트가 보낸 `comp_oid`를 로그인 사용자의 tenant OID로 **덮어쓴다**.
  - `currentCompOid()`가 로그인 사용자의 tenant OID를 반환한다.
- `cms.graphqls`에 `CmsBoard`/`CmsBoardInput`/`CmsBoardPageResult`/`CmsContentBoard`/`CmsContentBoardInput`/`CmsContentBoardPageResult`/`CmsBoardQuery`/`CmsBoardMutation`/`CmsContentBoardQuery`/`CmsContentBoardMutation` 타입과 `Query.cmsBoard`/`Query.cmsContentBoard`/`Mutation.cmsBoard`/`Mutation.cmsContentBoard` 연결 추가.

**InterService**

- `CmsContentInterService`에 게시판 capability 5종 추가.
  - `listBoards(compOid, cntOid)`, `listBoardContents(compOid, boardOid)`, `getDefaultBoard(compOid)`, `connectBoard(...)`, `unlinkBoard(...)`
- `DefaultCmsContentInterService` 생성자 시그니처가 7개 인자로 변경되었다 (`CmsBoardService`, `CmsContentBoardService` 추가).

**persistence REST**

- `CmsBoardRestRepository`에 SPI 구현 8종, `CmsBoardRestRepositoryController`에 대응 endpoint 8쌍 추가.
- `CmsContentBoardRestRepository`에 SPI 구현 8종, `CmsContentBoardRestRepositoryController`에 대응 endpoint 8쌍 추가.

### 단계 4: 테스트 및 검증

- `CmsBoardPathTest` 신규. 28개 테스트 — 경로 조립·깊이 계산·루트 추출·자손 판정(경계 포함)·자기 참조·깊이 상한·경로 형식 검증.
- `DefaultCmsBoardServiceTest` 신규. 34개 테스트.
  - 조회: tenant 스코프 전달, 무효 범위 빈 결과, 트리 DFS pre-order, 형제 `sort_order` 정렬, 루트 부재 시 빈 결과.
  - 등록: 루트/자식 경로·깊이 계산, 필수값 누락, slug 중복, 비활성 부모, 부모 미존재, 잘못된 `default_yn`, 깊이 상한 초과, `default_yn='Y'` 시 기존 기본 해제.
  - 이동: 경로·깊이 갱신, **자손 경로·깊이 재계산**, 자기 참조 거부, **자손 지정 순환 거부**, 대상 미존재, 비활성 새 부모, 루트 이동.
  - 기본 게시판: 기존 기본 해제 후 지정, 비활성 게시판 거부, 미존재 거부.
  - 활성/비활성, 수정(트리 컬럼 유지, slug 중복 거부).
- `DefaultCmsContentBoardServiceTest` 신규. 24개 테스트.
  - 조회 4종, 연결(생성·정렬 기본값·중복 거부·비활성 재활성화·대표 지정 시 기존 해제·콘텐츠/게시판 미존재·tenant 불일치·필수값·잘못된 `primary_yn`), 해제(비활성화·미존재·이미 비활성), 대표 지정(단일성·미존재·비활성), 정렬(변경·sortOrder 누락·미존재).
- `CmsBoardPersistenceTest` 신규. 21개 테스트.
  - `(comp_oid, board_type, board_slug)` UNIQUE 위반, 다른 타입/다른 tenant 허용.
  - tenant 범위 조회, 루트/직계 자식 조회, `sort_order` 정렬.
  - **prefix 조회가 형제(`/b-1` vs `/b-10`)를 잘못 포함하지 않는지** 검증.
  - 기본 게시판 조회·해제·제외, slug 중복 검사, row lock.
  - `(comp_oid, cnt_oid, board_oid)` UNIQUE 위반, 활성 매핑만 조회, `sort_order` 정렬, 대표 조회·해제, 중복 검사.
- `CmsBoardGqlControllerTest` 신규. 18개 테스트 — 게시판 query 4종·mutation 4종, 콘텐츠-게시판 query 4종·mutation 4종의 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시.
- `DefaultCmsContentInterServiceTest` 수정 — 생성자 변경 반영, 게시판 capability 6종 위임 검증 추가. 13개 테스트.

### 문서 갱신

- `now-cms/GLOSSARY.md`에 §5.7 게시판 트리와 콘텐츠 매핑 신설.
  - 5.7.1 트리 경로 `full_path`와 깊이 `node_depth`
  - 5.7.2 부모-자식 이동 규칙
  - 5.7.3 순환 방지
  - 5.7.4 기본 게시판 `default_yn`
  - 5.7.5 콘텐츠-게시판 매핑 `now_cms_cnt_board`
  - 5.7.6 게시판별 콘텐츠 목록
  - 5.7.7 트리 조회
- §13.2 검증 표에 `Board` 행을 분리 추가.
- §15 미결정 질문 10번(고아 게시판 처리), 11번(게시판 slug 유일성 계약) 신규 등록.

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsBoardPath.java`(신규) |
| persistence | `CmsBoardRepository.java`, `CmsContentBoardRepository.java` |
| persistence-jpa | `CmsBoardEntity.java`, `CmsContentBoardEntity.java`, `CmsBoardJPARepository.java`, `CmsContentBoardJPARepository.java`, `CmsBoardJPAdapterRepository.java`, `CmsContentBoardJPAdapterRepository.java` |
| persistence-rest | `CmsBoardRestRepository.java`, `CmsContentBoardRestRepository.java` |
| persistence-rest-controller | `CmsBoardRestRepositoryController.java`, `CmsContentBoardRestRepositoryController.java` |
| service | `CmsBoardService.java`, `CmsContentBoardService.java` |
| service-default | `DefaultCmsBoardService.java`, `DefaultCmsContentBoardService.java` |
| graphql | `CmsBoardGqlService.java`, `CmsContentBoardGqlService.java`, `DefaultCmsBoardGqlService.java`, `DefaultCmsContentBoardGqlService.java`, query/mutation controller 4종, `cms.graphqls` |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| 테스트 | `CmsBoardPathTest`, `DefaultCmsBoardServiceTest`, `DefaultCmsContentBoardServiceTest`, `CmsBoardPersistenceTest`, `CmsBoardGqlControllerTest`, `DefaultCmsContentInterServiceTest` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 13개 모듈 `compileJava` 성공:

`now-cms-cmm`, `now-cms-persistence`, `now-cms-persistence-jpa`, `now-cms-persistence-rest`, `now-cms-persistence-rest-controller`, `now-cms-service`, `now-cms-service-default`, `now-cms-inter`, `now-cms-inter-default`, `now-cms-graphql-service`, `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller`, `now-cms-webmvc-server`

### 4.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsBoardPathTest` | 28 tests 성공 |
| `DefaultCmsBoardServiceTest` | 34 tests 성공 |
| `DefaultCmsContentBoardServiceTest` | 24 tests 성공 |
| `CmsBoardPersistenceTest` | 21 tests 성공 |
| `CmsBoardGqlControllerTest` | 18 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 13 tests 성공 |
| `CmsRoutePathTest` (#76 회귀) | 18 tests 성공 |
| `DefaultCmsRouteServiceTest` (#76 회귀) | 34 tests 성공 |
| `CmsRoutePersistenceTest` (#76 회귀) | 10 tests 성공 |
| `CmsRouteGqlControllerTest` (#76 회귀) | 7 tests 성공 |
| `CmsContentPubEventWorkerTest` (#77 회귀) | 8 tests 성공 |
| `DefaultCmsContentPubEventServiceTest` (#77 회귀) | 29 tests 성공 |
| `CmsContentPubEventPersistenceTest` (#77 회귀) | 10 tests 성공 |
| `CmsContentPubEventGqlControllerTest` (#77 회귀) | 9 tests 성공 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 tests 성공 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 tests 성공 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 tests 성공 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 tests 성공 |
| `CmsPubEventKeyTest` (#77 회귀) | 8 tests 성공 |
| **합계** | **305 tests 성공** (#78 신규 125개 + InterService 테스트 추가 7개 = 132개, 기존 회귀 173개) |

### 4.3 기타

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음(기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- **고아 게시판 처리 정책 미확정**: 부모 게시판이 비활성화되면 자식이 고아가 되지만, 자식을 루트로 승격하지 않는다. GLOSSARY.md §15 질문 10번으로 등록했다.
- **게시판 slug 유일성 계약**: DBML UNIQUE가 `(comp_oid, board_type, board_slug)`이므로 같은 slug를 다른 타입으로 사용할 수 있다. URL 관점의 유일성 계약은 GLOSSARY.md §15 질문 11번으로 등록했다.
- **`now_cms_cnt_board` UNIQUE는 `item_status`와 무관하게 적용된다.** 해제된 매핑도 `(comp_oid, cnt_oid, board_oid)` 조합을 점유하므로, 재연결은 기존 row를 재활성화해야 한다. (서비스에서 idempotent connect로 처리했고 persistence 테스트로 검증했다.)
- now-am 권한 resource/action 문자열이 아직 확정되지 않았다(#75·#76·#77과 동일). 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 문자열 연동은 후속 보안 이슈에서 처리한다.
- 실제 다중 인스턴스 동시 이동 스레드 테스트는 추가하지 않았다. 동시성 방어는 row lock 메커니즘과 단위 테스트 수준까지만 검증했다(#75~#77과 동일한 제약).
- 게시판의 **물리 삭제**(`remove`) 시 하위 게시판·연결 매핑의 처리 정책은 이번 이슈 범위에서 정책화하지 않았다. DBML FK가 `delete: no action`이므로 DB는 자식 행을 막지만, 서비스 계층의 명시적 정책은 필요하다.
- `now_cms_taxon`(분류 트리)도 아직 미구현이다. 게시판과 구조적으로 유사한 자기참조 트리이므로 동일한 패턴을 재사용할 수 있다.
- CMS WebUI 게시판 관리 화면은 이슈 #83 범위다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
