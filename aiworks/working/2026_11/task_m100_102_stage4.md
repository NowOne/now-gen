# #102 Stage 4 완료 보고서 — 공개 계약(GraphQL) + UI gql 등록

> Issue: [#102](https://github.com/NowOne/now-msa/issues/102) · 마일스톤 `m100` · 브랜치 `local/task102` · 커밋 `ba9b62d01`
> 승인: 사전 일괄 승인(수행계획서 v1 §4)

## 1. 단계 목표와 결과

| 목표 | 결과 |
|---|---|
| SDL operation 추가 | **완료** — 게시판 `disable`/`enable`/`setDefault`/`move`/`listByParent`/`listTree`, 매핑 `connect`/`unlink`/`setPrimary`/`reorder`/`listByBoard`. **기존 필드는 전부 유지** |
| GraphQL 서비스·컨트롤러 | **완료** — `compOid` 는 컨트롤러 `currentCompOid()` 주입(#101 패턴), 도메인 예외 그대로 전달 |
| tenant 범위 보강 | **완료** — 게시판 `get` 은 소유권 검증 조회로 교체, 두 Query 컨트롤러는 `isCompOid()` → `true` 로 검색에 회사 조건 적용 |
| WebUI gql 등록 | **완료** — `cms.board.gql.query.js` / `cms.contentboard.gql.query.js` 에 등록만 추가. **`dist/` 무변경** |
| 신규 테스트 2종 | **완료** — 컨트롤러 위임·매핑·SDL·UI 계약 **22건** |

## 2. 변경 파일 (허용 14파일)

GraphQL 서비스 4 · 컨트롤러 4 · SDL 2 · UI JS 2 · 신규 테스트 2

## 3. 실행한 검증

| 명령 | 종료 코드 | 결과 |
|---|---|---|
| `graphql-service-default-controller:test --tests CmsBoardGqlControllerTest --tests CmsContentBoardGqlControllerTest` | 0 | 22건 통과 |
| 회귀 5모듈 | 0 | **265건 통과 / 실패 0 / 스킵 0** (cmm 21 · persistence-jpa 31 · service-default 145 · graphql-controller 58 · inter-default 10) |
| `:now-mvc-server:now-admin-mvc-server:test --tests CmsGraphqlSchemaTest` (minify 5종 `-x` 제외) | 1 | **3건 통과 · 1건 실패** |
| `spotlessCheck` 2모듈 | 0 | 통과 (`spotlessApply` 미실행) |

### 관리자 서버 스키마 테스트 상세 (중요)

- `cmsSchema_shouldAssembleFromPerEntityFiles` — **통과** (SDL 조립)
- `webuiQueries_shouldValidateAgainstCmsSchema` — **통과** (WebUI gql 문서 스키마 검증)
- `cmsSchema_shouldDeclareRootEntries` — **통과**
- `cmsSchema_shouldDeclareContentDomainOperations` — **실패**: 첫 누락 operation 이 **`issue`**(#106 미리보기/웹훅 범위). **#78 게시판이 요구한 `connect`/`unlink`/`setPrimary`/`reorder`/`listTree` 5개는 모두 해소 확인**(`issue` 이후의 `revoke`/`retry` 는 루프가 먼저 중단되어 미평가이며 #106 범위).

- `dist/` 재생성 없음(`git status` 깨끗함 확인).

## 4. 설계 판단 기록

| # | 판단 | 근거 |
|---|---|---|
| D4-1 | `compOid` 를 SDL 인자로 **노출하지 않고** 컨트롤러 `currentCompOid()` 로 주입 | #101 선례. tenant 식별자를 클라이언트가 조작할 수 없게 한다 |
| D4-2 | 기존 `changeParentOrder`/`changeUseYn` SDL 필드를 **삭제하지 않고** tenant-scoped 위임으로 교체 | 관리자 서버 `webuiQueries_shouldValidateAgainstCmsSchema` 가 WebUI 등록 쿼리를 스키마에 대조하므로 필드 삭제 시 해당 테스트가 깨진다 |
| D4-3 | `changeParentOrder` 의 `preOid` 는 **무시**하고 부모 이동만 수행 | 수행계획서 §3.4-(다) — 형제 순서 조정은 범위 밖 |
| D4-4 | `changeUseYn` 은 `'Y'` → `enable`, `'N'` → `disable` 로 위임 | base 제너릭 제약을 CMS 상태 축(`item_status`)에 맞춤 |
| D4-5 | 게시판 `get` 은 소유권 검증 조회로 override, 두 Query 컨트롤러는 `isCompOid()` → `true` | base 기본값이 tenant 미적용이라 다른 회사의 게시판 조회·목록 노출이 가능했다. Issue "테넌트 범위 검증" 요구에 부합 |
| D4-6 | UI 등록 키 `getByTenantCmsBoard` 는 **신규 SDL 필드가 아니라** 소유권 검증 `get` 을 가리킨다 | 화면(`cm.cms.js`)이 기대하는 키. SDL 필드를 늘리지 않고 tenant 안전 조회로 연결 |

## 5. 위험·미해결

1. Spring GraphQL 자동 resolver 바인딩(컨트롤러 → 서비스 호출)은 컨트롤러 단위 테스트로만 확인했고, 실제 요청 경로 검증은 운영 검증(#108) 대상이다.
2. 다중 스키마 라우팅은 검증하지 않았다(단일 스키마 기준, #101 기록 정책).
3. `getByTenant` 를 **SDL 필드로 노출하지 않으므로** `cm.cms.js` 의 `request('getByTenant'+entity, ...)` 호출은 `get` 과 동일한 경로로 동작한다. 화면 구현(#107)에서 별도 필드가 필요하면 그 이슈에서 다룬다.

## 6. 다음 단계

Stage 5 — 회귀 검증 · `now-cms/GLOSSARY.md` §5.7 현행화 · `graphify update .` · 최종 결과보고서 · todos 갱신. 자동 승인 범위에 포함되어 **자동 진행**한다.
