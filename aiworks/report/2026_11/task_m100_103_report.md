# CMS 분류 체계·콘텐츠 분류 매핑 구현 최종 결과보고서

## 1. 결과·승인 상태

- 이슈: [#103](https://github.com/NowOne/now-msa/issues/103) `[CMS] 분류 체계·콘텐츠 분류 매핑 구현`
- 마일스톤: `V1.0.0` / 문서 식별자 `m100`
- 브랜치: `local/task103` (기준 `8ddbe9e26` = `local/devel`)
- 작업 유형 / 위험도: `NEW_FEATURE` + `DATABASE` + `ARCHITECTURE` + `TEST` / `HIGH`
- Task Tiering: Full Task — 4단계, 매 Stage 완료 시 승인
- 실행 모드: INTERACTIVE
- 수행계획서: [task_m100_103.md](../../plans/2026_11/task_m100_103.md) v1 — **승인 완료(2026-11-09)**
- 구현계획서: [task_m100_103_impl.md](../../plans/2026_11/task_m100_103_impl.md) v1 — **승인 완료(2026-11-09)**
- 단계별 보고: [stage1](../../working/2026_11/task_m100_103_stage1.md) · [stage2](../../working/2026_11/task_m100_103_stage2.md) · [stage3](../../working/2026_11/task_m100_103_stage3.md) · stage4(본 문서)
- **Stage 1·2·3 승인 완료**(2026-11-09). Stage 4(문서 현행화 + 최종 회귀 + 보고서) 완료 후 최종 승인을 요청한다.

## 2. 작업지시자 지시와 반영

| # | 지시 | 반영 |
| --- | --- | --- |
| 1 | "D1: dbml에 이미 있고, entity에도 있음." | **저장형 확정.** DBML·엔티티에 이미 있는 `full_path`+`node_depth`+`sort_order` 를 기준으로 **문서( GLOSSARY §5.8 · `CmsConst.Taxon`)만 현행화**했다. 분류에 새 경로 계층을 만들지 않았다 |
| 2 | "U3: dbml Integer로 변경(이미 했어)." | `node_depth` 를 DBML `INT` 로 정정. 엔티티 `AbstractTreeEntity.nodeDepth` 가 `Integer` 이므로 **JPA 컬럼 재선언 불필요 · `now-cm` 무수정**으로 해소됐다 |
| 3 | "now_cms_taxon dbml 500으로 변경 완료." | `full_path` 를 DBML `VARCHAR(500)` 으로 정정. `CmsConst.Taxon.MAX_FULL_PATH_LENGTH` → 500, `CmsTaxonTreePath` 검증 기준도 500 으로 정합 |
| 4 | Issue #103 범위 | 분류 트리 생성·수정·비활성화·조회, 부모 이동과 경로·깊이, 순환 방지·동시성, 리비전 단위 매핑 생성·수정·해제·정렬, slug 유일성, 분류 변경과 콘텐츠 재작성 정책 — 모두 구현 |

## 3. 단계별 결과

| Stage | 내용 | 커밋 | 검증 |
| --- | --- | --- | --- |
| 1 | 스키마 정합 + `CmsTaxonGuard` 규칙 계층 + 분류 트리 서비스(`listByParent`·`listTree`) | `b6e18d6b9` | now-cms 283건 / 실패 0 |
| 2 | `CmsContentTaxonGuard` + 콘텐츠-분류 매핑 서비스(`connect`·`unlink`·`reorder`·`listByTaxon`) | `f2144defa` | now-cms 294건 / 실패 0 |
| 3 | GraphQL 계약(SDL·gql 서비스·컨트롤러) + UI 쿼리 6종 | `c1e08db96` | now-cms 299건 / 실패 0 |
| 4 | GLOSSARY §5.8 현행화 + §13·§14·§15 갱신 + 최종 회귀 | (본 커밋) | now-cms 299건 / 실패 0 |

## 4. 최종 구현 계약

### 4.1 데이터·영속성

- DBML v1.5 가 SSOT. `now_cms_taxon` 은 `sort_order BIGINT default 0` · `node_depth INT default 0` · `full_path VARCHAR(500)` 과 비유일 인덱스 4종을 갖는다. `now_cms_cnt_taxon` 은 `rev_oid` NOT NULL 과 인덱스 3종을 갖는다.
- **DBML↔엔티티 완전 정합** — `node_depth` 는 공통 트리 엔티티의 `Integer` 와, `full_path` 는 `VARCHAR(500)` 과 일치한다. H2 DDL 로 실제 컬럼 타입·인덱스 생성을 확인했다(`CmsTaxonConstraintTest`). `CmsTaxonEntity`·`CmsContentTaxonEntity` 에 DBML 인덱스를 `@Index` 로 선언했다.
- **작업지시자 변경분 3건을 승계했다** — `now_cms_taxon.node_depth` `BIGINT→INT`, `now_cms_board.node_depth` `BIGINT→INT`, `now_cms_taxon.full_path` `VARCHAR(1000)→VARCHAR(500)`. 새로 쓰지 않고 정합만 했다.

### 4.2 분류 트리

- **저장형** — `full_path` 는 루트→자신 순서의 OID 구조 경로, `node_depth` 는 루트 0, `sort_order` 는 형제 정렬. 계산·갱신은 **공통 트리 서비스**가 담당하며 분류는 자체 규칙을 갖지 않는다.
- **순환 방지** — 공통 `validateTreeMove` 의 `full_path` prefix 비교로 O(1). 자기 참조·자손 지정 모두 `INVALID_STATUS` 로 거부되고 DB 상태는 바뀌지 않는다.
- **자손 깊이 상한** — 이동 전에 카운트 조회로 사전 검증한다. 깊이 16 초과 이동은 전체가 롤백된다.
- **동시성** — 대상 분류 `row lock`(`findByOidForUpdate`)으로 이동이 직렬화된다.
- **slug 유일성** — `taxon_type` + `taxon_slug` 조합 기준 서비스 사전 검사. 중복은 `ALREADY_REGISTERED_VALUE`, `taxon_type` 별 같은 slug 허용, null 슬러그 스킵, 자기 수정 시 자기 slug 허용.
- **`taxon_type`** — 화이트리스트 없이 길이 30 이내 자유 입력. null 허용.
- **트리 조회** — `listByParent`(직계) · `listTree`(DFS 전위, 형제 `sort_order`→`oid`). 저장 부수효과 없음.
- **미사용 코드 제거** — `CmsTaxonPath`(슬러그 표시 경로) · `CmsTaxonTree`(조회 시 계산 DTO)를 삭제했다. 참조 0건을 확인한 뒤 삭제했다.

### 4.3 콘텐츠-분류 매핑

- **리비전 귀속** — `rev_oid` 는 해당 콘텐츠의 실제 리비전이어야 한다. 검증 순서는 콘텐츠 잠금(`getForUpdate`) → 리비전 조회 → `cnt_oid` 일치 → 분류 검증. 부재 `DATA_NOT_FOUND`, 타 콘텐츠 리비전 `ACCESS_DENIED`.
- **멱등 연결** — `connect` 는 활성 중복을 `ALREADY_REGISTERED_VALUE` 로 거부하고 `DISABLED` 행은 **같은 행을 재활성화**한다. `unlink` 는 물리 삭제 없이 `item_status='DISABLED'` 전환. `reorder` 는 단건 정렬 값 수정.
- **결정적 정렬** — `sort_order` → `insert_time` → `oid` 오름차순.
- **재작성 비발생** — 분류·매핑 변경은 `now_cms_cnt_taxon` 만 변경한다. `live_rev_oid`·`cnt_status`·리비전 수가 불변임을 재조회로 검증했다.

### 4.4 공개 계약

- **분류 GraphQL**: `listByParent(parentOid)` · `listTree(rootOid)` (Query) + 기존 `add`·`edit`·`remove`·`changeParentOrder`·`changeUseYn`
- **매핑 GraphQL**: `connect(cntOid, revOid, taxonOid, sortOrder)` · `unlink(cntOid, revOid, taxonOid)` · `reorder(cntOid, revOid, taxonOid, sortOrder)` (Mutation) · `listByTaxon(taxonOid)` (Query)
- 게시판 매핑과 **대칭**인 operation 명명과 응답 별칭(`list:` / `item:`)을 따른다. 요청 회사는 서버 컨텍스트에서 결정하며 GraphQL 인자에 `comp_oid` 를 노출하지 않는다.
- **단일 tenant 처리** — 서비스·저장소 operation 에 `comp_oid` 인자·조건을 두지 않는다. `comp_oid` 는 쓰기 시 일반 속성으로만 취급한다.

## 5. 검증 결과

### 5.1 최종 회귀

| 명령 | 결과 |
| --- | --- |
| `:now-cms:now-cms-cmm:test` | **28건 / 실패 0** (기존 21 + 신규 7) |
| `:now-cms:now-cms-persistence-jpa:test` | **33건 / 실패 0** (기존 31 + 신규 2) |
| `:now-cms:now-cms-service-default:test` | **172건 / 실패 0** (기존 148 + 신규 24) |
| `:now-cms:now-cms-graphql-service-default:test` | **3건 / 실패 0** |
| `:now-cms:now-cms-graphql-service-default-controller:test` | **63건 / 실패 0** (기존 58 + 신규 5) |
| **now-cms 합계** | **299건 / 실패 0** (기준선 261건 + 신규 38건) |
| `spotlessCheck` (cmm·persistence·persistence-jpa·service·service-default·graphql 3모듈) | **통과** |
| `:now-mvc-server:now-admin-mvc-server:test --tests "*CmsGraphqlSchemaTest*"` | 4건 중 1건 실패 — `issue` operation 부재(#106 범위 밖). **변경 전 baseline 과 동일**, 신규 실패 0 |
| `graphify update .` | **실행 완료** — 45841 노드 / 110885 엣지 / 3714 커뮤니티. `graphify-out/` 은 gitignore 대상이라 커밋 대상이 아니다 |

### 5.2 신규 테스트 38건

| 파일 | 건수 | 내용 |
| --- | --- | --- |
| `CmsTaxonTreePathTest` | 7 | 경로 생성·깊이 계산·자손 경계·자기 참조·깊이 상한·형식 검증·길이 초과 |
| `CmsTaxonConstraintTest` | 2 | H2 DDL 인덱스 4종 실제 생성, `node_depth`=integer · `full_path`=varchar(500) |
| `DefaultCmsTaxonServiceTest` | 13 | 경로·깊이·형제순서·순환 거부·자손 재계산·멱등·깊이 상한·slug 유일성·타입별 허용·null 스킵·자기 수정·길이 초과·DFS 조회·미존재 |
| `DefaultCmsContentTaxonServiceTest` | 11 | 리비전 귀속(부재/불일치)·활성 중복·해제→재연결 OID 동일성·정렬 결정성·재작성 비발생·필수 식별자 |
| `CmsTaxonGqlControllerTest` | 5 | 위임 인자 전달·`@SchemaMapping`·`@Argument` 이름 일치·실제 SDL 파싱 기반 UI 등록 검증 |

### 5.3 수락 조건 대응

| # | 수락 조건 | 상태 |
| --- | --- | --- |
| 1 | DBML과 엔티티/필드/PK/null/default/index/FK 대응 | **충족** — H2 DDL 로 타입·길이·인덱스 실제 생성 확인 |
| 2 | 계층 계약 일치 (`cmm`→`persistence`→`service`→`service-default`→`graphql`) | **충족** — 선언·구현 1:1, SDL↔컨트롤러 1:1 |
| 3 | 필요한 inter·GraphQL·REST/WebMVC 계약과 구현 일치 | **충족(GraphQL)** — inter·REST 는 #107·#108 범위 |
| 4 | 정상 테스트와 통합 검증 경로 구축 | **충족** — 신규 38건 + 회귀 299건 |
| 5 | AGENTS.md 절차 준수 | **충족** — 수행계획 → 승인 → 구현계획 → 승인 → Stage별 구현·보고·승인 |
| 6 | 분류 트리 순환 방지 | **충족** |
| 7 | 매핑이 리비전 및 정렬 순서와 일치 | **충족** |
| 8 | tenant 범위 밖 참조 거부 | **충족(단일 tenant 기준)** — §10 검증 기준에 따라 단일 스키마로 검증. 다중 스키마는 #108 |
| 9 | 분류 변경 이력 및 동시성 검증 가능 | **충족** — row lock + 이벤트 + 이력은 기존 계약 |

## 6. 잔여 위험 · 후속

1. **slug 동시 중복은 방어 불가** — DBML 인덱스가 비유일이라 서비스 사전 검사만으로 두 동시 요청이 모두 통과할 수 있다. DB UNIQUE 추가는 `HIGH` 별도 승인 대상이다.
2. **매핑 동시 중복은 방어 불가** — `(cnt_oid, rev_oid, taxon_oid)` UNIQUE 가 DBML 에 없다.
3. **`comp_oid` 는 스코핑에 쓰지 않는다** — 단일 tenant 처리(§5.8.9)의 필연적 결과. 같은 타입·슬러그를 다른 회사가 쓸 수 있다는 보장은 없다. 다중 테넌트 운영 시 DBML 인덱스·조건을 재검토해야 한다.
4. **`full_path` 500자 한계** — 최대 깊이 16 × OID 29자 × 구분자 1 = 최대 480자로 현재는 충분하나, 운영 OID 길이가 늘면 한계에 걸린다.
5. **GraphQL 실행 E2E·브라우저 E2E 미실행** — SDL 파싱·컨트롤러 매핑·UI 쿼리 검증까지만 확인했다. 실제 요청 실행과 화면 동작은 #107·#108 범위다.
6. **`now-cm-webui` `dist/` 번들 미반영** — UI 쿼리 등록은 소스 JS 에만 반영했다. 번들 재생성은 별도 승인 작업이다.
7. **`CmsTaxonTreePath` 의 세그먼트당 50자·공백 금지 규칙 제거** — 게시판 `CmsBoardPath` 와 동일하게 경로 전체 형식·길이만 검증한다. 공통 트리 서비스가 생성하는 OID 경로 형식과 맞추기 위한 것이며, OID 세그먼트는 DBML 컬럼 길이(50) 안에서 생성된다.

## 7. 변경 파일 전체 목록

| 계층 | 파일 |
| --- | --- |
| DBML | `docs/db/dbml/cms.dbml` |
| cmm | `CmsConst.java` · `CmsTaxonTreePath.java` · `CmsTaxonPath.java`(삭제) · `CmsTaxonTree.java`(삭제) |
| persistence | `CmsTaxonRepository.java` · `CmsContentTaxonRepository.java` |
| persistence-jpa | `CmsTaxonEntity.java` · `CmsContentTaxonEntity.java` · `CmsTaxonJPARepository.java` · `CmsContentTaxonJPARepository.java` · `CmsTaxonJPAdapterRepository.java` · `CmsContentTaxonJPAdapterRepository.java` |
| service | `CmsTaxonService.java` · `CmsContentTaxonService.java` |
| service-default | `DefaultCmsTaxonService.java` · `DefaultCmsContentTaxonService.java` · `CmsTaxonGuard.java`(신규) · `CmsContentTaxonGuard.java`(신규) |
| graphql-service | `CmsTaxonGqlService.java` · `CmsContentTaxonGqlService.java` |
| graphql-service-default | `DefaultCmsTaxonGqlService.java` · `DefaultCmsContentTaxonGqlService.java` |
| graphql-controller | `CmsTaxonQueryGqlController.java` · `CmsContentTaxonQueryGqlController.java` · `CmsContentTaxonMutationGqlController.java` |
| SDL | `cms.taxon.graphqls` · `cms.contenttaxon.graphqls` |
| WebUI | `cms.taxon.gql.query.js` · `cms.contenttaxon.gql.query.js` |
| 테스트 | `CmsTaxonTreePathTest.java` · `CmsTaxonConstraintTest.java` · `DefaultCmsTaxonServiceTest.java` · `DefaultCmsContentTaxonServiceTest.java` · `CmsTaxonGqlControllerTest.java` |
| 문서 | `now-cms/GLOSSARY.md` §5.7.8·§5.8 전체·§13·§14·§15 · `aiworks/plans/2026_11/task_m100_103.md` · `aiworks/plans/2026_11/task_m100_103_impl.md` · `aiworks/working/2026_11/task_m100_103_stage{1,2,3}.md` · 본 보고서 · `aiworks/todos/2026_11/todo_20261109.md` |

## 8. 인수인계

- 분류 도메인을 다루는 새 작업자는 `now-cms/GLOSSARY.md` §5.8 을 읽으면 된다. §5.8.1·§5.8.2 는 게시판(§5.7)과 **동일한 저장형 구조**임을 명시하고, §5.8.4 는 slug 유일성의 DB UNIQUE 부재를, §5.8.9 는 공개 operation 목록과 단일 tenant 처리를 기록한다.
- `compOid` 를 조건으로 추가하려고 하면 `docs/architecture/multi-tenant.md` §5.3(금지)을 먼저 확인한다. CMS 분류·매핑 도메인은 `comp_oid` 를 스코핑에 쓰지 않는다.
- 캐시 키를 새로 만들 때와 동일하게, 값의 유일성을 먼저 확인한다.
- 다중 스키마 운영 검증이 필요해지면 별도 이슈로 분리한다. 그전까지 §10 단일 스키마 검증 기준을 따른다.

## 9. 승인 요청

- **최종 승인**을 요청한다. 승인 범위는 §4 최종 구현 계약 · §5 검증 결과(299건/실패 0) · §6 잔여 위험 목록이다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후 **별도 승인 항목**으로 요청한다.
