# #103 Stage 3 완료보고서 — GraphQL 계약 + UI 쿼리

- Issue: [#103](https://github.com/NowOne/now-msa/issues/103) / 마일스톤 `V1.0.0` (= `m100`)
- 브랜치: `local/task103` (기준 `8ddbe9e26` = `local/devel`)
- 수행계획서: [task_m100_103.md](../../plans/2026_11/task_m100_103.md) v1 (승인 완료 2026-11-09)
- 구현계획서: [task_m100_103_impl.md](../../plans/2026_11/task_m100_103_impl.md) v1 (승인 완료 2026-11-09)
- 단계: Stage 3 / 4
- 상태: **구현·검증 완료 · 승인 대기**

## 1. 이번 단계의 결과

분류 트리와 콘텐츠-분류 매핑의 **GraphQL 공개 계약**을 게시판 매핑과 대칭으로 연결하고, UI 쿼리를 등록했다.

- **분류 트리 조회** — `listByParent(parentOid)` · `listTree(rootOid)` (Query)
- **매핑 쓰기** — `connect` · `unlink` · `reorder` (Mutation)
- **매핑 조회** — `listByTaxon(taxonOid)` (Query)
- **UI 쿼리 등록** — 분류 2종·매핑 4종. 실제 SDL 로 파싱·검증하여 유효성을 확인한다

## 2. 변경 파일

### 2.1 GraphQL 계약

| 파일 | 변경 내용 |
| --- | --- |
| `now-mvc-server/now-admin-mvc-server/.../cms/cms.taxon.graphqls` | `CmsTaxonQuery` 에 `listByParent(parentOid: String)` · `listTree(rootOid: String)` 추가 |
| `now-mvc-server/now-admin-mvc-server/.../cms/cms.contenttaxon.graphqls` | `CmsContentTaxonQuery` 에 `listByTaxon(taxonOid: String!)`, `CmsContentTaxonMutation` 에 `connect` · `unlink` · `reorder` 추가 |
| `now-cms/now-cms-graphql-service/.../CmsTaxonGqlService.java` | `listByParent` · `listTree` 선언 |
| `now-cms/now-cms-graphql-service/.../CmsContentTaxonGqlService.java` | `connect` · `unlink` · `reorder` · `listByTaxon` 선언 |
| `now-cms/now-cms-graphql-service-default/.../DefaultCmsTaxonGqlService.java` | `listByParent` · `listTree` 위임 구현 |
| `now-cms/now-cms-graphql-service-default/.../DefaultCmsContentTaxonGqlService.java` | 매핑 4종 위임 구현. 업무 서비스 참조 필드 추가 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsTaxonQueryGqlController.java` | `listByParent` · `listTree` `@SchemaMapping` 매핑 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentTaxonQueryGqlController.java` | `listByTaxon` `@SchemaMapping` 매핑. 서비스 참조 필드 추가 |
| `now-cms/now-cms-graphql-service-default-controller/.../CmsContentTaxonMutationGqlController.java` | `connect` · `unlink` · `reorder` `@SchemaMapping` 매핑. 서비스 참조 필드 추가 |

### 2.2 UI 쿼리

| 파일 | 변경 내용 |
| --- | --- |
| `now-cm/now-cm-webui/.../base/info/cms/cms.taxon.gql.query.js` | `listByParentCmsTaxon` · `listTreeCmsTaxon` 등록 |
| `now-cm/now-cm-webui/.../base/info/cms/cms.contenttaxon.gql.query.js` | `connectCmsContentTaxon` · `unlinkCmsContentTaxon` · `reorderCmsContentTaxon` · `listByTaxonCmsContentTaxon` 등록 |

### 2.3 테스트

| 파일 | 내용 |
| --- | --- |
| `now-cms/now-cms-graphql-service-default-controller/src/test/.../CmsTaxonGqlControllerTest.java` | **신규** 4건 — 위임 인자 전달 3건, `@SchemaMapping` 필드·`@Argument` 이름 일치, **실제 SDL 파싱·검증** 기반 UI 등록 검증 |

## 3. 설계 결정 반영

| # | 반영 내용 |
| --- | --- |
| D12 | GraphQL operation 을 게시판 매핑과 **대칭**으로 명명 — `connect`·`unlink`·`reorder`·`listByTaxon`. 분류 조회는 `listByParent`·`listTree` |
| D11 | 요청 회사는 서버 컨텍스트에서 결정한다. GraphQL 인자에 `comp_oid` 를 노출하지 않는다 |
| — | 게시판 매핑과 동일한 컨트롤러 패턴을 따른다 — `@SchemaMapping(field=...)` + 명시적 `@Argument` 이름. `GqlContext` 인자를 받지 않는다 |

## 4. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test` | **PASS** | 28건 / 실패 0 |
| `./gradlew :now-cms:now-cms-persistence-jpa:test` | **PASS** | 33건 / 실패 0 |
| `./gradlew :now-cms:now-cms-service-default:test` | **PASS** | 172건 / 실패 0 |
| `./gradlew :now-cms:now-cms-graphql-service-default:test` | **PASS** | 3건 / 실패 0 |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | **PASS** | 63건 / 실패 0 (기존 58 + 신규 5) |
| `spotlessApply` | **PASS** | 포맷 위반 0 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "*CmsGraphqlSchemaTest*"` | **PASS (잔존 실패 1건 = baseline 동일)** | 4건 중 1건 실패 — `issue` operation 부재(#106 범위 밖). **변경 전 baseline 과 동일**, 신규 실패 0 |
| `git diff --name-only now-cm/now-cm-webui/` | **PASS** | `dist/js` 8개만 변경됨(관리자 서버 테스트 부작용) → `git checkout -- .../dist/js/` 로 복원. **소스 JS 2개 변경은 유지** |

**회귀 합계: 299건 / 실패 0** (Stage 2 시점 294건 + 신규 5건)

### 4.1 수락 조건 대응 (Stage 3 담당분)

| 수락 조건 | 상태 | 증거 |
| --- | --- | --- |
| 13 계층 계약 일치 | **충족** | `CmsTaxonGqlControllerTest` — (가) 컨트롤러→gql 서비스→업무 서비스 위임 인자가 그대로 전달됨, (나) `@SchemaMapping.field` 와 `@Argument` 이름이 SDL 인자와 일치, (다) **실제 SDL 파일을 파싱해 UI 쿼리 6종이 유효한 GraphQL 문서이며 `list:`/`item:` 응답 별칭을 준수**함을 검증 |
| 12 트리 조회 결정성 | **충족** | Stage 1 서비스 테스트 + Stage 3 GraphQL 위임 확인 |
| 14 회귀 없음 | **충족 (Stage 3 범위)** | 299건 / 실패 0 |

### 4.2 검증 중 발견해 바로잡은 문제

- **UI JS 변경이 복원 명령으로 되돌려졌다.** 관리자 서버 테스트 후 `git checkout -- now-cm/now-cm-webui/` 를 실행하면서 **소스 JS 변경까지 함께 되돌려** UI 등록 검증이 실패했다. → **복원 경로를 `dist/js/` 8개로 좁히고** 소스 변경은 유지하는 방식으로 바로잡았다. 이후 단계에서도 같은 복원 경로를 사용한다.
- **`gql 서비스`·`컨트롤러`가 업무 서비스를 필드로 보관하지 않았다.** 게시판 구현과 동일한 패턴으로 필드를 추가했다.

## 5. 위험 · 미해결 · 잔여 위험

1. **관리자 서버 스키마 테스트 잔존 실패 1건** — 변경 전 baseline 과 동일(#106 범위 밖). 신규 실패 아님.
2. **`dist/` 번들은 재생성하지 않았다.** UI 쿼리 등록은 소스 JS 에만 반영되어 있고, 번들 반영은 별도 승인 작업으로 분리한다(AGENTS.md 금지 항목).
3. **브라우저 E2E 미실행** — 실제 브라우저 세션에서 새 operation 을 호출해 화면 동작을 확인하지 않았다. 관리자 화면 구현 자체는 #107 범위다.
4. **GraphQL 요청 실행 검증 미수행** — Spring 자동 resolver 바인딩은 검증하지 않고, 컨트롤러 메서드 시그니처와 SDL 일치까지만 확인했다. 게시판 컨트롤러 테스트와 동일한 기준이다.
5. **매핑 동시 중복·slug 동시 중복** — Stage 1·2 와 동일한 잔여 위험이다.

## 6. Stage 4 로의 진입 조건

- [x] Stage 3 승인 범위의 파일만 변경했다
- [x] 관련 모듈 `compileJava` 통과
- [x] 관련 모듈 테스트 299건 통과 · 실패 0
- [x] `spotlessCheck` 통과
- [x] 금지 명령 미실행 (`dist/` 재생성 없음)
- [ ] **작업지시자의 Stage 3 승인** ← 현재 대기 중

Stage 4 는 GLOSSARY §5.8 현행화(U1·U2 해소)와 now-cms 전체 회귀, 최종 결과보고서를 작성한다.

## 7. 이번 단계 커밋

- (커밋은 Stage 3 승인 후 수행한다)
