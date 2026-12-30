# CMS 이전 이슈(#75~#84) 원문·완료 기록 보관

> **이 문서는 구현 근거가 아니다.**
>
> 2026-11-07 결정으로 #73~#93 CMS 이슈 시리즈는 폐기되고, 같은 범위를 새 이슈로 재등록했다.
> 이전 구현은 `7cf8bac1f`("cms 소스 생성으로 다시 초기화") 소스 초기화로 **전부 제거**됐다.
> 따라서 아래 기록은 **과거 설계 결정의 참고 자료**로만 사용하고, 구현 근거로는 인용하지 않는다.
> 실제 구현 기준은 `docs/db/dbml/cms.dbml` v1.4 와 `aiworks/plans/2026_11/task_m100_98*.md` 다.

## 0. 재등록 매핑

| 이전 이슈 | 제목 | 이전 상태 | 새 이슈 |
| --- | --- | --- | --- |
| #75 | [CMS] 콘텐츠 워크플로우·리뷰 이력 구현 | CLOSED | #99 |
| #76 | [CMS] 다국어 라우팅 구현 | CLOSED | #100 |
| #77 | [CMS] 예약 발행·발행 이벤트 워커 구현 | CLOSED | #101 |
| #78 | [CMS] 게시판 트리·콘텐츠 매핑 구현 | CLOSED | #102 |
| #79 | [CMS] 분류 체계·콘텐츠 분류 매핑 구현 | CLOSED | #103 |
| #80 | [CMS] 콘텐츠 미디어 참조 구현 | CLOSED | #104 |
| #81 | [CMS] DB 기반 미리보기 토큰 구현 | CLOSED | #105 |
| #82 | [CMS] 웹훅 endpoint·전달 워커 구현 | CLOSED | #106 |
| #83 | [CMS] GraphQL·WebUI 콘텐츠 관리 화면 구현 | CLOSED | #107 |
| #84 | [CMS] 통합 실행 서버·운영 설정 검증 | OPEN | #108 |

새 이슈 본문은 이전 본문에 "재작업 참고" 절을 덧붙인 형태다. 기준·공통 완료 조건·검증 항목은 이전 본문 그대로다.

---

## [CMS] 콘텐츠 워크플로우·리뷰 이력 구현

- 이전 이슈: #75 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
`DRAFT → REVIEW → PUBLISHED → ARCHIVED` 콘텐츠 워크플로우를 구현하고, submit/approve/reject 리뷰 이력을 불변 기록으로 남긴다.

## 범위
- 콘텐츠별 상태 전이 규칙과 허용 행위 정의.
- 리뷰 제출, 승인, 반려 처리와 `now_cms_content_review` 이력 기록.
- `from_status`/`to_status`, reviewer, feedback 감사 정보 기록.
- 승인/반려에 따른 `cnt_status` 변경과 `draft_rev_oid` 처리.
- 권한이 필요한 리뷰 행위의 인증/인가 정책 연계.

## 완료 조건
- [ ] 허용되지 않은 상태 전이가 거부된다.
- [ ] 모든 리뷰 행위가 사용자·시간·이전/이후 상태와 함께 이력으로 남는다.
- [ ] 동시 승인/반려와 중복 제출에 대한 정책과 검증이 있다.
- [ ] 리뷰 API와 UI/GraphQL 계약이 일치한다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #75 작업을 완료했습니다. 콘텐츠 상태 전이 규칙을 CmsConst에 단일화하고, submit/approve/reject 리뷰 행위를 사용자·시간·이전/이후 상태와 함께 insert-only 이력으로 기록하도록 구현했습니다. 자기 승인 금지, tenant 경계 검증, GraphQL/InterService/REST 계약 연결과 회귀 테스트(35개)를 포함합니다. 변경 사항은 local/task75 브랜치에 커밋했습니다.


---

## [CMS] 다국어 라우팅 구현

- 이전 이슈: #76 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
콘텐츠별 다국어 URL 라우팅과 기본 라우트 선택을 구현한다.

## 범위
- `now_cms_route` 생성/수정/비활성화/목록/상세 조회.
- `cnt_locale`별 URL 매핑과 `primary_yn` 기본 라우트 관리.
- `(comp_oid, cnt_locale, cnt_path)` 중복 경로 차단.
- locale/path로 콘텐츠를 해석하는 조회 API 구현.
- 경로 정규화, 끝 슬래시, URL 인코딩, trailing slash 정책을 확정한다.

## 완료 조건
- [ ] 동일 테넌트/로케일에서 경로가 유일하다.
- [ ] 기본 라우트 규칙과 다중 경로 조회가 일관된다.
- [ ] 콘텐츠/로케일/경로 해석 API가 구현되고 검증된다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #76 작업을 완료했습니다. 경로 정규화 정책(raw 저장 + percent-decoding, trailing slash 제거, 스킴/query/fragment/경로탐색 제거)과 로케일 정책(소문자 BCP-47, 최대 10자)을 확정했습니다. 기본 라우트는 locale별 1건으로 관리하며, 동일 테넌트/로케일 경로 중복은 서비스 사전 검사와 DB UNIQUE 제약으로 이중 방어합니다. locale/path로 콘텐츠를 해석하는 resolve API를 GraphQL·InterService·REST에 연결했고, 컴파일 13개 모듈과 테스트 105개가 통과했습니다. 변경 사항은 local/task76 브랜치에 커밋했습니다.


---

## [CMS] 예약 발행·발행 이벤트 워커 구현

- 이전 이슈: #77 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
즉시/예약 발행을 `now_cms_cnt_pub_evt`의 단일 상태 축으로 관리하고, 중복 실행 없이 안정적으로 발행 이력을 남긴다.

## 범위
- 발행 이벤트 예약, 취소, 재큐잉, 수동 발행.
- `SCHEDULED → RUNNING → PUBLISHED/FAILED` 전이와 `UNPUBLISHED/CANCELED` 처리.
- 만료된 예약 이벤트 조회 워커와 중복 실행 방지(락/멱등).
- `sched_key` 생성 및 `(cnt_oid, sched_key)` 중복 방지.
- 실패 시 `error_code`, `error_message`, `failed_time`, `retry_count` 기록.
- 성공 시 `live_rev_oid` 및 `cnt_status` 원자적 갱신.

## 완료 조건
- [ ] 같은 예약 이벤트가 중복 발행되지 않는다.
- [ ] 예약/실패/취소/재시도 이력이 상태와 일치한다.
- [ ] 워커 재시작과 다중 인스턴스 환경에서도 중복 실행이 억제된다.
- [ ] 발행 성공 시 서비스중 리비전과 콘텐츠 상태가 함께 반영된다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #77 작업을 완료했습니다. 발행 상태를 DBML v1.4의 단일 축(pub_status 6상태)으로 정의하고 SCHEDULED→RUNNING→PUBLISHED/FAILED, UNPUBLISHED/CANCELED 전이를 CmsConst.PubStatus 전이 맵으로 서비스 계층에서 검증합니다. sched_key는 cntOid:scheduledTime(즉시 발행은 :immediate) 형식으로 생성하고 (cnt_oid, sched_key) DB UNIQUE와 서비스 사전 검사로 중복 예약을 차단합니다. 워커는 row lock으로 SCHEDULED→RUNNING을 원자적으로 선점해 다중 인스턴스에서도 중복 발행을 억제하며, 발행 성공 시 live_rev_oid와 cnt_status를 같은 트랜잭션에서 원자적으로 갱신하고 실패 시 error_code/error_message/failed_time을 기록합니다. 컴파일 13개 모듈과 테스트 164개가 통과했고, 변경 사항은 local/task77 브랜치에 커밋했습니다.


---

## [CMS] 게시판 트리·콘텐츠 매핑 구현

- 이전 이슈: #78 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
공지사항/부서 게시판 등 트리형 게시판을 구현하고, 콘텐츠를 한 개 이상의 게시판에 연결한다.

## 범위
- `now_cms_board` 생성/수정/비활성화/조회 및 트리 조회.
- 부모-자식 이동 시 `node_depth`, `full_path`, `sort_order` 갱신.
- 자기 참조 순환 방지 및 동시성 정책.
- 기본 게시판(`default_yn`) 관리.
- `now_cms_cnt_board` 연결/해제, 정렬, 대표 게시판(`primary_yn`) 관리.
- 게시판별 콘텐츠 목록과 테넌트 범위 검증.

## 완료 조건
- [ ] 순환 참조가 생성·수정되지 않는다.
- [ ] 트리 경로/깊이/정렬이 이동 후에도 일관된다.
- [ ] 동일 콘텐츠-게시판 중복 연결이 방지된다.
- [ ] 대표 게시판과 기본 게시판 규칙이 일관된다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #78 작업을 완료했습니다. 게시판 트리 경로는 루트→자신 순서의 OID를 /로 연결한 full_path로 관리하고 node_depth는 세그먼트 수에서 1을 뺀 값(루트 0)으로 정의했습니다. 경로가 OID 기반이라 slug 변경이 트리 구조에 영향을 주지 않으며, full_path VARCHAR(500) 오버플로를 막기 위해 최대 깊이를 8로 제한했습니다. 부모를 이동하면 대상과 모든 자손의 full_path와 node_depth를 재계산하고, 자기 참조와 자손을 부모로 지정하는 순환은 경로 prefix 판정으로 거부합니다. 동시 이동은 대상 게시판의 row lock으로 직렬화했습니다. 기본 게시판(default_yn) 단일성은 회사 1건, 대표 게시판(primary_yn) 단일성은 콘텐츠 1건으로 해석해 기존 값을 자동 해제합니다. 콘텐츠-게시판 연결은 서비스 사전 검사와 DB UNIQUE (comp_oid, cnt_oid, board_oid)로 중복을 차단하고, 해제는 물리 삭제 없이 item_status DISABLED로 전환하며 재연결은 기존 row를 재활성화합니다. 컴파일 13개 모듈과 테스트 305개가 통과했고, 변경 사항은 local/task78 브랜치에 커밋했습니다.


---

## [CMS] 분류 체계·콘텐츠 분류 매핑 구현

- 이전 이슈: #79 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
카테고리/태그 등 분류 체계를 트리로 관리하고, 리비전 단위로 콘텐츠와 연결한다.

## 범위
- `now_cms_taxon` 생성/수정/비활성화/조회.
- 부모 분류 이동과 트리 경로/깊이 정보 관리.
- 자기 참조 순환 방지 및 동시성 정책.
- `now_cms_cnt_taxon`의 리비전 단위 매핑 생성/수정/해제/정렬.
- `(comp_oid, taxon_type, taxon_slug)` 등 DBML 인덱스/제약을 코드에 반영.
- 분류 변경과 콘텐츠 재작성 간 정책 확정.

## 완료 조건
- [ ] 분류 트리 순환이 방지된다.
- [ ] 콘텐츠와 분류의 매핑이 리비전 및 정렬 순서와 일치한다.
- [ ] tenant 범위를 벗어난 분류/콘텐츠 참조가 거부된다.
- [ ] 분류 변경 이력 및 동시성 검증이 가능하다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #79 작업을 완료했습니다. now_cms_taxon에는 경로·깊이·정렬 컬럼이 없으므로 DBML v1.4를 SSOT으로 유지하고 깊이와 경로는 조회 시 계산합니다. 계산 결과는 CmsTaxonTree DTO로 제공하며 PathNode를 구현해 now-cm의 TreeUtil로 트리를 조립합니다. 순환 방지는 새 부모에서 조상 OID 집합을 구성해 대상 포함 여부를 확인하는 방식으로 판단하고 자기 참조도 별도로 거부합니다. 동시 이동은 대상 분류의 row lock으로 직렬화하며, DB에 이미 사이클이 들어온 데이터가 있어도 조회가 실패하지 않도록 사이클 노드를 루트로 강등한 뒤 재조립합니다. 형제 정렬은 taxon_code, taxon_name, taxon_slug, oid 순으로 결정합니다. now_cms_cnt_taxon은 rev_oid가 NOT NULL이므로 실제 리비전인지 존재·tenant·콘텐츠 일치를 검증하고, 중복은 서비스 사전 검사로 차단하며 해제는 item_status DISABLED로 전환 후 재연결 시 기존 row를 재활성화합니다. 분류 변경은 콘텐츠를 재작성하지 않는다는 정책도 확정했습니다. 컴파일 13개 모듈과 테스트 414개가 통과했고, 변경 사항은 local/task79 브랜치에 커밋했습니다.


---

## [CMS] 콘텐츠 미디어 참조 구현

- 이전 이슈: #80 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
본문 리비전에 포함된 외부 미디어(now-flm) 참조를 구조화하여 저장하고, 참조 안정성과 정렬 순서를 보장한다.

## 범위
- `now_cms_cnt_media_ref` 생성/수정/비활성화/목록/조회.
- `rev_oid`, `field_key`, `media_oid`, `sort_order` 검증.
- 미디어 소유권/tenant 경계와 now-flm 연동 방식 확정.
- 본문 필드와 미디어 참조의 일관성 검증.
- 사용되지 않는 미디어 정리 전략(선택) 정의.

## 완료 조건
- [ ] 미디어 참조가 특정 콘텐츠 리비전에 귀속된다.
- [ ] 정렬 순서와 필드 위치가 보존된다.
- [ ] 존재하지 않는/다른 tenant 미디어 참조가 거부된다.
- [ ] GraphQL/InterService 조회 계약이 구현된다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #80 작업을 완료했습니다. 미디어 참조는 특정 리비전의 특정 필드에 놓인 외부 미디어 한 건을 담는 단위이며, rev_oid는 해당 콘텐츠의 실제 리비전이어야 하며 존재·tenant·콘텐츠 일치를 검증합니다. 참조 안정성을 위해 edit에서 cnt_oid와 rev_oid 변경은 거부하고 field_key, media_oid, sort_order만 변경을 허용합니다. 중복 판정 조합은 comp_oid, cnt_oid, rev_oid, field_key, media_oid이며 sort_order는 포함하지 않습니다. DBML에 UNIQUE 제약이 없어 서비스 사전 검사가 유일한 방어선입니다. 해제는 물리 삭제 없이 item_status DISABLED로 전환하고 재연결 시 insert_time 최신 행 한 건만 재활성화합니다. now-flm 연동은 CMS 소유 검증 포트 CmsMediaValidator로 추상화하여 CMS가 now-flm에 직접 의존하지 않도록 했고, 실제 구현은 실행 모듈의 FlmMediaValidator 어댑터가 담당합니다. FlmFileInterService.getFile은 tenant 범위가 없는 조회이므로 어댑터가 FlmFile DTO의 compOid로 소유 tenant를 비교합니다. 검증 포트가 있으면 존재와 tenant 일치를 강제하고, 단독 CMS 서버처럼 포트가 없으면 검증을 생략합니다. field_key가 og_image이면 리비전의 og_image_media_oid 스냅샷과 일치해야 하며, 본문 문자열 등재 여부는 body_format이 3종이라 파서 없이 검증하지 않습니다. 미사용 미디어 정리 작업은 now-flm 소유권 영역이라 수행하지 않고 listByMedia 조회 계약만 제공합니다. 컴파일 14개 모듈과 테스트 486개가 통과했고, 변경 사항은 local/task80 브랜치에 커밋했습니다.


---

## [CMS] DB 기반 미리보기 토큰 구현

- 이전 이슈: #81 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
원문 토큰 대신 SHA-256 해시만 저장하는 경로 범위 미리보기 토큰을 구현한다.

## 범위
- `now_cms_preview_token` 발급/검증/폐기/만료 처리.
- `cnt_oid`, `cnt_locale`, `cnt_path` 범위 검증.
- 고유 token hash, 만료 인덱스 활용, 만료/폐기된 토큰 거부.
- 발급 시 원문은 응답으로만 반환하고 DB에는 원문 미저장.
- 만료/폐기 주기 정리 작업 필요성 판단.

## 완료 조건
- [ ] 유효한 토큰은 해당 콘텐츠/로케일/경로 범위에서만 미리보기가 가능하다.
- [ ] 만료·폐기·변조된 토큰은 거부된다.
- [ ] DB에 원문 토큰이 저장되지 않는다.
- [ ] 동시 검증과 경로 범위 우회 시나리오를 검증한다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #81 작업을 완료했습니다. 미리보기 토큰은 특정 콘텐츠·로케일·경로 범위에서 비공개 콘텐츠를 열람하기 위한 만료형 자격 증명입니다. 경로 scope는 정확 일치만 허용하며 prefix 비교를 사용하지 않습니다. 비교 전에 양쪽 모두 CmsRoutePath.normalizePath를 적용하고, /news 토큰으로 /news/private를 우회할 수 없습니다. 발급 시 cnt_path는 대상 콘텐츠의 실제 라우트 경로여야 하며 findByPath로 조회해 cnt_oid 일치를 확인합니다. 검증 시점에만 비교하면 공격자가 임의 경로로 토큰을 발급받아 다른 경로를 탈취할 수 있기 때문입니다. 토큰 원문은 Base64URL 256비트 난수이고 DB에는 SHA-256 해시만 저장합니다. 원문은 Issued DTO를 통해 발급 응답에서만 노출되고 저장 DTO와 공개 응답에는 해지만 있거나 아예 없습니다. 만료는 상태 전이가 아니라 expire_time 기반 시간 판정이라 만료 즉시 무효가 되며 배치 작업이 필요 없습니다. 폐기만 item_status DISABLED로 전환하고 delete_time을 기록해 이력을 보존합니다. 만료·폐기·변조·범위 불일치는 모두 같은 ACCESS_DENIED로 거부해 토큰 상태를 탐지할 단서를 주지 않습니다. 발급 시점 입력 형식 오류만 DATA_VALIDATE_ERROR로 구분합니다. 공개 검증은 GraphQL이 아닌 인증 없는 별도 REST 경로(/api/cms/preview/validate)로 분리했고 comp_oid를 받지 않아 tenant를 토큰에서 유도하며 응답에 토큰 해시를 노출하지 않습니다. 주기 정리 작업은 이번 이슈에서 수행하지 않고 listActive와 listExpired 조회 계약만 제공합니다. 만료된 토큰은 이미 자동으로 무효이므로 보안상 문제가 없고, 정리의 주기와 보존 기간 정책은 후속으로 결정해야 합니다. DBML 인덱스 4종(token_hash UNIQUE 포함)을 엔티티에 반영했습니다. 컴파일 14개 모듈과 테스트 554개가 통과했고, 변경 사항은 local/task81 브랜치에 커밋했습니다.


---

## [CMS] 웹훅 endpoint·전달 워커 구현

- 이전 이슈: #82 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
도메인 이벤트를 외부 endpoint로 안전하게 전달하고, 전달 상태와 재시도 이력을 관리한다.

## 범위
- `now_cms_webhook` endpoint 생성/수정/비활성화/조회.
- URL scheme 검증(HTTPS), secret 보관과 HMAC 서명 정책.
- 이벤트 타입 구독 및 `now_cms_webhook_event` 생성.
- `PENDING → DELIVERING → SUCCESS/FAILED` 전달 워커 구현.
- timeout, 재시도 횟수, 응답 코드/본문, 오류 메시지 기록.
- 멱등성 및 부분 실패/재시작 시나리오 처리.

## 완료 조건
- [ ] 등록된 대상 이벤트만 생성·전달된다.
- [ ] 서명, timeout, retry 정책이 설정값을 정확히 반영한다.
- [ ] 성공/실패 원인이 이벤트 이력에서 추적된다.
- [ ] 중복 전달 및 재시작 시나리오가 검증된다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 이슈 #82 작업을 완료했습니다. 웹훅 endpoint는 CMS 도메인 이벤트를 외부 HTTPS endpoint로 전달하는 구독 정보입니다. 전달 클라이언트는 포트로 추상화했습니다. now-cms-service-default는 spring-web에 의존하지 않으므로 CmsWebhookDeliverer 포트를 now-cms-service에 정의하고 실제 구현(HttpWebhookDeliverer, Spring RestClient + JdkClientHttpRequestFactory timeout)은 now-cms-webmvc-server가 담당합니다. 포트가 없으면 전달하지 않고 FAILED로 기록합니다. 웹훅의 목적이 전송이므로 조용히 성공 처리해서는 안 됩니다. 서명은 HMAC-SHA256 over timestamp.body이며 X-Cms-Signature: sha256=<hex> 헤더로 보냅니다. javax.crypto.Mac(JDK 내장)으로 직접 구현해 모듈 의존성을 늘리지 않았고, 검증은 MessageDigest.isEqual로 타이밍 안전하게 수행합니다. webhook_url은 HTTPS만 허용합니다. 평문 HTTP는 webhook_secret을 노출하므로 http/ftp/스킴 없음/형식 오류 URL을 모두 거부합니다. 전달 상태는 단일 전이 맵으로 통제합니다. PENDING→DELIVERING→SUCCESS/FAILED, FAILED→PENDING(재시도)만 허용하고 PENDING→SUCCESS(시도 기록 없이 성공 처리하면 원인 추적 불가), DELIVERING→PENDING(실패 이력이 남지 않음), DELIVERING→DELIVERING(중복 선점)는 금지합니다. PENDING→DELIVERING 전이는 row lock으로 원자적으로 선점하므로 여러 인스턴스의 워커가 같은 이벤트를 동시에 선점해도 하나만 전달합니다. 재시도는 지수 백오프(1분에서 1시간)로 scheduled_time에 예약하고, retry_count를 초과하면 자동 재시도를 멈춰 관리자의 수동 retry를 기다립니다. now_cms_webhook_event에는 UNIQUE 제약이 없어 멱등성은 (webhook_oid, event_type, payload) 사전 검사로 방어하며, 전달 자체의 멱등성은 X-Cms-Event-Id와 Idempotency-Key 헤더로 외부 시스템이 구분하게 합니다. 워커가 DELIVERING으로 전이한 직후 프로세스가 죽으면 그 행이 영원히 DELIVERING이므로 임계(10분) 이전인 행을 PENDING으로 회수합니다. 한 건의 실패가 배치 전체를 중단하지 않도록 건 단위로 처리하고, payload가 없거나 웹훅이 비활성화된 경우도 조용히 버리지 않고 FAILED로 기록합니다. webhook_secret은 조회 응답에서 제외했고(마스킹이 아니라 제외, edit 시 미지정이면 기존 값 유지) event_types는 대소문자를 무시해 정규화하며 빈 값이면 전체 구독으로 간주합니다. 도메인 이벤트의 자동 브로드캐스트는 outbox 패턴이 필요한 후속 이슈로 남겼고 enqueue를 명시 호출합니다. DBML 인덱스 3종을 엔티티에 반영했고 GraphQL 스키마 타입 10종을 신설했습니다. 컴파일 13개 모듈과 테스트 673개가 통과했고 변경 사항은 local/task82 브랜치에 커밋했습니다.


---

## [CMS] GraphQL·WebUI 콘텐츠 관리 화면 구현

- 이전 이슈: #83 ([CLOSED/COMPLETED], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
관리자가 콘텐츠 목록/검색, 작성/수정, 리뷰, 예약 발행, 라우트, 분류, 게시판 연결을 관리할 수 있는 CMS 화면을 제공한다.

## 범위
- `docs/architecture/webui.md` 기준 화면 구조와 공통 UI 사용.
- 콘텐츠 목록/검색/상세/작성/수정 화면.
- 리비전 이력, 리뷰, 미리보기, 예약 발행 화면.
- 라우트/분류/게시판 연결 관리 화면.
- GraphQL schema, service, controller, DTO/Input 매핑 정리.
- 권한별 메뉴/버튼 접근 제어를 now-am/login 연동.

## 완료 조건
- [ ] 메뉴 구조와 GraphQL 계약이 화면 요구사항과 일치한다.
- [ ] 검증 오류와 충돌이 사용자에게 명확하게 표시된다.
- [ ] 권한이 없는 사용자에는 관리/발행 행위가 노출·실행되지 않는다.
- [ ] 반응형 레이아웃과 접근성 기준을 검토한다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.


### 완료 코멘트 (참고용)

> 작업지시자 승인으로 종료합니다. 구현 커밋: 2e249ec44 (local/task83, 원격 push·merge 미수행). CMS 화면 13종 구현과 핵심 E2E 검증 완료. 회귀 테스트 688개 및 정적 검사 14건 통과. 결과보고서: aiworks/report/2026_10/task_m100_83_report.md. E2E 상세: aiworks/report/2026_10/task_m100_83_v2_report.md. 별도 검토자 승인·실제 발행·외부 연동 등 미검증 범위는 보고서에 명시했습니다.


---

## [CMS] 통합 실행 서버·운영 설정 검증

- 이전 이슈: #84 ([OPEN/-], 라벨 feature, 요구사항, CMS)

### 본문

## 목표
CMS가 통합 관리자 서버와 MSA 실행 조합에 올바르게 조립되고, 운영 환경에서 필요한 스케줄러·보안·외부 연동 설정이 동작하는지 검증한다.

## 범위
- `now-mvc-server` 조합과 CMS 의존성/프로파일/설정 점검.
- 예약 발행·웹훅·미리보기 만료 워커 스케줄링 설정.
- DB 스키마/초기 데이터와 DBML의 대응 검증.
- 인증/인가, 테넌트 식별, 로그/관측, 외부 서비스 연결 검증.
- 운영 장애 시나리오: 워커 중복 실행, webhook 장애, 발행 실패 복구.

## 완료 조건
- [ ] 관리자 서버에서 CMS 핵심 기능을 실행·검증할 수 있다.
- [ ] MSA 조합에서 InterService/GraphQL/REST 계약이 동작한다.
- [ ] 스케줄러 중복 실행과 재시작 후 복구 시나리오를 검증한다.
- [ ] 운영 설정 누락이 배포 전에 발견된다.

## 기준
- DBML SSOT: `docs/db/dbml/cms.dbml` (v1.4, 13개 엔티티)
- 대상 모듈: `now-cms`
- 아키텍처: `docs/manual/architecture.md`
- 소스 생성 이후 규칙: `docs/manual/source-generation-workflow.md`
- 저장소 작업 규칙: `AGENTS.md`

## 공통 완료 조건
- [ ] DBML과 엔티티/필드/PK/null/default/index/FK 대응을 확인한다.
- [ ] `cmm` → `persistence` → `service` → `service-default` 계층의 계약을 일치시킨다.
- [ ] 필요한 `inter`, GraphQL, REST/WebMVC 계약과 구현을 일치시킨다.
- [ ] 정상 테스트와 통합 검증 경로를 구축한다.
- [ ] `AGENTS.md`에 따라 수행계획서 작성 → 승인 → 구현계획서 작성 → 승인 → 단계별 구현·보고 순서를 지킨다.

## 검증
- 관련 모듈 `compileJava`를 수행한다.
- CMS 관련 테스트를 수행하며, `now-cm-gen:test` 전체 실행은 금지한다.
- 멀티테넌트 경계, 상태 전이, 동시성, 권한/보안, 실패 복구를 포함해 검증한다.
