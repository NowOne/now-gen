---
type: Requirements
title: "콘텐츠 도메인 요구"
description: "콘텐츠 도메인의 제품 범위와 콘텐츠 관리 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 콘텐츠, 도메인]
---
# 콘텐츠 · 도메인 요구

[요구 색인](README.md) · [CMS V1.1.0 PRD](cms-v110.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-cms` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

- **콘텐츠 메타/리비전 (`now_cms_cnt`/`now_cms_cnt_rev`)** (v1.4: head 흡수 → 2-tier)
  - 메타가 lifecycle + tenant anchor 의 이중 책임. `draft_rev_oid`/`live_rev_oid` 두 포인터로 작업중/서비스중 리비전을 가리킨다.
  - `cnt_status` (DRAFT/REVIEW/PUBLISHED/ARCHIVED) 와 `item_status` (ENABLED/DISABLED/TRASHED/DELETED) 분리.
  - `version_no` 단조 증가, (cnt_oid, version_no) UNIQUE.

- **예약 발행 (`now_cms_cnt_pub_evt`)**
  - 단일 축 `pub_status` 6단계(SCHEDULED/RUNNING/PUBLISHED/UNPUBLISHED/CANCELED/FAILED) (v1.4: 두 축 → 단일 축).
  - `sched_key` = `cnt_oid + ":" + scheduled_time` UNIQUE 로 중복 예약 차단.
  - `sched_key = cnt_oid + ":" + scheduled_time` UNIQUE 로 중복 예약 차단.
  - 실패 row 는 `error_code`/`error_message`/`failed_time` 으로 원인 보존.

- **다국어/경로 (`now_cms_route`)**
  - (comp_oid, cnt_locale, cnt_path) UNIQUE.
  - `primary_yn` 으로 default route 결정.
  - 다국어 운영 정책: 같은 cnt_oid 에 primary 1건 권장 (DB constraint 없음, §6 FR 검토).

- **미리보기 토큰 (`now_cms_preview_token`)**
  - DB-backed path-scoped token. SHA-256(`token_hash`) 보관.
  - `expire_time` 만료 + `item_status=ENABLED` 검증.
  - cleanup worker 가 만료 row `item_status=DISABLED` + `delete_time=now` 처리.

- **콘텐츠-미디어 참조 (`now_cms_cnt_media_ref`)**
  - DBML 표준 컬럼 적용. entity 미존재 (`[현행화 미대상]`). entity 구현은 후속 트리거.

- **분류 (`now_cms_taxon`/`now_cms_cnt_taxon`)**
  - `now_cms_taxon` 자기참조 트리, `parent_oid → now_cms_taxon.oid`.
  - `now_cms_cnt_taxon` 콘텐츠-분류 매핑, (rev_oid, taxon_oid) 조합.

- **웹훅 (`now_cms_webhook`/`now_cms_webhook_event`)**
  - endpoint CRUD + 이벤트 전달 워커.
  - 4단계 status (PENDING/DELIVERING/SUCCESS/FAILED) + retry 정책.

- **콘텐츠 리뷰 (`now_cms_content_review`)**
  - 리뷰 액션 이력. `cnt_oid` 명명 통일 (이전 `content_oid`).

- **게시판 (`now_cms_board`/`now_cms_cnt_board`)**
  - `now_cms_board` 트리형 게시판 (부서 게시판/공지사항/FAQ/GALLERY/...).
  - self-ref 트리, `parent_oid` → `now_cms_board.oid`.
  - (comp_oid, board_type, board_slug) UNIQUE.
  - `now_cms_cnt_board` 콘텐츠-게시판 N:M 매핑 + `primary_yn` (대표 게시판).
  - `now_cms_taxon` (분류/태그) 와 책임 분리 — 권한/관리자 정책이 게시판에서 독립 발전.

- **표준 MSA 14모듈 셋** (now-cms-cmm/`-service`/`-service-default`/`-inter`/`-inter-default`/`-persistence`/`-persistence-jpa`/`-persistence-rest`/`-persistence-rest-controller`/`-graphql-service`/`-graphql-service-default`/`-graphql-service-default-controller`/`-webmvc`/`-webmvc-server`)

- **GraphQL 도메인 API**
  - 엔티티별 `get/list/listWithPage/count/countAll` Query + `add/edit/remove` Mutation.
  - 게이트 패턴(`cmsContent.add(input)`, `cmsContentRevision.add(input)`, ...) 진입점.

### 제외 범위 (Out-of-Scope)

- **인증/세션/토큰 발급 자체** — `now-login` 책임.
- **권한 모델** — `now-am` 책임. `now-cms` 는 `owner_user_oid`/`reviewer_oid` 같은 행위자 식별자만 보관.
- **미디어 라이브러리 자체** — `now-flm` 책임. `now-cms` 는 `media_oid`/`og_image_media_oid` 참조만 보관.
- **회사/조직/스키마 관리** — `now-corp` 책임.
- **콘텐츠 워크플로우 디자이너 / WYSIWYG 에디터 / 화면 템플릿** — now-cm-webui + 도메인 화면 책임.
- **검색 엔진 / 풀텍스트 인덱스** — `now-flm` 의 임베딩 또는 별도 검색 도구 책임.
- **변경 이력 자체의 영속화** — `now-share` 의 `ShareHistory` / ShareEventHistoryInterService 를 통해 기록.
- **`use_yn` → `item_status` 운영 코드 마이그레이션** — 본 PRD 작성 시점에서는 DBML 진실만 정리. 운영 코드 마이그레이션은 별도 트리거.

### 향후 확장 기능 (Future Enhancements)

- **운영 코드 마이그레이션 (use_yn → item_status)**: 5개 테이블의 `use_yn` 참조를 `item_status` 로 치환. DTO/Entity/Service/리스너/스케줄러 일괄.
- **`now_cms_cnt_media_ref` entity 현행화**: 현행화 미대상 상태 해소.
- **다국어 primary 결정성 강화**: (comp_oid, cnt_oid, cnt_locale) 에서 primary 1건 보장 DB constraint.
- **게시판 권한 정책 강화**: `now_cms_board` 에 `read_role_oid`/`write_role_oid` 추가 + `now-am` role 연동. 1차 범위에서는 메타데이터만, 후속 트리거에서 권한 연결.
- **게시판 트리 자동 정합성**: 부모 변경 시 하위 `node_depth`/`full_path` 일괄 갱신 (AbstractTreeService 표준).
- **GraphQL Subscription / RSocket**: 실시간 발행 알림 구독.
- **자동 캐시 evict**: `now_cms_content_head`/`now_cms_cnt_pub_evt` 변경 이벤트에 후속 처리로 캐시 evict 추가.
- **웹훅 secret rotation**: `webhook_secret` 주기적 회전 정책.

## 기능 요구사항

> 요구사항 ID 는 `now-cms` 도메인에서 `FR-CMS-` 접두사로 관리한다.

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-CMS-001 | 멀티테넌시 | 13개 모든 테이블이 `comp_oid VARCHAR(50) NOT NULL` 을 보유하고 `now_corp_company.oid` 와 cross-domain Ref 로 묶인다. `now_cms_cnt.comp_oid` 가 tenant anchor (v1.4: head 흡수). | Must | Draft |
| FR-CMS-002 | lifecycle | 모든 테이블에 `item_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED'` (ENABLED/DISABLED/TRASHED/DELETED) + `delete_user`/`delete_time` 컬럼 적용. 5개 테이블의 `use_yn` 제거. | Must | Draft |
| FR-CMS-003 | 콘텐츠 메타 anchor (v1.4) | `now_cms_cnt` 는 `draft_rev_oid`/`live_rev_oid` 두 포인터로 작업중/서비스중 리비전을 가리킨다 (lifecycle anchor). 둘 다 `now_cms_cnt_rev.oid` 참조. | Must | Draft |
| FR-CMS-004 | 콘텐츠 메타 | `now_cms_cnt.cnt_status` 는 DRAFT/REVIEW/PUBLISHED/ARCHIVED 4단계. `now_cms_cnt` 단일 PK (v1.4: head 흡수). | Must | Draft |
| FR-CMS-005 | 본문 리비전 | `now_cms_cnt_rev` 는 snapshot 으로 insert only. (cnt_oid, version_no) UNIQUE. `version_no` 단조 증가. | Must | Draft |
| FR-CMS-006 | 예약 발행 | `now_cms_cnt_pub_evt` 는 단일 축 `pub_status` 6단계 모델 (v1.4: 두 축 → 단일 축). (cnt_oid, sched_key) UNIQUE. 실패 row 는 `error_code`/`error_message`/`failed_time` 보존. | Must | Draft |
| FR-CMS-007 | 라우팅 | `now_cms_route` 는 (comp_oid, cnt_locale, cnt_path) UNIQUE. `primary_yn` 으로 default route 결정. | Must | Draft |
| FR-CMS-008 | 미리보기 토큰 | `now_cms_preview_token` 은 SHA-256(`token_hash`) 보관. (token_hash) UNIQUE. 검증 시 item_status=ENABLED + expire_time > now + scope 일치. | Must | Draft |
| FR-CMS-009 | 분류 | `now_cms_taxon` 은 자기참조 트리. `now_cms_cnt_taxon` 은 콘텐츠-분류 매핑. | Must | Draft |
| FR-CMS-010 | 웹훅 | `now_cms_webhook` 은 endpoint 등록. `now_cms_webhook_event` 는 status 4단계 + retry. | Must | Draft |
| FR-CMS-011 | 리뷰 | `now_cms_content_review` 는 cnt_oid 명명 통일. SUBMIT/APPROVE/REJECT 3종 review_type. | Must | Draft |
| FR-CMS-012 | FK | 모든 Ref 에 `update:no action, delete:no action` 명시. 외부 참조는 aggregate root (head/rev) 로 향하도록 통일. | Must | Draft |
| FR-CMS-013 | 인덱스 | 모든 인덱스가 `comp_oid` 선두 컬럼을 가져 tenant filter 우선. | Must | Draft |
| FR-CMS-014 | InterService | 다른 도메인은 `Cms*InterService` 인터페이스로만 `now-cms` 자원에 접근. 내부 Service/Repository 직접 의존 금지. | Must | Draft |
| FR-CMS-015 | 이벤트 | 모든 변경은 `AbstractEvent` 기반 `Event` 로 발행, `targetType` 은 "**CmsContent**"/"CmsContentRevision"/"CmsContentPubEvent"/"CmsRoute"/"CmsPreviewToken"/"CmsTaxon"/"CmsContentTaxon"/"CmsWebhook"/"CmsWebhookEvent"/"CmsContentReview"/"CmsBoard"/"CmsContentBoard" 중 하나 (v1.4: CmsContentHead 제거). | Must | Draft |
| FR-CMS-016 | GraphQL | now-cms-webmvc-server 는 `graphqlall/root.schema.graphqls` + `common.graphqls` + `cms/*.graphqls` 통합 조립. 게이트 패턴(`cmsContent.add(input)` 등) 진입점 노출. | Must | Draft |
| FR-CMS-017 | 표준 모듈 | 표준 MSA 14모듈 셋이 모두 존재, Gradle 빌드 성공. | Must | Draft |
| FR-CMS-018 | 게시판 | `now_cms_board` 는 self-ref 트리. (comp_oid, board_type, board_slug) UNIQUE. `parent_oid` 자기참조 + `node_depth`/`full_path`/`sort_order` 일관성 보장. | Must | Draft |
| FR-CMS-019 | 콘텐츠-게시판 매핑 | `now_cms_cnt_board` 는 N:M 매핑. (comp_oid, cnt_oid, board_oid) UNIQUE. `primary_yn` 으로 대표 게시판 표시. 동일 cnt_oid 에 primary 1건 권장. | Must | Draft |

**우선순위 기준 (MoSCoW)**: Must / Should / Could / Won't.

### 비기능 요구사항 (Non-Functional Requirements)

| ID | 영역 | 요구사항 | 측정 기준 |
|---|---|---|---|
| NFR-CMS-001 | 성능 | 콘텐츠 단건 조회 p95 ≤ 100ms, 라우팅 단건 조회 p95 ≤ 50ms. | JMeter/통합 테스트 |
| NFR-CMS-002 | 일관성 | 모든 콘텐츠 row 가 `comp_oid` 보유. SQL 직접 조회에서도 tenant 필터 누락 시 0 row 반환 검증 (테스트 케이스). | 단위 테스트 |
| NFR-CMS-003 | 추적성 | 모든 변경이 ShareHistory 로 영속화. `actorUserOid`/`actorClientIp`/`requestId` 포함. | 단위 테스트 |
| NFR-CMS-004 | 보안 | 웹훅 endpoint 는 https 만 허용. 미리보기 토큰은 원본 미저장 (해시만). | 입력 검증 + 스키마 |

## 데이터 요구사항

> 상세 DB 스키마는 `database/dbml/cms.dbml` 에 정의되어 있다. 본 섹션은 PRD 관점의 데이터 요구사항을 다룬다.

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `now_cms_cnt` | 콘텐츠 메타 + lifecycle + tenant anchor | `oid, comp_oid, draft_rev_oid, live_rev_oid, cnt_type, cnt_status, cnt_title, cnt_summary, owner_user_oid, item_status, ...` |
| `now_cms_cnt_rev` | 본문 리비전 (snapshot) | `oid, comp_oid, cnt_oid, version_no, body_format, cnt_body, meta_json, seo_*, og_image_media_oid, change_note, ...` |
| `now_cms_cnt_pub_evt` | 예약 발행 이벤트 | `oid, comp_oid, cnt_oid, rev_oid, pub_status (단일 축 6단계), scheduled_time, error_*, sched_key, ...` |
| `now_cms_route` | 다국어/경로 라우팅 | `oid, comp_oid, cnt_locale, cnt_path, cnt_oid, primary_yn, ...` |
| `now_cms_preview_token` | 미리보기 토큰 | `oid, comp_oid, cnt_oid, cnt_locale, cnt_path, token_hash, expire_time, item_status, ...` |
| `now_cms_cnt_media_ref` | 콘텐츠-미디어 참조 (현행화 미대상) | `oid, comp_oid, cnt_oid, rev_oid, field_key, media_oid, sort_order, item_status, ...` |
| `now_cms_taxon` | 분류 (self-ref tree) | `oid, comp_oid, taxon_type, taxon_code, taxon_name, taxon_slug, parent_oid, item_status, ...` |
| `now_cms_cnt_taxon` | 콘텐츠-분류 매핑 | `oid, comp_oid, cnt_oid, rev_oid, taxon_oid, sort_order, item_status, ...` |
| `now_cms_webhook` | 웹훅 endpoint | `oid, comp_oid, webhook_name, webhook_url, webhook_secret, event_types, retry_count, timeout_ms, item_status, ...` |
| `now_cms_webhook_event` | 웹훅 전달 이벤트 | `oid, comp_oid, webhook_oid, event_type, payload, status, retry_count, response_*, error_message, scheduled_time, delivered_time, item_status, ...` |
| `now_cms_content_review` | 리뷰 이력 | `oid, comp_oid, cnt_oid (= old content_oid), review_type, reviewer_oid, feedback, from_status, to_status, insert_*` |
| `now_cms_board` | 게시판 (트리) | `oid, comp_oid, board_type, board_code, board_name, board_slug, board_desc, parent_oid, sort_order, node_depth, full_path, owner_user_oid, default_yn, item_status, ...` |
| `now_cms_cnt_board` | 콘텐츠-게시판 매핑 | `oid, comp_oid, cnt_oid, board_oid, sort_order, primary_yn, item_status, ...` |

### 데이터 처리 요구사항

- **DR-CMS-001**: 13개 모든 row 가 `comp_oid` 보유, 회사 단위 분리 저장/조회 (v1.4: head 흡수).
- **DR-CMS-002**: `cnt_status` 와 `item_status` 분리. 워크플로우 상태와 행 상태 의미 혼동 금지.
- **DR-CMS-003**: `now_cms_cnt_rev` 는 snapshot 으로 update 금지. 새 리비전은 insert.
- **DR-CMS-004**: `now_cms_cnt_pub_evt.sched_key` = `cnt_oid + ":" + scheduled_time` 패턴. (cnt_oid, sched_key) UNIQUE.
- **DR-CMS-005**: `now_cms_preview_token.token_hash` 는 opaque token 의 SHA-256. 원본 미저장.
- **DR-CMS-006**: `now_cms_taxon.parent_oid` 자기참조, 순환 참조 방지 (DB constraint 없음, 운영 측 검증).
- **DR-CMS-007**: `now_cms_webhook.webhook_url` 은 https 만 허용.
- **DR-CMS-008**: `now_cms_content_review` 는 insert only (update/delete 금지), 불변 이력.
- **DR-CMS-009**: `now_cms_board.parent_oid` 자기참조 트리. `node_depth`/`full_path`/`sort_order` 일관성 보장. 순환 참조 방지 검증 (application layer).
- **DR-CMS-010**: `now_cms_cnt_board` 는 (comp_oid, cnt_oid, board_oid) UNIQUE. 동일 cnt_oid 에 `primary_yn='Y'` 1건 권장 (DB constraint 아님, 운영 검증).
- **DR-CMS-011**: `now_cms_board.default_yn='Y'` 는 동일 comp_oid 내 1건 권장 — 신규 콘텐츠 작성 시 자동 연결 대상.

### 데이터 무결성 및 일관성

- PK: 13개 테이블 모두 `oid VARCHAR(50)`. (v1.4: head 제거 → `now_cms_cnt` 가 단일 PK 보유)
- FK: 모든 Ref 에 `update:no action, delete:no action`. 외부 참조는 aggregate root 로 향함.
- 인덱스: 모든 인덱스에 `comp_oid` 선두 컬럼. UNIQUE 도 tenant-scope (`(comp_oid, ...)`).
- 시간: 모든 시간 컬럼 `BIGINT` epoch millis.
- 상태: `item_status` 표준 4단계 (ENABLED/DISABLED/TRASHED/DELETED), 도메인 상태(cnt_status/pub_status 등) 와 분리.

## 이관 시점의 미결 사항과 판단 근거

아래 질문은 2026년 10월 모델 검토 시점의 후보이며 현재 결함 목록으로 사용하지 않는다. 상태 컬럼과 상속 변경은 DTO → 엔티티 → 저장소 → 서비스·워커 → GraphQL·연동 → 통합 시험 순으로 추적한다. [실제 테이블](../ref/db-cms.md), [조회와 쓰기](../ref/cms.md), [모델](../../database/dbml/cms.dbml)을 함께 확인한다.

### 미결 설계 질문 (Open Questions, OQ-CMS-*)

설계 당시 검토한 질문 7건이다. 이후 변경 이력은 CMS 계약에서 확인한다.

| ID | 질문 | 영향 | 우선순위 |
| --- | --- | --- | --- |
| OQ-CMS-001 | `now_cms_cnt_media_ref` entity 현행화 시점 | 콘텐츠-미디어 매핑 운영화 | Should |
| OQ-CMS-002 | 다국어 primary DB constraint 추가 여부 | `(comp_oid, cnt_oid, cnt_locale)` 별 primary 1건 강제 | Could |
| OQ-CMS-003 | `now_cms_board` 권한 정책 + `now-am` 연동 | 게시판 단위 read/write_role 제어 | Should |
| OQ-CMS-004 | `use_yn` → `item_status` 마이그레이션 범위 | 운영 코드와 데이터의 전환 범위 | Must |
| OQ-CMS-005 | AbstractEditEntity → AbstractEntity 승격 5종 | 운영 Entity 표준 7종 컬럼 사용 | Must |
| OQ-CMS-006 | GraphQL Subscription / RSocket 실시간 발행 알림 | 발행/웹훅 전달 결과 실시간 통지 | Could |
| OQ-CMS-007 | 트리 순환 참조 DB constraint 추가 (taxon/board) | application layer 검증 부담 해소 | Should |

### ADR 후보 (Architecture Decision Records, 미작성)

후보를 채택할 때는 현재 제품 요구, 기존 데이터와 호환성, 재현 가능한 인수 조건을 대조한다.

| ID | 제목 | 핵심 결정 |
| --- | --- | --- |
| ADR-CMS-001 | `now_cms_cnt_head` 제거 + lifecycle anchor 흡수 | 단일 row 가 lifecycle + tenant anchor 의 이중 책임 |
| ADR-CMS-002 | `pub_status` + `exec_status` 두 축 → 단일 `pub_status` 6단계 통합 | 워커 단계까지 단일 컬럼에서 추적 |
| ADR-CMS-003 | 상태 컬럼 5종 → 4종 정리 (행 lifecycle + 도메인 워크플로우) | `use_yn` 제거, 도메인당 단일 컬럼 |
| ADR-CMS-004 | `now_cms_taxon` (분류) 와 `now_cms_board` (게시판) 별개 aggregate | 권한/관리자 정책이 게시판에서 독립 발전 가능 |
| ADR-CMS-005 | `cnt_*` 약어 유지 + GLOSSARY 명문화 | 운영 코드/엔티티/리포지토리 마이그레이션 비용 막대 |
| ADR-CMS-006 | `comp_oid` cross-domain Ref 13개 (FK 미적용) | application layer CorpModelInterService 검증 |
