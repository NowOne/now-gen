# CMS 게시판 트리·콘텐츠 매핑 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#78](https://github.com/NowOne/now-msa/issues/78) `[CMS] 게시판 트리·콘텐츠 매핑 구현`
- 브랜치: `local/task78`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_78.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_78_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_78_stage1.md`

## 2. 목표와 결과

공지사항/부서 게시판 등 트리형 게시판을 구현하고, 콘텐츠를 한 개 이상의 게시판에 연결하는 것이 목표였다.

최종적으로 다음 동작이 구현되었다.

1. `now_cms_board`의 생성/수정/비활성화/조회 및 트리 조회가 제공된다.
2. 부모-자식 이동 시 `node_depth`, `full_path`가 대상과 모든 자손에 대해 일관되게 갱신된다.
3. 자기 참조 순환이 생성·수정되지 않는다.
4. 기본 게시판(`default_yn`) 관리가 제공된다.
5. `now_cms_cnt_board` 연결/해제, 정렬, 대표 게시판(`primary_yn`) 관리가 제공된다.
6. 게시판별 콘텐츠 목록과 테넌트 범위 검증이 제공된다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 순환 참조가 생성·수정되지 않는다 | 완료 | 자기 참조·자손 지정 모두 `INVALID_STATUS`로 거부. 경로 prefix 기반 판정으로 O(1). 서비스 테스트 `move_shouldRejectSelfReference`, `move_shouldRejectDescendantAsParent` |
| 트리 경로/깊이/정렬이 이동 후에도 일관된다 | 완료 | 대상과 모든 자손의 `full_path`/`node_depth` 재계산. 서비스 테스트 `move_shouldUpdatePathAndDepthOfMovedBoard`, `move_shouldUpdateDescendantPathAndDepth`, `listTree_shouldOrderSiblingsBySortOrder` |
| 동일 콘텐츠-게시판 중복 연결이 방지된다 | 완료 | 서비스 사전 검사(`ALREADY_REGISTERED_VALUE`) + DB UNIQUE `(comp_oid, cnt_oid, board_oid)` 이중 방어. 서비스 테스트 `connect_shouldRejectDuplicateActiveMapping`, persistence 테스트 `duplicateCompCntBoard_shouldBeRejected` |
| 대표 게시판과 기본 게시판 규칙이 일관된다 | 완료 | `default_yn` 단일성 = 회사 1건, `primary_yn` 단일성 = 콘텐츠 1건. 기존 값 자동 해제. 서비스 테스트 `setDefault_shouldClearOtherDefaultAndSetTarget`, `connect_shouldClearOtherPrimaryWhenPrimaryYnIsY` |

**공통 완료 조건**

- [x] DBML과 엔티티/필드/PK/null/default/index/FK 대응 확인 — `uq_now_cms_board_comp_type_slug` UNIQUE + INDEX 4종, `uq_now_cms_cnt_board_comp_cnt_board` UNIQUE + INDEX 2종을 엔티티에 처음 반영
- [x] `cmm` → `persistence` → `service` → `service-default` 계층 계약 일치 — 게시판 SPI 8종 + 8종, 서비스 operation 8종 + 8종
- [x] `inter`, GraphQL, REST/WebMVC 계약과 구현 일치 — InterService capability 5종, GraphQL operation 16종, REST endpoint 16쌍
- [x] 정상 테스트와 통합 검증 경로 구축 — 단위 86건 + 통합 21건 + 컨트롤러 18건 + InterService 13건
- [x] 수행계획서 → 승인 → 구현계획서 → 승인 → 단계별 구현·보고 순서 준수

## 4. 확정된 정책

### 4.1 트리 경로와 깊이

- `full_path` = 루트→자신 순서의 게시판 OID를 `/`로 연결. 루트 게시판은 `/oid` 자기 자신.
- `node_depth` = 경로 세그먼트 수 - 1. 루트 게시판은 0.
- 경로는 `/`로 시작하고 `/`로 끝나지 않으며 빈 세그먼트가 없어야 한다.
- **OID 기반**이므로 slug 변경이 트리 구조에 영향을 주지 않는다.
- **최대 깊이 8**. `full_path VARCHAR(500)` 오버플로 방지. 초과 시 `DATA_VALIDATE_ERROR`.

### 4.2 부모-자식 이동

1. 대상 게시판을 row lock으로 조회 (동시 이동 직렬화).
2. 새 부모 검증: tenant 일치(`ACCESS_DENIED`), `item_status='ENABLED'`(`INVALID_STATUS`).
3. 자기 참조 거부.
4. **순환 검사**: 새 부모가 대상의 자손이면 거부 (경로 prefix 판정).
5. 대상의 새 경로·깊이 계산.
6. **자손 갱신**: 경로가 대상의 이전 경로를 prefix로 갖는 게시판의 경로·깊이 재계산.

- `sort_order`는 형제 정렬 값이므로 이동 시 변하지 않는다.

### 4.3 기본 게시판 `default_yn`

- `Y`/`N`. 단일성 범위는 **`comp_oid` 단위(회사 전체 1건)**.
  - 근거: DBML 인덱스 `(comp_oid, default_yn)` 순서 + "동일 comp_oid 내 default=Y 1건 권장" 주석.
- 부분 unique 미사용 → 서비스 트랜잭션이 유일성 보장 (`setDefault`가 기존 기본을 먼저 해제).
- `ENABLED` 게시판만 기본으로 지정 가능.

### 4.4 대표 게시판 `primary_yn`

- `Y`/`N`. 단일성 범위는 **`cnt_oid` 단위(콘텐츠당 1건)**.
  - 근거: DBML 인덱스 `(comp_oid, cnt_oid, primary_yn)` 순서 + "동일 cnt_oid 에서 primary=Y 1건 권장" 주석.
- 콘텐츠는 여러 게시판에 연결 가능하며 `primary_yn`은 대표 표시용.

### 4.5 중복 연결과 해제

- DBML UNIQUE `(comp_oid, cnt_oid, board_oid)` + 서비스 사전 검사 이중 방어.
- UNIQUE는 `item_status`와 무관하게 적용 → 해제된 매핑도 조합 점유. **재연결은 기존 row 재활성화**(idempotent connect).
- 해제는 물리 삭제 없이 `item_status='DISABLED'` 전환 (DBML 주석).

### 4.6 트리 조회

- `listByParent`: `parent_oid`가 null이면 루트 목록.
- `listTree`: `full_path` prefix로 한 번에 조회(N+1 방지) → 애플리케이션에서 트리 조립 → **DFS pre-order** 평탄화.
- prefix 조회는 **경계(구분자)까지 비교**한다. 단순 prefix LIKE는 `/b-root`와 `/b-root2`를 함께 조회할 수 있기 때문이다.

## 5. 주요 변경

### 5.1 CMM

- `CmsConst.BoardDefault` — Y/N + `isValid`/`isDefault`
- `CmsConst.BoardPrimary` — Y/N + `isValid`/`isPrimary`
- `CmsConst.BoardTree` — 깊이/길이 상수, 경로 구분자
- `CmsBoardPath`(신규) — 경로 조립·깊이 계산·자손 판정·자기 참조·깊이/형식 검증

### 5.2 Persistence

- `CmsBoardRepository` — tenant 범위 조회/트리 조회/row lock SPI 8종
- `CmsContentBoardRepository` — tenant 범위 조회/대표 조회/중복 검사 SPI 8종
- `CmsBoardEntity` — DBML UNIQUE + INDEX 4종 반영 (신규)
- `CmsContentBoardEntity` — DBML UNIQUE + INDEX 2종 반영 (신규)
- `CmsBoardJPARepository` — 쿼리 7종 (row lock·직계 자식·prefix 트리·기본 게시판·slug 중복·일괄 해제)
- `CmsContentBoardJPARepository` — 쿼리 8종 (row lock·활성 매핑·대표·중복 검사·일괄 해제)
- `CmsBoardJPAdapterRepository` / `CmsContentBoardJPAdapterRepository` — SPI 구현
- `CmsBoardRestRepository` / Controller — endpoint 8쌍
- `CmsContentBoardRestRepository` / Controller — endpoint 8쌍

### 5.3 Service

- `CmsBoardService` — operation 8종 (`get`/`listByParent`/`listTree`/`getDefault`/`disable`/`enable`/`setDefault`/`move`)
- `DefaultCmsBoardService` — 트리 경로 계산·이동·자손 재계산·순환 방지·기본 게시판 단일성·트리 조립
- `CmsContentBoardService` — operation 8종 (`get`/`listByContent`/`listByBoard`/`getPrimary`/`connect`/`unlink`/`setPrimary`/`reorder`)
- `DefaultCmsContentBoardService` — 중복 방지·idempotent connect·해제·대표 단일성·정렬

### 5.4 API

- GraphQL: `CmsBoardQuery`(4종), `CmsBoardMutation`(4종), `CmsContentBoardQuery`(4종), `CmsContentBoardMutation`(4종), 스키마 타입 10종, `Query`/`Mutation` 연결
- GraphQL controller: tenant을 로그인 사용자 정보로 서버 소유 값 주입 (클라이언트 입력 무시)
- InterService: `listBoards`, `listBoardContents`, `getDefaultBoard`, `connectBoard`, `unlinkBoard`

### 5.5 문서

- `now-cms/GLOSSARY.md` §5.7 신설 (5.7.1~5.7.7)
- `now-cms/GLOSSARY.md` §13.2 검증 표 `Board` 행 분리
- `now-cms/GLOSSARY.md` §15 질문 10·11번 신규 등록

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, service, service-default, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공.

### 6.2 테스트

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
| `CmsPubEventKeyTest` (#77 회귀) | 8 tests 성공 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 tests 성공 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 tests 성공 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 tests 성공 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 tests 성공 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 tests 성공 |
| **합계** | **305 tests 성공** (#78 신규 132개, 기존 회귀 173개) |

검증 내용:

- **트리 경로**: 루트/1단계/2단계 경로·깊이 계산, 루트 OID 추출, 경로 형식 검증(선행/후행 구분자, 빈 세그먼트, 길이 초과)
- **자손 판정**: 경계 구분자까지 비교해 `/b-1`과 `/b-10`을 오매칭하지 않음
- **이동**: 대상 경로·깊이 갱신, **자손 전체 경로·깊이 재계산**, 루트 이동, 형제 `sort_order` 유지
- **순환 방지**: 자기 참조 거부, 자손 지정 거부
- **깊이 상한**: 초과 시 `DATA_VALIDATE_ERROR`
- **기본 게시판**: 단일성 + 기존 값 자동 해제, 비활성 게시판 거부
- **대표 게시판**: 콘텐츠당 1건, 기존 대표 자동 해제
- **중복 연결**: 서비스 사전 검사 + DB UNIQUE 이중 검증, 비활성 매핑 재연결(idempotent), 해제 후 `listByContent`/`listByBoard`에서 제외
- **tenant 경계**: 이벤트·콘텐츠·게시판 tenant 검증, persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입
- **슬러그 중복**: `(comp_oid, board_type, board_slug)` UNIQUE, 다른 타입/다른 tenant 허용

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. **고아 게시판 처리 정책**: 부모가 비활성화되면 자식은 고아가 된다. 승격하지 않으며, 자동 회수/삭제 정책은 미확정. GLOSSARY.md §15 질문 10번
2. **게시판 slug 유일성 계약**: DBML UNIQUE가 `(comp_oid, board_type, board_slug)`이므로 같은 slug를 다른 타입으로 허용. URL 관점 계약은 미확정. GLOSSARY.md §15 질문 11번
3. **게시판 물리 삭제 정책**: `remove` 시 하위 게시판·연결 매핑의 처리가 아직 정책화되지 않았다. DBML FK가 `delete: no action`이라 DB는 자식 행을 막지만 서비스 계층 정책이 필요하다
4. now-am 권한 resource/action 문자열 확정 및 CMS 권한 연동: 후속 보안 이슈. 현재는 서버 소유 tenant 주입 + tenant 경계 검증
5. 실제 다중 인스턴스 동시 이동 스레드 테스트: row lock 메커니즘 검증과 단위 테스트 수준까지만 검증
6. `now_cms_taxon`(분류 트리) 미구현: 게시판과 동일한 자기참조 트리 패턴을 재사용할 수 있다
7. CMS WebUI 게시판 관리 화면: 이슈 #83
8. 통합 서버 GraphQL schema 수집 검증: 이슈 #84

## 8. 최종 상태

- 이슈 #78 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
