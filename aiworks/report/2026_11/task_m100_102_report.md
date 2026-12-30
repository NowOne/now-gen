# CMS 게시판 트리·콘텐츠 매핑 구현 최종 결과보고서

> Issue: [#102](https://github.com/NowOne/now-msa/issues/102) `[CMS] 게시판 트리·콘텐츠 매핑 구현`
> Provider/프로젝트: `github` / `NowOne/now-msa` · 마일스톤 `V1.0.0`(=`m100`) · 브랜치 `local/task102`
> 수행계획서 v1·v2 · 구현계획서 v1 · 실행 모드: **BATCH** (front matter `mode: BATCH`, `approved_stages: 1-5`)

## 1. 작업 개요

`now_cms_board`(게시판 트리)와 `now_cms_cnt_board`(콘텐츠-게시판 매핑) 위에 **게시판 트리 도메인 규칙 계층 + 콘텐츠-게시판 매핑 계층 + GraphQL 공개 계약**을 구현했다. 실행 중 작업지시자가 설계를 재조정해(단일 tenant 처리 · 상위 트리 메소드 최대 재사용) Stage 1~4 산출물을 재작업했고, 그 결과가 본 보고의 최종 상태다.

- 착수 시점: DBML v1.4 정의 + 생성 스켈레톤 + 경로 유틸(`CmsBoardPath`) + 상수(`CmsConst.BoardTree`)만 존재했고 **업무 규칙·공개 계약·검증이 전무**했다.
- 종료 시점: 경로·깊이·정렬 규칙, 순환 방지, 동시성 정책, 기본/대표 게시판 단일성, 매핑 중복 방지, GraphQL operation 11종, 테스트 40여 건이 갖춰졌다.

## 2. 구현 내용

### 2.1 게시판 트리 규칙 계층
- **경로·깊이**: `full_path`(루트→자신 OID, `/` 구분)·`node_depth`(세그먼트-1). SSOT 는 `CmsBoardPath` + `CmsConst.BoardTree`.
- **이동(`move`)**: 상위 `processChangeParentOrder` 사용 → 부모 lock, `validateTreeMove` 로 자기 참조·자손 지정 순환 거부, 경로·깊이 재계산, **자손 `updateChildrenPath` 일괄 갱신**. 도메인 계층은 부모 활성 확인·깊이 8 상한(자손은 **카운트 사전 검증**)만 추가.
- **정렬**: `sort_order` 는 이동해도 불변(`processParentOrder` override 로 이동 전 값 복원).
- **상태(`disable`/`enable`)**: 상위 `processChangeUseYn` 사용 → 비활성화는 **자손까지 함께**, 활성화는 **부모가 모두 활성일 때만** 허용.
- **기본 게시판(`default_yn`)**: 게시판 중 1건. 기존 기본 해제 → 지정 → 자기 조정(가장 오래된 1건만 유지).
- **트리 조회**: `listByParent`(루트 포함)·`listTree`(prefix 조회 + DFS pre-order, 구분자 경계 포함).

### 2.2 콘텐츠-게시판 매핑 계층
- `connect`(중복 방지·멱등 재연결) · `unlink`(물리 삭제 없이 `DISABLED`) · `setPrimary`(콘텐츠당 1건, 콘텐츠 행 lock) · `reorder` · `listByBoard`(활성만, 결정적 정렬).
- 중복 방지는 **서비스 사전 검사 + DB UNIQUE `(comp_oid, cnt_oid, board_oid)` 이중 방어**, 위반은 `ALREADY_REGISTERED_VALUE` 로 수렴.

### 2.3 공개 계약
- GraphQL: `cmsBoard.disable/enable/setDefault/move/listByParent/listTree`, `cmsContentBoard.connect/unlink/setPrimary/reorder/listByBoard`.
- 관리자 서버 `CmsGraphqlSchemaTest` 가 요구하는 #78 게시판 operation 5개(`connect`/`unlink`/`setPrimary`/`reorder`/`listTree`)가 SDL 에 선언되어 **그 테스트의 해당 구간이 해소**되었다.
- WebUI gql 등록만 수행(화면 구현은 #107). `dist/` 재생성 없음.

## 3. 설계 결정(v2 개정 반영)

| # | 결정 | 근거 |
|---|---|---|
| D1 | 경로·깊이 SSOT 는 `CmsBoardPath` + `CmsConst.BoardTree` | GLOSSARY §5.7.1 |
| D2 | 규칙은 서비스 계층 `CmsBoardGuard` 에서만 검증(필수값·길이·깊이·Y/N) | `CmsRouteGuard` precedent |
| D3 | 게시판 SPI: `disable(oid)`·`enable(oid)`·`setDefault(oid)`·`move(oid,parentOid)`·`listByParent(parentOid)`·`listTree(rootOid)` | Issue 범위 + v2(tenant 인자 제거) |
| D4 | 자손 경로·깊이 갱신은 **상위 `updateChildrenPath`** | 작업지시자 지시(기존 메소드 재사용) |
| D5 | 이동·순환 판정·자손 갱신은 **상위 `processChangeParentOrder`** | 작업지시자 지시 |
| D6 | `default_yn` 단일성 = 게시판 중 1건(단일 tenant) | GLOSSARY §5.7.4 + v2 |
| D7 | `primary_yn` 단일성 = 콘텐츠당 1건(콘텐츠 행 lock) | GLOSSARY §5.7.5 |
| D8 | 중복 연결 = 사전 검사 + DB UNIQUE 이중 방어, 동일 오류 코드 | GLOSSARY §5.7.5 |
| D9 | 해제 = `DISABLED` 전환, 재연결 = 기존 row 재활성화 | GLOSSARY §5.7.5 |
| D10 | 매핑 SPI 5종, tenant 인자 없음 | Issue 범위 + v2 |
| D11 | `listByBoard` = 활성만, `sort_order`→`insert_time`→`oid` | GLOSSARY §5.7.6 |
| D12 | 트리 조회 = prefix + DFS pre-order, 구분자 경계 비교 | GLOSSARY §5.7.7 |
| D13 | GraphQL operation 명칭 = 관리자 서버 테스트 요구와 동일 | `CmsGraphqlSchemaTest` 124~128행 |
| D14 | DBML 무변경 | 현행 v1.4 가 요구 충족 |
| D15 | 엔티티에 UNIQUE/index 반영(운영 DDL 별도) | #100·#101 precedent |
| D16 | UI 는 등록만, `dist/` 재생성 금지 | #100·#101 precedent |
| D17 | 서비스 계층은 `@Transactional` 선언적만 | AGENTS.md §5 |
| D18 | **단일 tenant 처리** — 도메인 코드에 tenant 분기 없음 | 작업지시자 지시 |
| D19 | slug 유일성 = `(board_type, board_slug)` 사전 검사 + DB UNIQUE | DBML + v2 |
| D20 | `sort_order` = 형제 정렬 값, 이동 시 불변 | GLOSSARY §5.7.2 |

## 4. 변경 파일

**서비스·영속 계층** — `CmsBoardService` · `DefaultCmsBoardService` · `CmsContentBoardService` · `DefaultCmsContentBoardService` · `CmsBoardGuard` · `CmsBoardRepository` · `CmsBoardJPARepository` · `CmsBoardJPAdapterRepository` · `CmsContentBoardRepository` · `CmsContentBoardJPARepository` · `CmsContentBoardJPAdapterRepository` · `CmsBoardEntity` · `CmsContentBoardEntity`

**GraphQL 계층** — `CmsBoardGqlService` · `DefaultCmsBoardGqlService` · `CmsBoardMutationGqlController` · `CmsBoardQueryGqlController` · `CmsContentBoardGqlService` · `DefaultCmsContentBoardGqlService` · `CmsContentBoardMutationGqlController` · `CmsContentBoardQueryGqlController` · `cms.board.graphqls` · `cms.contentboard.graphqls` · `cms.board.gql.query.js` · `cms.contentboard.gql.query.js`

**신규 리소스** — `now-cms/now-cms-webmvc-server/src/main/resources/dbquery/db.query.common.xml` · `db.query.h2.xml` (base 트리 SQL 제공)

**테스트(신규)** — `CmsBoardPathTest` · `CmsBoardGuardTest` · `CmsBoardConstraintTest` · `DefaultCmsBoardServiceTest` · `CmsBoardTreeIntegrationTest` · `DefaultCmsContentBoardServiceTest` · `CmsContentBoardConstraintTest` · `CmsBoardGqlControllerTest` · `CmsContentBoardGqlControllerTest`

**문서** — 수행계획서 v1·v2 · 구현계획서 v1 · Stage 1~5 보고서 · `now-cms/GLOSSARY.md` §5.3·§5.4·§5.7 현행화 · todos

## 5. 커밋 이력

| 커밋 | 내용 |
|---|---|
| `5f8820a1b` | 수행계획서 v1 + 구현계획서 v1 (Batch 모드) |
| `5d4f78754` | Stage 1 게시판 트리 규칙 계층 + 영속 조회·제약 |
| `0a314711c` | Stage 2 게시판 서비스 규칙 구현 |
| `cfe8f8465` | Stage 3 콘텐츠-게시판 매핑 계층 구현 |
| `ba9b62d01` | Stage 4 게시판·매핑 GraphQL 공개 계약과 UI 등록 |
| `cc87fe099` | **재작업** — 단일 tenant + 상위 트리 메소드 재사용 기준 (작업지시자 지시) |

## 6. 검증 결과

| 검증 | 종료 코드 | 결과 |
|---|---|---|
| now-cms 5모듈 회귀 | 0 | **266건 통과 / 실패 0 / 오류 0 / 스킵 0** (기준선 205 → +61) |
| `spotlessCheck` (변경 모듈 7종) | 0 | 통과 (`spotlessApply` 미실행) |
| `:now-mvc-server:now-admin-mvc-server:test --tests CmsGraphqlSchemaTest` (minify 제외) | 1 | SDL 조립·WebUI gql 검증·루트 선언 통과, `issue`(#106) 부재로 1건 실패 — **#102 범위 밖** |
| `graphify update .` | 0 | 코드 그래프 재구축 |

- 회귀는 **오케스트레이터가 독립 재실행**해 확인했다(재작업 코드 기준 266건/실패 0).

## 7. 수락 조건(AC) 충족

| AC | 충족 | 근거 |
|---|---|---|
| AC1 루트 경로·깊이 0, 자식 경로·깊이 | ✅ | base `processAdd` + `CmsBoardPath` |
| AC2 경로 형식·길이 500 | ✅ | `CmsBoardGuard.validateDepth` |
| AC3 깊이 8 초과 거부 | ✅ | 대상 `validateDepth` + 자손 카운트 사전 검증 |
| AC4 자기 참조 거부 | ✅ | base `validateTreeMove` → `INVALID_STATUS` |
| AC5 자손 지정 순환 거부 | ✅ | base `validateTreeMove` (경로 prefix) |
| AC6 이동 후 대상·자손 경로/깊이 재계산 | ✅ | base `processChangeParentOrder` + `updateChildrenPath` |
| AC7 이동 시 `sort_order` 불변 | ✅ | `processParentOrder` override |
| AC8 단일 tenant 처리 | ✅ | tenant 인자·조건·주입 전면 제거 |
| AC9 비활성화는 자손까지, 활성화는 부모 활성 확인 | ✅ | base `processChangeUseYn` |
| AC10 기본 게시판 1건 | ✅ | 해제→지정→자기 조정 |
| AC11 비활성 게시판은 기본 지정 불가 | ✅ | `requireEnabled` |
| AC12 `listByParent` 루트 조회 | ✅ | `findByParentOid(null)` |
| AC13 `listTree` DFS pre-order·경계 분리 | ✅ | prefix(구분자 포함) + DFS |
| AC14 중복 연결 동일 오류 코드 | ✅ | 사전 검사 + DB UNIQUE → `ALREADY_REGISTERED_VALUE` |
| AC15 해제 `DISABLED`·재연결 재활성화 | ✅ | `connect`/`unlink` |
| AC16 대표 게시판 콘텐츠당 1건 | ✅ | 콘텐츠 행 lock + 해제/지정 |
| AC17 `listByBoard` 활성·결정적 정렬 | ✅ | `findActiveByBoardOid` |
| AC18 GraphQL 5 operation 호출 가능 | ✅ | SDL·컨트롤러·서비스·UI 등록 |
| AC19 H2 UNIQUE·인덱스 실제 생성 | ✅ | `CmsBoardConstraintTest`·`CmsContentBoardConstraintTest` |
| AC20 회귀 기준선 초과 실패 0 | ✅ | 266건/실패 0 |

## 8. 승인 이력 (자동 승인 vs 직접 승인)

| 종류 | 대상 | 상태 | 출처 |
|---|---|---|---|
| 수행계획·구현계획 | v1 | APPROVED | 사용자 명시 승인 "batch 모드로 승인 (권장)" (2026-11-08) |
| Batch 사전 일괄 승인 | Stage 1~5 | APPROVED | 동일 승인 문구 · front matter `approved_stages: 1-5` |
| Stage 1~4 | 각 Stage | APPROVED(자동) | 사전 일괄 승인(계획서 v1 §4 승인) |
| **설계 재조정(v2)** | 단일 tenant + 상위 메소드 재사용 | APPROVED(직접) | **작업지시자 명시 지시**(2026-11-08) — 재작업에 반영 |
| Stage 3 `connect` 중복 semantics | 활성=오류 / DISABLED=재활성화 | APPROVED(직접) | 작업지시자 확정(에스컬레이션 회신) |
| 하위 일괄 비활성화 | base `processChangeUseYn` 채택 | APPROVED(직접) | 작업지시자 지적("자식은 사용할 수 없는 것 아닌가") |
| 최종 승인 | 본 보고서 | **APPROVED** | 사용자 명시 승인 "최종 승인 + 통합 + Issue 종료 (권장)" (2026-11-08) | 2026-11-08 |
| 통합(merge·push) | `local/task102` → `local/devel` → `devel` | **APPROVED** | 동일 승인 문구 | 2026-11-08 |
| Issue 종료 | #102 | **APPROVED** | 동일 승인 문구 | 2026-11-08 |

## 9. 잔여 위험·후속

1. **형제 `sort_order` 빈 구간**: base `plusSiblingSortOrder`(+1) 부수효과. 정렬 순서는 유지.
2. **기본 게시판 동시 지정**: 공통 잠금 앵커 부재로 일시적 2건 가능(자기 조정으로 최종 1건).
3. **저장소 기존 키 불일치**: `query.cmm.tree.children.status.count` ↔ base 기대 `query.cmm.tree.self.children.useyn.count`. 현재 미사용.
4. **단일 스키마 H2 검증 기준**: 운영 DB 동작 동일성·다중 스키마는 단정하지 않음(작업지시자 지시로 다중 스키마 고려 제거).
5. **공통 모듈 갭**: `node_depth` DBML `BIGINT` ↔ 엔티티 `Integer`, `sort_order` null 허용 → `now-cm` 범위 밖.
6. **후속 이슈**: `now-cms-inter` 공개 조회 API(#107·#108), 관리자 화면(#107), `getByTenant` SDL 필드 필요 시(#107), 웹훅·미리보기 operation(#106).

## 10. 통합·Issue 종료 기록

- **최종 승인**: 2026-11-08, 사용자 명시 승인("최종 승인 + 통합 + Issue 종료").
- **통합**: `local/task102` → `local/devel` 병합(`f0a2b0509`) → `devel` 병합(`31b48e5c5`) → `origin/devel` push 완료. `local/task102`·`local/devel` 은 로컬 전용, push 는 `devel` 만 수행했다.
- **Issue 종료**: `gh issue close 102` 로 구현 요약 코멘트 부착 후 종료. Milestone `V1.0.0`(=`m100`).
- **미실행으로 남긴 검증**: `:now-mvc-server:now-admin-mvc-server:test` 전체, `:now-cm:now-cm-gen:test`, 루트 `build`/`test`, GenTest 재실행, 운영 DB 접근, 다중 스키마 동작 검증(#108).
