# CMS 분류 체계·콘텐츠 분류 매핑 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#79](https://github.com/NowOne/now-msa/issues/79) `[CMS] 분류 체계·콘텐츠 분류 매핑 구현`
- 브랜치: `local/task79`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_79.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_79_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_79_stage1.md`

## 2. 목표와 결과

카테고리/태그 등 분류 체계를 트리로 관리하고, 리비전 단위로 콘텐츠와 연결하는 것이 목표였다.

최종적으로 다음 동작이 구현되었다.

1. `now_cms_taxon`의 생성/수정/비활성화/조회가 제공된다.
2. 부모 분류 이동이 제공되고 트리 경로/깊이 정보가 관리된다.
3. 자기 참조 순환이 생성·수정되지 않고 동시성이 제어된다.
4. `now_cms_cnt_taxon`의 리비전 단위 매핑 생성/수정/해제/정렬이 제공된다.
5. `(comp_oid, taxon_type, taxon_slug)` 등 DBML 인덱스가 코드에 반영된다.
6. 분류 변경과 콘텐츠 재작성 간 정책이 확정되었다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 분류 트리 순환이 방지된다 | 완료 | 자기 참조·자손 지정 모두 `INVALID_STATUS`로 거부. 새 부모의 조상 집합 구성으로 판정(O(depth)). row lock으로 동시 이동 직렬화. 서비스 테스트 `move_shouldRejectSelfReference`, `move_shouldRejectDescendantAsParent` |
| 콘텐츠와 분류의 매핑이 리비전 및 정렬 순서와 일치한다 | 완료 | `rev_oid`는 실제 리비전이어야 함(존재·tenant·콘텐츠 일치 검증). `sort_order` 정렬 적용. DBML 인덱스 3+3종 반영. 서비스 테스트 `connect_shouldRejectMissingRevision`, `connect_shouldRejectRevisionOfOtherContent`, persistence 테스트 `listByRevision_shouldOrderBySortOrder` |
| tenant 범위를 벗어난 분류/콘텐츠 참조가 거부된다 | 완료 | 분류·콘텐츠·리비전 세 곳의 tenant 일치 검증. persistence 쿼리 tenant 조건 포함. 서비스 테스트 `connect_shouldRejectTenantMismatchTaxon`, `connect_shouldRejectTenantMismatchRevision` |
| 분류 변경 이력 및 동시성 검증이 가능하다 | 완료 | 이동 시 `parent_oid` 갱신 + row lock. 분류 변경이 콘텐츠 상태(`live_rev_oid`/`cnt_status`)에 영향을 주지 않음을 §5.8.7에 정책화. 서비스 테스트 `move_shouldUpdateParentOid`, `move_shouldRejectMissingTaxon` |

**공통 완료 조건**

- [x] DBML과 엔티티/필드/PK/null/default/index/FK 대응 확인 — `now_cms_taxon` INDEX 3종, `now_cms_cnt_taxon` INDEX 3종을 엔티티에 처음 반영
- [x] `cmm` → `persistence` → `service` → `service-default` 계층 계약 일치 — 분류 SPI 6종 + 6종, 서비스 operation 8종 + 7종
- [x] `inter`, GraphQL, REST/WebMVC 계약과 구현 일치 — InterService capability 4종, GraphQL operation 15종, REST endpoint 12쌍
- [x] 정상 테스트와 통합 검증 경로 구축 — 단위 70건 + 통합 16건 + 컨트롤러 17건 + InterService 6건
- [x] 수행계획서 → 승인 → 구현계획서 → 승인 → 단계별 구현·보고 순서 준수

## 4. 확정된 정책

### 4.1 게시판(#78)과의 구조적 차이

`now_cms_taxon`에는 경로·깊이·정렬 컬럼이 없다. DBML v1.4가 SSOT이므로 스키마를 추가하지 않고 **조회 시 계산**한다.

| 항목 | 게시판(§5.7) | 분류(§5.8) |
| --- | --- | --- |
| 경로/깊이 저장 | `full_path` + `node_depth` | **없음.** `parent_oid`만 저장 |
| 자손 조회 | `full_path` prefix 쿼리 1회 | tenant 전체를 읽어 메모리에서 조립 |
| 순환 판정 | 경로 prefix 비교 O(1) | 새 부모의 조상 집합 구성 O(depth) |
| 형제 정렬 | `sort_order` 컬럼 | `taxon_code` → `taxon_name` → `taxon_slug` → `oid` |
| slug 유일성 | DB UNIQUE | **DB UNIQUE 없음.** 서비스 사전 검사만 |

### 4.2 경로·깊이 계산

- 경로 = 루트→자신 순서의 슬러그를 `/`로 연결. 루트의 경로는 자기 자신의 세그먼트 하나.
- 깊이 = 경로 세그먼트 수. 루트는 0.
- slug가 없으면 OID를 세그먼트 대신 사용.
- 최대 깊이 16. 상한을 넘으면 조회를 중단.
- 계산 결과는 별도 DTO `CmsTaxonTree`로 제공한다. `CmsTaxon.DTO`는 DBML 컬럼 대응 구조를 유지한다.

### 4.3 순환 방지

- **서비스 계층**: 이동 시 새 부모에서 부모 방향으로 올라가며 조상 OID 집합을 구성하고, 대상 OID가 포함되면 거부.
- 자기 참조(`parent_oid == oid`)는 별도 거부.
- **트리 조립 계층**: `com.nowone.cm.tree.TreeUtil`의 순환 검사 적용. DB에 사이클이 이미 있어도 **조회가 실패하지 않도록** 사이클 노드를 부모가 없는 루트로 강등한 뒤 재조립.
- **동시성**: 대상 분류를 row lock으로 조회해 이동을 직렬화.
- DBML에는 사이클 제약이 없다. (게시판과 동일한 구조적 한계)

### 4.4 slug 중복과 유일성 계약

- `idx_now_cms_taxon_comp_type_slug`는 **비유일 인덱스**다. 서비스 사전 검사가 유일성의 유일한 방어선.
- 동시 요청이 들어오면 두 요청이 모두 사전 검사를 통과할 수 있다. 완전 방어는 DB UNIQUE가 필요하지만 DBML에 없다.
- 조합 기준이 `(comp_oid, taxon_type, taxon_slug)`이므로 **같은 slug를 다른 `taxon_type`으로 사용할 수 있다.**
- `taxon_slug`가 null이면 중복 검사 생략.

### 4.5 분류 타입 `taxon_type`

- 화이트리스트를 두지 않는다. 자유 입력(길이 30 이내)만 검증.
- authoritative registry 도입은 CONTENT 유형 registry(§15 질문 1번)와 함께 결정해야 한다.
- `taxon_type`이 null인 분류도 허용.

### 4.6 콘텐츠-분류 매핑 `now_cms_cnt_taxon`

- `rev_oid` NOT NULL → 매핑은 항상 특정 리비전에 귀속. (게시판 매핑과 달리 콘텐츠 단위가 아님)
- `rev_oid`는 반드시 해당 콘텐츠의 실제 리비전이어야 한다. 없으면 `DATA_NOT_FOUND`, `comp_oid`/`cnt_oid` 불일치면 `ACCESS_DENIED`.
- 중복은 DB UNIQUE가 없어 서비스 사전 검사만으로 막는다.
- 정렬은 `sort_order` 사용.
- 해제는 `item_status='DISABLED'` 전환, 재연결은 기존 row 재활성화(idempotent connect).

### 4.7 분류 변경과 콘텐츠 재작성 간 정책

- **분류 메타 변경**(이름·슬러그·타입·코드)은 **콘텐츠를 재작성하지 않는다.** `live_rev_oid`/`cnt_status` 유지.
- **분류 매핑 변경**은 특정 리비전에 귀속되므로 새 리비전을 만들지 않으며 `live_rev_oid`/`cnt_status`를 바꾸지 않는다.
- **결과적으로 분류 변경은 콘텐츠 재작성을 유발하지 않는다.** (자동 재작성 메커니즘 없음)

## 5. 주요 변경

### 5.1 CMM

- `CmsConst.Taxon` — 길이/깊이 상수, 경로 구분자
- `CmsTaxonTree`(신규) — `PathNode` 구현, 깊이·경로·children 보유
- `CmsTaxonPath`(신규) — 경로 조립·깊이 계산·마지막 세그먼트·자기 참조·깊이 상한

### 5.2 Persistence

- `CmsTaxonRepository` — tenant 범위 조회/타입별/직계 자식/row lock/slug 중복 검사 SPI 6종
- `CmsContentTaxonRepository` — tenant 범위 조회/리비전별/분류별/중복 검사/row lock SPI 6종
- `CmsTaxonEntity` / `CmsContentTaxonEntity` — DBML 인덱스 3+3종 반영 (신규)
- `CmsTaxonJPARepository` — 쿼리 5종, `CmsContentTaxonJPARepository` — 쿼리 6종
- `CmsTaxonJPAdapterRepository` / `CmsContentTaxonJPAdapterRepository` — SPI 구현
- `CmsTaxonRestRepository` / Controller — endpoint 6쌍
- `CmsContentTaxonRestRepository` / Controller — endpoint 6쌍

### 5.3 Service

- `CmsTaxonService` — operation 8종 (`get`/`listByParent`/`listTree`/`listFlat`/`listByType`/`disable`/`enable`/`move`)
- `DefaultCmsTaxonService` — 조상 집합 기반 순환 검사·트리 조립(사이클 방어)·깊이/경로 계산·slug 중복 검사
- `CmsContentTaxonService` — operation 7종 (`get`/`listByContent`/`listByRevision`/`listByTaxon`/`connect`/`unlink`/`reorder`)
- `DefaultCmsContentTaxonService` — 리비전 검증·중복 방지·idempotent connect·해제·정렬

### 5.4 API

- GraphQL: `CmsTaxonQuery`(5종), `CmsTaxonMutation`(3종), `CmsContentTaxonQuery`(4종), `CmsContentTaxonMutation`(3종), 스키마 타입 11종
- GraphQL controller: tenant을 로그인 사용자 정보로 서버 소유 값 주입
- InterService: `listTaxons`, `listTaxonsByRevision`, `listTaxonContents`, `getTaxonTree`

### 5.5 문서

- `now-cms/GLOSSARY.md` §5.8 신설 (5.8.1~5.8.8)
- `now-cms/GLOSSARY.md` §13.2 검증 표 `Taxon` 행 추가
- `now-cms/GLOSSARY.md` §15 질문 12~15번 신규 등록

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, service, service-default, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공.

### 6.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsTaxonPathTest` | 15 tests 성공 |
| `DefaultCmsTaxonServiceTest` | 34 tests 성공 |
| `DefaultCmsContentTaxonServiceTest` | 21 tests 성공 |
| `CmsTaxonPersistenceTest` | 16 tests 성공 |
| `CmsTaxonGqlControllerTest` | 17 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 19 tests 성공 (기존 13 + 분류 6) |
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

검증 내용:

- **경로·깊이**: 루트/1단계/2단계 경로·깊이 계산, slug 없으면 OID 사용, 경로 세그먼트 스킵
- **순환 방지**: 자기 참조 거부, **자손 지정 거부**(조상 집합 판정), row lock
- **DB 사이클 방어**: `t-a`↔`t-b` 순환 데이터에서도 조회가 예외 없이 완료되고 두 노드가 모두 노출
- **정렬**: `taxon_code` → `taxon_name` → `taxon_slug` → `oid` 순 (persistence 테스트로 검증)
- **리비전 검증**: 미존재, 다른 콘텐츠의 리비전, tenant 불일치 각각 거부
- **중복 방지**: 활성 중복 거부, 비활성 매핑 재활성화(idempotent connect)
- **tenant 경계**: 분류·콘텐츠·리비전 세 곳 검증, persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입
- **인덱스 반영**: `now_cms_taxon` 3종 + `now_cms_cnt_taxon` 3종

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. **분류 slug UNIQUE 부재**: DBML에 UNIQUE 제약이 없어 서비스 사전 검사만 방어선이다. 동시 요청 중복 가능. GLOSSARY.md §15 질문 12번
2. **분류 트리 경로·깊이 컬럼 부재**: 깊이·경로와 자손 조회를 tenant 전체 조회 + 메모리 조립으로 처리한다. 분류 규모가 커지면 조회 비용이 선형으로 증가. GLOSSARY.md §15 질문 15번
3. **고아 분류 처리 정책**: 부모가 비활성화되면 자식은 고아가 되지만 승격하지 않는다. §15 질문 14번
4. **분류 slug의 역할**: URL 식별자인지, `taxon_code`가 유일키인지 미확정. §15 질문 13번
5. now-am 권한 resource/action 문자열 확정 및 CMS 권한 연동: 후속 보안 이슈. 현재는 서버 소유 tenant 주입 + tenant 경계 검증
6. 실제 다중 인스턴스 동시 이동 스레드 테스트: row lock 메커니즘 검증과 단위 테스트 수준까지만 검증
7. 분류 물리 삭제 시 하위 분류·매핑 처리 정책 미정
8. CMS WebUI 분류 관리 화면: 이슈 #83
9. 통합 서버 GraphQL schema 수집 검증: 이슈 #84

## 8. 최종 상태

- 이슈 #79 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
