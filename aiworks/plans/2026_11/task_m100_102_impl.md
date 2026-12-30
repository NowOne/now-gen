# CMS 게시판 트리·콘텐츠 매핑 구현 구현계획서

> 본 문서는 `aiworks/plans/2026_11/task_m100_102.md`(수행계획서 v1)의 **구현계획서**다.
> 모드: **BATCH** — front matter `mode: BATCH`, `batch.approved_stages: 1-5`.
> **이 계획서가 사전 일괄 승인을 받으면 Stage 1~5 가 자동 진행된다.** 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.

## 1. 단계 개요

| Stage | 제목 | 산출물 | 검증 | 커밋 메시지 |
| --- | --- | --- | --- | --- |
| 1 | 게시판 트리 규칙 계층 + 영속 조회·제약 | `CmsBoardGuard` 신규 · 게시판 조회 SPI · 엔티티 UNIQUE/index · 테스트 3종 | cmm·service-default·persistence-jpa 컴파일 + 신규 테스트 3종 | `feat(cms): #102 Stage 1 게시판 트리 규칙 계층과 영속 조회·제약` |
| 2 | 게시판 서비스 구현 | `CmsBoardService` 확장 · `DefaultCmsBoardService` 규칙 구현 · 테스트 2종 | 서비스 단위 + H2 트리 이동 통합 테스트 | `feat(cms): #102 Stage 2 게시판 서비스 규칙 구현` |
| 3 | 콘텐츠-게시판 매핑 계층 | `CmsContentBoardService` 확장 · `DefaultCmsContentBoardService` 구현 · 테스트 2종 | 서비스 단위 + H2 UNIQUE 제약 테스트 | `feat(cms): #102 Stage 3 콘텐츠-게시판 매핑 계층 구현` |
| 4 | 공개 계약(GraphQL) + UI 등록 | SDL operation · GraphQL 서비스·컨트롤러 · UI gql 등록 · 테스트 2종 | GraphQL 컨트롤러 테스트 + SDL 조립(조건부) | `feat(cms): #102 Stage 4 게시판·매핑 GraphQL 공개 계약과 UI 등록` |
| 5 | 회귀 검증 · GLOSSARY 현행화 · 최종 결과보고서 | `GLOSSARY.md` §5.7 현행화 · 회귀 · `graphify update .` · 최종 보고서 | now-cms 5모듈 회귀 기준선(205) 비교 | `docs(cms): #102 Stage 5 회귀 검증과 GLOSSARY 현행화` |

- 단계 간 의존: Stage 2 → Stage 1 산출물, Stage 3 → Stage 1 규칙 계층, Stage 4 → Stage 2·3 operation, Stage 5 → 1~4.
- 각 Stage 1 커밋. 검증 실패 시 **그 Stage 커밋을 만들지 않고** 해당 Stage 에서 수정·재검증한다.

## 2. Stage 상세

### Stage 1 — 게시판 트리 규칙 계층 + 영속 조회·제약

**작업**
1. `CmsBoardGuard`(신규, `now-cms-service-default/.../service/util/`) — 검증 전용 유틸:
   - `validateCompOwnership(dto, compOid)` : 게시판의 `comp_oid` 가 요청 `compOid` 와 다르면 `ACCESS_DENIED`.
   - `validateDepth(String fullPath)` : `CmsBoardPath.isTooDeep` / `isValidFullPath` 로 `DATA_VALIDATE_ERROR`.
   - `validateNoCycle(oid, parentFullPath, newParentFullPath)` : 자기 참조(`CmsBoardPath.isSelfReference`)·자손 지정(`CmsBoardPath.isDescendantPath`) 거부(`INVALID_STATUS`).
   - `validateLengths(...)` : `board_name`/`board_slug`/`board_code`/`board_type`/`board_desc` 최대 길이(`CmsConst.BoardTree`).
   - `validateDefaultYn(String)` / `validatePrimaryYn(String)` : `CmsConst.BoardDefault`·`BoardPrimary.isValid`.
   - 규칙은 **순수 함수**(I/O 없음)로 작성해 단위 테스트를 용이하게 한다.
2. `CmsBoardRepository`(SPI) 추가 — tenant 조건 조회:
   - `List<CmsBoard.DTO> findByCompOidAndParentOid(String compOid, String parentOid)` (parentOid null → 루트)
   - `List<CmsBoard.DTO> findDescendantsByCompOidAndFullPathStartingWith(String compOid, String fullPathPrefix)`
   - `Optional<CmsBoard.DTO> findDefaultByCompOid(String compOid)`
   - `Optional<CmsBoard.DTO> findByCompOidAndBoardTypeAndBoardSlug(String compOid, String boardType, String boardSlug)`
   - `Optional<CmsBoard.DTO> findByCompOidAndOid(String compOid, String oid)` (소유권 확인용)
3. `CmsBoardJPARepository` 파생 쿼리 + `CmsBoardJPAdapterRepository` 구현. `findByOidForUpdate`(기존 `@Lock(PESSIMISTIC_WRITE)`) 재사용.
4. `CmsBoardEntity` 에 `@Table(uniqueConstraints = @UniqueConstraint(name="uq_now_cms_board_comp_type_slug", columnNames={"comp_oid","board_type","board_slug"}))` + `@Index` 4건 반영.
5. 테스트 3종 신규(T1·T2·T3).

**주의**
- `CmsBoardPath`·`CmsConst.BoardTree` 의 **경로/깊이 규칙 값은 변경하지 않는다**(D1).
- `AbstractTreeService` 등 `now-cm` 공통 코드는 수정하지 않는다.

### Stage 2 — 게시판 서비스 구현

**작업**
1. `CmsBoardService`(SPI) 확장: `disable`/`enable`/`setDefault`/`move`/`listByParent`/`listTree`. `add`/`edit` 는 `CmTreeService` 계약을 유지하되 서비스 구현에서 규칙을 적용한다.
2. `DefaultCmsBoardService` 구현:
   - `add` : `comp_oid` 필수, 부모 검증(같은 회사·`ENABLED`), 경로·깊이 계산(`CmsBoardPath`), 깊이 상한, slug 중복 사전 검사, `default_yn` 정규화(`Y`/`N`).
   - `edit` : 이름·슬러그 등 변경. `parent_oid` 변경은 **`move` 로만 허용**하고 `edit` 경로에서는 부모 변경을 거부(`INVALID_STATUS`)하여 경로 규칙 단일화.
   - `move(compOid, oid, parentOid)` : 대상 row lock(`lockByOid`) → 부모 조회·검증(같은 회사·`ENABLED`) → 자기참조·자손 순환 거부 → 새 경로·깊이 계산 → 대상 갱신 → **자손 prefix 조회 후 경로·깊이 재계산**(D4) → `sort_order` 유지.
   - `disable` : `item_status='DISABLED'`. 하위 일괄 비활성화 없음. 기본 게시판이었다면 `default_yn='N'` 해제.
   - `enable` : `item_status='ENABLED'`.
   - `setDefault` : 회사당 1건 — 기존 기본 게시판 해제 후 지정. `ENABLED` 만 지정 가능.
   - `listByParent` : tenant 조건 + `parent_oid` (null → 루트).
   - `listTree` : `rootOid` 기준 prefix 조회 → **DFS pre-order** 평탄화. `rootOid` 가 없으면 전체 루트부터.
3. 테스트 2종 신규(T4·T5). T5 는 H2 + Hibernate `Configuration` + 동시 이동 스레드로 "동일 대상 동시 이동이 순차화되어 최종 경로가 일관된다" 를 검증한다(단일 스키마 기준).

**주의**
- 트랜잭션은 `@Transactional` 선언적만 사용한다(D17).
- `TransactionTemplate` 을 서비스 계층에 두지 않는다(AGENTS.md §5).

### Stage 3 — 콘텐츠-게시판 매핑 계층

**작업**
1. `CmsContentBoardRepository`(SPI) 추가: `findByCompOidAndCntOidAndBoardOid` · `findByCompOidAndCntOid` · `findByCompOidAndCntOidAndPrimaryYn` · `findByCompOidAndBoardOid`(활성 매핑, 정렬) · `countByCompOidAndCntOidAndPrimaryYn`.
2. `CmsContentBoardJPARepository` 파생 쿼리 + 어댑터 구현.
3. `CmsContentBoardEntity` 에 `@UniqueConstraint(name="uq_now_cms_cnt_board_comp_cnt_board", columnNames={"comp_oid","cnt_oid","board_oid"})` + `@Index` 2건 반영.
4. `CmsContentBoardService`(SPI) 확장: `connect`/`unlink`/`setPrimary`/`reorder`/`listByBoard`.
5. `DefaultCmsContentBoardService` 구현:
   - `connect` : 대상 게시판·콘텐츠 존재·tenant 일치 확인 → 기존 조합 조회 → 있으면 `ENABLED` 로 **재활성화**(idempotent, `sort_order` 는 유지) / 없으면 신규 생성. 중복은 사전 검사와 DB UNIQUE 를 **동일 오류 코드**로 수렴(D8). `primaryYn='Y'` 면 기존 대표 해제 후 지정(D7).
   - `unlink` : 물리 삭제 없이 `item_status='DISABLED'`.
   - `setPrimary` : 콘텐츠당 1건 — 기존 대표 해제 후 지정. `ENABLED` 매핑만 지정 가능.
   - `reorder` : `sort_order` 갱신.
   - `listByBoard` : 활성 매핑만, `sort_order` → `insert_time` → `oid` 정렬(D11).
6. 테스트 2종 신규(T6·T7). T7 은 H2 UNIQUE 제약 실제 동작을 검증한다.

### Stage 4 — 공개 계약(GraphQL) + UI 등록

**작업**
1. SDL 추가:
   - `cms.board.graphqls` : `CmsBoardMutation` 에 `disable(oid: String!): CmsBoard` · `enable(oid: String!): CmsBoard` · `setDefault(oid: String!): CmsBoard` · `move(oid: String!, parentOid: String): CmsBoard`, `CmsBoardQuery` 에 `listByParent(compOid: String!, parentOid: String): [CmsBoard]` · `listTree(compOid: String!, rootOid: String): [CmsBoard]`.
   - `cms.contentboard.graphqls` : `CmsContentBoardMutation` 에 `connect(compOid: String!, cntOid: String!, boardOid: String!, primaryYn: String): CmsContentBoard` · `unlink(compOid: String!, cntOid: String!, boardOid: String!): CmsContentBoard` · `setPrimary(compOid: String!, cntOid: String!, boardOid: String!): CmsContentBoard` · `reorder(compOid: String!, cntOid: String!, boardOid: String!, sortOrder: Long!): CmsContentBoard`, `CmsContentBoardQuery` 에 `listByBoard(compOid: String!, boardOid: String!): [CmsContentBoard]`.
   - **operation 이름은 관리자 서버 `CmsGraphqlSchemaTest` 요구와 동일하게 한다**(D13).
2. GraphQL 서비스 SPI(`CmsBoardGqlService`·`CmsContentBoardGqlService`) 확장 + `Default*` 위임 구현 + 컨트롤러 매핑.
3. UI gql 등록(2개 파일). 등록만 하고 `dist/` 는 건드리지 않는다.
4. 테스트 2종 신규(T8·T9).

**주의**
- GraphQL 컨트롤러는 `AbstractBaseMutationGqlController` 패턴을 따른다(#101 선례).
- WebUI JS 는 `innerJS.gql.setQuery(...)` 등록 형태로만 추가한다.

### Stage 5 — 회귀 검증 · GLOSSARY 현행화 · 최종 결과보고서

**작업**
1. 회귀 검증(§7.1 Stage 5 명령) — 기준선 205 대비 초과 실패 0.
2. `now-cms/GLOSSARY.md` §5.7 현행화 — 구현된 실제 동작(경로·깊이·이동·순환·기본/대표 단일성·중복 방지·목록·트리 조회·공개 operation)과 문서 차이를 갱신. **GLOSSARY 를 구현에 뒤집어쓰지 않는다.**
3. `graphify update .` 실행(사용 가능 시). 실패 시 보고하고 일반 탐색으로 대체.
4. `aiworks/working/2026_11/task_m100_102_stage5.md` · `aiworks/report/2026_11/task_m100_102_report.md` 작성(최종 결과보고서: 자동 승인 Stage 목록과 직접 승인 Stage 목록 구분 — `references/batch-mode.md` §7) · `aiworks/todos/2026_11/todo_20261108.md` #102 행 갱신.

## 3. 허용 파일 목록

수행계획서 `aiworks/plans/2026_11/task_m100_102.md` §5 의 **허용 파일 목록이 그대로 적용**된다. 목록 밖 파일 변경이 필요해지면 **Stage 커밋을 만들지 않고** Batch 강제 중단 조건 2 로 처리한다.

## 4. 검증 환경 확정 (2026-11-08, #101 확정본 재사용)

```powershell
$env:JAVA_HOME='C:\dev\jdk\jdk25'; $env:GRADLE_USER_HOME='C:\gh2'
$env:Path="C:\dev\jdk\jdk25\bin;$env:Path"
./gradlew -I C:\Users\이원준\AppData\Local\Temp\opencode\mem-only.init.gradle --offline --no-daemon "-Dorg.gradle.jvmargs=-Xmx640m -Dfile.encoding=UTF-8" <TASK>
```

- `spotlessCheck` 만은 **기본 GRADLE_USER_HOME**(한글 경로) + `--offline` 으로 실행한다. 한글 경로에서는 Gradle 테스트 워커 classpath argfile 이 깨져 `ClassNotFoundException: GradleWorkerMain` 이 난다.
- 내부 Nexus(`192.168.11.9:8888`)는 도달 불가 → **항상 `--offline`**.
- `now-cm-webui` `dist/` 재생성 태스크(`minifyJsBase`/`minifyJsLocales`/`minifyJsInfos`/`minifyJsUI`/`minifyJS`)는 **제외**하고, 필요 시 `-x` 로 개별 제외한다.

## 5. 커밋 규칙

- Stage 별 1개 커밋. 허용 파일만 `git add` 한다.
- 커밋 메시지: `feat(cms): #102 Stage N <설명>` / `docs(cms): #102 Stage N <설명>`.
- Stage 5 는 문서 + GLOSSARY 만 커밋한다(소스 변경 없음).
- 통합(`local/task102` → `local/devel` → `devel`)과 `origin/devel` push, Issue 종료는 **Batch 금지 동작**이며 별도 승인이 필요하다.
