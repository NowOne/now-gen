# CMS 게시판 트리·콘텐츠 매핑 구현 계획서

- GitHub 이슈: [#78](https://github.com/NowOne/now-msa/issues/78)
- 브랜치: `local/task78`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_78.md` (승인 완료)
- 단계 수: 5단계

## 단계 요약

| 단계 | 내용 | 산출물 |
| --- | --- | --- |
| 1 | 게시판 상태·트리 경로 계약 및 persistence 기반 | `CmsConst.BoardDefault`/`BoardPrimary`/`BoardTree`, `CmsBoardPath`, SPI/Entity/Repository/Adapter |
| 2 | 서비스 도메인 규칙(트리·순환 방지·기본/대표 게시판) | `CmsBoardService`, `CmsContentBoardService`, `DefaultCmsBoardService`, `DefaultCmsContentBoardService` |
| 3 | GraphQL·InterService·REST 계약 연결 | graphql service/controller, inter, persistence-rest, `cms.graphqls` |
| 4 | 테스트 및 검증 | 단위·통합·컨트롤러 테스트 + 회귀 |
| 5 | 단계별·최종 보고서 및 문서 반영 | `GLOSSARY.md`, 보고서, todo 갱신 |

---

## 단계 1: 게시판 상태·트리 경로 계약 및 persistence 기반

### 1.1 `now-cms-cmm`

- `CmsConst`에 `BoardDefault` 중첩 클래스 추가.
  - 상수: `Y`, `N`
  - `isValid(String)`, `isDefault(String)`
- `CmsConst`에 `BoardPrimary` 중첩 클래스 추가. (콘텐츠-게시판 매핑 대표 여부)
  - 상수: `Y`, `N`
  - `isValid(String)`, `isPrimary(String)`
- `CmsConst`에 `BoardTree` 중첩 클래스 추가.
  - `MAX_DEPTH = 8`
  - `MAX_FULL_PATH_LENGTH = 500` (DBML `full_path VARCHAR(500)`)
  - `MAX_NAME_LENGTH = 250`, `MAX_SLUG_LENGTH = 250`, `MAX_CODE_LENGTH = 60`, `MAX_TYPE_LENGTH = 30`, `MAX_DESC_LENGTH = 1000`
- `CmsBoardPath` 유틸 신규 (순수 함수, 의존성 없음).
  - `buildRootPath(String oid)` → `"/" + oid`
  - `buildFullPath(String parentFullPath, String oid)` → 부모 경로 + `"/"` + oid
  - `resolveDepth(String fullPath)` → 세그먼트 수 - 1
  - `isDescendantPath(String candidateFullPath, String ancestorFullPath)` → prefix 기반 자손 판정
  - `isSelfReference(String oid, String parentOid)`
  - `isTooDeep(String fullPath)`
  - `isValidFullPath(String fullPath)`
  - `getRootOid(String fullPath)` → 첫 세그먼트

### 1.2 `now-cms-persistence` (SPI)

`CmsBoardRepository`에 다음을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByParent(compOid, parentOid)` | tenant 범위 직계 자식 조회 (parentOid가 null이면 루트) |
| `listByFullPathPrefix(compOid, prefix)` | 하위 트리 일괄 조회 |
| `listDefault(compOid)` | 기본 게시판 조회 |
| `existsBySlug(compOid, boardType, boardSlug, excludeOid)` | slug 중복 사전 검사 |
| `countDefault(compOid)` | 기본 게시판 건수 |
| `getForUpdate(compOid, oid)` | row lock 조회 |
| `clearDefault(compOid, excludeOid)` | 기본 게시판 일괄 해제 |

`CmsContentBoardRepository`에 다음을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | 콘텐츠 범위 활성 매핑 (정렬 순) |
| `listByBoard(compOid, boardOid)` | 게시판 범위 활성 매핑 (정렬 순) |
| `findPrimary(compOid, cntOid)` | 대표 매핑 조회 |
| `existsByMapping(compOid, cntOid, boardOid, excludeOid)` | 중복 연결 사전 검사 |
| `getForUpdate(compOid, oid)` | row lock 조회 |
| `clearPrimary(compOid, cntOid, excludeOid)` | 대표 매핑 일괄 해제 |
| `countPrimary(compOid, cntOid)` | 대표 매핑 건수 |

### 1.3 `now-cms-persistence-jpa`

- `CmsBoardEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_board_comp_type_slug", columnNames={"comp_oid","board_type","board_slug"})`
  - `@Index(name="idx_now_cms_board_comp_parent", columnList="comp_oid,parent_oid")`
  - `@Index(name="idx_now_cms_board_comp_status", columnList="comp_oid,item_status")`
  - `@Index(name="idx_now_cms_board_comp_default", columnList="comp_oid,default_yn")`
  - `@Index(name="idx_now_cms_board_owner", columnList="owner_user_oid")`
- `CmsContentBoardEntity`에 DBML 제약 반영.
  - `@UniqueConstraint(name="uq_now_cms_cnt_board_comp_cnt_board", columnNames={"comp_oid","cnt_oid","board_oid"})`
  - `@Index(name="idx_now_cms_cnt_board_comp_board_sort", columnList="comp_oid,board_oid,sort_order")`
  - `@Index(name="idx_now_cms_cnt_board_comp_cnt_primary", columnList="comp_oid,cnt_oid,primary_yn")`
- `CmsBoardJPARepository`에 다음을 추가한다.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllByCompOidAndParentOid` (parentOid가 null이면 루트)
  - `findAllByCompOidAndFullPathStartingWith`
  - `findAllByCompOidAndDefaultYn`
  - `countByCompOidAndBoardTypeAndBoardSlug`
  - `countByCompOidAndDefaultYn`
  - `clearDefault` (`@Modifying`)
- `CmsContentBoardJPARepository`에 다음을 추가한다.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllActiveByCompOidAndCntOid`
  - `findAllActiveByCompOidAndBoardOid`
  - `findAllActivePrimaryByCompOidAndCntOid`
  - `countByCompOidAndCntOidAndBoardOid`
  - `countByCompOidAndCntOidAndPrimaryYn`
  - `clearPrimary` (`@Modifying`)
- `CmsBoardJPAdapterRepository`/`CmsContentBoardJPAdapterRepository`에 SPI 구현 추가.

### 1.4 검증

- `./gradlew :now-cms:now-cms-cmm:compileJava :now-cms:now-cms-persistence:compileJava :now-cms:now-cms-persistence-jpa:compileJava`
- Entity 제약·인덱스와 DBML 대조
- Repository 쿼리의 tenant 조건 포함 여부 검토

---

## 단계 2: 서비스 도메인 규칙

### 2.1 `now-cms-service`

`CmsBoardService`에 다음 operation을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByParent(compOid, parentOid)` | 직계 자식 조회 (null이면 루트) |
| `listTree(compOid, rootOid)` | 하위 트리 평탄화 목록 (DFS pre-order) |
| `getDefault(compOid)` | 기본 게시판 조회 |
| `disable(compOid, oid)` | 비활성화 |
| `enable(compOid, oid)` | 활성화 |
| `setDefault(compOid, oid)` | 기본 게시판 지정 (단일성 보장) |
| `move(compOid, oid, parentOid)` | 부모 변경 (트리 경로·깊이 갱신) |

`CmsContentBoardService`에 다음 operation을 추가한다.

| method | 설명 |
| --- | --- |
| `get(compOid, oid)` | tenant 범위 단건 조회 |
| `listByContent(compOid, cntOid)` | 콘텐츠 범위 활성 매핑 |
| `listByBoard(compOid, boardOid)` | 게시판 범위 활성 매핑 |
| `getPrimary(compOid, cntOid)` | 대표 매핑 조회 |
| `connect(compOid, cntOid, boardOid, sortOrder, primaryYn)` | 연결 (중복 방지, 재연결 idempotent) |
| `unlink(compOid, cntOid, boardOid)` | 연결 해제 (DISABLED 전환) |
| `setPrimary(compOid, cntOid, boardOid)` | 대표 게시판 지정 (단일성 보장) |
| `reorder(compOid, cntOid, boardOid, sortOrder)` | 정렬 순서 변경 |

### 2.2 `now-cms-service-default`

`DefaultCmsBoardService` 구현:

**`add`**
1. 필수값 검증 (`compOid`, `boardName`).
2. 부모 검증: `parentOid`가 있으면 부모 조회 → tenant 불일치면 `ACCESS_DENIED`, `item_status != ENABLED`면 `INVALID_STATUS`.
3. slug 중복 검사(`existsBySlug`) → 중복이면 `ALREADY_REGISTERED_VALUE`.
4. `full_path`/`node_depth` 계산 (`parentOid` 없으면 루트).
5. 깊이 상한 검사 → 초과 시 `DATA_VALIDATE_ERROR`.
6. `default_yn` 정규화(Y/N). `Y`면 기존 기본 게시판 해제 후 지정.
7. 저장.

**`edit`**
1. 기존 행 조회 (없으면 `DATA_NOT_FOUND`).
2. slug 중복 검사(자기 자신 제외).
3. 부모 변경 판정: 요청 `parentOid`가 기존과 다르면 이동 로직 적용.
4. 그 외 필드 갱신 후 저장.

**`move(compOid, oid, parentOid)`** — 순환 검사와 트리 갱신의 핵심
1. 대상 게시판 `getForUpdate`로 row lock 조회.
2. 새 부모 결정: `parentOid`가 null이면 루트, 있으면 부모 조회 → tenant·활성 상태 검증.
3. 자기 참조(`parentOid == oid`) → `INVALID_STATUS`.
4. 순환 검사: 새 부모의 `full_path`가 대상의 기존 `full_path`를 prefix로 포함하면(즉 새 부모가 대상의 자손) → `INVALID_STATUS`.
   - 판정: `isDescendantPath(newParent.fullPath, target.fullPath)` — 대상의 경로가 새 부모 경로의 prefix이면 새 부모는 대상의 자손.
5. 새 `full_path`/`node_depth` 계산.
6. 깊이 상한 검사.
7. 대상 저장.
8. 자손 갱신: `listByFullPathPrefix(compOid, target.oldFullPath + "/")`로 자손을 조회하고,
   - `newFullPath` = `target.newFullPath` + 자손 기존 경로의 나머지 부분
   - `newDepth` = `target.newDepth` + (자손 기존 depth - 대상 기존 depth)
   - 저장.

**`setDefault`**
1. 대상 조회 (없으면 `DATA_NOT_FOUND`).
2. `item_status != ENABLED` → `INVALID_STATUS`.
3. tenant 범위 `clearDefault(compOid, oid)` (자기 자신 제외) → 기존 기본 게시판 해제.
4. 대상 `default_yn='Y'`로 저장.

**`listTree`**
1. 루트 결정: `rootOid`가 없으면 루트 게시판 목록에서 시작. 있으면 해당 게시판을 루트로.
2. `listByFullPathPrefix`로 하위 트리 일괄 조회(루트 자신 포함).
3. `node_depth` 오름차순, `sort_order` 오름차순으로 정렬.
4. 부모-자식 관계로 트리를 조립하고 DFS pre-order로 평탄화.

`DefaultCmsContentBoardService` 구현:

**`connect`**
1. 필수값 검증 (`compOid`, `cntOid`, `boardOid`).
2. 콘텐츠 조회 → 없으면 `DATA_NOT_FOUND`, tenant 불일치면 `ACCESS_DENIED`.
3. 게시판 조회 → 없으면 `DATA_NOT_FOUND`, tenant 불일치면 `ACCESS_DENIED`.
4. 기존 매핑 조회: 있으면 `DISABLED` 상태면 재활성화 + `sort_order`/`primary_yn` 갱신, `ENABLED` 상태면 `ALREADY_REGISTERED_VALUE`.
5. 없으면 신규 생성 (`primary_yn` 기본 `N`).
6. `primary_yn='Y'` 요청이면 `clearPrimary(compOid, cntOid, excludeOid)` 후 지정.

**`unlink`**
1. 기존 매핑 조회 (없으면 `DATA_NOT_FOUND`).
2. `item_status='DISABLED'` 전환. (물리 삭제 아님)

**`setPrimary`**
1. 기존 매핑 조회 (없으면 `DATA_NOT_FOUND`), `item_status='ENABLED'` 필요.
2. `clearPrimary(compOid, cntOid, excludeOid)`.
3. 대상 `primary_yn='Y'`로 저장.

**`reorder`**
1. 기존 매핑 조회 (없으면 `DATA_NOT_FOUND`).
2. `sort_order` 갱신.

### 2.3 검증

- `./gradlew :now-cms:now-cms-service:compileJava :now-cms:now-cms-service-default:compileJava`
- 서비스 단위 테스트:
  - `full_path`/`node_depth` 계산 (루트·1단계·2단계)
  - 부모 변경 시 자손 `full_path`/`node_depth` 갱신
  - 자기 참조 거부, 자손을 부모로 지정하는 순환 거부
  - 다른 tenant 부모 거부, 비활성 부모 거부
  - 깊이 상한 초과 거부
  - slug 중복 거부
  - `default_yn` 단일성 + 기존 값 자동 해제
  - `primary_yn` 단일성
  - 콘텐츠-게시판 중복 연결 거부, 해제 후 재연결
  - 게시판별 콘텐츠 목록 정렬
  - tenant 경계 검증

---

## 단계 3: GraphQL·InterService·REST 계약 연결

### 3.1 GraphQL

- `CmsBoardGqlService`에 operation 추가:
  - `get(compOid, oid)`, `listByParent(compOid, parentOid)`, `listTree(compOid, rootOid)`, `getDefault(compOid)`
  - `disable(compOid, oid)`, `enable(compOid, oid)`, `setDefault(compOid, oid)`, `move(compOid, oid, parentOid)`
- `CmsContentBoardGqlService`에 operation 추가:
  - `get(compOid, oid)`, `listByContent(compOid, cntOid)`, `listByBoard(compOid, boardOid)`, `getPrimary(compOid, cntOid)`
  - `connect(compOid, cntOid, boardOid, sortOrder, primaryYn)`, `unlink(compOid, cntOid, boardOid)`
  - `setPrimary(compOid, cntOid, boardOid)`, `reorder(compOid, cntOid, boardOid, sortOrder)`
- `DefaultCmsBoardGqlService`/`DefaultCmsContentBoardGqlService`에 구현 (서비스 위임).
- `CmsBoardQueryGqlController`/`CmsBoardMutationGqlController`에 필드 매핑 추가.
- `CmsContentBoardQueryGqlController`/`CmsContentBoardMutationGqlController`에 필드 매핑 추가.
  - tenant은 `LoggedInfoService.loginUser()`로 서버 소유 값 주입. `comp_oid` 클라이언트 입력은 무시.
- `cms.graphqls`에 `CmsBoard`/`CmsBoardInput`/`CmsBoardQuery`/`CmsBoardMutation`/`CmsBoardPageResult`,
  `CmsContentBoard`/`CmsContentBoardInput`/`CmsContentBoardQuery`/`CmsContentBoardMutation`/`CmsContentBoardPageResult` 타입과
  `Query.cmsBoard`/`Query.cmsContentBoard`/`Mutation.cmsBoard`/`Mutation.cmsContentBoard` 연결 추가.

### 3.2 InterService

- `CmsContentInterService`에 다음 capability 추가:
  - `listBoards(compOid, cntOid)`
  - `listBoardContents(compOid, boardOid)`
  - `getDefaultBoard(compOid)`
  - `connectBoard(compOid, cntOid, boardOid, primaryYn)`
  - `unlinkBoard(compOid, cntOid, boardOid)`
- `DefaultCmsContentInterService`에 구현 (서비스 위임).

### 3.3 persistence REST

- `CmsBoardRestRepository`에 SPI 구현 추가, `CmsBoardRestRepositoryController`에 대응 endpoint 쌍 추가.
- `CmsContentBoardRestRepository`에 SPI 구현 추가, `CmsContentBoardRestRepositoryController`에 대응 endpoint 쌍 추가.

### 3.4 검증

- controller/inter delegation 테스트
- `./gradlew :now-cms:now-cms-graphql-service:compileJava :now-cms:now-cms-graphql-service-default:compileJava :now-cms:now-cms-graphql-service-default-controller:compileJava :now-cms:now-cms-inter:compileJava :now-cms:now-cms-inter-default:compileJava :now-cms:now-cms-persistence-rest:compileJava :now-cms:now-cms-persistence-rest-controller:compileJava :now-cms:now-cms-webmvc-server:compileJava`

---

## 단계 4: 테스트 및 검증

### 4.1 테스트 작성

- `CmsBoardPathTest` (`now-cms-cmm`) — 경로 조립·깊이 계산·자손 판정·깊이 상한.
- `DefaultCmsBoardServiceTest` (`now-cms-service-default`) — 트리 규칙·순환 방지·기본 게시판 단일성.
- `DefaultCmsContentBoardServiceTest` (`now-cms-service-default`) — 중복 연결 방지·해제/재연결·대표 게시판 단일성·정렬.
- `CmsBoardPersistenceTest` (`now-cms-persistence-jpa`) — UNIQUE 위반·tenant 범위 조회·트리 조회·row lock.
- `CmsContentBoardPersistenceTest` (`now-cms-persistence-jpa`) — UNIQUE 위반·활성 매핑 조회·대표 조회.
- `CmsBoardGqlControllerTest` (`now-cms-graphql-service-default-controller`) — 서버 소유 tenant 주입.
- `DefaultCmsContentInterServiceTest` (`now-cms-inter-default`) — 게시판 capability 위임.

### 4.2 회귀 검증

- 기존 CMS 테스트 전체 수행(#74~#77 회귀 확인).
- `git diff --check`
- `graphify update .`

### 4.3 명령

- 13개 모듈 `compileJava`
- `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test`

`:now-cm:now-cm-gen:test` 전체 실행 금지.

---

## 단계 5: 보고서 및 문서 반영

- `now-cms/GLOSSARY.md`에 확정된 게시판 트리·기본/대표 게시판 정책을 반영한다.
  - §5.7 게시판 트리 신설(경로 형식·깊이·이동 규칙·순환 방지·기본 게시판·게시판-콘텐츠 매핑).
- `aiworks/working/2026_10/task_m100_78_stage{N}.md` 단계별 완료보고서 작성 → 승인 요청.
- `aiworks/report/2026_10/task_m100_78_report.md` 최종 결과보고서 작성.
- `aiworks/todos/2026_10/todo_20261026.md` #78 상태 갱신.
- `git commit`과 `gh issue close 78`은 각각 작업지시자 승인 후 수행한다.
