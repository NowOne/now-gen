# #103 Stage 1 완료보고서 — 스키마 정합 + 규칙 계층 + 분류 트리 서비스

- Issue: [#103](https://github.com/NowOne/now-msa/issues/103) / 마일스톤 `V1.0.0` (= `m100`)
- 브랜치: `local/task103` (기준 `8ddbe9e26` = `local/devel`)
- 수행계획서: [task_m100_103.md](../../plans/2026_11/task_m100_103.md) v1 (승인 완료 2026-11-09)
- 구현계획서: [task_m100_103_impl.md](../../plans/2026_11/task_m100_103_impl.md) v1 (승인 완료 2026-11-09)
- 단계: Stage 1 / 4
- 상태: **구현·검증 완료 · 승인 대기**

## 1. 이번 단계의 결과

분류(`now_cms_taxon`) 트리의 **저장형 경로·깊이·정렬 계약**을 DBML·엔티티·코드에 정합시키고, 게시판 트리와 대칭인 규칙 계층과 트리 조회·유일성 검사를 구현했다.

- **DBML ↔ 엔티티 정합** — `node_depth` `BIGINT → INT`, `full_path` `VARCHAR(1000) → VARCHAR(500)` (모두 작업지시자 변경분)
- **규칙 계층 신설** — `CmsTaxonGuard` (경로 형식·깊이 상한·속성 길이)
- **분류 트리 서비스** — slug 유일성 사전 검사, 깊이 상한 검증, `listByParent`·`listTree` (DFS 전위 순회)
- **저장 경로 유틸 정합** — `CmsTaxonTreePath` 를 게시판(`CmsBoardPath`)과 동일한 저장형 규칙으로 재작성

## 2. 변경 파일

### 2.1 소스

| 파일 | 변경 내용 |
| --- | --- |
| `docs/db/dbml/cms.dbml` | ① `now_cms_taxon.node_depth` `BIGINT → INT` ② `now_cms_board.node_depth` `BIGINT → INT` ③ `now_cms_taxon.full_path` `VARCHAR(1000) → VARCHAR(500)` — **모두 작업지시자 변경분. 승계·정합만 하고 새로 쓰지 않았다** |
| `now-cms/now-cms-cmm/.../constant/CmsConst.java` | `CmsConst.Taxon` 클래스 주석을 저장형 기준으로 현행화(U2 해소). `MAX_FULL_PATH_LENGTH` 1000 → 500 |
| `now-cms/now-cms-cmm/.../util/CmsTaxonTreePath.java` | 저장형 경로 유틸로 재작성 — 루트/자식 경로 생성, 깊이 계산, 자손 prefix 판정, 자기 참조 판정, 깊이 상한, 형식·길이 검증. 게시판 `CmsBoardPath` 와 동일 구조 |
| `now-cms/now-cms-cmm/.../util/CmsTaxonPath.java` | **삭제** — 슬러그 표시 경로 유틸. 저장형 확정으로 불필요하며 참조 0건 확인 |
| `now-cms/now-cms-cmm/.../dto/CmsTaxonTree.java` | **삭제** — 조회 시 계산 트리 DTO. 저장형 확정으로 불필요하며 참조 0건 확인 |
| `now-cms/now-cms-persistence/.../CmsTaxonRepository.java` | `findByTaxonTypeAndTaxonSlug` · `findByParentOid` · `findDescendantsByFullPathStartingWith` 선언 |
| `now-cms/now-cms-persistence-jpa/.../entity/CmsTaxonEntity.java` | DBML 인덱스 4종 `@Index` 선언 반영 |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsTaxonJPARepository.java` | 루트/직계 자식·자손 prefix·타입슬러그 조회 쿼리 4종 추가 |
| `now-cms/now-cms-persistence-jpa/.../CmsTaxonJPAdapterRepository.java` | 위 쿼리 어댑터 구현 |
| `now-cms/now-cms-service/.../CmsTaxonService.java` | `listByParent` · `listTree` 선언 |
| `now-cms/now-cms-service-default/.../util/CmsTaxonGuard.java` | **신규** — 경로 형식·깊이 상한(16)·속성 길이 검증 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsTaxonService.java` | slug 유일성 사전 검사 · 깊이 상한 검증 · `listByParent` · `listTree` · `edit` 의 구조 값 보존 |

### 2.2 테스트

| 파일 | 내용 |
| --- | --- |
| `now-cms/now-cms-cmm/src/test/.../CmsTaxonTreePathTest.java` | **신규** 7건 — 경로 생성·깊이·자손 경계·자기 참조·깊이 상한·형식·길이 |
| `now-cms/now-cms-persistence-jpa/src/test/.../CmsTaxonConstraintTest.java` | **신규** 2건 — H2 DDL 인덱스 4종 실제 생성, `node_depth`=integer · `full_path`=varchar(500) 확인 |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsTaxonServiceTest.java` | **신규** 14건 — 경로·깊이·형제순서·순환 거부·자손 재계산·멱등·깊이 상한·slug 유일성·타입별 허용·null 스킵·자기 수정·길이 초과·DFS 조회·미존재 |

## 3. 설계 결정 반영

| # | 반영 내용 |
| --- | --- |
| D1 | 저장형 확정. `CmsConst.Taxon` 주석과 `CmsTaxonTreePath` 를 저장형으로 현행화 |
| D2 | 순환 방지는 base `validateTreeMove`(prefix 비교) 를 그대로 사용 — 게시판과 동일 |
| D3 | 형제 정렬은 `sort_order` 컬럼. `nextSortOrder`(마지막 형제+1) 사용 |
| D4 | `full_path` 는 OID 구조 경로. `CmsTaxonTreePath` 가 형식·깊이 검증 |
| D5 | `node_depth` 는 DBML `INT` 정정으로 해소. 엔티티 `Integer` 와 정합되어 **JPA 컬럼 재선언 불필요 · `now-cm` 무수정** |
| D6 | slug 유일성은 서비스 사전 검사. DB UNIQUE 추가 없음 |
| D7 | `taxon_type` 은 길이 30 이내 자유 입력. 화이트리스트 없음 |
| D13 | `CmsTaxonPath` · `CmsTaxonTree` 삭제 (참조 0건 확인 후) |
| D14 | `CmsTaxonGuard` 규칙 계층 신설 |
| D15 | 저장형 prefix 조회 + DFS 전위 순회. 게시판 `listTree` 와 동일 알고리즘 |
| D16 | 대상 분류 row lock(`lockByOid` = `findByOidForUpdate`) 으로 이동 직렬화 — 기존 구현 사용 |

**D12(GraphQL)·D8·D9·D10(매핑)·D11(단일 tenant)·D17 은 Stage 2~3 에서 반영**한다.

## 4. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test` | **PASS** | 28건 / 실패 0 (기존 21 + 신규 7) |
| `./gradlew :now-cms:now-cms-persistence-jpa:test` | **PASS** | 33건 / 실패 0 (기존 31 + 신규 2) |
| `./gradlew :now-cms:now-cms-service-default:test` | **PASS** | 161건 / 실패 0 (기존 148 + 신규 13) |
| `./gradlew :now-cms:now-cms-graphql-service-default:test` | **PASS** | 3건 / 실패 0 |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | **PASS** | 58건 / 실패 0 |
| `spotlessApply` → `spotlessCheck` (cmm·persistence·persistence-jpa·service·service-default) | **PASS** | 포맷 위반 0. `spotlessApply` 후 범위 밖 파일 변경 없음 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*CmsGraphqlSchemaTest*"` | **PASS (잔존 실패 1건 = baseline 동일)** | 4건 중 1건 실패. 실패 내용은 `CMS 스키마에 'issue' operation이 선언되어 있지 않다` — #106 범위 밖의 기존 잔존 실패이며 **변경 전 baseline 과 동일**하다. 신규 실패 0 |
| `git status --short` | **PASS** | `now-cm-webui` `dist/` 재생성 없음 (관리자 서버 테스트 후 `git checkout --` 복원) |

**회귀 합계: 283건 / 실패 0** (기존 261건 + 신규 22건)

### 4.1 수락 조건 대응 (Stage 1 담당분)

| 수락 조건 | 상태 | 증거 |
| --- | --- | --- |
| 1 DBML ↔ 엔티티 ↔ 코드 정합 | **충족** | `CmsTaxonConstraintTest` — H2 DDL `node_depth`=integer, `full_path`=varchar(500), 인덱스 4종 실제 생성 확인. `full_path` 길이·`node_depth` 타입 모두 해소 |
| 3 분류 트리 순환 방지 | **충족** | `DefaultCmsTaxonServiceTest` — 자기 참조·자손 지정 모두 `INVALID_STATUS` 거부, DB 상태 무변경 재조회 확인 |
| 4 이동 시 경로·깊이 자손 재계산 | **충족** | 같은 테스트 — 이동 후 자손 `fullPath`·`nodeDepth` 일관 확인, 깊이 초과 이동 전체 롤백 확인 |
| 5 동일 부모 이동 멱등 | **충족** | 같은 테스트 — 경로·깊이 불변 확인 |
| 6 slug 유일성 | **충족** | 같은 테스트 — 조합 중복 `ALREADY_REGISTERED_VALUE`, `taxon_type` 별 허용, null 슬러그 스킵, 자기 수정 허용 확인 |
| 7 `taxon_type` 규칙 | **충족** | `CmsTaxonGuard` — 길이 30 초과 `DATA_VALIDATE_ERROR`. 화이트리스트 없음 |
| 12 트리 조회 결정성 | **충족** | 같은 테스트 — `listByParent` 직계성, `listTree` DFS 전위 순서, 형제 정렬 `sortOrder`→`oid` 확인 |
| 2 GLOSSARY §5.8 현행화 | **미착수** | Stage 4 (문서 현행화) |
| 8~11 매핑 규칙 | **미착수** | Stage 2 |
| 13 계층 계약 일치 | **부분** | 서비스·저장소 계약은 충족. GraphQL 계약은 Stage 3 |
| 14 회귀 없음 | **충족 (Stage 1 범위)** | 283건 / 실패 0. 전체 회귀는 Stage 4 |
| 15 절차 준수 | **충족** | Stage 1 승인 후 소스 수정·커밋 |
| 16 금지 명령 미실행 | **충족** | `:now-cm:now-cm-gen:test` 전체 실행 없음. 루트 `build`/`test` 없음. `now-cm-webui` `dist/` 재생성 없음 |

## 5. 위험 · 미해결 · 잔여 위험

1. **slug 동시 중복은 방어 불가** — DBML 인덱스가 비유일이라 서비스 사전 검사만으로 두 동시 요청이 모두 통과할 수 있다. (D6, §14 미결 질문 Q12). 최종 보고서에 잔여 위험으로 기록한다.
2. **`comp_oid` 는 스코핑에 쓰지 않는다** — D11(단일 tenant)의 필연적 결과로, 같은 타입·슬러그를 다른 회사가 쓸 수 있다는 보장은 없다. `findByTaxonTypeAndTaxonSlug` 는 `comp_oid` 조건 없이 조회한다.
3. **`full_path` 최대 길이 500 의 충분성** — 최대 깊이 16 × OID 29자(`NOW`+base32 26) × 구분자 1 = 최대 480자로 500 안에 들어온다. 운영 데이터의 OID 길이가 더 길어지면 한계에 걸린다.
4. **`CmsTaxonTreePath` 의 세그먼트 길이 제한 제거** — 이전 구현은 세그먼트당 50자·공백 금지·중복 금지 규칙을 가졌으나, 게시판 `CmsBoardPath` 와 동일하게 **경로 전체 형식·길이**만 검증한다. 세그먼트 단위 제한은 `AbstractTreeService` 가 생성하는 OID 경로 형식과 맞지 않아 제거했다.
5. **관리자 서버 스키마 테스트 잔존 실패 1건** — 변경 전 baseline 과 동일(#106 범위 밖). 신규 실패 아님.
6. **브라우저 E2E 미실행** — 관리자 서버 테스트까지만 수행했다.

## 6. Stage 2 로의 진입 조건

- [x] Stage 1 승인 범위의 파일만 변경했다
- [x] 관련 모듈 `compileJava` 통과
- [x] 관련 모듈 테스트 283건 통과 · 실패 0
- [x] `spotlessCheck` 통과
- [x] 금지 명령 미실행
- [ ] **작업지시자의 Stage 1 승인** ← 현재 대기 중

Stage 2 는 `now_cms_cnt_taxon` 매핑 서비스(`connect`·`unlink`·`reorder`·`listByTaxon`)와 `CmsContentTaxonGuard` 를 구현하며, 구현계획서 §4 의 파일·규칙을 따른다.

## 7. 이번 단계 커밋

- (커밋은 Stage 1 승인 후 수행한다)
