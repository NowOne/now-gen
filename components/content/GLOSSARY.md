# now-cms 도메인 컨텍스트

> 배포 예시에는 과거의 독립 서버 구성이 포함되어 있다. 현재 프로젝트와 실행 경로는 [모듈 안내](../../docs/ref/now-cms.md)와 [관리자 서버 구성](../../docs/design/architecture.md)을 기준으로 확인한다.

> [CMS V1.1.0 PRD](../../docs/requirements/cms-v110.md)는 아래 기존 계약에서 변경할 범위를 정한다. 예약된 버전은 승인과 예약 시각을 모두 충족해야 공개한다. 공개 중단 시 이력을 유지하고 공개 조회를 차단한다. 직원 글은 사내 게시판 한 곳에만 연결한다.

## 1. 문서 목적

이 문서는 `now-cms` 도메인의 책임, 용어, 소유 데이터, 계층 경계, 상태 모델, 테넌트 경계와 외부 공개 원칙을 정의한다.

- 데이터 모델의 절대 기준은 `database/dbml/cms.dbml`이다.
- 이 문서와 DBML이 충돌하면 DBML을 수정·승인한 뒤 각 레이어에 직접 반영한다.
- 이 문서는 구현 절차가 아니라 도메인 계약이다. 후속 기능 이슈는 이 문서와 DBML을 함께 기준으로 삼는다.
- 테넌트 처리는 공통 인프라 계층이 담당하며, 도메인 코드는 이를 의식하지 않는다. 기본값은 단일 스키마다. 규칙은 `AGENTS.md`와 `docs/design/persistence.md`를 따른다.

> **2026-11-12 변경 (Issue #112) — `comp_oid` 컬럼 제거**
>
> - **테넌트(회사) 변경은 항상 Schema 변경으로 처리한다.** CMS 는 같은 테이블 안에서 회사를 나눠 담지 않는다.
> - **`now_cms_*` 13개 테이블은 `comp_oid` 컬럼을 갖지 않는다.** 소유 회사는 Schema 로 구분된다.
> - 이 문서 하단의 `compOid` · `comp_oid` 표기는 **#112 이전 계약의 역사적 기록**이며, 현행 구현의 시그니처·제약과 대조해야 한다. 필드·조건·인덱스·UNIQUE 조합에서 `comp_oid` 를 **컬럼으로 조회하지 않는다.**
> - DTO · GraphQL 스키마에 남은 `compOid` 필드는 호환용 필드이며 저장 대상이 아니다.
>
> **2026-11-16 변경 (Issue #113) — 검증 단계에서 `compOid` 를 다루지 않는다**
>
> - 회사는 Schema 로 구분되므로 **검증(validate) 단계는 `compOid` 를 검증하지 않는다.** 값이 비어 있어도 저장을 막지 않는다.
> - 대상: 서버 저장 검증(`CmsContentGuard.validateSaveCommand` · `DefaultCmsRouteService.validateRequired`) 과 관리자 화면의 validate 규칙(`CmsContentValidate` · `CmsRouteValidate` 등 11개 화면).
> - **회사 값이 필요한 서버 컨텍스트 검증은 그대로 둔다.** 예: 미리보기 토큰 발급은 요청 컨텍스트의 Schema(회사)를 사용하므로 컨텍스트에 회사가 없으면 거부한다.

## 2. 도메인 목적과 책임

`now-cms`는 회사(tenant)별로 콘텐츠의 작성·검토·발행·배포와 이를 discover할 수 있는 분류·경로·게시판 구조를 관리한다.

담당 책임은 다음과 같다.

1. 콘텐츠 메타와 콘텐츠 본문 리비전의 보관
2. 작업중 리비전과 서비스중 리비전의 구분
3. 콘텐츠 작성 워크플로우와 리뷰 이력
4. 즉시·예약 발행과 발행 이력
5. locale별 URL 경로와 미리보기 경로
6. 분류 체계(Taxonomy)와 게시판(Board), 콘텐츠 연결
7. 외부 시스템으로 전달할 웹훅과 전달 이력
8. 리비전별 외부 미디어 참조

담당하지 않는 책임은 다음과 같다.

- 회사·사용자·권한·미디어 파일 자체의 저장: 각각 `now-corp`, `now-login`/`now-am`, `now-flm`이 소유한다.
- 공통 감사 로그와 이벤트 이력의 저장: `now-cm` 공통 기반이 소유한다.
- 검색 인덱스, 외부 캐시, 메시지 브로커의 운영: 실행 서버와 공통 인프라가 담당한다.

## 3. 핵심 용어

### 3.1 Canonical 용어

| 용어 | 의미 | 금지할 표현 |
| --- | --- | --- |
| 콘텐츠(Content) | 제목·요약·작성자 등 메타와 수명주기 상태를 가진 CMS의 Aggregate | 페이지 데이터와 문서를 포괄하는 총칭, 게시물 |
| 리비전(Revision) | 특정 시점의 제목·요약·본문·SEO 정보를 스냅샷으로 보관한 불변 이력 | 초안, 페이지 단위 |
| 작업중 리비전(Draft Revision) | `now_cms_cnt.draft_rev_oid`가 가리키는 최신 편집 버전 | 서비스 버전, 게시본 |
| 서비스중 리비전(Live Revision) | `now_cms_cnt.live_rev_oid`가 가리키는 공개 제공 버전 | 초안, 최신 편집본 |
| 발행 이벤트(Publish Event) | 특정 리비전을 즉시 또는 예약 발행하는 단위와 그 이력 | 예약 건, 배포 로그 |
| 라우트(Route) | 특정 locale에서 콘텐츠를 찾기 위한 URL 경로 | 링크, 메뉴 |
| 미리보기 토큰(Preview Token) | 콘텐츠·locale·경로 범위에서 비공개 콘텐츠를 열람하기 위한 만료형 자격 증명 | 공유 링크, 임시 비밀번호 |
| 미디어 참조(Media Reference) | 특정 리비전의 필드에 외부 미디어가 연결된 구조화 참조 | 이미지, 첨부파일 |
| 분류(Taxon) | 카테고리·태그처럼 콘텐츠를 기술적으로 분류하는 트리 | 게시판, 메뉴 |
| 콘텐츠-분류 매핑(Content-Taxon Mapping) | 특정 리비전과 분류의 연결 | 태그 값 |
| 웹훅(Webhook) | CMS 이벤트를 받을 외부 HTTPS endpoint | 콜백 URL |
| 웹훅 이벤트(Webhook Event) | 특정 웹훅에 전달할 이벤트와 전달 결과 이력 | 웹훅 로그 |
| 리뷰(Review) | 콘텐츠의 제출·승인·반려 행위와 그 불변 이력 | 편집 이력 |
| 게시판(Board) | 콘텐츠가 게시되고 관리 운영자가 지정되는 트리형 공간 | 분류, 태그 |
| 콘텐츠-게시판 매핑(Content-Board Mapping) | 특정 콘텐츠와 게시판의 연결 | 메뉴 매핑 |
| 회사(Company) | 선택된 tenant Schema 가 가리키는 회사. CMS 테이블에는 `comp_oid` 컬럼이 없고(#112) 격리 경계는 Schema 다 | Schema 식별자, 테넌트 계정 |

`Board`와 `Taxon`은 별개 개념이다. `Board`는 콘텐츠가 게시되는 운영 공간이고, `Taxon`은 콘텐츠의 분류·탐색 축이다.

### 3.2 Aggregate와 참조 관계

- **Content**는 CMS의 기준 Aggregate이다. `now_cms_cnt`는 lifecycle과 종속 데이터의 소유 회사 정합성 기준을 담당한다. 테넌트 격리 경계는 공통 인프라가 선택한 Schema다.
- **Revision**은 Content에 종속된 불변 이력이다. 리비전 번호는 `(cnt_oid, version_no)`로 유일하다.
- **Route**, **Preview Token**, **Publish Event**, **Review**는 Content에 종속된다.
- **Taxon**, **Board**는 독립 Aggregate이며 자체 트리 구조를 가진다.
- **Content-Taxon Mapping**, **Content-Board Mapping**은 Content와 독립 Aggregate 사이의 연결이다.
- **Media Reference**는 Revision에 종속되며 외부 `now-flm` media를 참조한다.
- **Webhook**은 독립 Aggregate이고 **Webhook Event**는 Webhook에 종속된다.

## 4. 소유 데이터

`database/dbml/cms.dbml` v1.4의 13개 테이블이 CMS의 현재 소유 데이터다.

| 테이블 | Java Aggregate | 책임 |
| --- | --- | --- |
| `now_cms_cnt` | `CmsContent` | 콘텐츠 메타, lifecycle anchor, 소유 회사 정합성 기준, draft/live 포인터 |
| `now_cms_cnt_rev` | `CmsContentRevision` | 콘텐츠 본문·SEO·메타의 불변 리비전 |
| `now_cms_cnt_pub_evt` | `CmsContentPubEvent` | 예약·즉시 발행 단위와 결과 |
| `now_cms_route` | `CmsRoute` | locale별 URL과 기본 경로 |
| `now_cms_preview_token` | `CmsPreviewToken` | 경로 범위 미리보기 토큰의 hash와 만료 정보 |
| `now_cms_cnt_media_ref` | `CmsContentMediaRef` | 리비전 필드별 외부 미디어 참조 |
| `now_cms_taxon` | `CmsTaxon` | 분류 트리 |
| `now_cms_cnt_taxon` | `CmsContentTaxon` | 리비전별 분류 연결 |
| `now_cms_webhook` | `CmsWebhook` | 외부 endpoint와 전달 정책 |
| `now_cms_webhook_event` | `CmsWebhookEvent` | webhook별 전달 이벤트와 응답 이력 |
| `now_cms_content_review` | `CmsContentReview` | 제출·승인·반려의 불변 이력 |
| `now_cms_board` | `CmsBoard` | 게시판 트리와 운영자 |
| `now_cms_cnt_board` | `CmsContentBoard` | 콘텐츠와 게시판의 연결, 대표 게시판 |

공통 규칙은 다음과 같다.

- 모든 row는 `oid`를 PK로 사용한다.
- **CMS 13개 테이블은 `comp_oid` 컬럼을 갖지 않는다**(2026-11-12, #112). 테넌트는 Schema 로 구분하며, 테이블에 격리용 회사 컬럼을 두지 않는다.
- 모든 row는 `item_status`, `delete_user`, `delete_time`, `insert_user`, `update_user`, `insert_time`, `update_time`을 공통 감사 필드로 사용한다.
- 모든 시간 값은 epoch millis `BIGINT`로 표현한다.
- 논리 FK는 CMS 내부 참조와 `now_corp_company.oid` 참조를 포함한다.

## 5. 상태 모델

이 절의 `compOid` 포함 API 표기는 업무 계약 설명이며, 그 인자만으로 Schema를 선택하거나 격리용 행 필터를 강제한다는 뜻이 아니다. 데이터 접근 전 신뢰된 테넌트 컨텍스트에 따라 공통 인프라가 Schema를 선택해야 한다. 2026-11-12(#112) 결정으로 CMS 테이블의 `comp_oid` 컬럼이 제거되었으므로, 아래 API 표기의 `compOid` 인자는 **저장·조회 컬럼이 아닌 업무 계약 설명(호환 필드)** 으로 읽어야 한다. 아래 과거 기능의 API 표기는 현행 구현 여부·시그니처와 별도 대조해야 하며 본 문서 정정만으로 소스 계약을 변경하지 않는다.

### 5.1 행 수명주기와 도메인 상태의 분리

`item_status`는 모든 row에 존재하는 **행 수명주기 상태**이고, 도메인 상태 컬럼은 **업무 흐름 상태**이다. 두 축은 서로 대체할 수 없다.

| `item_status` | 의미 |
| --- | --- |
| `ENABLED` | 정상적으로 사용할 수 있는 활성 row |
| `DISABLED` | 기능을 멈춘 비활성 row |
| `TRASHED` | 휴지통에 보관된 row |
| `DELETED` | 논리 삭제된 row |

도메인 상태는 `item_status`와 독립적으로 전이한다. 예를 들어 콘텐츠가 `PUBLISHED`이더라도 게시판 연결이 `DISABLED`일 수 있다.

### 5.2 콘텐츠 상태 `cnt_status`

| 상태 | 의미 | 허용 전이 |
| --- | --- | --- |
| `DRAFT` | 작성 또는 편집 중인 콘텐츠 | `REVIEW`, `ARCHIVED` |
| `REVIEW` | 리뷰 제출 상태 | `DRAFT`(반려), `PUBLISHED`(승인), `ARCHIVED` |
| `PUBLISHED` | 서비스중 리비전을 제공 중 | `DRAFT`(새 작업), `ARCHIVED` |
| `ARCHIVED` | 보관 상태 | `DRAFT`(복구/재작성) |

- `REVIEW` 진입과 승인·반려는 `CmsContentReview` 이력을 남긴다.
- 허용 전이는 CMS service 계층에서 검증하며 persistence/JPA 계층은 저장만 담당한다.
- 승인·발행으로 `live_rev_oid`가 바뀌는 작업은 콘텐츠와 발행 이벤트 사이의 원자성을 보장해야 한다.
- **#99에서 리뷰 축을 구현했다.** 리뷰 액션(`SUBMIT`/`APPROVE`/`REJECT`)은 일반 전이 맵보다 **엄격한 별도 맵**(`CmsConst.ReviewType.RULES`)으로 요구 이전 상태를 검사한다. `REVIEW → ARCHIVED` 는 일반 맵에 있지만 리뷰로는 수행할 수 없다. 규칙은 `CmsContentGuard` 에 있고 상태 기계만 판단한다(§5.5).
- **관리자 즉시 발행 경로**(2026-11-14 #113, §5.7.11): `DRAFT → REVIEW → PUBLISHED` 2단 전이를 내부에서 수행해 리뷰 게이트만 우회한다. **자기리뷰 금지 규칙만** 우회하고 상태 전이 규칙·발행 전환 전용 operation·리뷰 이력은 그대로 유지한다.
  - **진입 조건(2026-11-16 #115)**: `cnt_type=POST`(게시판 글) 인 콘텐츠에만 적용된다. 공식 콘텐츠(`PAGE`/`DOC`)는 `DATA_VALIDATE_ERROR` 로 거부하며, 다른 사람이 승인해야 한다. **규칙이 화면이 아니라 도메인(`cnt_type`)에 묶여 있다.**

#### 5.2.1 콘텐츠 저장 경로 (메타 + 리비전 결합 저장)

- **콘텐츠 저장 단위는 "콘텐츠 메타 1건 + 새 리비전 1건"이다.** 리비전 없는 콘텐츠 저장은 존재하지 않는다. `now_cms_cnt_rev` 의 `cnt_body`·`version_no`·`cnt_title` 가 모두 NOT NULL 이기 때문이다.
- 최초 저장은 버전 1의 리비전을 만들고, 수정은 기존 리비전을 덮어쓰지 않고 다음 버전의 리비전을 만든다.
- **저장 진입점은 `CmsContentService.add(CmsContent.DTO)` 와 `edit(CmsContent.DTO)` 다.** `CmService.add(DTO)` / `edit(DTO)` 공통 계약을 그대로 쓴다.
- **저장 명령은 `now-cms-api` 의 단일 `CmsContent.DTO` 로 표현한다.** `now_cms_cnt_rev` 의 본문·SEO 컬럼 9개(`body_format` `cnt_body` `meta_json` `seo_title` `seo_description` `canonical_url` `robots` `og_image_media_oid` `change_note`)를 `CmsContent.DTO` / `Input` 에 담는다.
  - 충돌하는 `cnt_title` / `cnt_summary` 는 **메타 값으로 유지**한다. 두 테이블에 모두 존재하므로 DTO 에 같은 이름으로 두 번 넣지 않는다. 저장 경로가 메타 제목·요약을 리비전 스냅샷과 같은 값으로 기록하므로 불일치하지 않는다.
  - `version_no` 는 서버가 발급하는 파생값이고 `cnt_oid` 는 자기참조이므로 DTO 에 두지 않는다.
- 회사와 사용자, 감사 값, 상태, 서비스중 포인터, 버전 번호는 **서버 소유 값**이므로 입력으로 받지 않는다.
  - **저장 검증은 `ownerUserOid`·`cntType`·`cntTitle`·`cntBody` 만 요구한다.** `compOid` 는 검증하지 않는다(2026-11-16 결정 — 회사는 Schema 로 구분된다).
- **버전 번호 할당**은 콘텐츠 행을 비관적 잠금(`PESSIMISTIC_WRITE`)으로 잡은 상태에서 `max(version_no) + 1`로 수행한다. DB UNIQUE `uq_now_cms_cnt_rev_cnt_oid_version_no`가 최종 방어선이다.
- **원자성**: 리비전 insert와 `draft_rev_oid` 이동은 같은 트랜잭션 경계에 있다. 저장이 실패하면 둘 다 롤백되며 **버전 번호도 소비되지 않는다**.
- **포인터 소유권**:
  - `draft_rev_oid`는 저장 경로만 이동시킨다.
  - `live_rev_oid`는 **발행 전환 전용 operation만** 변경한다. 일반 저장 경로는 `live_rev_oid` 불일치를 거부한다.
- **새 초안 저장**은 기존 `live_rev_oid`를 보존하고 상태를 `DRAFT`로 되돌린다. 현재 상태가 `DRAFT` 또는 `PUBLISHED`일 때만 허용한다.
- `REVIEW → DRAFT`(리뷰 반려)와 `ARCHIVED → DRAFT`(복구)는 전용 operation의 전이이므로 **일반 저장 경로는 수행하지 않는다**. `REVIEW`·`ARCHIVED`·논리 삭제된 콘텐츠 저장은 `INVALID_STATUS`로 거부한다.
- **동시 수정 충돌**: 편집 시작 시점의 `draft_rev_oid`가 현재 `draft_rev_oid`와 다르면 충돌로 거부한다. 저장 직전 최신값을 다시 읽어 대체하지 않는다. `draft_rev_oid`는 **기대값으로만** 쓰이고 저장 결과는 서버가 결정한다.
- **리비전은 append-only**다. 리비전 서비스의 직접 `add`/`edit`/`remove`과 리비전 GraphQL Mutation은 제공하지 않는다. 리비전은 콘텐츠 저장 경로에서만 만들어진다.
- **소유자 보존**: 수정은 기존 `owner_user_oid`를 보존한다. 저장은 서버 소유 값(로그인 사용자)을 새 소유자로 쓴다.
- **삭제는 논리 삭제**다. `item_status='DELETED'`로 전환하고 리비전 이력과 두 포인터는 보존한다.
- **본문 채움 범위**: `now_cms_cnt_rev` 대응 9개 필드는 영속성 계층이 채우지 않는다. `service-default` 의 단일 채움 지점(`applyRevision`)이 리비전에서 가져와 채운다.
  - **단건 조회**(`get` / `getContent`)는 **작업중 리비전**으로 채운다.
  - **목록 조회**(`list` / `listWithPage` / `count` / `countAll`)는 **채우지 않는다**. N+1 조회와 본문 TEXT 로딩을 피하기 위한 정책이다.
  - **공개 렌더링**은 InterService `getLiveContent(compOid, oid)` 가 **서비스중 리비전**으로 채운다. 관리자(draft)와 공개(live) 두 포인터를 단일 DTO 에 섞지 않는다.
  - 이 9개 필드는 `now_cms_cnt` 에 대응 컬럼이 없으므로 **검색 컬럼으로 쓸 수 없다.** UI 그리드에서 필터를 지정하지 않는다.

### 5.3 발행 상태 `pub_status`

| 상태 | 의미 | 허용 전이 |
| --- | --- | --- |
| `SCHEDULED` | 즉시 또는 예약 발행 대기 | `RUNNING`, `CANCELED` |
| `RUNNING` | 워커가 발행 작업을 점유 | `PUBLISHED`, `FAILED` |
| `PUBLISHED` | 발행 성공 | `UNPUBLISHED` |
| `UNPUBLISHED` | 서비스중 리비전의 공개가 해제됨 | 최종 상태 |
| `CANCELED` | 예약 또는 대기 발행 취소 | 최종 상태 |
| `FAILED` | 발행 실패 | 수동 재큐잉으로 `SCHEDULED` 복귀 |

- `FAILED`는 `error_code`, `error_message`, `failed_time`, `retry_count`를 보관한다.
- 워커는 `SCHEDULED → RUNNING` 전이를 원자적으로 선점해야 중복 발행을 막는다.
- `(cnt_oid, sched_key)`는 유일해야 한다.

#### 5.3.1 스케줄 키 `sched_key`

- 기본 형식은 `cntOid:scheduledTime`이다. 예약 시각이 없는 즉시 발행은 `cntOid:immediate`를 사용한다.
- `scheduled_time`이 null인 이벤트는 즉시 발행 대상으로 간주한다.
- `(cnt_oid, sched_key)` UNIQUE 제약이 최종 방어선이며, 서비스 계층의 사전 검사와 DB 제약 위반을 같은 오류 코드(`ALREADY_REGISTERED_VALUE`)로 수렴시킨다.
- 현재 Schema에서 이벤트와 대상 콘텐츠의 참조 관계가 일치하는지 검증한다. 이는 업무 정합성 검사이며 Schema 격리를 대체하지 않는다. (#112 로 `comp_oid` 검증은 제거)

#### 5.3.2 발행 시도(선점) 규칙

워커가 발행 대상 이벤트를 처리할 때 다음 순서를 따른다.

1. `pub_status='SCHEDULED'`이면서 `scheduled_time <= now`인 이벤트(또는 `scheduled_time`이 null인 즉시 발행 이벤트)를 후보로 조회한다.
2. 각 후보를 **row lock(`SELECT ... FOR UPDATE`)** 으로 조회하여 `SCHEDULED → RUNNING`을 **원자적으로 선점**한다.
3. 선점에 실패(이미 `RUNNING`이거나 최종 상태)이면 그 이벤트를 건너뛴다. 이미 `PUBLISHED`된 이벤트를 다시 발행하지 않는다.
4. 발행에 성공하면 `PUBLISHED`로 전이하고 `published_time`, `published_user`를 기록한다.
5. 발행에 실패하면 `FAILED`로 전이하고 `error_code`, `error_message`, `failed_time`을 기록한다.

- row lock은 DB 잠금이므로 인스턴스 구분 없이 중복 실행을 억제한다. 여러 인스턴드가 동시에 같은 후보를 조회해도 선점에 성공하는 쪽만 발행한다.
- 워커는 한 건의 실패가 전체 배치를 중단하지 않도록 **건 단위로** 처리한다.
- **워커가 `RUNNING` 상태에서 프로세스 크래시로 중단되면 이벤트가 `RUNNING`에 남는다.** stale `RUNNING` 자동 회수는 이번 이슈 범위에서 정책화하지 않았고, `retry_count`와 수동 재큐잉(`FAILED → SCHEDULED`)으로 복구한다. 향후 자동 회수 정책을 별도 이슈에서 결정한다.

#### 5.3.3 발행 성공 시 원자적 갱신

- 발행 성공 시 `now_cms_cnt`의 `live_rev_oid`를 이벤트 대상 리비전(`rev_oid`)으로, `cnt_status`를 `PUBLISHED`로 갱신한다.
- **두 갱신과 발행 이벤트의 `PUBLISHED` 전이는 같은 트랜잭션 경계에 있어야 한다.** 하나라도 실패하면 모두 롤백된다.
- 워커 경로에서는 `CmsContentRepository.publishLiveRevision(oid, liveRevOid)`를 사용한다. 일반 `edit` 경로의 `live_rev_oid` 불일치 가드를 적용하지 않는 이유는, 발행 담당자가 이전 `live_rev_oid` 값을 모른다는 점이다.
- 서비스 계층의 발행 전환 계약은 `CmsContentService.publishRevision(compOid, oid, liveRevOid)`다. 콘텐츠 행을 잠그고 소유권을 확인한 뒤, 대상 리비전이 해당 콘텐츠 소속이고 같은 회사인지 검증하고, `publishLiveRevision`로 두 값을 함께 갱신한다. 호출자의 트랜잭션에 참여한다.
- **게시 전이 조건은 `REVIEW`에서만 성립한다** (`CmsConst.ContentStatus.isAllowedTransition(from, PUBLISHED)`). `PUBLISHED`에서 `PUBLISHED`로의 재게시는 허용 전이가 아니다.

#### 5.3.4 수동 발행·취소·공개 해제·재큐잉

| operation | 허용 시작 상태 | 결과 상태 | 비고 |
| --- | --- | --- | --- |
| `schedule` | (신규) | `SCHEDULED` | `scheduled_time`이 null이면 즉시 발행 예약 |
| `publishNow` | `SCHEDULED`, `FAILED` | `PUBLISHED` | 즉시 실행. `scheduled_time` 무시 |
| `cancel` | `SCHEDULED` | `CANCELED` | 최종 상태 |
| `unpublish` | `PUBLISHED` | `UNPUBLISHED` | 최종 상태 |
| `requeue` | `FAILED` | `SCHEDULED` | `retry_count` 증가, 실패 정보 초기화 |
| 워커 선점 | `SCHEDULED` | `RUNNING` | 워커 전용 |

- `PUBLISHED` 상태에서 `publishNow`를 호출하면 `INVALID_STATUS`로 거부한다. 재발행은 "새 리비전 발행"이므로 `SCHEDULED`/`FAILED` 이벤트에 대해 수행한다.
- `cancel`은 `RUNNING` 상태에 적용할 수 없다. 워커가 이미 선점한 이벤트는 취소할 수 없다.
- `requeue`는 `FAILED`에서만 가능하다. `retry_count`는 **수동 재큐잉 누적 횟수**이므로 워커의 자동 재시도에서 증가하지 않는다.
- `unpublish`는 `live_rev_oid`를 해제하지 않는다. 공개 해제 상태 표시와 이력 기록만 담당한다. 실제 서비스중 리비전 제거 정책은 §15 미결정 질문 2번의 범위로 남는다.

#### 5.3.5 워커 구조

- 워커는 `now-cms-application`의 `CmsContentPubEventWorker`에 위치한다.
- 워커는 **스케줄 트리거만** 담당하고 발행 도메인 로직은 `CmsContentPubEventService.processDue(compOid, limit)`로 표현한 업무 계약에 위임한다. 호출 전에 공통 인프라가 해당 테넌트의 Schema를 선택해야 하며 `compOid` 인자만으로 격리되지 않는다. 서비스 호출 검증도 이 컨텍스트 전제를 충족해야 한다.
- 워커는 `now.cms.pub-event.worker.enabled=true`일 때만 활성화된다. CMS가 다른 서비스에 임베드될 때 워커가 중복 실행되지 않도록 **기본 비활성**이다.
- 설정 항목:
  - `now.cms.pub-event.worker.enabled` — 활성화 여부 (기본 false)
  - `now.cms.pub-event.worker.comp-oids` — 처리할 회사(tenant) OID 쉼표 구분 목록 (비어 있으면 아무 것도 처리하지 않음)
  - `now.cms.pub-event.worker.fixed-delay` — 실행 주기 ms (기본 60000)
  - `now.cms.pub-event.worker.limit` — 한 번에 처리할 최대 건수 (기본 100)
- 대상 회사 목록은 처리 대상 지정이며 Schema 선택 자체가 아니다. 여러 테넌트를 처리할 때는 인프라의 회사→테넌트 매핑을 통해 각 Schema를 선택하고 테넌트별 작업·트랜잭션 경계를 분리한 뒤 컨텍스트를 정리한다. 컨텍스트 누락 시 기본 Schema로 처리하거나 일반 업무 Repository에서 전체 Schema를 순회하지 않는다. 이 조립의 실제 동작은 별도 멀티테넌트 검증 대상이다.

#### 5.3.6 구현 기준 (#101, 2026-11-08 확정)

- **구현 위치**: 규칙은 `CmsPubEventGuard`(순수 검증) 와 `DefaultCmsContentPubEventService`(업무·트랜잭션)에 있고, 워커는 `CmsContentPubEventWorker`(트리거 전용)에 있다. 상태 전이 맵은 `CmsConst.PubStatus.ALLOWED_TRANSITIONS` 가 단일 SSOT 이며 §5.3 표와 1:1 이다.
- **수동 operation**: `CmsContentPubEventService` 의 `schedule` / `publishNow` / `cancel` / `unpublish` / `requeue` 가 §5.3.4 표의 동작을 구현한다. GraphQL mutation 5종으로 동일하게 노출된다(`cms.contentpubevent.graphqls`).
- **스케줄 키**: `CmsPubEventKey.build(cntOid, scheduledTime)` 를 사용하고, `(cnt_oid, sched_key)` 중복은 서비스 사전 검사와 DB UNIQUE(`uq_now_cms_cnt_pub_evt_cnt_oid_sched_key`) 을 같은 오류 코드 `DUPLICATE_SCHEDULE` 로 수렴시킨다.
- **워커 트랜잭션 경계**: §5.3.2 의 선점과 §5.3.3 의 발행은 각각 **독립 트랜잭션**으로 수행된다.
  - `claimDue` — 이벤트 행을 `PESSIMISTIC_WRITE` 로 잠그고 `SCHEDULED → RUNNING` 으로 선점한다. 이미 `RUNNING` 이거나 최종 상태면 상태를 바꾸지 않고 건너뛴다. 선점은 커밋되므로 다른 인스턴스가 같은 후보를 조회해도 선점에 성공한 쪽만 발행한다.
  - `publishClaimed` — `RUNNING → PUBLISHED` 전이와 `now_cms_cnt` 의 `live_rev_oid` · `cnt_status` 갱신은 **같은 트랜잭션**이다(§5.3.3). 하나라도 실패하면 모두 롤백된다.
  - `failDue` — `RUNNING → FAILED` 전이와 `error_code` · `error_message` · `failed_time` 기록은 독립 트랜잭션이며, 한 건의 실패가 같은 배치의 다른 건을 중단시키지 않는다.
  - `processDue` 는 트랜잭션 없이(**`NOT_SUPPORTED`**) 위 세 건별 트랜잭션을 호출하는 오케스트레이션에 그친다.
- **`retry_count`**: 워커 실패 기록(`failDue`)에서는 증가하지 않는다. 수동 `requeue` 와 `publishNow` 의 `FAILED` 재시도 경로에서만 증가한다(§5.3.4).
- **`published_user`**: 수동 발행은 요청 사용자 컨텍스트의 값을 기록한다. 워커 경로는 로그인 컨텍스트가 없으므로 **값이 비어간다**(null). 시스템 발행자 표기는 도입하지 않았다.
- **워커 활성화 방식**: `now-cms-application` 는 Boot autoconfigure 의존성이 없어 `@ConditionalOnProperty` 대신 **프로퍼티 런타임 게이트**(`now.cms.pub-event.worker.enabled` 가 false 면 즉시 종료)로 활성화한다. 관측 동작은 §5.3.5 와 동일하며 기본 비활성이 유지된다.
- **stale `RUNNING`**: §5.3.2 와 동일하게 자동 회수하지 않는다. `failDue` 는 선점 이후 발행 단계에서 실패한 경우에만 기록되므로, 프로세스 중단으로 `RUNNING` 에 남은 이벤트는 수동 개입 대상이다.
- **회사 단위 조립**: 워커는 회사마다 `CmRequestContext`(schemaId = 회사 OID)를 `ScopedValue` 로 바인딩해 호출하고, 처리 중 오류가 난 회사는 **그 회사만 건너뛰며** 로그를 남긴다. 전체 Schema 순회는 하지 않는다. 실제 회사→스키마 매핑과 운영 DB 잠금 동작은 **검증되지 않았으며 #108 운영 검증 대상**이다.
- **검증 기준(2026-11-08 결정)**: 멀티테넌트 동작은 검증 범위에서 제외하고 **단일 인스턴스·단일 스키마인 것처럼** 검증한다. 스키마 전환·회사별 라우팅·운영 DB 잠금 동작은 미검증으로 기록하며 추정 통과로 다루지 않는다. 멀티테넌트 Hibernate 설정 결함과 해결책은 [당시 조사 기록](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/tech/multi_tenant_hibernate_config_issue.md)에 남아 있고, 실제 수정은 별도 이슈로 분리한다.
- **기본 모델(2026-11-09 결정, 2026-11-12 #112 개정)**: 도메인 코드의 기본값은 **단일 스키마**다. 테넌트 격리는 공통 인프라가 처리하며 `now-cms` 는 이를 의식하지 않는다. **테넌트 변경은 항상 스키마 변경**으로 처리하고, CMS 테이블에는 `comp_oid` 컬럼을 두지 않는다.

### 5.4 웹훅 전달 상태 `status`

| 상태 | 의미 | 허용 전이 |
| --- | --- | --- |
| `PENDING` | 전달 대기 | `DELIVERING` |
| `DELIVERING` | endpoint 호출 중 | `SUCCESS`, `FAILED` |
| `SUCCESS` | 전달 성공 | 최종 상태 |
| `FAILED` | 전달 실패 | 정책에 따라 `PENDING` 재시도 |

웹훅 상태는 외부 시스템과의 합의 및 비동기 전달 때문에 CMS 도메인 상태와 별도로 유지한다.

#### 5.4.1 상태 전이 맵

`CmsConst.WebhookEventStatus.ALLOWED_TRANSITIONS`가 허용 전이를 단일 정의한다. 맵에 없는 전이는 모두 거부한다.

| from | to | 의미 |
| --- | --- | --- |
| `PENDING` | `DELIVERING` | 전달 시도 선점 (row lock) |
| `DELIVERING` | `SUCCESS` | 전달 성공 |
| `DELIVERING` | `FAILED` | 전달 실패 |
| `FAILED` | `PENDING` | 재시도 예약 |
| `SUCCESS` | (없음) | 최종 상태 |

- **`PENDING → SUCCESS`를 금지한다.** 항상 `DELIVERING`을 거친다. 시도 기록 없이 성공 처리하면 성공/실패 원인을 추적할 수 없다.
- **`DELIVERING → PENDING` 직행을 금지한다.** 실패는 반드시 `FAILED`를 거쳐 `PENDING`으로 재예약한다. 그래야 실패 이력이 남는다.
- **`DELIVERING → DELIVERING`을 금지한다.** 이미 선점된 건은 건너뛴다.

#### 5.4.2 전달 시도 선점과 중복 방지

- `PENDING → DELIVERING` 전이는 **row lock**(`@Lock(PESSIMISTIC_WRITE)`)으로 원자적으로 선점한다.
  - 인스턴스별 로컬 스케줄러가 모두 due 후보를 조회하더라도 선점할 수 있는 쪽만 전달한다. (#77 §5.3.3의 발행 선점과 동일 구조)
- `now_cms_webhook_event`에는 UNIQUE 제약이 없다. 따라서 **멱등성은 서비스 사전 검사로만 방어한다.**
  - 판정 조합: `(webhook_oid, event_type, payload)` — 이미 `PENDING`/`DELIVERING`인 행이 있으면 새로 만들지 않는다.
  - 동시 생성 경쟁이 남아 있다. (§15 질문 26번)

#### 5.4.3 재시도 정책

- `now_cms_webhook.retry_count`는 최대 재시도 횟수(기본 3), `now_cms_webhook_event.retry_count`는 이미 시도한 횟수다.
- **재시도는 지수 백오프로 `scheduled_time`에 예약한다.** 즉시 재시도하면 실패한 endpoint를 hammering하게 된다.
  - 백오프: `min(BASE_DELAY * 2^(n-1), MAX_DELAY)` — base 1분, max 1시간.
- **재시도 횟수를 초과하면 `FAILED`에서 멈춘다.** 자동 재시도하지 않고 관리자의 수동 `retry`를 기다린다. (#77의 "워커는 트리거만 담당" 원칙과 일관)
- 재시도 시 `response_status_code`/`response_body`/`error_message`는 **최신 시도 결과로 덮어쓴다.** `delivered_time`은 최종 성공 시각만 기록한다.

#### 5.4.4 고아 `DELIVERING` 회수

- 워커가 `DELIVERING`으로 전이한 직후 프로세스가 죽으면 그 행은 영원히 `DELIVERING`이다.
- `scheduled_time`이 임계(기본 10분) 이전인 `DELIVERING` 행을 `PENDING`으로 되돌린다.
- 근거: #77 §5.3.3의 stale `RUNNING` 회수와 동일한 문제이며, 그때와 같이 자동 회수 대상으로 결정했다.

#### 5.4.5 부분 실패

- 한 건의 전달 실패가 배치 전체를 중단하지 않도록 **건 단위로 처리**한다. (#77 선례)
- **payload가 없거나 대상 웹훅이 없거나 비활성이면 `FAILED`로 기록한다.** 조용히 버리지 않는다.

#### 5.4.6 endpoint 등록 규칙

- `webhook_url`은 **HTTPS만 허용한다.** `http://`는 `DATA_VALIDATE_ERROR`로 거부한다.
  - 평문 HTTP는 `webhook_secret`을 노출하므로 금지한다.
- `event_types`는 쉼표 구분 목록이다. **대소문자를 무시**하고 trim하며, 중복은 제거하되 순서는 유지한다.
- **`event_types`가 비어 있으면 전체 구독으로 간주한다.** 빈 구독은 실용적이지 않다.
- `retry_count` 미지정 시 3, `timeout_ms` 미지정 시 30000. `timeout_ms` 범위는 [1000, 600000].
- `webhook_secret`은 **입력에서만** 받는다. 조회 응답에는 **제외한다**(마스킹이 아니라 제외 — 해시도 필요 없다).
  - `edit` 시 `webhookSecret`이 null이면 기존 값을 유지한다.

#### 5.4.7 HMAC 서명 정책

- 서명은 **HMAC-SHA256 over `timestamp + "." + body`**, 값은 `sha256=<hex>`.
- 헤더: `X-Cms-Signature`(서명), `X-Cms-Timestamp`(타임스탬프), `X-Cms-Event-Id`(이벤트 OID), `Idempotency-Key`(이벤트 OID).
- 타임스탬프를 서명 입력에 포함하므로 같은 본문을 재전송한 요청의 서명 값이 달라진다.
- **서명 비교는 `MessageDigest.isEqual`로 수행한다.** 타이밍 공격으로 서명값을 추측하는 것을 막는다.
- `secret`이 없으면 서명하지 않는다. (외부 시스템이 서명을 요구하지 않는 경우)
- `javax.crypto.Mac`(JDK 내장)로 직접 구현한다. `now-cms-api`가 `now-cm-crypto`에 의존하지 않기 때문이다.

#### 5.4.8 전달 클라이언트는 포트로 추상화한다

- `now-cms-application`는 HTTP 클라이언트에 의존하지 않는다. (`spring-web` 미의존)
- [웹훅 전달 계약](api/src/main/java/com/nowone/cms/service/CmsWebhookDeliverer.java)은 서비스에 정의한다. 실제 전달 구현의 등록 조건은 [웹훅 전달 흐름](../../docs/design/business.md)에서 확인한다.
- **포트가 없으면 전달을 수행하지 않고 `FAILED`로 기록한다.** 웹훅의 목적이 전송이므로 조용히 성공 처리해서는 안 된다.

#### 5.4.9 이벤트 생성은 명시 호출

- 이벤트 생성은 `CmsWebhookEventService.enqueue(compOid, eventType, payload)`로 **명시적으로 호출**한다.
- CMS 도메인 이벤트를 자동으로 구독 webhook에 브로드캐스트하는 것은 outbox 패턴의 확장으로 별도 이슈로 남긴다. (§15 질문 27번)

#### 5.4.10 구현 기준 (2026-11-09, #106 구현 반영)

위 §5.4.1~§5.4.9의 계약은 그대로 유효하며, 아래는 **구현에 결정된 사실**을 기록한다.

- **단일 스키마**: 도메인 코드에 tenant 스코핑·검증·주입을 두지 않는다. `comp_oid` 는 2026-11-12(#112) 부터 **저장 컬럼이 아니다**(호환 필드). 검증도 단일 스키마 기준이다.
- **조회 방식**: 조회는 **`SearchParam` 우선**([JPA 가이드의 레포지토리 정의](../../docs/design/persistence.md)). 파생 쿼리 메서드를 새로 만들지 않고, 표현이 어려운 구간(행 잠금)만 `@Query` JPQL 을 쓴다. `scheduled_time IS NULL OR <= now` 인 due 조회는 **NULL 과 기한 경과를 각각 조회해 병합**한다(SearchParam 의 OR 표현 제한 회피).
- **endpoint 등록 규칙 구현**: `CmsWebhookGuard`(서비스 계층 규칙 유틸)가 HTTPS 스킴·DBML 최대 길이·timeout 범위[1000,600000]·retry 기본값 3·구독 목록 정규화(대소문자 무시·trim·중복 제거·순서 유지·빈 값=전체 구독)·상태 전이 허용 여부·응답 본문 8KB 절단을 담당한다.
- **`webhook_secret` 취급**: **저장 경로에서만** 사용하고, **조회 응답·GraphQL 출력 타입(`CmsWebhook`)·관리 화면 정의에서 제외**한다(마스킹이 아니라 제외). `edit` 시 미지정(null)이면 기존 값을 유지한다. 전달 서명 계산이 필요한 내부 경로만 persistence 계층에서 원문을 읽으며, 그 값은 로그·이벤트·예외 메시지에 남기지 않는다.
- **전달 흐름**: `CmsWebhookWorker`(기본 비활성 런타임 게이트) → `CmsWebhookEventService.processDue(limit)` → 건별 `claim`(row lock, `PENDING→DELIVERING`) → `CmsWebhookDeliverer` 포트로 POST → 2xx 는 `SUCCESS` + `delivered_time`, 그 외는 `FAILED` + 응답 코드·본문·오류 메시지. **포트가 없으면 전달하지 않고 `FAILED` 로 기록**한다.
- **재시도**: 실패는 반드시 `FAILED` 를 기록(독립 커밋)한 뒤 `FAILED→PENDING` 허용 전이로 재예약하며, 대기 시간은 `CmsConst.WebhookRetry.delayMillis`(지수 백오프)다. `webhook.retry_count` 를 초과하면 `FAILED` 에서 멈추고 수동 `retry` 를 기다린다. 수동 `retry` 는 `FAILED` 전용이며 `scheduled_time` 을 현재 시각으로 설정하고 `retry_count` 를 1 증가시킨다(이력 값은 유지).
- **고아 회수**: 임계(기본 10분) 이전의 `DELIVERING` 행을 `PENDING` 으로 되돌린다. 회수 후 재예약 시각이 배치 기준 시각보다 앞서는 경계가 없도록 due 기준 시각을 갱신한다.
- **멱등**: DB UNIQUE 가 없으므로 **서비스 사전 검사**로만 방어한다. 판정 조합은 `(webhook_oid, event_type, payload)` 이고 동일 조합이 `PENDING`/`DELIVERING` 이면 새로 만들지 않는다. 동시 생성 경쟁은 §15 질문 26번으로 남긴다.
- **공개 operation**: `cmsWebhook.disable`·`cmsWebhook.enable`, `cmsWebhookEvent.retry`·`cmsWebhookEvent.listByWebhook`.
- **미구현(후속)**: CMS 도메인 이벤트 자동 브로드캐스트(outbox, §15 질문 27번)·`webhook_secret` 암호화 저장(질문 28번)·URL SSRF 방어(질문 29번)·URL 화이트리스트(질문 30번)·전달 payload 크기 한도(질문 31번)·사용자 정의 이벤트 타입(질문 32번)·`now-cms-api` 공개 조회 API(#107·#108)·관리 화면(#107)·다중 스키마 동작 검증(#108).

### 5.5 Reviews

`review_type`은 `SUBMIT`, `APPROVE`, `REJECT`를 사용한다. Review는 insert-only 이력이며 `from_status`, `to_status`로 상태 전이를 설명한다.

리뷰 액션은 일반 상태 전이 맵보다 엄격한 **필요 이전 상태**를 가진다.

| `review_type` | 필요한 이전 상태 | 결과 상태 | `draft_rev_oid` | `live_rev_oid` |
| --- | --- | --- | --- | --- |
| `SUBMIT` | `DRAFT` | `REVIEW` | 유지 | 유지 |
| `APPROVE` | `REVIEW` | `PUBLISHED` | 유지 | `draft_rev_oid`로 전환 |
| `REJECT` | `REVIEW` | `DRAFT` | 유지 | 유지 |

- `PUBLISHED → DRAFT` 전이는 "새 작업 시작"을 위한 것이므로 `REJECT`로 사용할 수 없다. `REJECT`는 반드시 `REVIEW`에서만 수행한다.
- `REJECT`는 반려 사유(`feedback`)를 필수로 요구한다.
- `from_status`, `to_status`, `reviewer_oid`는 서버가 현재 상태에서 계산한다. 클라이언트 입력을 신뢰하지 않는다.
- 작성자가 자기 콘텐츠를 승인/반려하는 것을 금지한다(자기 승인 금지).
- 콘텐츠 상태 변경과 리뷰 이력 insert는 하나의 트랜잭션 경계에서 처리한다.

### 5.5.1 리뷰 액션의 구현 계약 (#99)

- **리뷰 액션 규칙 맵**: `CmsConst.ReviewType.RULES` 가 액션별 `requiredFromStatus` · `toStatus` · `publishLiveRevision` 를 정의한다. `ContentStatus.ALLOWED_TRANSITIONS` 와는 **별개**다.
- **검증 위치**: `CmsContentGuard.assertReviewActionAllowed` · `assertNotSelfReview` · `assertFeedbackRequired`. 상태 기계 규칙만 판단하고 JPA 를 참조하지 않는다.
- **실행 경로**: `CmsContentService.submitReview` / `approveReview` / `rejectReview`. 콘텐츠 행을 **비관적 잠금**으로 읽은 **뒤에** 상태를 재검사하므로 동시 제출·동시 승인/반려가 직렬화된다.
- **전이 구현**: `SUBMIT` · `REJECT` 은 `cnt_status` 만 바꾼다. `APPROVE` 는 발행 전환 전용 operation(`CmsContentService.publishRevision`)을 재사용해 `live_rev_oid` ← `draft_rev_oid` 와 `cnt_status = PUBLISHED` 를 함께 바꾼다.
- **원자성**: 상태 전환과 이력 insert 는 하나의 서비스 트랜잭션에 있다. 이력 insert 실패 시 상태 전환도 롤백된다.
- **insert-only**: `DefaultCmsContentReviewService.add` / `edit` / `remove` 는 `UNSUPPORTED_OPERATION` 으로 차단된다. 유일한 쓰기 경로는 리뷰 operation 이다. 리비전과 같은 패턴이다.
- **조회**: `CmsContentService.listReviews(compOid, cntOid)` 로 소유권을 확인한 뒤 `insert_time` 오름차순으로 반환한다(동률이면 `oid` 로 보조 정렬).
- **영속성**: `now_cms_content_review` 의 `update_user` / `update_time` 은 `AbstractEntity` 상속으로 존재하지만 리뷰 이력은 불변이므로 값을 갱신하지 않는다. DBML v1.5 에 두 컬럼을 명시했다.
- **권한 경로**: `GqlSchemaMappingAspect` 가 `GQL:CmsContentMutation.submitReview` · `approveReview` · `rejectReview` 를 만든다. 리소스 등록은 아직 없어 통과된다(§14, §15-33).

### 5.6 라우팅(Route)

`now_cms_route`는 특정 locale에서 콘텐츠를 찾기 위한 URL 경로를 보관한다. 경로와 로케일의 정규화는 CMS service 계층에서만 수행하고, persistence/JPA 계층은 저장만 담당한다.

- 정규화·검증 규칙의 구현 위치는 `now-cms-api` 의 `CmsRoutePath`(순수 정규화 함수)와 `now-cms-application` 의 `CmsRouteGuard`(검증과 예외 변환)다. **유틸은 서비스 계층에서만 호출한다.**
- 라우트 저장 규칙의 오너는 `CmsRouteService`(`DefaultCmsRouteService`)이며, 규칙 판단은 `CmsRouteGuard` 에 모은다.

#### 5.6.1 경로 정규화 정책

경로는 **raw(percent-encoding 미적용) 정규화 form**으로 저장한다. DB의 UNIQUE 제약 `(cnt_locale, cnt_path)`이 정규화된 raw path를 기준으로 동작해야 대소문자나 인코딩 차이로 중복을 우회할 수 없기 때문이다.

정규화 순서:

1. 앞뒤 공백 제거
2. percent-encoding 해제 (`/한글`과 `/%ED%95%9C%EA%B8%80`은 같은 경로)
3. query(`?`)와 fragment(`#`) 제거
4. 스킴과 authority 제거 (`http://host/path` → `/path`)
5. 경로 탐색(`..`) 제거
6. `/`로 시작하도록 보정
7. 연속된 `/`를 하나로 축약
8. trailing slash 제거 (루트 경로 `/`는 유지)

- 최대 길이는 DBML의 `cnt_path VARCHAR(300)`을 따른다. 초과 시 `DATA_VALIDATE_ERROR`로 거부한다.
- 빈 경로는 루트(`/`)로 정규화하지 않고 **검증 오류**로 거부한다.
- 인코딩은 URL 조합 시점에 수행한다(`UrlUtil.encodeURIComponent`).
- 조회 시에도 입력값을 동일한 정규화 규칙으로 변환한 뒤 저장값과 비교한다.

**구현 기준(#100)**

- 위 8단계는 `CmsRoutePath.normalizePath` 의 **실행 순서**와 동일하다. percent-decoding이 query/fragment 제거보다 **먼저** 수행되므로, 인코딩된 구분자(`%3F`, `%23`)도 디코딩 후 query/fragment 로 판정되어 제거된다.
- percent-decoding은 `+` 를 **공백으로 바꾸지 않는다**(`URLDecoder` 의 `+`→공백 변환을 사용하지 않는다). `%2B` 는 `+` 로 복원된다. 잘못된 percent 표기는 전체 원문을 유지한다.
- 경로 탐색(`..`)은 **세그먼트 단위 해석**이다. `..` 는 직전 세그먼트를 제거하고 루트를 넘지 않으며, `.` 세그먼트는 제거된다. (`/a/../b` → `/b`)
- `CmsRoutePath` 는 빈 입력을 **예외가 아니라 `null` 로 반환**한다. 서비스 계층(`CmsRouteGuard`)이 이를 `DATA_VALIDATE_ERROR` 로 변환해 거부한다.

#### 5.6.2 로케일 정책

- `cnt_locale`은 소문자 BCP-47 language tag만 허용한다. (`ko`, `en`, `ja`)
- `_` 구분자는 `-`로 정규화한다 (`ko_KR` → `ko-kr`).
- 최대 길이는 DBML의 `cnt_locale VARCHAR(10)`을 따른다.
- 빈 값이거나 정규화 후 유효하지 않으면 `DATA_VALIDATE_ERROR`로 거부한다.

#### 5.6.3 기본 라우트(`primary_yn`) 규칙

기본 라우트는 **콘텐츠와 로케일 조합마다 최대 1건**이다. `idx_now_cms_route_cnt_locale_primary` 인덱스는 `(cnt_oid, cnt_locale, primary_yn)` 순서로 기본 라우트 조회를 지원한다.

- 동일 `(cnt_oid, cnt_locale)` 조합에서 `primary_yn='Y'`는 최대 1건이다.
- 새 라우트를 `primary_yn='Y'`로 등록/변경하면 같은 조합의 기존 primary는 자동으로 `'N'`으로 내려간다.
- `primary_yn` 값은 `Y`/`N`만 허용한다.
- DB에는 `(cnt_oid, cnt_locale, primary_yn)` UNIQUE를 추가하지 않는다. DBML이 그렇게 정의하지 않았고 `primary_yn='N'`인 행이 여러 건 가능하므로 부분 unique가 필요한데, MySQL/H2 모두 표준 부분 unique 인덱스를 지원하지 않는다. **단일 primary 보장은 서비스 계층 트랜잭션 + row lock으로 보장**하고, DBML의 UNIQUE 제약은 경로 중복 차이에만 사용한다.

**구현 기준(#100)**

- 단일성은 **대상 콘텐츠 행을 먼저 `PESSIMISTIC_WRITE` 로 잠그는 것**으로 직렬화한다(`CmsContentRepository.getForUpdate`). 조합의 라우트 행 잠금만으로는 **기존 행이 없는 조합**에서 경쟁 트랜잭션의 미커밋 행이 보이지 않아 단일 primary 를 보장할 수 없다.
- 잠금 순서는 **콘텐츠 행 → 라우트 행** 으로 고정한다(데드락 방지). `DefaultCmsContentService` 도 콘텐츠 행을 먼저 잠근다.
- 조합의 라우트 행은 `oid` 오름차순으로 잠근 뒤, `'Y'` 를 내릴 대상을 확정한다.
- 신규 라우트의 `primary_yn` 기본값은 **서비스가 `'N'` 으로 명시**한다. DBML default `'Y'` 에 의존하지 않는다.
- 라우트 저장 시 현재 스키마에서 대상 콘텐츠를 찾을 수 없으면 `DATA_NOT_FOUND`로 거부한다.

#### 5.6.4 경로 해석 규칙

`resolve(locale, path)`는 공통 인프라가 선택한 스키마에서 경로를 해석한다. 경로는 필수이고 로케일은 생략할 수 있다.

1. 입력을 정규화한다.
2. locale이 주어지면 `(cnt_locale, cnt_path)` exact match를 찾는다.
3. locale이 없거나 exact match가 없으면:
   1. `cnt_path` 일치 중 `primary_yn='Y'`인 라우트를 우선한다.
   2. 없으면 `item_status='ENABLED'` 라우트 중 먼저 등록된 것을 반환한다.
4. 해석된 라우트의 `cnt_oid`로 콘텐츠를 조회한다. 콘텐츠가 없거나 `item_status='DELETED'`면 해석 실패로 간주한다.

- `resolve`는 `item_status='ENABLED'`인 라우트만 사용한다.
- 해석 결과는 route와 content를 함께 담는 Java 타입 `CmsRoute.ResolveResult`로 반환한다. 외부 GraphQL 타입명은 `CmsRouteResolveResult`를 사용한다. **두 이름은 의도적으로 다르다.** Java 타입 `CmsRoute.ResolveResult` 는 `now-cms-api` 의 `CmsRoute` 중첩 타입이고, GraphQL 타입 `CmsRouteResolveResult` 는 `cms.route.graphqls` 의 SDL 타입이다.

**구현 기준(#100)**

- 경로가 비어 있거나 정규화한 경로가 300자를 초과하면 `DATA_VALIDATE_ERROR`로 거부한다. `cntOid`는 라우트를 저장할 때 필요한 콘텐츠 식별자다.
- 해석은 **읽기 전용**이다(행 잠금을 잡지 않는다). 해석된 콘텐츠는 **live 리비전**(`getLiveContent`)으로 채운다.
- 활성 라우트를 찾지 못하거나 콘텐츠가 없거나 삭제된 경우 `null`을 반환한다. 콘텐츠 조회에서 발생한 `ACCESS_DENIED` 등 `DATA_NOT_FOUND` 이외의 업무 오류는 호출자에게 전달한다.
- fallback 조회("`cnt_path` 일치")는 `insert_time` 오름차순·`oid` 오름차순으로 정렬해 "먼저 등록된 것"을 확정한다.

#### 5.6.5 경로 중복 차단

- `(cnt_locale, cnt_path)` 중복은 서비스 계층의 사전 검사와 DB UNIQUE 제약으로 이중 방어한다.
- 동시에 요청이 들어온 경우 DB 제약 위반을 `ALREADY_REGISTERED_VALUE`로 변환한다.
- 경로 UNIQUE 제약은 `item_status`와 무관하게 적용되므로, 비활성화된 라우트도 경로 점유를 유지한다. 같은 경로로 재등록하려면 기존 라우트를 `TRASHED`/`DELETED`로 보내거나 기존 라우트를 재활성화해야 한다.

**구현 기준(#100)**

- [CMS DBML](../../database/dbml/cms.dbml)과 [CmsRouteEntity](persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsRouteEntity.java)는 `(cnt_locale, cnt_path)`의 UNIQUE 제약을 `uq_now_cms_route_locale_path`로 정의한다. `CmsRouteConstraintTest`는 H2에 생성된 제약 이름을 확인한다. 운영 스키마에는 별도의 DDL 반영 절차가 필요하다.
- DB 위반은 route 저장 경로에서 `flush` 를 유발해 트랜잭션 반환 전에 감지하고, 제약 이름이 포함된 경우에만 `ALREADY_REGISTERED_VALUE` 로 변환한다. 다른 무결성 오류는 보존한다.
- `edit` 의 사전 검사는 **자기 자신(같은 oid)을 제외**한다.

#### 5.6.6 라우트 상태와 공개 계약

- `item_status` 로 활성(`ENABLED`)·비활성(`DISABLED`)·보관(`TRASHED`)·삭제(`DELETED`)를 표현한다. 보관·삭제 상태는 상태 전이가 금지된다.
- `disable` 은 `item_status` 만 `DISABLED` 로 전환하고 경로는 그대로 둔다. 경로 점유가 유지되므로 같은 경로 재등록이 아니라 **재활성화(`enable`)** 가 필요하다. 재활성화는 `ENABLED` 로 되돌린다. 두 작업 모두 멱등하다.
- 목록(`list`·`listWithPage`·`count`·`countAll`)은 `ENABLED`/`DISABLED` 를 포함하고 `TRASHED`/`DELETED` 를 제외한다. 조건은 **SQL 레벨**에 적용되어 후처리 필터링이 없고 N+1 이 발생하지 않는다.
- 공개 계약은 다음과 같다.
  - GraphQL: `cmsRoute.resolve(locale: String, path: String!): CmsRouteResolveResult`, `cmsRoute.disable(oid: String!): CmsRoute`, `cmsRoute.enable(oid: String!): CmsRoute`
  - 도메인 간 조회는 [CmsRouteInterService](api/src/main/java/com/nowone/cms/inter/CmsRouteInterService.java)의 `resolve(locale, path)`로 라우트와 콘텐츠를 함께 반환한다.
  - 화면(버튼·패널·메뉴)과 역할 기반 권한은 #107 범위이며, 이 작업은 UI 쿼리 **등록**까지만 수행한다

### 5.7 게시판(Board) 트리와 콘텐츠 매핑

#### 5.7.1 트리 경로 `full_path`와 깊이 `node_depth`

- `full_path`는 루트→자신 순서의 게시판 OID를 `/`로 연결한 문자열이다. **루트 게시판의 `full_path`는 자기 자신의 OID**이다.
  - 예: 루트 `b1` → 자식 `b2` → 손자 `b3`이면 `b3.full_path = "/b1/b2/b3"`.
- `node_depth`는 경로 세그먼트 수에서 1을 뺀 값이다. **루트 게시판은 0**이다.
- 경로는 `/`로 시작하고 `/`로 끝나지 않으며 빈 세그먼트가 없어야 한다.
- 경로는 **OID 기반**이므로 slug를 변경해도 트리 구조는 영향을 받지 않는다.
- **최대 깊이는 8**이다. `full_path VARCHAR(500)` 오버플로를 방지하기 위한 제약이며, 초과 시 `DATA_VALIDATE_ERROR`로 거부한다.
- **두 값은 서버가 계산하는 값이며 임의 변경할 수 없다.** 일반 수정으로는 반영되지 않고 이동 연산(§5.7.2)만 반영한다.
  - 구현: `CmsBoardJPAdapterRepository#updateToEntity` 가 값을 받아 이동 결과를 반영한다. 자손 경로는 `updateChildrenPath` 가 별도로 일괄 갱신한다.

#### 5.7.2 부모-자식 이동 규칙

게시판의 `parent_oid`가 변경되면 대상과 모든 자손의 `full_path`, `node_depth`가 재계산된다.

1. 대상 게시판을 **row lock(`SELECT ... FOR UPDATE`)** 으로 조회한다. 동시 이동은 직렬화된다.
2. 새 부모를 조회한다. 부모가 없으면 루트, 있으면 부모의 `item_status='ENABLED'`(`INVALID_STATUS`)를 검증한다. (#112 로 `comp_oid` 소유권 검사는 스키마 경계가 대체한다)
3. **자기 참조**(`parent_oid == oid`)를 거부한다.
4. **순환 검사**: 새 부모가 대상의 자손이면 거부한다. 경로 prefix 기반 판정으로 O(1)에 판단한다.
5. 대상의 새 `full_path` = 부모의 `full_path` + "/" + 대상 OID (루트면 "/" + 대상 OID). 새 `node_depth` = 부모의 `node_depth` + 1 (루트면 0).
6. **자손 갱신**: 자손은 경로가 대상의 이전 경로를 prefix로 갖는 게시판이다. 새 경로는 대상의 새 경로 뒤에 자손 경로의 나머지 부분을 붙이고, 새 깊이는 대상의 새 깊이에 깊이 차이를 더한다.
- `sort_order`는 **형제 게시판 간 정렬** 값이므로 이동 시 변하지 않는다. 같은 부모 아래의 순서가 유지된다.
- **루트 이동(부모 없음)** 은 허용된다 (2026-11-12 #110 개정).
  - 서버 계약: `changeParentOrder(oid, parentOid, preOid)` 와 `move(oid, parentOid)` 의 `parentOid` 는 **nullable** 이며, `null`/빈 값은 루트(부모 없음) 이동을 뜻한다. 서버는 `parent(...)` 로 정규화해 `null` 로 처리하고 루트 경로(`"/"+oid`)와 깊이 0 을 계산한다.
  - 그래픽 계약: 관리자 화면의 트리 DnD 는 노드를 루트에 놓으면 부모 값이 없어진다. GraphQL 변수를 not-null(`$parentOid:String!`) 로 선언하면 요청 단계에서 "Variable 'parentOid' has coerced Null value for NonNull type 'String!'" 로 거부되어 루트 이동이 **불가능**하다. 따라서 SDL 과 화면 쿼리 모두 `parentOid` 를 **선택**으로 선언한다.
  - 서버 컨트롤러·서비스 구현은 이미 nullable 을 받으며(변경 없음), 스키마 선언만 nullable 로 맞춘다.

#### 5.7.3 순환 방지

- 서비스 계층에서 자기 참조와 자손 지정 모두 거부한다.
- DBML에는 사이클을 표현하는 제약이 없으므로 **서비스 계층의 검사 + 대상 게시판 row lock**이 방어선이다.
- 부모가 비활성화되면 자식도 **함께 비활성화**된다(base `processChangeUseYn` → `changeSelfAndChildrenUseYn`). 부모가 비활성인 상태에서 자식을 활성으로 되돌리면 실제로는 사용할 수 없는 게시판이 되므로, base 규칙대로 **부모가 모두 활성일 때만** 활성화가 허용된다. (2026-11-08 #102 구현에서 #78 결정과 다르게 개정)

#### 5.7.3-1 소유자(운영자) `owner_user_oid`

- `owner_user_oid`는 **게시판을 입력할 때 결정되고, 이후에는 변경되지 않는다.**
  - 구현: `CmsBoardJPAdapterRepository#updateToEntity` 가 소유자를 반영하지 않으므로 수정 요청에 값이 들어와도 기존 값이 유지된다.
- 소유권은 등록 시점의 책임자다. 책임자를 바꾸려면 게시판을 새로 만든다.

#### 5.7.4 기본 게시판 `default_yn`

- `default_yn`은 `Y`/`N` 값이다. (DBML `VARCHAR(1) DEFAULT 'N'`)
- **단일성 범위는 게시판 전체 1건**이다.
  - 근거: DBML 인덱스 `idx_now_cms_board_comp_default`가 `(default_yn)` 단일 컬럼이고 `board_type`은 포함되지 않는다. (#112 로 `comp_oid` 선두 컬럼 제거)
  - 2026-11-08 #102 구현 기준: **단일 tenant 로 처리**하므로 `comp_oid` 별 분기를 두지 않고 게시판 중 기본 게시판 1건으로 보장한다. 2026-11-12(#112) 로 `comp_oid` 컬럼과 DBML 인덱스의 `comp_oid` 선두 컬럼이 제거되었다.
- 부분 unique 제약을 사용하지 않으므로 **단일성은 서비스 계층의 트랜잭션으로 보장**한다. (`setDefault`가 기존 기본 게시판을 먼저 해제한다.)
- 기본 게시판은 `item_status='ENABLED'`인 것만 지정할 수 있다.
- 게시판을 비활성화하면 **하위 게시판도 함께 비활성화**된다(§5.7.3 참조).
- **비활성·삭제된 게시판은 기본 지정을 유지하지 않는다**(2026-11-12 #110 개정).
  - 비활성화(`disable`)는 비활성화된 기본 게시판의 `default_yn` 을 `N` 으로 해제한다.
  - 삭제(`remove`, §5.7.8)는 `item_status='DELETED'` 마킹과 **동시에** `default_yn` 을 `N` 으로 해제한다. 목록에서 보이지 않는 행이 기본 슬롯을 차지한 채 남으면 안 된다.

#### 5.7.4-1 게시판 목록의 상태 범위

- **목록(`list`·`listWithPage`·`count`·`countAll`)은 `ENABLED`/`DISABLED` 를 포함하고 `TRASHED`/`DELETED` 를 제외한다.** (2026-11-12 #110 개정)
  - 조건은 **SQL 레벨**에 적용되어 후처리 필터링이 없고 N+1 이 발생하지 않는다. 구현은 `CmsBoardJPAdapterRepository#getSpecification`·`#countAllEntity` 이며 라우트(§5.6.6)와 동일한 선례다.
  - 삭제(`remove`)는 물리 삭제가 아니라 `item_status='DELETED'` 마킹이므로, 목록에서 제외하지 않으면 삭제된 게시판이 트리에 그대로 남는다.
- **단건 조회(`get`)는 상태 제한 대상이 아니다.** 삭제 이력은 단건 조회로 확인한다.
- 목록 상태 제한의 영향:
  - 기본 지정 자기 정리(`setDefault`)는 목록 조회를 쓰므로, 삭제·비활성화된 기본 행은 목록에서 보이지 않는다. 따라서 **삭제·비활성화 시점에 `default_yn` 을 직접 해제**한다(§5.7.4).
  - slug 중복 사전 검사(`validateSlug`)는 목록 조회를 쓰므로 삭제된 게시판의 slug 가 사전 검사에서 걸리지 않는다. 최종 방어선은 DB UNIQUE 제약이며 위반은 `ALREADY_REGISTERED_VALUE` 로 변환된다(오류 코드는 동일).

#### 5.7.5 콘텐츠-게시판 매핑 `now_cms_cnt_board`

- **매핑 대상은 게시판 글(`cnt_type=POST`) 만 허용한다**(2026-11-16 #115). 공식 콘텐츠는 게시판에 붙이지 않고 라우트(`now_cms_route`)로 공개한다.
  - 연결·대표지정·해제·정렬 등 매핑 쓰기 경로가 대상 콘텐츠를 잠근 뒤 타입을 검사하므로, 게시판이 아닌 콘텐츠의 매핑은 `DATA_VALIDATE_ERROR`("cntType") 로 거부된다.
- `primary_yn`은 `Y`/`N` 값이다. (DBML `VARCHAR(1) NOT NULL DEFAULT 'N'`)
- **대표 게시판 단일성 범위는 `cnt_oid` 단위(콘텐츠당 1건)**다.
  - 근거: DBML 인덱스 `idx_now_cms_cnt_board_comp_cnt_primary`가 `(cnt_oid, primary_yn)` 순서이고, 주석이 "동일 cnt_oid 에서 primary=Y 1건 권장"이다.
- 콘텐츠는 **1개 이상의 게시판**에 연결될 수 있다. `primary_yn`은 "대표 표시" 용도이다.
- **중복 연결 방지**: DBML UNIQUE `uq_now_cms_cnt_board_comp_cnt_board` = `(cnt_oid, board_oid)`와 서비스 사전 검사로 이중 방어한다. 중복 시 `ALREADY_REGISTERED_VALUE`.
- UNIQUE 제약은 `item_status`와 무관하게 적용된다. 따라서 해제된 매핑도 조합을 점유하며, **재연결은 기존 row를 재활성화**해야 한다. (idempotent connect)
- **연결 해제**는 물리 삭제하지 않고 `item_status='DISABLED'`로 전환한다. (DBML `now_cms_cnt_board.item_status` 주석)

#### 5.7.6 게시판별 콘텐츠 목록

- `listByBoard(compOid, boardOid)`는 활성 매핑을 `sort_order` 오름차순으로 반환한다.
- 정렬 기준은 `sort_order` → `insert_time` → `oid` 순으로 결정적이다.

#### 5.7.7 트리 조회

- `listByParent(compOid, parentOid)`: `parent_oid`가 null이면 루트 게시판을 반환한다. (1단계)
- `listTree(compOid, rootOid)`: `full_path` prefix 조건으로 하위 트리를 한 번에 조회해 N+1 쿼리를 피하고, 애플리케이션에서 트리를 조립해 **DFS pre-order**로 평탄화한다.
  - prefix 조회는 경계(구분자)까지 비교한다. 단순 prefix LIKE는 `/b-root`와 `/b-root2`처럼 다른 게시판을 함께 조회할 수 있기 때문이다.
  - `rootOid`가 null이면 전체 루트 게시판부터 조회한다.

#### 5.7.8 구현 기준 (2026-11-08, #102 구현 반영)

위 §5.7.1~§5.7.7의 계약은 그대로 유효하며, 아래는 **구현에 결정된 사실**을 기록한다.

- **단일 tenant 처리**: 게시판·매핑 도메인의 **서비스·저장소** 계층은 tenant 로 나누지 않는다. operation 에 `comp_oid` 인자·조건을 두지 않는다. 2026-11-12(#112) 로 `comp_oid` **컬럼 자체가 제거**되어 DBML 인덱스도 함께 정리되었다.
  - **조회에도 `comp_oid` 조건을 넣지 않는다.** 테넌트는 Schema 로 구분한다(multi-tenant.md §4.3·§5.3). `CmsBoardQueryGqlController` 는 `isCompOid()` 를 재정의하지 않는다.
- **쓰기 시 회사는 서버가 결정한다** (2026-11-11 #110 개정):
  - `CmsBoardMutationGqlController` 가 `isCompOid()` 를 `true` 로 재정의해 `add`·`edit` 요청의 `comp_oid` 를 **요청 컨텍스트(`CmRequestContext.getCompOid()`, 세션 기준)** 로 덮어쓴다.
  - **관리자 화면(`adminCmsBoard`)은 `compOid` 를 주입하지 않는다.** `initEditValues` 를 쓰지 않는다.
  - 근거(#112 개정): `now_cms_board` 에 `comp_oid` 컬럼이 없으므로 저장 대상이 아니다. 서버가 결정한 값은 호환 필드로만 남고 스키마 선택은 공통 인프라가 담당한다.
  - 이전 계약("GraphQL 계층도 요청 회사를 주입하지 않는다")은 이 개정으로 대체된다.
  - 공통 `AbstractBaseMutationGqlController` 는 `add`·`edit` 모두 `processInput` 을 호출한다(2026-11-11 개정).
  - 공통 `AbstractBaseMutationGqlController` 는 `add`·`edit` 모두 `processInput` 을 호출한다(2026-11-11 개정). 그래서 게시판 컨트롤러는 `isCompOid()` override 만으로 충분하다.
- **점진 마이그레이션 대상**: 다른 CMS 도메인(CmsContent·CmsTaxon·CmsRoute 등)은 아직 화면이 `fixedColumnList`·`initEditValues` 로 회사를 고정한다. 게시판처럼 **저장 시 회사는 서버가 결정**하도록 단계적으로 옮긴다. (작업지시자 결정 2026-11-11)
  - 참고: `CmsContent` 는 쓰기만 서버 스코핑(`CmsContentGraphQlInput.actor()`)이고 읽기는 화면 스코핑이다. 쓰기 서버 스코핑 이관이 남아 있다.
  - `listByParent`·`listTree` 처럼 `toSearchParam` 을 우회하는 operation 은 `comp_oid` 조건이 붙지 않는다. 게시판 트리 화면은 `listWithPage` 를 쓰므로 현재 영향 없음.
- **목록 상태 범위** (2026-11-12 #110 개정): 게시판 목록은 `ENABLED`/`DISABLED` 만 포함하고 `TRASHED`/`DELETED` 를 제외한다. SQL 레벨 적용이며 상세는 §5.7.4-1 참조.
  - 삭제(`remove`)는 `item_status='DELETED'` 마킹이므로 목록에서 제외되지 않으면 삭제된 게시판이 트리에 남는다.
  - 삭제 시 `default_yn` 도 함께 `N` 으로 해제한다(§5.7.4).
- **상위(공통) 메소드 재사용**: 트리 경로·깊이·자손 갱신은 공통 트리 서비스의 구현을 그대로 사용한다.
  - 추가: 공통 `processAdd` 의 경로·깊이·형제 정렬 계산.
  - 이동: 공통 `processChangeParentOrder` — 부모 lock, 자기 참조·자손 지정 순환 거부, 형제 정렬 조정, 경로·깊이 재계산, **자손 `updateChildrenPath` 일괄 갱신**을 담당한다.
  - 자손 경로·깊이 갱신은 공통 `updateChildrenPath` 를 사용하며, 서비스 계층에서 자손을 직접 재계산하지 않는다.
  - 상태 전환: 공통 `processChangeUseYn` — 비활성화는 **자손까지 함께** 비활성화하고, 활성화는 부모가 모두 활성일 때만 허용된다(§5.7.3).
  - 경로·깊이 계산의 SSOT 는 `CmsBoardPath` + `CmsConst.BoardTree` 이며, 구분자는 공통 트리 기준(`/`)과 동일하다.
- **이동 시 정렬**: `sort_order` 는 이동해도 변하지 않는다(§5.7.2). 공통 `processParentOrder` 의 결과를 사용하되 `sort_order` 만 이동 전 값으로 복원한다. 부수적으로 공통 메서드가 형제 정렬 값을 +1 조정하므로 형제 `sort_order` 에 빈 구간이 생길 수 있으나 정렬 순서는 유지된다.
- **이동·상태전환의 단일 진입점 (2026-11-09 개정)**: 트리 계약 메소드 `changeParentOrder(oid, parentOid, preOid)` 와 `changeUseYn(oid, useYn)` 가 **실제 동작을 수행하는 유일한 구현**이다. 도메인 operation 은 여기에 위임한다.
  - `move(oid, parentOid)` → `changeParentOrder(oid, parentOid, null)`. 게시판은 형제 순서 변경을 제공하지 않으므로 `preOid` 는 **무시**된다(§5.7.2).
  - `disable(oid)` → `changeUseYn(oid, "N")`. 자손까지 함께 비활성화하고 비활성 기본 게시판의 `default_yn` 지정을 해제한다.
  - `enable(oid)` → `changeUseYn(oid, "Y")`. 부모가 모두 활성일 때만 활성화된다(§5.7.3).
  - `changeUseYn` 의 `useYn` 은 `"Y"`/`"N"` 만 허용하며 그 외 값은 `DATA_VALIDATE_ERROR` 로 거부한다.
  - 이전에는 `changeParentOrder`·`changeUseYn` 이 `UNSUPPORTED_OPERATION` 으로 막혀 있었다. 이제는 실제 동작하며 GraphQL `changeParentOrder`·`changeUseYn` operation 도 동일 경로로 동작한다.
- **게시판 공개 operation**: `disable(oid)` · `enable(oid)` · `setDefault(oid)` · `move(oid, parentOid)` · `listByParent(parentOid)` · `listTree(rootOid)`.
- **관리자 화면의 상위 이동은 DnD 다** (2026-11-12 #110 확인). 별도 이동 버튼이 아니라 트리 노드를 끌어다 놓으면 `changeParentOrder` mutation 이 호출된다.
  - 화면 DnD 경로가 호출하는 것은 `changeParentOrder(oid, parentOid, preOid)` 이며 서버 계약은 `move` 와 동일하다(`preOid` 무시, §5.7.2).
  - DnD 는 루트(부모 없음)로도 옮길 수 있으므로 `parentOid` 는 **nullable** 이어야 한다. 상세는 §5.7.2 참조.
- **DBML 타입 정합 (2026-11-09, #103)**: `now_cms_board.node_depth` 를 `BIGINT` 에서 `INT` 로 정정했다. 공통 트리 엔티티의 `node_depth` 가 `Integer` 이고 H2 DDL 도 `integer` 로 생성되어 DBML 만 어긋나 있었다. 게시판 동작 변경은 없고 타입 선언 정합일 뿐이다.
- **매핑 공개 operation**: `connect(cntOid, boardOid, primaryYn)` · `unlink(cntOid, boardOid)` · `setPrimary(cntOid, boardOid)` · `reorder(cntOid, boardOid, sortOrder)` · `listByBoard(boardOid)`.
- **기본 게시판(`default_yn`) 단일성**: 게시판 중 1건. 기존 기본 게시판을 해제 후 지정하고, 마지막 단계에서 기본 목록을 재조회해 **가장 오래된 1건만 남기는 자기 조정**을 수행한다. 공통 잠금 앵커가 없어 동시 지정 시 일시적으로 2건이 관측될 수 있다(완전 직렬화 미보장).
- **대표 게시판(`primary_yn`) 단일성**: 콘텐츠(`cnt_oid`) 단위 1건. 콘텐츠 행 lock으로 직렬화한다.
- **연결(`connect`) 중복 판정**: 활성(`ENABLED`) 매핑에 대한 중복 연결은 `ALREADY_REGISTERED_VALUE` 로 거부하고(서비스 사전 검사 + DB UNIQUE 이중 방어, **동일 오류 코드**), 해제(`DISABLED`)된 동일 조합은 **기존 행을 재활성화**한다(멱등 재연결).
- **해제(`unlink`)**: 물리 삭제 없이 `item_status='DISABLED'` 로 전환한다.
- **미구현(후속)**: `now-cms-api` 공개 사이트 조회 API(#107·#108), 관리자 화면(#107), 게시판 트리의 다중 스키마 동작 검증(#108).

#### 5.7.9 게시판·매핑 조회는 SearchParam 으로 수행한다

- 게시판(§5.7)과 게시판 매핑(§5.7.5)의 조회도 분류(§5.8.5.1)와 동일하게 **파생 쿼리 메서드 대신 서비스 계층의 `SearchParam`** 으로 수행한다.
- 남겨 두는 저장소 메서드는 `lockByOid` · `plusSiblingSortOrder` · `changeSelfAndChildrenUseYn` · `countParentUseYn` · `updateChildrenPath` 뿐이다.
- 조회 정렬은 `SearchParam.addSort` 로 명시한다.
  - 직계 자식: `sort_order` → `oid`
  - 자손: `node_depth` → `sort_order` → `oid`
  - 기본 게시판: `insert_time` → `oid`
  - 게시판별 활성 매핑: `sort_order` → `insert_time` → `oid`
- 부모가 없는 루트 조회는 `addColumn("parentOid", null, OpType.NULL)` 로 표현한다.
- `board_type` 이 null 인 slug 중복 검사도 `OpType.NULL` 조건으로 표현한다.
- 게시판 slug 의 DB UNIQUE 제약(`uq_now_cms_board_comp_type_slug`)은 그대로 유지된다. 서비스 사전 검사는 중복을 **빠르게 거부하기 위한 보조**이며 최종 방어선은 DB 제약이다.

#### 5.7.10 관리자 화면 계약 — `CmsContentBoard` (2026-11-14 #113, v2 개정 / 2026-11-16 v3 개정)

`now_cms_cnt_board` 매핑을 관리하는 화면(`/adm/cms-content-board`)의 계약이다. 서버 계약(§5.7.5~§5.7.6)은 그대로 유효하다.

> **v3 개정(2026-11-16)**: 이 화면은 매핑 관리에서 **일반적인 게시판 화면**으로 확장되었다.
> - **등록은 "기존 콘텐츠를 골라 연결"이 아니라 "게시판 글을 직접 작성"** 이다(§5.7.12).
> - **수정 진입점이 생겼다**: 제목·본문만 고치고 곧바로 다시 공개한다(§5.7.12).
> - **삭제(글 삭제)** 가 추가되었다. 물리 삭제 없이 상태만 바꾼다(§5.7.12).
> - 아래 항목 중 "등록은 연결과 즉시 발행", "수정 진입점이 없다" 는 v3 에서 대체된다. 연결·대표지정·해제 계약은 그대로 유효하다.

- **화면 골격**: 좌측 `CmsBoard` 트리 + 우측 **콘텐츠 목록**. `now-hr` 의 `HrGroupUser` 화면 구조를 따른다.
  - 트리 노드 선택 → 그리드 `boardOid` 검색 조건 자동 적용 (`toGrid.filter = { 'oid':'boardOid' }`).
  - 등록 폼의 `boardOid` 는 트리 선택값으로 자동 입력된다 (`toGrid.edit = { 'oid':'boardOid' }`).
  - 트리 노드는 **제목(게시판명)만** 표시한다. 추가 정보 컬럼을 두지 않는다.
- **오른쪽 목록은 매핑 행에 콘텐츠 정보를 조인해 보여준다**: `now_cms_cnt_board` → `now_cms_cnt` 조인으로 `cnt_title`·`cnt_type`·`cnt_status`·`cnt_summary`·`owner_user_oid` 를 채운다.
  - 어댑터의 `getJoinName` 이 위 컬럼을 조인 경로로 매핑하므로 **SearchParam 으로 콘텐츠 컬럼 기준 검색·정렬**이 가능하다(§5.7.9 와 같은 방식).
  - `getFetchJoin` 은 `cmsContent` 를 INNER join 해 목록 조회에서 N+1 이 나지 않게 한다.
  - 매핑 엔티티의 연관관계(`@ManyToOne`)는 DBML 의 `Ref` 와 일치한다(`now_cms_cnt_board.cnt_oid`·`board_oid`).
- **등록은 연결과 즉시 발행을 한 번에 한다**: 화면은 `connectAndPublish(cntOid, boardOid, primaryYn)` 를 호출한다. 서버는 같은 트랜잭션에서 연결과 발행을 처리하므로 발행이 실패하면 연결도 롤백된다.
  - **관리자 즉시 발행 경로**(§5.2 참조)는 리뷰 게이트(자기리뷰 금지)만 우회한다. 상태 전이 규칙과 발행 전환 전용 operation, 리뷰 이력은 그대로 사용한다.
  - 이미 `PUBLISHED` 인 콘텐츠는 발행 단계가 필요 없으므로 **연결만 만든다**.
- **`remove(oid)` 를 쓰지 않는다**: 공용 컨트롤러의 `idToDTO` 는 `oid`·`update_user` 만 채우므로 서버 `remove(dto)` → `unlink(null, null)` → `REQUIRED_ERROR` 가 된다.
  - 화면은 **전용 operation** 을 직접 호출한다: 해제는 `unlink(cntOid, boardOid)`, 대표 지정은 `setPrimary(cntOid, boardOid)`.
- **수정 진입점이 없다**: 서버 `edit` 는 `(cnt_oid, board_oid)` 조합으로 기존 매핑을 찾아 `oid` 일치를 요구하므로 어느 쪽도 바꿀 수 없다. 화면도 수정 폼을 두지 않고 **등록(연결) · 대표 지정 · 해제**만 제공한다.
- **`primary_yn` 대표 지정은 전용 operation 으로 한다**: 서버 `setPrimary` 이 콘텐츠 잠금 안에서 기존 대표를 해제하고 대상을 `Y` 로 지정해 대표 단일성을 보장한다(§5.7.5).
- **`comp_oid` 는 화면에서 다루지 않는다**: `now_cms_cnt_board` 에 `comp_oid` 컬럼이 없고(#112) 서버가 값을 결정하므로 숨김 항목으로만 둔다.

#### 5.7.11 관리자 즉시 발행 경로 (2026-11-14 #113, 2026-11-16 #115 개정)

게시판 화면에서 콘텐츠를 연결하면서 곧바로 live(서비스중 리비전)로 전환하는 경로다.

- **목적**: 관리자가 게시판에 콘텐츠를 올리면서 공개까지 한 번에 처리한다.
- **대상: 게시판 글(`cnt_type=POST`) 전용**(2026-11-16 #115). "게시판의 글은 쓴 사람이 바로 보일 수 있어야 한다"는 도메인 규칙이다.
  - 서버의 `publishImmediately` 가 **자체적으로** 대상 타입을 검사한다. 화면을 거치지 않고 API 를 직접 호출해도 같은 제약이 적용된다.
  - `cnt_type` 이 `POST` 가 아니면 `DATA_VALIDATE_ERROR`("cntType") 로 거부한다. 이미 `PUBLISHED` 인 콘텐츠도 마찬가지다.
  - 공식 콘텐츠(`PAGE`/`DOC`)는 기존 리뷰 경로(다른 사람이 승인)를 탄다.
- **전이**: `DRAFT → REVIEW → PUBLISHED` 2단 전이를 내부에서 수행한다.
  - `DRAFT → PUBLISHED` 는 §5.2 상태 전이표에서 허용되지 않으므로 나눠 수행한다.
  - `REVIEW → PUBLISHED` 구간은 기존 발행 전환 전용 operation(`publishRevision`)을 재사용한다.
- **우회하는 규칙은 하나뿐**: `assertNotSelfReview`(소유자 본인 승인 금지). **작업자와 소유자가 같아도** 발행할 수 있다.
- **유지하는 것**: 콘텐츠 행 잠금, 소유권 검사, 작업중 리비전 존재·소속 검사, 상태 전이 규칙, 리뷰 이력(`now_cms_cnt_review` 에 `SUBMIT`·`APPROVE` 2건), 발행 이벤트.
  - 리뷰 이력의 검토자는 작업자이고 `APPROVE` 건의 피드백은 "관리자 즉시 발행"으로 남는다. **누가 즉시 공개했는지는 이력에서 추적된다.**
- **이미 `PUBLISHED` 인 콘텐츠**는 발행 단계가 필요 없으므로 아무것도 하지 않는다.
- **작업중 리비전이 없으면** `DATA_VALIDATE_ERROR` 로 거부한다.

#### 5.7.12 게시글 작성·수정·삭제 경로 (2026-11-16 #113 v3)

관리자 화면(`/adm/cms-content-board`)에서 게시판에 **글을 직접 작성·수정·삭제**하는 경로다. §5.7.11 과 같은 즉시 발행 경로를 쓴다.

- **글 작성(`createPost`)** — 기존 콘텐츠를 고르는 방식이 아니라 **새 콘텐츠와 새 리비전을 만든다**.
  - 처리 순서: 콘텐츠+리비전 저장 → 즉시 발행(§5.7.11) → 게시판 매핑 생성. **세 단계가 한 트랜잭션**이므로 하나라도 실패하면 전부 되돌아간다.
  - 서버 소유 값이라 화면에서 받지 않는다: `cnt_type` 은 `POST`, `body_format` 은 `HTML`, 소유자는 작업자, `cnt_status` 는 발행 경로가 결정한다.
- **글 수정(`updatePost`)** — **새 리비전(version+1) 을 만들어** 발행한다. 이전 리비전은 남는다(리비전 불변 원칙).
  - **사용자가 고칠 수 있는 값은 `cnt_title` 과 `cnt_body` 뿐**이다. 나머지는 서버가 이전 라이브 리비전 값을 유지한다(`body_format`·`cnt_type`·`meta_json`·`seo_*`·`canonical_url`·`robots`·`og_image_media_oid`·`change_note`).
  - 낙관 잠금 기준(`draft_rev_oid`)은 서버가 읽은 현재 작업중 리비전이다. 화면이 이 값을 조작할 수 없다.
  - 수정 대상은 `PUBLISHED` 콘텐츠다. `PUBLISHED → DRAFT` 전이가 허용되므로 §5.2 상태 전이표에 어긋나지 않는다.
- **요약(`cnt_summary`) 취급** — **사용자 입력값을 우선한다. 입력이 없으면 서버가 `cnt_body` 앞부분에서 요약을 만든다.**
  - 도출 규칙: HTML 태그 제거 → 연속 공백을 한 칸으로 정규화 → 앞 **200자**까지만 사용 → 200자에서 잘렸으면 끝에 `…`.
  - 등록과 수정이 같은 규칙을 쓴다. 서버가 요약 값을 강제로 덮어쓰지 않는다.
- **대상 타입**: 게시판 글(`cnt_type=POST`) 만 해당한다. 매핑 경로가 대상 콘텐츠 타입을 검사하므로, 공식 콘텐츠는 게시판에 붙일 수 없고 즉시 발행도 할 수 없다(§5.7.5 · §5.7.11).
- **글 삭제(`deletePost`)** — **물리 삭제하지 않는다.**
  - 콘텐츠는 `remove` 경로로 **행 상태를 `DELETED` 로 전환**한다(리비전 이력과 작업중·서비스중 리비전 포인터는 보존). `cnt_status` 는 그대로 남는다.
  - **이 게시판의 매핑만** `DISABLED` 로 전환한다. **다른 게시판에 연결된 매핑은 유지한다.**
- **기존 operation 은 유지한다**: `connectAndPublish` 는 v2 계약으로 남아 있고, v3 화면은 `createPost`·`updatePost`·`deletePost` 를 사용한다.

---

### 5.8 분류(Taxon) 트리와 콘텐츠 분류 매핑

#### 5.8.1 게시판 트리와 같은 저장형 구조

`now_cms_taxon` 은 `now_cms_board` 와 **동일한 저장형 트리 구조**를 사용한다. 경로·깊이·정렬을 컬럼으로 저장한다.

| 항목 | 게시판(§5.7) | 분류(§5.8) |
| --- | --- | --- |
| 경로/깊이 저장 | `full_path` + `node_depth` 컬럼 | **동일.** `full_path` + `node_depth` 컬럼 |
| 정렬 저장 | `sort_order` 컬럼 | **동일.** `sort_order` 컬럼 |
| 자손 조회 | `full_path` prefix 쿼리 1회 | **동일.** `full_path` prefix 쿼리 1회 |
| 순환 판정 | 경로 prefix 비교 O(1) | **동일.** 경로 prefix 비교 O(1) |
| 형제 정렬 | `sort_order` → `oid` | **동일.** `sort_order` → `oid` |
| 경로 의미 | OID 구조 경로 | **동일.** OID 구조 경로 (슬러그가 아니다) |
| 최대 깊이 | 8 | **16** |
| slug 유일성 | DB UNIQUE | **DB UNIQUE 없음.** 서비스 사전 검사만 |

- **DBML v1.6 가 SSOT**이며 `now_cms_taxon` 에 `sort_order BIGINT default 0` · `node_depth INT default 0` · `full_path VARCHAR(500)` 과 비유일 인덱스 `(taxon_type, taxon_slug)` · `(parent_oid)` · `(parent_oid, sort_order)` · `(item_status)` 가 있다. (#112 로 인덱스에서 `comp_oid` 선두 컬럼 제거) `node_depth` 는 공통 트리 엔티티의 `Integer` 와, `full_path` 는 `VARCHAR(500)` 으로 정합한다.
- 경로·깊이·정렬 계산은 **공통 트리 서비스**가 담당한다. 분류가 자체 규칙을 갖지 않는다.
- `CmsTaxon.DTO` 는 DBML 컬럼 대응 구조를 유지하며, 경로·깊이·정렬을 그대로 담는다. (조회 시 계산 결과 DTO 를 별도로 두지 않는다)

#### 5.8.2 경로·깊이 계산

- 경로 = 루트→자신 순서의 **OID** 를 `/` 로 연결한 문자열. 루트의 경로는 자기 자신의 세그먼트 하나다.
- 깊이 = 경로 세그먼트 수에서 1 을 뺀 값. 루트의 깊이는 0이다.
- 경로·깊이 계산과 검증은 `CmsTaxonTreePath` 가 담당한다 (형식·길이·깊이 상한).
- **최대 깊이는 16**이다. 상한을 넘으면 저장을 거부한다 (`CmsTaxonGuard.validateDepth`).
- 경로 형식·길이 규칙은 게시판(`CmsBoardPath`)과 동일하며 `full_path` 최대 길이는 500 이다. 최대 깊이 16 × OID 29자(`NOW`+base32 26) × 구분자 1 = 최대 480자로 500 안에 들어온다.

#### 5.8.3 순환 방지

- **서비스 계층**: 이동 시 새 부모가 대상의 자손인지 검사한다. 공통 트리 서비스의 `validateTreeMove` 가 `full_path` prefix 비교로 O(1) 에 판정하며 자기 참조도 함께 거부한다.
- **동시성**: 대상 분류를 **row lock**(`SELECT ... FOR UPDATE`, `findByOidForUpdate`)으로 조회한다. DB lock이므로 인스턴스 구분 없이 이동이 직렬화된다.
- **자손 깊이 상한**: 이동 시 자손의 최대 깊이가 16 을 넘는지는 base 갱신 전에 카운트 조회로 사전 검증한다. 초과 시 전체가 롤백된다.
- DBML에는 사이클을 표현하는 제약이 없다. (게시판과 동일한 구조적 한계)

#### 5.8.4 slug 중복과 유일성 계약

- DBML의 `idx_now_cms_taxon_comp_type_slug`는 **비유일 인덱스**다. UNIQUE 제약이 없으므로 DB는 중복 slug를 막지 않는다.
- 따라서 **서비스 계층 사전 검사**가 유일성의 유일한 방어선이다. 중복 시 `ALREADY_REGISTERED_VALUE`.
- 동시 요청이 들어오면 두 요청이 모두 사전 검사를 통과할 수 있다. **완전 방어는 DB UNIQUE가 필요하지만 DBML에 없다.**
- 판정 기준은 `taxon_type` + `taxon_slug` 조합이다. **같은 slug를 다른 `taxon_type`으로 사용할 수 있다.**
- `taxon_slug`가 null이거나 공백인 분류는 중복 검사를 건너뛴다.
- 자기 자신을 수정할 때는 자기 자신과 중복으로 보지 않는다.
- **단일 tenant 처리**(§5.8.9)에 따라 `comp_oid` 는 스코핑에 쓰지 않는다. 따라서 같은 타입·슬러그를 다른 회사가 쓸 수 있다는 보장은 없다.

#### 5.8.5 분류 타입 `taxon_type`

- `taxon_type` 값에 화이트리스트를 두지 않는다. 자유 입력(길이 30 이내)만 검증한다.
- 근거: authoritative registry 도입은 CONTENT 유형 registry(§15 질문 1번)와 함께 결정해야 하며, 이번 이슈에서 임의로 제한하면 이후 registry 도입 시 기존 데이터와 충돌한다.
- `taxon_type`이 null인 분류도 허용한다. (DBML에서 NOT NULL이 아니다)

#### 5.8.5.1 조회는 SearchParam 으로 수행한다

- 분류·분류 매핑의 조회는 **파생 쿼리 메서드 대신 서비스 계층의 `SearchParam`** 으로 수행한다. (`AbstractCmService.list` · `getFirst`)
- 남겨 두는 저장소 메서드는 트리 구조 유지에 필요한 것만이다 — `lockByOid`(행 잠금) · `plusSiblingSortOrder`(형제 정렬 조정) · `changeSelfAndChildrenUseYn`(자손 일괄 상태 변경) · `countParentUseYn` · `updateChildrenPath`.
- 조회 정렬은 `SearchParam.addSort` 로 명시한다.
  - 직계 자식: `sort_order` → `oid`
  - 자손: `node_depth` → `sort_order` → `oid`
  - 분류별 활성 매핑: `sort_order` → `insert_time` → `oid`
- 부모가 없는 루트 조회는 `addColumn("parentOid", null, OpType.NULL)` 로 표현한다.
- `taxon_type` 이 null 인 slug 중복 검사도 `OpType.NULL` 조건으로 표현한다.

#### 5.8.6 콘텐츠-분류 매핑 `now_cms_cnt_taxon`

- `rev_oid`가 **NOT NULL**이므로 매핑은 항상 특정 리비전에 귀속된다. (게시판 매핑과 달리 콘텐츠 단위가 아니다)
- **매핑 생성 규칙**: `rev_oid`는 반드시 해당 콘텐츠의 실제 리비전이어야 한다.
  - 리비전이 없으면 `DATA_NOT_FOUND`, 리비전의 `cnt_oid`가 다르면 `ACCESS_DENIED`.
  - 검증 순서는 콘텐츠 잠금(`getForUpdate`) → 리비전 조회 → `cnt_oid` 일치 → 분류 검증이다.
- **대상 분류**: 분류가 존재하지 않으면 `DATA_NOT_FOUND`, `item_status='ENABLED'` 가 아니면 `INVALID_STATUS`.
- **중복 방지**: 같은 `(cnt_oid, rev_oid, taxon_oid)` 조합의 중복은 DB UNIQUE가 없다. 서비스 사전 검사와 `ALREADY_REGISTERED_VALUE`로만 막는다.
- **정렬**: `sort_order` 컬럼이 있다. 콘텐츠·리비전 범위의 분류 정렬 순서로 사용한다. 조회 정렬은 `sort_order` → `insert_time` → `oid` 오름차순이다.
- **해제**: `item_status='DISABLED'` 전환(물리 삭제 아님). 게시판(§5.7.5)과 동일하게 재연결은 기존 row를 재활성화한다. (idempotent connect)

#### 5.8.7 분류 변경과 콘텐츠 재작성 간 정책

- **분류의 메타 정보 변경**(이름·슬러그·타입·코드)은 **콘텐츠를 재작성하지 않는다.**
  - 콘텐츠의 `live_rev_oid`/`cnt_status`는 그대로 유지된다.
  - 분류는 콘텐츠의 "탐색 축"이므로 분류 메타 변경이 콘텐츠 상태에 영향을 주면 발행 승인과 의미가 충돌한다.
- **콘텐츠의 분류 매핑 변경**(`now_cms_cnt_taxon`)은 **특정 리비전에 귀속**되므로 새 리비전을 만들지 않는다. 매핑은 해당 리비전의 분류 집합을 기술하는 메타로 본다.
- 매핑 변경 역시 `live_rev_oid`나 `cnt_status`를 바꾸지 않는다.
- **결과적으로 분류 변경은 콘텐츠 재작성을 유발하지 않는다.** (자동 재작성 메커니즘은 두지 않는다)

#### 5.8.8 트리 조회

- `listByParent(parentOid)`: `parent_oid`가 null이면 루트 분류를 반환한다. (1단계)
- `listTree(rootOid)`: 대상 분류의 `full_path` 로 자손을 prefix 조회하고 부모별로 묶어 **DFS pre-order**로 평탄화한다. 형제 정렬은 `sort_order` → `oid` 오름차순이다. `rootOid` 가 null이면 전체 루트 분류부터 조회한다.
- 두 조회 모두 저장 부수효과가 없고 이벤트를 발행하지 않는다.

#### 5.8.9 공개 operation

- **분류**: `add` · `edit` · `remove` · `changeParentOrder(oid, parentOid, preOid)` · `changeUseYn(oid, useYn)` · `listByParent(parentOid)` · `listTree(rootOid)`
- **분류 매핑**: `add` · `edit` · `remove` · `connect(cntOid, revOid, taxonOid, sortOrder)` · `unlink(cntOid, revOid, taxonOid)` · `reorder(cntOid, revOid, taxonOid, sortOrder)` · `listByTaxon(taxonOid)`
- 매핑의 `add`·`edit`·`remove` 는 도메인 operation(`connect`·`unlink`·`reorder`)에 위임한다. 물리 삭제·`DELETED` 전환을 하지 않고 `DISABLED` 전환으로 해제한다.
- **단일 tenant 처리**: 서비스·저장소 operation 에 `comp_oid` 인자·조건을 두지 않는다. 2026-11-12(#112) 로 `comp_oid` **컬럼이 제거**되어 쓰기 대상 속성도 아니다. GraphQL 계층도 요청 회사를 주입하지 않는다.
- 요청 회사는 서버 컨텍스트에서 결정한다.
- `listFlat(compOid)`: 평면 목록으로 각 항목의 계산된 깊이와 경로를 포함한다.
- `rootOid`가 null이면 전체 루트 분류부터 조회한다.

### 5.9 미디어(Media) 참조와 외부 파일 연동

#### 5.9.1 참조 단위

`now_cms_cnt_media_ref` 한 행은 **특정 리비전의 특정 필드에 놓인 외부 미디어 한 건**이다.

| 컬럼 | 의미 |
| --- | --- |
| `cnt_oid` | 콘텐츠 OID (NOT NULL) |
| `rev_oid` | **해당 콘텐츠의 실제 리비전** OID (NOT NULL) |
| `field_key` | 본문 내 미디어 위치. 예: `body`, `body.hero`, `og_image` (NOT NULL, 최대 100자) |
| `media_oid` | `now-flm` 파일 OID (NOT NULL, 최대 50자) |
| `sort_order` | 같은 필드 안에서의 정렬 순서 (default 0, 음수 불가) |

- `field_key`는 **자유 형식을 허용한다.** `body_format`이 `HTML / MARKDOWN / JSON` 3종이므로 포맷마다 필드 키 규칙이 달라질 수 있다. 강한 정규식은 §15 질문으로 남긴다.
- 참조는 항상 특정 리비전에 귀속된다. 게시판 매핑(§5.7)·분류 매핑(§5.8)과 달리 리비전 단위다.

#### 5.9.2 참조 안정성 — 리비전 불변성

- `now_cms_cnt_rev`는 append-only 리비전이다(§5.2). 저장된 리비전의 본문은 바뀌지 않는다.
- **결정: `cnt_oid`와 `rev_oid`는 수정할 수 없다.** `edit`에서 변경을 시도하면 `INVALID_STATUS`로 거부한다.
  - 근거: 이미 발행된 리비전의 미디어 참조를 뒤엎으면 과거 발행본의 재현이 깨진다.
  - 변경 가능한 것은 `field_key`, `media_oid`, `sort_order`뿐이다.
  - 리비전을 새로 만들면서 참조를 옮기는 것은 **새 행 생성**으로 처리한다. (기존 행의 `rev_oid` 변경이 아님)

#### 5.9.3 정렬과 필드 위치

- 같은 `(cnt_oid, rev_oid, field_key)` 안에서 `sort_order` 순서가 조회 시 그대로 나온다.
- 정렬 기준은 `sort_order` → `insert_time` → `oid`. (게시판 매핑 §5.7.5와 동일한 결정적 규칙)

#### 5.9.4 중복 방지

- DBML에 UNIQUE 제약이 없다. `idx_now_cms_cnt_media_ref_comp_rev_sort`도 비유일 인덱스다.
- **중복 판정 조합은 `(cnt_oid, rev_oid, field_key, media_oid)`이며 `sort_order`는 포함하지 않는다.**
  - 같은 미디어를 같은 필드에 두 번 참조하는 것은 의미가 없다.
  - 같은 미디어가 **다른 필드**에 있는 것은 허용한다.
- 서비스 사전 검사(`existsByRef`)와 `ALREADY_REGISTERED_VALUE`로만 막는다. (§15 질문)

#### 5.9.5 비활성화와 재연결

- `item_status='DISABLED'` 전환(물리 삭제 아님). 게시판(§5.7.5)·분류(§5.8.6)와 동일한 일관성이다.
- 재연결은 동일 조합의 비활성 행을 **재활성화**한다. (idempotent connect)
- DBML에 UNIQUE가 없어 비활성 행이 여러 개일 수 있다. **정렬 순서를 유지하도록 `insert_time` 최신 행 하나만 재활성화**한다.

#### 5.9.6 now-flm 연동 방식 — CMS 소유 검증 포트

- **CMS는 `now-flm`에 직접 의존하지 않는다.**
  - `now-cms-api`에 CMS 소유의 검증 포트 `CmsMediaValidator`를 정의한다.
    - `boolean exists(String compOid, String mediaOid)`
    - `String findOwnerCompOid(String mediaOid)`
  - 파일 도메인과의 연동은 별도 조립이 필요하다. [기본 실행 구성](../../docs/design/architecture.md)을 확인한다.
  - `now-cms-application`는 포트만 알며 flm 구현을 알지 않는다. (§7 레이어 책임 유지)
- `FlmFileInterService.getFile(fileOid)`는 호출 계약에 회사 인자가 없는 조회다. 그래서 어댑터는 파일을 조회한 뒤 `FlmFile.DTO.getCompOid()`(`CmmDTO.DTO` 상속 필드)로 CMS 데이터와 소유 회사가 일치하는지 검증한다. 이는 CMS Schema 격리와 별개인 외부 참조 정합성 검사이며 외부 도메인의 Schema 선택 책임을 대체하지 않는다.
  - 소유 회사를 확인할 수 없으면 통과시키지 않는다. (존재만으로는 통과하지 않는다)
- **검증 강도**: 검증 포트가 제공되면 존재·소유 회사 일치를 강제한다. 포트가 없는 환경(단독 CMS 서버)에서는 해당 외부 참조 검증을 생략한다. 이 생략은 Schema 선택이나 테넌트 격리 검증을 생략해도 된다는 뜻이 아니다.
  - CMS 단독 서버가 `now-flm` 없이 뜨면 CMS 기능이 전부 막히면 안 되기 때문이다.
  - `ObjectProvider<CmsMediaValidator>`로 주입받아 `getIfAvailable()`로 판정한다.

#### 5.9.7 본문 필드와 참조의 일관성

- `field_key`가 `og_image`이면 **리비전의 `og_image_media_oid`와 일치해야 한다.** 불일치하면 `DATA_VALIDATE_ERROR`.
  - `og_image_media_oid`는 리비전 스냅샷 컬럼이므로 참조와 어긋나면 발행본의 OG 이미지와 참조 목록이 달라진다.
  - 스냅샷이 비어 있으면 `og_image` 참조를 만들 수 없다.
- `field_key`가 `og_image`이 아닌데 `media_oid`가 리비전의 `og_image_media_oid`와 같으면 허용한다. (같은 미디어가 OG 이미지와 본문에 함께 쓰일 수 있다.)
- **본문 문자열에 해당 미디어가 실제 등장하는지는 검증하지 않는다.**
  - `body_format`이 3종(MARKDOWN/JSON 포함)이라 본문 파싱에는 포맷별 해석기가 필요하다. 파싱 실패를 등록 API에서 걸면 저장이 불가능해진다. (§15 질문)

#### 5.9.8 미사용 미디어 정리 전략

- **이번 이슈에서는 정리 작업을 수행하지 않는다.** CMS가 주기적으로 삭제를 실행하면 CMS가 `now-flm`의 소유권을 침범한다.
- 대신 **읽기 전용 조회 계약**을 제공한다: `listByMedia(compOid, mediaOid)` — 해당 미디어가 어디서 참조되는지 확인할 수 있다.
- 실제 정리는 `now-flm` 소유의 미디어 삭제 정책과 함께 결정해야 한다. (§15 질문 6번)

#### 5.9.9 구현 기준 (2026-11-09, #104 구현 반영)

- **규칙 구현 위치**: `now-cms-application` 의 `DefaultCmsContentMediaRefService` 와 `CmsContentMediaRefGuard`.
  - 리비전 귀속 판정은 공통 `CmsContentGuard.assertRevisionBelongsTo` 를 **재사용**한다(중복 구현하지 않는다).
  - 콘텐츠는 `CmsContentRepository.getForUpdate` 로 잠근 뒤 검증한다.
- **조회**: 파생 쿼리 메서드를 두지 않고 전부 `SearchParam` 으로 표현한다(`persistence-jpa-guide.md` §4 Step 1).
  - `listByContent` : `cntOid` + `item_status=ENABLED` → `rev_oid` → `field_key` → `sort_order` → `insert_time` → `oid`
  - `listByRevision` · `listByField` : `sort_order` → `insert_time` → `oid`
  - `listByMedia` : `media_oid` + `item_status=ENABLED` → `sort_order` → `insert_time` → `oid`
  - 중복 사전 검사는 `cnt_oid`+`rev_oid`+`field_key`+`media_oid` 조합으로 하고, 재활성화 대상은 `insert_time` 최신 1건만 고른다.
- **비활성화**: `unlink` 은 `item_status=DISABLED` 로 전환하고 물리 삭제하지 않는다. 신규·복구·수정·비활성화·정렬 변경의 이벤트는 `ADD`/`EDIT` 뿐이고 `REMOVE` 를 쓰지 않는다.
- **수정 불변성**: `edit` 에서 `cnt_oid`·`rev_oid` 변경은 `INVALID_STATUS` 로 거부한다. 변경 가능 항목은 `field_key`·`media_oid`·`sort_order` 뿐이다.
- **검증 포트 조립** · [CmsMediaValidator](api/src/main/java/com/nowone/cms/service/CmsMediaValidator.java)는 서비스가 사용하는 검증 계약이다. 독립 서버 설계에서는 파일 도메인 어댑터를 연결한다. 기본 관리자 서버에 해당 어댑터가 등록된 것으로 가정하지 않는다.
- **공개 계약**: `CmsContentMediaRefInterService`(읽기 전용 3종) 와 GraphQL 도메인 조작 4종을 노출한다(§9.1·§9.2).

### 5.10 미리보기 토큰(Preview Token)

#### 5.10.1 참조 단위

`now_cms_preview_token` 한 행은 **특정 콘텐츠·로케일·경로 범위에서 비공개 콘텐츠를 열람하기 위한 만료형 자격 증명**이다.

| 컬럼 | 의미 |
| --- | --- |
| `cnt_oid` | 대상 콘텐츠 OID (NOT NULL) |
| `cnt_locale` | 미리보기 로케일 (NOT NULL, 최대 10자) |
| `cnt_path` | 미리보기 경로 (NOT NULL, 최대 300자) |
| `token_hash` | 토큰 원문의 SHA-256 해시 (NOT NULL, 최대 128자) |
| `expire_time` | 만료 시각 (epoch millis, NOT NULL) |

- `token_hash`에는 **DBML UNIQUE 인덱스** `uq_now_cms_preview_token_hash`가 있다.
- `idx_now_cms_preview_token_comp_scope_active` (`cnt_oid, cnt_locale, cnt_path, item_status`)가 범위 조회를, `idx_now_cms_preview_token_expire_time` (`expire_time`)이 만료 판정을 지원한다. (#112 으로 인덱스 컬럼에서 `comp_oid` 만 제거되고 인덱스명은 유지됨)

#### 5.10.2 토큰 원문 관리

- **원문 토큰은 DB에 저장하지 않는다.** `token_hash`만 저장한다.
- 원문은 **발급 응답에서만** 노출한다. `CmsPreviewToken.Issued` DTO가 이를 담당하며, `token_hash`는 `Issued`에 담지 않는다.
  - `Issued` 의 필드는 `token`(원문) · `cnt_oid` · `cnt_locale` · `cnt_path` · `expire_time` 이다. (`#105` 구현)
  - 검증 결과는 `CmsPreviewToken.Validated`(`cnt_oid` · `cnt_locale` · `cnt_path` · `expire_time`)로 따로 표현하며 해시·원문 모두 담지 않는다.
- **토큰 생성**: `RandomUtil.getBase64Url(32)` — SecureRandom 기반 256비트 난수, Base64URL 인코딩(43자, padding 없음). URL 안전 문자만 사용하므로 공유 링크에 그대로 넣을 수 있다.
- **해시 계산**: `ShaUtil.toSha256Hex(token.getBytes(UTF_8))` — 64자 hex.
- 해시 계산 규칙은 여러 계층에서 쓰이므로 `CmsPreviewTokenHash` 유틸(`now-cms-api`)에 한곳에 둔다.

#### 5.10.3 경로 scope — 정확 일치

- **토큰의 경로와 요청 경로는 정확히 일치해야 한다.**
  - 비교 전에 **양쪽 모두** `CmsRoutePath.normalizePath`를 적용한다. (§5.6.1의 정규화 정책 재사용)
  - **prefix 비교를 사용하지 않는다.** prefix 비교는 `/news` 토큰으로 `/news/private`를 우회할 수 있게 만든다.
  - 근거: "경로 scope 우회 차단"이 이슈 완료 조건이다.
- 로케일도 `CmsRoutePath.normalizeLocale`로 정규화한 뒤 정확 비교한다.
- **검증 시점에 토큰이 가리키는 경로가 여전히 같은 콘텐츠를 가리키는지도 확인한다.** 경로가 삭제되거나 다른 콘텐츠로 재배치되면 토큰은 무효가 된다. (`#105` 구현)

#### 5.10.4 발급 시 경로 검증

- **발급 시 `cnt_path`는 대상 콘텐츠의 실제 경로여야 한다.**
  - `CmsRouteService.findOccupiedPath(cntLocale, cntPath)`로 로케일과 경로가 모두 일치하는 라우트를 상태와 관계없이 조회한다. 기본 경로 폴백이나 콘텐츠 해석은 수행하지 않는다.
  - 라우트가 없으면 `DATA_VALIDATE_ERROR`. 라우트의 `cnt_oid`가 발급 대상과 다르면 `ACCESS_DENIED`.
  - 근거: 검증 시점(토큰 사용 시점)에만 비교하면 공격자가 임의 경로로 토큰을 발급받아 다른 경로를 탈취할 수 있다.

#### 5.10.5 만료와 폐기

- **만료는 상태 전이가 아니라 시간 기반 판정이다.** `expire_time <= now`이면 무효다.
  - `item_status`는 `ENABLED`로 두고 시간으로 판정한다. 그래서 **만료 즉시 무효**가 되며 배치 작업이 필요 없다.
- **폐기(revoke)는 `item_status='DISABLED'`로 전환한다.** 물리 삭제하지 않는다. `delete_user`/`delete_time`에 폐기 정보를 기록한다. 이미 폐기된 토큰의 재폐기는 멱등하다.
- 만료 시각은 지정되지 않으면 기본 24시간, 최대 30일로 제한한다. 이미 지난 시각은 거부한다.
- `token_hash` UNIQUE 제약 위반(해시 충돌)은 새 난수로 **1회 재시도**한다. 저장 자체를 별도 트랜잭션 경계로 두어 실패한 트랜잭션이 재시도를 막지 않게 한다. (`#105` 구현)

#### 5.10.6 검증 API의 오류 통합

- **만료·폐기·변조·범위 불일치는 모두 같은 `ACCESS_DENIED`로 거부한다.**
  - 근거: 오류 코드로 원인을 구분해 주면 공격자에게 토큰 상태(만료됐나, 폐기됐나, 다른 경로인가)를 탐지할 단서를 준다.
  - 단, **발급 시점의 입력 형식 오류**(로케일/경로 형식)는 `DATA_VALIDATE_ERROR`로 구분한다. 호출자의 입력 실수이지 공격 탐지가 아니다.
- 토큰 형식이 맞지 않으면 해시 계산 전에 걸러 조기 거부한다. **검증 시점의 형식 불일치도 `ACCESS_DENIED`다.**

#### 5.10.7 공개 경로 분리

- **미리보기 링크를 받는 사용자는 인증되지 않은 외부 사용자다.** 그래서 검증 API는 GraphQL과 분리한다.
- 독립 서버 설계의 공개 경로는 `POST /api/cms/preview/validate`이다. 아래 규격은 별도 배포용이며 기본 관리자 서버의 공개 경로로 간주하지 않는다.
  - 요청: `{ token, cntLocale, cntPath }` — **회사 식별자를 받지 않는다.**
  - 응답: `{ cntOid, cntLocale, cntPath, expireTime }` — **토큰 해시·원문 모두 포함하지 않는다.**
- **`validate`는 클라이언트의 `comp_oid`를 Schema 선택 근거로 받지 않는다.** 토큰 row를 조회하기 전에 신뢰된 진입 경로의 테넌트 식별자로 공통 인프라가 Schema를 선택해야 한다. 불투명한 난수 토큰만으로 소유 Schema를 알 수 있다고 가정하지 않는다. 선택된 Schema 안에서 토큰의 소유 회사·콘텐츠·locale·경로·만료 범위를 검증한다.
  - `#105` 구현은 **기본값이 단일 스키마**라는 전제에서 동작한다. 검증 대상은 현재 선택된 스키마 안에서 `token_hash` UNIQUE 로 찾은 행이 유일한 권위이며, 그 행으로 콘텐츠·경로 범위를 함께 검증한다. (#112 로 `comp_oid` 컬럼은 제거)
- 공개 요청의 테넌트 식별·매핑 방식(예: 검증된 host 매핑)은 별도 설계·검증 대상이며 현재 구현 완료를 뜻하지 않는다. 식별이 불가능하거나 유효하지 않으면 거부하고 기본 Schema fallback이나 일반 Repository의 전 Schema 토큰 검색으로 우회하지 않는다.
- 응답에는 **토큰 해시를 포함하지 않는다.** 대상 식별자(`cnt_oid`, `cnt_locale`, `cnt_path`, `expire_time`)만 반환한다.
- 반대로 `issue`/`revoke`/`listActive`/`listExpired`는 관리자 작업이므로 tenant를 서버 소유 값으로 강제한다.
  - 관리자 GraphQL 계약: `cmsPreviewToken.issue(cntOid, cntLocale, cntPath, expireTime)` · `cmsPreviewToken.revoke(oid)` · `cmsPreviewToken.listActive` · `cmsPreviewToken.listExpired`. 회사와 사용자는 요청이 아니라 `CmRequestContext`·로그인 컨텍스트에서 주입한다. (`#105` 구현)

#### 5.10.8 주기 정리 전략

- **이번 이슈에서는 정리 작업을 수행하지 않는다.**
  - 만료된 토큰은 조회·검증 시 자동으로 무효가 되므로 보안상 문제가 없다.
  - `DISABLED`로 남는 행은 감사 이력(`CmsPreviewTokenEventListener`)을 보존한다. 물리 삭제를 하면 이력이 사라진다.
  - 정리 주기·보존 기간 정책이 아직 정해지지 않았다.
- 대신 **읽기 전용 조회 계약**을 제공한다: `listActive(compOid)`, `listExpired(compOid)`.
  - `listActive` 는 `item_status='ENABLED'` 이고 `expire_time > now` 인 행, `listExpired` 는 `expire_time <= now` 인 행이다. 만료가 시간 판정이므로 두 목록은 이 조건으로 갈린다. (`#105` 구현)
- #77에서 확정한 원칙을 그대로 적용한다: **워커는 트리거만 담당한다.**

## 6. 테넌트 경계

### 6.1 기준 규칙

> **2026-11-12 (#112) 개정**: CMS 테이블의 `comp_oid` 컬럼이 제거되었다. 아래 규칙 1·2·4 는 `comp_oid` 컬럼이 없고 **선택된 Schema 가 곧 회사 경계**라는 사실에 맞춰 읽는다.

1. ~~모든 CMS row의 `comp_oid`는 `now_corp_company.oid`를 가리킨다.~~ → (#112) CMS row 에는 회사 컬럼이 없다. 회사는 **선택된 tenant Schema**로 식별한다.
2. ~~`now_cms_cnt.comp_oid`는 종속 데이터의 소유 회사 정합성 기준값이다.~~ → (#112) 종속 데이터도 같은 Schema 안에서만 참조되므로 회사 정합성은 Schema 경계가 보장한다.
3. 모든 조회·저장·수정·삭제는 확정된 tenant Schema 안에서 수행한다. 격리는 Schema 전환이 담당하며, 격리 목적으로 `comp_oid` 행 필터를 자동 추가하지 않는다.
4. 서로 다른 tenant Schema에는 같은 `oid`가 존재할 수 있다. 회사 경계는 Schema 가 담당하며 CMS 코드는 이를 대신하지 않는다.
5. 교차 도메인 참조(`owner_user_oid`, `reviewer_oid`, `media_oid`)는 참조 대상 도메인의 유효성과 Schema 일치를 검증해야 한다. 이는 업무 정합성 검사이며 Schema 격리를 대체하지 않는다.
6. 테넌트 식별·Schema 선택/전환은 공통 인프라 책임이다. CMS Service·Repository·Controller는 격리용 Schema 전환을 직접 구현하지 않는다. 유효한 테넌트 컨텍스트 누락 시 임의의 기본 테넌트로 접근하지 않는다.
7. 현재 Schema가 선택된 상태의 `get(oid)` 등 OID 단독 조회는 정상이다. `compOid` 인자를 요구하는 과거 계약(#112 이전)은 현행 구현·시그니처와 대조해야 한다.

### 6.2 허용되지 않는 동작

- 테넌트 Schema가 선택되지 않은 상태에서 `oid`만으로 CMS row를 조회·변경하는 것. Schema 선택 후의 OID 단독 조회를 금지하는 의미는 아니다.
- 한 tenant의 `cnt_oid`, `rev_oid`, `taxon_oid`, `board_oid`, `webhook_oid`를 다른 tenant의 데이터와 연결하는 것
- 서버나 클라이언트가 임의로 회사·스키마를 지정하여 다른 tenant로 전환하는 것

tenant context가 인증/인가 흐름에서 확정되는 구체적 위치와 전달·검증 방식은 후속 통합 서버 이슈에서 확인한다. 운영 아키텍처 원칙은 Schema-per-Tenant이며 모든 실행 경로의 올바른 Schema 선택이 입증됐다는 뜻은 아니다. #94의 단일 Schema는 콘텐츠·리비전의 **테스트 범위**이며 실제 tenant 매핑·격리 검증은 별도 Issue 범위다.

## 7. 모듈과 레이어 책임

모듈명과 소스의 원본 목록은 [CMS 하위 프로젝트](../../docs/ref/now-cms.md)에서 확인한다. 아래 경계는 새 기능을 설계할 때도 적용한다.

| 경계 | 유지할 책임 |
|---|---|
| 공통 모델과 도메인 간 계약 | DTO와 공개 호출 계약에서 JPA·HTTP 구현을 노출하지 않는다. 다른 도메인은 공개 서비스를 사용한다. |
| 업무 서비스 | 트랜잭션, 상태 전이, 검증과 이벤트 발행을 담당한다. 저장소 계약을 통해 접근한다. |
| 저장소 | Spring Data 타입과 [엔티티 매핑](persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/entity/CmsContentEntity.java), 쿼리, DTO 변환을 JPA 구현 안에 둔다. |
| GraphQL | 컨트롤러가 요청을 받고 GraphQL 서비스가 업무 서비스에 위임한다. 컨트롤러에서 엔티티나 저장소를 직접 다루지 않는다. |
| WebMVC | 화면 계약을 업무 처리와 연결한다. 영속화 구현을 화면으로 전달하지 않는다. |

## 8. 외부 도메인 의존성

| 도메인 | CMS가 사용하는 개념 | 참조 방식 |
| --- | --- | --- |
| `now-corp` | 회사/tenant, 회사 OID | `CorpModelInterService` 또는 승인된 동등 계약 |
| `now-login` | 로그인 사용자, 사용자 OID, 사용자 정보 | `LoginUserInterService`, `LoginInfoInterService` |
| `now-am` | 역할·권한, CMS 리소스 접근 여부 | `AmModelInterService` |
| `now-flm` | 외부 파일·미디어 OID | `FlmFileInterService` |

- CMS는 다른 도메인의 JPA Entity 또는 Repository를 직접 참조하지 않는다.
- CMS는 다른 도메인의 DB table에 직접 query하지 않는다.
- CMS가 소유하지 않는 사용자·회사·권한·미디어의 상세 데이터는 해당 도메인의 공개 계약을 통해 조회한다.
- 외부 계약이 아직 CMS 용도로 구체화되지 않은 경우 필요한 최소 method를 `now-cms-api`가 아닌 **호출 대상 도메인의 inter**에 추가하는 원칙을 따른다.
- **미디어 검증은 CMS 소유 포트로만 수행한다.** CMS는 `now-flm`에 직접 의존하지 않고 `CmsMediaValidator` 포트에만 의존한다. 실제 `now-flm` 연동 구현은 실행 모듈의 어댑터가 제공한다. (§5.9.6)
  - `FlmFileInterService.getFile`은 회사 인자가 없는 계약이므로 어댑터가 `FlmFile.DTO.getCompOid()`로 소유 회사를 비교한다. 외부 도메인 Schema 선택과 별개인 참조 정합성 검사다.

## 9. API와 공개 계약

### 9.1 InterService

- InterService는 다른 도메인에 안정적으로 공개할 도메인 능력을 표현한다.
- 도메인 내부 CRUD 전체를 자동으로 외부에 노출하지 않는다.
- 공개 대상은 서비스 계층의 도메인 의도를 반영하는 operation으로 정의한다.
- InterService 구현은 `now-cms-application`에서 `now-cms-api`를 사용하고, persistence 구현을 직접 노출하지 않는다.
- #94의 콘텐츠 공개 능력은 **읽기 5종**이다: 콘텐츠 단건 조회, 서비스중 리비전 조회, 작업중 리비전 조회, 콘텐츠별 리비전 이력, 서비스중 리비전 본문이 담긴 콘텐츠 조회. 계약은 `CmsContentInterService`이며 모든 조회에 회사 OID를 함께 전달해 소유권 정합성을 확인한다.
- **InterService에는 쓰기 capability이 없다.** 최초/후속 리비전 저장은 콘텐츠 저장 계약(`CmsContentService.add` / `edit`)으로, live 리비전 전환은 발행 전환 전용 operation(`CmsContentService.publishRevision`)으로만 수행한다. 이 둘은 도메인 내부 계약이므로 외부에 공개하지 않는다.
- **#104의 미디어 참조 공개 능력은 읽기 3종이다**: 콘텐츠 범위, 리비전 범위, 미디어 범위 조회. 계약은 `CmsContentMediaRefInterService` 이며 모든 조회에 회사 OID 를 함께 전달해 소유권 정합성을 확인한다. 미디어 참조의 생성·변경·해제는 공개하지 않는다.

### 9.2 GraphQL

- GraphQL은 관리 UI와 그래프 클라이언트를 위한 공개 API다.
- `graphql-service`는 service 계약, `-default`은 구현, `-default-controller`는 Query/Mutation 진입점을 담당한다.
- Query와 Mutation을 분리한다. 변경 작업은 Mutation으로만 노출한다.
- schema, controller, DTO/Input 매핑은 하나의 계약을 이루어야 하며, 어느 한쪽만 수동으로 변경하지 않는다.
- GraphQL resolver/controller에서 JPA Entity나 Repository를 참조하지 않는다.
- controller는 신뢰된 tenant context와 로그인 사용자 정보를 확인하고 서버 결정 소유 회사·감사 값을 Input에 반영한다. Schema 선택/전환은 공통 인프라에 위임하며 클라이언트 `compOid`나 Input 값만으로 Schema를 선택하지 않는다.
- 각 필드의 원본은 [CMS 스키마](graphql/src/main/resources/graphqlall/cms)다. 단일 파일 통합이나 자동 복사 태스크를 두지 않는다.
- [관리자 서버의 CMS 필드](../../docs/ref/cms.md)와 [웹훅 전달 조건](../../docs/design/business.md)을 각각 확인한다.
- #94의 리비전 이력은 `cmsContent.revisions(cntOid)` 로 조회한다(버전 오름차순 목록). 직접 리비전 Mutation은 제공하지 않으며 제목·요약·본문 변경은 콘텐츠 저장 경로로 새 스냅샷을 만든다.
- **#99에서 리뷰 이력 조회를 `cmsContent.reviews(cntOid)` 로 추가했다.** 입력 시각 오름차순이다. 리비전 이력과 같은 위치(콘텐츠 루트 아래)에 두어 이력 축을 나란히 조회한다.
- **#99에서 리뷰 Mutation 을 `cmsContent` 루트에 추가했다**: `submitReview(request: CmsContentReviewRequest!)` · `approveReview(request: CmsContentReviewRequest!)` · `rejectReview(request: CmsContentReviewRequest!)`. 입력 타입은 `CmsContentReviewRequest` 하나이고 `cntOid` 와 `feedback` **만** 갖는다. 리뷰 처리자와 이전·결과 상태는 서버가 계산하므로 **스키마 수준에서 위조할 수 없다.**
- **리뷰 이력의 Mutation 루트는 없다.** `cmsContentReview` 는 조회 전용 루트다. GraphQL 타입은 필드가 1개 이상이어야 하므로 `add`/`edit`/`remove` 만 남기는 형태가 불가능했고, Mutation 타입과 루트를 함께 제거했다. 리비전과 같은 처리다.
- **#104의 미디어 참조 조작은 `cmsContentMediaRef` 루트에 둔다**: `connect(cntOid, revOid, fieldKey, mediaOid, sortOrder)` · `unlink(oid)` Mutation 과 `listByRevision(cntOid, revOid)` · `listByMedia(mediaOid)` Query. 생성된 범용 `add`/`edit`/`remove` 도 유지하되 모두 같은 업무 규칙을 지킨다. 화면(UI) 쿼리 문서 등록은 #107 범위다.
- **#105의 미리보기 토큰 조작은 `cmsPreviewToken` 루트에 둔다**: `issue(cntOid, cntLocale, cntPath, expireTime)` · `revoke(oid)` Mutation 과 `listActive` · `listExpired` Query. 원문 토큰은 `CmsPreviewTokenIssued` 타입으로만 반환하고 저장·조회 DTO 와 공개 REST 응답에는 해시·원문을 넣지 않는다. **공개 검증은 인증 없는 별도 REST 경로**(`POST /api/cms/preview/validate`)로 분리한다. (§5.10.7)
- 콘텐츠 저장 Mutation은 `cmsContent.add(input: CmsContentInput!)` 과 `cmsContent.edit(input: CmsContentInput!)` 이며, 입력 타입은 `CmsContentInput` 단일이다. 이 타입은 콘텐츠 메타와 리비전 본문·SEO 9개를 함께 담는다. 최초 저장은 콘텐츠 OID가 없어야 하고 수정은 있어야 한다.
- 후속 저장의 `draftRevOid`는 편집 시작 시 읽은 draft 식별자다. 현재 draft와 다르면 충돌로 거부하며 저장 직전 최신값을 다시 읽어 대체하지 않는다. 새 초안은 기존 live를 보존하고 상태를 DRAFT로 되돌린다. **최초 저장에 `draftRevOid` 가 있으면 거부한다**(새 콘텐츠에는 선행 draft 가 없다).
- `publishRevision`은 `REVIEW`에서 같은 콘텐츠의 유효 리비전을 live로 선택하는 신뢰 호출 계약이다. 일반 GraphQL로 노출하지 않으며 기존 draft는 보존한다. 예약 이벤트의 `publishNow` 업무와 동일한 명령으로 취급하지 않는다.
- 서버 소유 값 강제는 GraphQL 진입점에서 수행한다. 위조된 회사·사용자·감사 값은 `ACCESS_DENIED`, 위조된 상태·서비스중 포인터·`item_status`·버전 번호 계열은 `DATA_VALIDATE_ERROR`로 거부한다. 수정 경로에서는 소유자 값을 검사하지 않는다(서비스가 기존 소유자를 보존하므로 입력 값은 무시된다).

### 9.3 Persistence REST

> 저장소를 원격으로 분리할 때 적용할 계약이다. 기본 구성은 JPA를 사용한다.

- Persistence REST는 MSA 조합에서 persistence SPI를 대체하는 원격 adapter와 대응 controller다.
- `persistence-rest`와 `persistence-rest-controller`의 endpoint·request/response 계약은 쌍으로 변경한다.
- 이 adapter는 CMS 도메인 InterService를 대체하지 않는다. 도메인 간 계약과 persistence 전송 계약은 구분한다.
- REST 응답에서 JPA Entity나 내부 persistence 타입을 직접 노출하지 않는다.

### 9.4 WebMVC

- 화면 구현은 [프론트엔드 구조](../../docs/design/web.md)를 따른다.
- 화면은 GraphQL service/controller 계약으로 CMS 기능에 접근한다.
- 공통 template과 JavaScript는 `now-cm-webui`를 사용한다.
- CMS 화면은 Grid 9종·Tree 2종·콘텐츠와 대상 트리를 조합한 매핑 2종이다. CMS 전용 `CmsPage` 모듈이 도메인 명령·입력·이력 조회를 연결하며 공통 Grid/Tree와 `CmAccessChecker` 계약은 변경하지 않는다.
- 회사 미선택 시 pagejs 초기화를 중단한다. UI의 `compOid` 고정·숨김은 사용성 정책이며 서버의 신뢰된 테넌트 식별·Schema 선택·소유권 검증을 대체하지 않는다.

## 10. Persistence 전략

- DBML이 schema의 SSOT이며 기존 엔티티 기능 개발에서 기본 소스를 다시 생성하지 않는다.
- `now-cms-api`가 `CmRepository` 기반 SPI를 정의한다.
- `now-cms-persistence-jpa`가 Spring Data JPA adapter를 구현한다.
- 원격 저장소는 `9.3의 분리 설계에 해당한다. 기본 구성의 [저장소 구현](../../docs/ref/now-cms.md)은 JPA를 사용한다.
- `now-cms-application`는 adapter가 JPA인지 REST인지 알지 않는다.
- DBML의 nullable, default, unique/index, FK 관계를 JPA Entity와 실제 schema에 반영한다.
- `(cnt_oid, version_no)`, `(cnt_locale, cnt_path)`, `(cnt_oid, sched_key)` 등 DBML의 uniqueness는 동시성 안전한 저장을 위해 실제 DB 제약으로 유지한다.
- **조회 쿼리는 서비스 계층의 `SearchParam` 으로 표현한다.** (`persistence-jpa-guide.md` §4 Step 1)
  - CMS JPA 저장소에 남는 조회 메서드는 3종뿐이며, 각각 사유가 있다.
    | 메서드 | 유지 사유 |
    | --- | --- |
    | `findByOidForUpdate` (Content·Board·Taxon·Route·PubEvent) | 행 잠금. `SearchParam` 으로는 PESSIMISTIC_WRITE 를 지정할 수 없다 |
    | `findByCntOidAndCntLocaleForUpdate` (Route) | 콘텐츠·로케일에 해당하는 라우트를 OID 순서로 잠금 |
    | `findDueCandidates` (PubEvent) | 대기 이벤트 배치 조회. 조건에 **OR 묶음**(`scheduled_time <= now` 또는 `scheduled_time IS NULL`)이 있어 `SearchParam` 으로는 표현할 수 없다. **명시적 `@Query` JPQL** 로 구현한다 |
    | `findMaxVersionNoByCntOid` (Revision) | 최대값 집계. `SearchParam` 은 집계 연산을 제공하지 않는다 |
  - 그 밖에 리비전 이력·리뷰 이력·경로 점유·스케줄 키 조회 같은 조건부 조회는 모두 서비스 계층 `SearchParam` 으로 옮겼다. (§5.9.9 와 같은 원칙)

## 11. 보안과 권한 고려사항

### 11.1 행위별 최소 권한

| 행위 | 필요한 권한 범위 |
| --- | --- |
| 콘텐츠 조회 | 회사 범위 CMS 콘텐츠 조회 |
| 콘텐츠 작성/수정 | 회사 범위 CMS 콘텐츠 작성/수정 |
| 리뷰 제출 | 회사 범위 CMS 리뷰 제출 |
| 리뷰 승인/반려 | 회사 범위 CMS 리뷰 승인/반려 |
| 발행/발행 취소/수동 재시도 | 회사 범위 CMS 발행 |
| 라우트·분류·게시판 관리 | 회사 범위 해당 CMS 구성 관리 |
| 미리보기 토큰 발급 | 콘텐츠 열람 권한이 있는 사용자 |

### 11.2 원칙

- 권한은 서버에서 검증한다. UI 버튼 숨김은 보조 수단일 뿐 보안 경계가 아니다.
- 인증 사용자, tenant, resource, action을 함께 검사한다.
- `owner_user_oid`, `reviewer_oid`를 클라이언트 입력만으로 신뢰하지 않는다. (#112 로 `comp_oid` 는 컬럼이 아니다)
- `webhook_secret`은 외부 API 응답과 일반 관리 화면에 원문으로 노출하지 않는다.
- 미리보기 토큰 원문은 발급 응답에서만 반환하고 DB에는 SHA-256 hash만 저장한다.
- 토큰은 대상 콘텐츠·locale·경로 범위와 만료를 함께 검증한다.
- 미리보기 토큰의 경로 scope는 **정확 일치**다. prefix 비교를 사용하지 않는다. (§5.10.3)
- 미리보기 토큰의 만료·폐기·변조·범위 불일치는 **같은 오류로 거부**한다. 토큰 상태를 탐지할 단서를 주지 않는다. (§5.10.6)
- 미리보기 검증 응답에는 토큰 해시를 노출하지 않는다. (§5.10.7)
- webhook endpoint는 HTTPS만 허용하고 HMAC signature로 수신 무결성을 검증한다.
- webhook의 `webhook_secret`은 조회 응답에 **제외한다**. 마스킹이 아니라 아예 노출하지 않는다.
- webhook 서명 비교는 타이밍 안전한 비교를 사용한다. (§5.4.7)
- webhook 전달은 전용 포트를 통해 수행한다. CMS 서비스 계층이 HTTP 클라이언트를 직접 모르게 한다. (§5.4.8)
- 외부 요청 payload·응답 body·오류 메시지는 민감정보를 포함할 수 있으므로 크기 제한과 로그 마스킹 정책이 필요하다.

권한 resource/action의 정확한 문자열과 now-am 연동 방식은 후속 GraphQL·WebUI 이슈에서 확정한다.

## 12. 이벤트와 감사

- 도메인 변경 이벤트는 `now-cms-api`의 각 Aggregate `Event`를 사용한다.
- service-default는 상태 변경과 이벤트를 같은 논리 트랜잭션 경계에서 발행한다.
- event listener는 `AFTER_COMMIT`과 `REQUIRES_NEW`를 사용해 공통 이벤트 이력을 기록한다.
- 이벤트 payload에는 tenant, aggregate OID, 변경 전후 값이 포함될 수 있으므로 외부 구독자에게 민감한 값을 그대로 전달하지 않는다.
- Review와 Revision은 업무 이력 자체이므로 되돌림보다 append-only를 우선한다.

## 13. 테스트와 검증

### 13.1 공통 검증 명령

- 소스 수정 검증: `./gradlew :now-cms:<module>:compileJava`
- 서비스와 GraphQL 컨트롤러 컴파일 예시 — `./gradlew :now-cms-application:compileJava :now-cms-graphql:compileJava`
- 테스트는 생성 태스크를 실행하지 않는 범위만 선택한다.
- 생성기 검증에는 `:now-cm-gen:test`를 사용한다. 실제 파일 생성은 별도 작업으로 수행한다.

### 13.2 기능별 최소 검증

아래는 전체 도메인의 검증 요구사항이며 모두 구현·검증됐다는 결과표가 아니다. Schema 선택·격리 검증과 현재 Schema 내 소유권·참조 정합성·업무 유일성 검증을 구분한다. #94는 단일 Schema의 Content/Revision 검증만 수행했으며 Schema A/B 격리·연결 재사용·비동기 컨텍스트 전파는 별도 tenant Issue에서 확인한다.

#94가 실제로 수행한 검증 범위는 다음과 같다.

- Content/Revision: 단일 H2 Schema에서 최초 저장·순차 버전·draft/live 포인터 분리·동시 저장 경합(버전 `{1,2,3}` 직렬화)·부분 실패 롤백·버전 미소비·`(cnt_oid, version_no)` UNIQUE 위반·`version_no` NOT NULL 위반을 검증했다.
- 공개 계약: SDL↔컨트롤러 매핑 1:1 계약, 입력 위조 거부, InterService 위임·오류 전파를 검증했다. **GraphQL 실제 요청 실행과 관리자 서버 기동 E2E는 수행하지 않았다.**
- 발행 전환: 저장소 계층에서 `REVIEW` 상태를 직접 세팅해 전이·원자성·소유권을 검증했다. **`REVIEW`에 도달하는 리뷰 승인 경로가 구현되지 않아 발행 전환의 end-to-end 시나리오는 검증하지 못했다.**

#98이 추가로 수행한 검증 범위는 다음과 같다.

- 단일 DTO 저장 경로: `add` / `edit` 가 항상 새 리비전 1건과 `draft_rev_oid` 이동을 만드는지, 최초 저장에 콘텐츠 OID가 있으면 거부하는지, 수정에 OID가 없으면 거부하는지, 필수값 누락을 거부하는지를 검증했다.
- 읽기 경로: 단건 조회가 **작업중 리비전**으로 본문을 채우고, 목록 조회가 리비전을 조회하지 않는지, `getLiveContent` 가 **서비스중 리비전**으로 채우며 미게시 시 본문이 비는지, 소유권 검증 조회가 같은 규칙을 따르는지를 검증했다.
- DTO 경계: `CmsContent.DTO` / `Input` 의 리비전 대응 필드가 정확히 9개이고 `version_no` · `cnt_oid` 가 없음을 반사 API 로 고정했다.
- 공개 계약 교체: SDL↔컨트롤러 1:1 대응, `add` / `edit` 의 입력 위조 거부(상태·서비스중 포인터·`item_status`·감사값), 최초 저장 `draftRevOid` 존재 시 거부, 수정 `draftRevOid` 기대값 보존을 검증했다.
- **관리자 화면 저장 기능의 복구는 SDL·UI 쿼리 등록 계약을 확인했지만, 실제 브라우저 세션을 통한 E2E는 수행하지 않았다.**

#99가 추가로 수행한 검증 범위는 다음과 같다.

- 리뷰 규칙: 액션별 필요 이전 상태(허용·거부), 일반 전이 맵과 엄격한 맵의 분리(`REVIEW → ARCHIVED` 는 일반 맵에 있으나 리뷰로 불가), 자기 승인 금지(`SUBMIT` 은 본인 허용), `REJECT` 피드백 필수, 알 수 없는 액션 거부를 단위 테스트로 고정했다.
- 서비스 전이: `SUBMIT`·`APPROVE`·`REJECT` 의 정상 전이와 포인터 불변·`APPROVE` 의 서비스중 포인터 이동을 검증했다. `from_status`/`to_status`/`reviewer_oid` 가 **서버 계산값**인지, 이력 행의 내용, 이력 조회 소유권 검증도 함께 확인했다.
- 원자성: 실제 H2 인메모리 DB와 실제 JPA 어댑터로 **이력 insert 실패 시 상태 전환이 롤백**됨을 재조회로 검증했다.
- 동시성: 두 스레드를 동시에 출발시켜 **이력이 하나만 남음**을 검증했다. H2 인메모리의 잠금 동작이 운영 DB 와 동일하다고 단정하지 않으며, 성공 건수와 남은 이력 수가 같다는 관대한 단언이다.
- insert-only: `DefaultCmsContentReviewService.add`/`edit`/`remove` 가 `UNSUPPORTED_OPERATION` 으로 거부됨을 검증했다.

2026-11-09 트리 계약 개편(게시판 이동·상태전환 단일 진입점)에서 추가로 수행한 검증 범위는 다음과 같다.

- 트리 계약 실동작: `DefaultCmsBoardService.changeParentOrder` 가 `UNSUPPORTED_OPERATION` 이 아니라 **실제 이동**을 수행하고, `preOid` 를 무시한 채 경로·깊이를 재계산하며 자손 경로까지 갱신함을 검증했다. `changeUseYn` 이 `"Y"`/`"N"` 을 구분해 활성화·비활성화하고, 비활성화 시 **자손까지 함께** 비활성화되며, 잘못된 값은 `DATA_VALIDATE_ERROR` 로 거부함을 검증했다.
- 위임 일관성: `move` 가 `changeParentOrder` 와 동일한 경로·깊이 결과를 만들음을, `disable`·`enable` 이 `changeUseYn` 과 동일한 상태 전이를 만들음을 검증했다.
- GraphQL 계층: `DefaultCmsBoardGqlService` 가 `changeParentOrder`·`changeUseYn` 을 **업무 서비스의 동일명 메소드**로 위임하고, 잘못된 상태 값의 거부 예외를 그대로 전달함을 검증했다.
- **관리자 서버 `CmsGraphqlSchemaTest` 1건 실패는 변경 전 baseline 과 동일**하다(`issue` operation 부재, #106 범위 밖). 신규 실패 없음.
- **실제 브라우저 세션을 통한 GraphQL 요청 E2E는 수행하지 않았다.** SDL↔컨트롤러 매핑과 서비스 위임까지만 검증했다.
- 공개 계약: SDL↔컨트롤러 1:1 대응, 리뷰 요청 입력 타입이 `cntOid`·`feedback` 만 갖는 것(리플렉션 검증), 리뷰 직접 쓰기 SDL 타입·루트·컨트롤러가 제거됨을 검증했다. 관리자 서버 계약 테스트 11건, 스키마 테스트에서 `submitReview`·`approveReview`·`rejectReview` 요구가 해소됨을 확인했다.
- DBML 대응: `now_cms_content_review` 의 DBML 과 JPA 스키마 대응을 기준 테스트로 고정하고, `dbml-sync` 로 DBML↔GenTest 선언 일치를 확인했다. **DDL 은 만들지 않았다.**
- **관리자 화면의 리비전·리뷰 이력 대화상자가 실제 SDL 모양으로 동작하는지 브라우저 E2E는 수행하지 않았다.** 쿼리 등록과 응답 형태 대조까지만 확인했다.

#103이 추가로 수행한 검증 범위는 다음과 같다.

- **분류 트리 저장 계약**: 실제 H2·JPA 어댑터로 루트/자식 경로·깊이·형제순서 계산, 자기 참조·자손 지정 순환 거부(DB 무변경), 이동 후 자손 경로·깊이 재계산, 동일 부모 이동 멱등, 깊이 16 초과 이동 전체 롤백을 검증했다.
- **유일성**: `taxon_type` + `taxon_slug` 조합 중복 `ALREADY_REGISTERED_VALUE`, `taxon_type` 별 같은 slug 허용, null 슬러그 검사 스킵, 자기 수정 시 자기 slug 허용, 속성 길이 초과 거부를 검증했다.
- **트리 조회**: `listByParent` 직계성, `listTree` DFS 전위 순서, 형제 `sort_order`→`oid` 결정성을 검증했다.
- **DBML 정합**: H2 DDL 에서 `now_cms_taxon.node_depth` 가 `integer`, `full_path` 가 `varchar(500)` 이고 인덱스 4종이 실제 생성됨을 확인했다.
- **매핑 규칙**: 실제 리비전 귀속(부재 `DATA_NOT_FOUND`, 타 콘텐츠 리비전 `ACCESS_DENIED`), 활성 중복 거부, **해제 후 재연결이 같은 OID 를 재사용**하고 `ENABLED` 로 복구됨을 검증했다, 정렬 결정성, 음수·미지정 정렬 거부를 검증했다.
- **재작성 비발생**: 분류·매핑 변경 후 `live_rev_oid`·`cnt_status` 불변, 콘텐츠의 리비전 수 불변을 재조회로 검증했다.
- **공개 계약**: 분류·매핑 컨트롤러의 위임 인자 전달, `@SchemaMapping` 필드·`@Argument` 이름과 SDL 일치, **실제 SDL 파일을 파싱해 UI 쿼리 6종이 유효한 GraphQL 문서이며 `list:`/`item:` 응답 별칭을 준수**함을 검증했다.
- **관리자 서버 `CmsGraphqlSchemaTest` 1건 실패는 변경 전 baseline 과 동일**하다(`issue` operation 부재, #106 범위 밖). 신규 실패 없음.
- **브라우저 세션 GraphQL E2E와 `dist/` 번들 재생성은 수행하지 않았다.** 번들 반영은 별도 승인 작업이다.

#105가 추가로 수행한 검증 범위는 다음과 같다.

- **해시 저장·원문 미저장**: 실제 H2 + 실제 JPA 어댑터로 발급한 뒤 저장 행의 `token_hash` 가 SHA-256 원문과 일치하고, 저장 컬럼 어디에도 원문 문자열이 남지 않음을 조회로 확인했다.
- **만료·폐기·변조의 오류 통합**: 만료(과거 `expire_time`)·폐기(`DISABLED`)·변조(원문 1자 변경) 3가지가 **모두 같은 `ACCESS_DENIED`** 로 거부되는 것을 오류 코드로 확인했다.
- **경로 scope 정확 일치·prefix 우회 차단**: `/news/private` 토큰으로 `/news/private/deeper`·`/news`·타 로케일 요청이 모두 거부되고, 동일 로케일·경로만 통과함을 확인했다.
- **발급 시 경로 검증**: 경로 미존재는 `DATA_VALIDATE_ERROR`, 다른 콘텐츠의 경로는 `ACCESS_DENIED` 로 구분했다.
- **동시 검증**: 4스레드가 같은 토큰을 동시에 검증해 모두 동일한 결과를 얻음을 확인했다.
- **동시 발급의 DB 방어**: 동일 `token_hash` 행 추가 시 DB UNIQUE 로 차단됨을 확인했고, 서비스는 이 제약 위반 시 새 난수로 1회 재시도한다.
- **DBML 인덱스 대응**: `information_schema` 로 `uq_now_cms_preview_token_hash`(UNIQUE)와 인덱스 3종이 실제 H2 DDL 에 생성됨을 확인했다.
- **공개 계약**: SDL↔컨트롤러 매핑 1:1, 컨텍스트 부재 시 명시적 오류, 공개 REST 의 요청·응답 형태와 해시 미노출을 검증했다. UI 쿼리 문서도 실제 SDL 에 대해 유효함을 확인했다.
- **미실행**: GraphQL 실제 요청 실행 E2E · 브라우저 세션 E2E · 다중 스키마 격리 검증 · 실제 운영 DB 검증. 통합 검증은 단일 스키마 인메모리 H2 다.

| 영역 | 최소 검증 |
| --- | --- |
| Content/Revision | 최초 생성, 순차 revision, draft/live pointer, 동시 version 할당 |
| Workflow/Review | 허용 전이, 거부 전이, immutable review, 동시 승인/반려 |
| Publish Event | 예약→실행→성공/실패, 취소, 재큐잉, 워커 중복 실행 방지 |
| Route | 현재 스키마 내 로케일·경로 조합의 유일성, 기본 라우트, 경로 정규화 |
| Preview Token | hash 저장, 원문 미저장, 만료/폐기/변조 거부, 경로 scope 정확 일치·prefix 우회 차단, 발급 시 경로 검증, 오류 통합 |
| Board | 자기참조·자손 순환 방지, tree path/depth, 이동 후 자손 갱신, 기본/대표 단일성, 중복 연결, 해제/재연결 |
| Taxon | 저장형 path/depth/sort_order, 자기참조·자손 순환 방지, 이동 후 자손 갱신, slug 조합 유일성, 리비전 단위 매핑 귀속·중복·멱등 재연결, 재작성 비발생, 별도 Schema 격리 검증, DB 사이클 방어 |
| Media Reference | revision 종속, 외부 media 소유 회사 검증, sort order, rev/cnt 변경 거부, 중복 방지, 비활성화·재연결, og_image 스냅샷 일치 |
| Webhook | HTTPS 강제, secret 미노출, HMAC 서명·검증, timeout·retry 정책 반영, 상태 전이 맵, row lock 중복 선점 방지, 멱등 사전 검사, 부분 실패 격리, stale `DELIVERING` 회수 |
| 모든 영역 | 소유 회사·참조 정합성, 권한 없는 행위 거부, 실패 시 부분 상태 미생성. Schema 간 격리는 별도 통합 검증이며 #94 단일 Schema 결과에 포함하지 않음 |

### 13.3 검증 책임

- DBML ↔ Entity/field/constraint 대응: `now-cms-persistence-jpa` 담당
- 상태 전이와 트랜잭션: `now-cms-application` 담당
- GraphQL 계약과 인증 사용자 주입: GraphQL controller 담당
- tenant/사용자/권한 계약: 각 호출 도메인의 inter와 통합 서버 담당
- 화면 행위와 접근성은 [관리자 화면](../../docs/design/web.md)에서 검증한다.
- 기본 실행 조합은 [관리자 서버 구성](../../docs/design/architecture.md)을 따른다.

## 14. 변경 이력과 계약 공백

아래 이슈 번호와 배포 조합은 기록 당시의 범위다. 현재 사용 가능한 모듈과 GraphQL 연결은 [CMS 모듈 안내](../../docs/ref/now-cms.md)에서 확인한다.

1. #94에서 콘텐츠 한정 InterService 계약과 업무 위임을 추가했다. #98에서 `getLiveContent` 를 추가해 계약은 **읽기 5종**이며 쓰기 capability은 없다. 다른 CMS 능력의 외부 계약 및 실제 소비 서버의 운영 조립은 별도 확인 대상이다.
2. #83에서 개발용 H2 시드의 CMS 메뉴 13종에 `CMS:MANAGE:ANY` 화면 접근 권한을 연결했다. 버튼/API별 권한은 도입하지 않았으며 운영 DB 반영과 HTTP 필터를 포함한 허용/거부 E2E는 별도 확인이 필요하다.
3. #83에서 GraphQL 실행 위치를 관리자 서버로 확정하고 `now-cms-webmvc-server`의 GraphQL 의존성·설정·사본을 제거했다.
4. #83에서 CMS 화면 13종을 `now-cm-webui`에 구성했다. 로그인된 관리자 세션을 이용한 전체 업무 흐름 E2E는 검증 대기 상태다.
5. #94의 Content/Revision 제약과 업무 규칙은 신규 H2 단일 Schema에서 검증한다. 나머지 CMS 테이블·서버 초기 데이터·운영 DB가 DBML과 동일하다는 의미는 아니다.
6. 신뢰된 tenant identifier와 회사 소유권 식별자(`comp_oid`)의 매핑·컨텍스트 전달·공통 인프라의 Schema 선택을 실행 경로별로 확인해야 한다. CMS 계층의 소유권 검사만으로 실제 Schema 격리를 입증하지 않는다.
7. webhook secret 암호화, payload/response 로그 마스킹 및 크기 제한 정책이 필요하다.
8. 분류 slug와 게시판 slug의 tenant별 유일성 계약은 DBML의 인덱스 종류와 함께 재검토해야 한다. → **#103에서 부분 결정(§5.8.4):** 분류 slug 는 `taxon_type` + `taxon_slug` 조합 기준이며 DB UNIQUE 는 추가하지 않았다. 서비스 사전 검사만 방어선이고 동시 중복 가능성은 잔여 위험이다. `comp_oid` 는 단일 tenant 처리로 스코핑에 쓰지 않는다.
9. ~~**#94에서 관리자 CMS 콘텐츠 화면의 저장 기능이 동작하지 않는다.**~~ → **#98에서 해소했다.** 공통 그리드 쓰기 쿼리 이름 규칙(`'add' + entityName`)에 맞춰 `addCmsContent` / `editCmsContent` 를 표준 등록했다. `add` / `edit` 가 항상 새 리비전을 만들기 때문에 리비전 없는 저장이 필요 없어졌다. **단, 실제 브라우저 세션을 통한 화면 E2E는 아직 수행하지 않았다.**
10. **`now_cm_cnt`·`now_cms_cnt_rev`·`now_cms_content_review`의 `item_status`가 DBML `not null`과 다르다.** 공통 기반 `AbstractEntity` 매핑에 `nullable=false`가 없어 생성 스키마에서는 NULL을 허용한다. `9d1961808`로 `@NotNull` 런타임 검증이 추가되었으나 **DDL의 nullable는 바뀌지 않았다.** 정정에 `now-cm` 공통 모듈 수정이 필요해 범위 밖에서 남았다.
11. ~~**`hrGroup` Mutation 필드가 조립 스키마에 없어 CMS 화면 4개(Board·Taxon)가 스키마 검증을 통과하지 못한다.**~~ → **해소했다.** `9d1961808`로 CMS 트리 쿼리의 잘못된 루트 참조(`hrGroup`)를 `cmsBoard`·`cmsTaxon` 으로 고쳤고, 생성 템플릿의 하드코딩도 변수화했다. `webuiQueries_shouldValidateAgainstCmsSchema` 는 #99 시점에서 통과한다.
12. **`CmsContentEventListener`·`CmsContentRevisionEventListener`·`CmsContentReviewEventListener`가 Spring 빈으로 등록되어 있지 않다.** 이벤트 이력이 기록되지 않는다. 등록은 런타임 이력을 바꾸므로 별도 승인 대상이다.
13. **`get(oid)` 단건 조회 경로에는 회사 소유권 검사가 없다.** 공통 `AbstractBaseQueryGqlController.get` → `service.get(oid)` 경로이며 CMS만의 소유권 검증을 넣지 않았다. 공통 13개 aggregate 가 공유하는 경로라 CMS만 다르게 하면 정합성이 깨진다. Schema-per-Tenant 격리가 실제로 막아 주는지는 운영 검증이 필요하다.
14. **단건 조회가 본문을 채우지만 목록 조회는 채우지 않는 비대칭 계약이다.** 같은 DTO 타입이 조회 경로에 따라 다른 필드 집합을 갖는다. 목록 화면의 UX 결정과 함께 검토 대상이다.
15. **리뷰 승인/반려에 역할 기반 권한이 없다.** #99는 로그인 사용자 식별·소유권 검증·자기 승인 금지까지만 구현했다. `GqlSchemaMappingAspect` 가 만드는 `GQL:CmsContentMutation.approveReview` 등 권한 경로에 대응하는 now-am 리소스가 아직 없어 검사가 통과된다. 2번 항목과 동일 성격의 후속 보안 이슈다.
16. **CMS 화면의 리뷰 이력 탭이 콘텐츠별로 필터되지 않는다.** 탭은 범용 `listCmsContentReview`(`list(searchParam)`)를 호출하는데 `cntOid` 변수를 담지 않는다. 탭 자체를 다루는 화면 정리(#107)와 함께 처리한다.
17. **`now_cms_content_review` 의 `update_user`·`update_time` 운영 반영이 확인되지 않았다.** DBML v1.5 에 두 컬럼을 명시했고 JPA 스키마에는 이미 존재하지만, 운영 DB 가 DBML 기준 DDL 로 관리되는 환경이면 반영 절차가 별도로 필요하다.
18. **`#99`의 GraphQL 실행 E2E 를 수행하지 않았다.** SDL 파싱·컨트롤러 매핑·스키마 검증·쿼리 문서 검증까지만 확인했다. 실제 요청 실행과 관리자 화면 브라우저 E2E는 #107·#108 범위다.
19. **`#103`의 분류·분류 매핑 GraphQL 실행 E2E 를 수행하지 않았다.** SDL 파싱·컨트롤러 매핑·UI 쿼리 문서 검증까지만 확인했다. 실제 요청 실행과 관리자 화면 브라우저 E2E는 #107·#108 범위다.
20. **`#103`에서 분류 slug 와 콘텐츠-분류 매핑의 DB UNIQUE 를 추가하지 않았다.** 두 건 모두 서비스 사전 검사만 방어선이므로 동시 요청이 중복을 만들 수 있다. DB UNIQUE 추가는 `HIGH` 위험 별도 승인 대상이다.
21. **`now-cm-webui` 의 `dist/` 번들을 재생성하지 않았다.** `#103`의 UI 쿼리 등록은 소스 JS 에만 반영되어 있고 번들 반영은 별도 승인 작업으로 분리했다.
22. **`now-admin-mvc-server` 조합에 미디어 검증 어댑터가 없다.** `#104`의 `FlmMediaValidator` 는 `now-cms-webmvc-server` 에 조립되며 이 서버는 flm 전체 스택을 포함해 검증 포트가 항상 존재한다. 반면 관리자 서버는 `now-cms-webmvc-server` 를 포함하지 않으므로 **운영 조합에서 외부 미디어 소유권 검증이 적용되지 않는다.** 조립 지점 결정은 별도 항목이다(#108 운영 조립 검증 범위에 포함될 수 있다).
23. **`now-cms-webmvc-server` 컨텍스트가 아직 부팅되지 않는다.** `now-cm-webmvc` 의 암호화 모듈이 요구하는 `CryptoService` 빈이 이 서버에 조립되어 있지 않다(`CryptoService` 구현은 `now-cm-crypto-bc` 에 있지만 빈 등록은 서버마다 따로 한다). `#104` 의 flm 스택 조립으로 `FlmFileService` 빈 부재는 해소되었으나 암호화 쪽은 `now-cm` 공통 모듈 문제로 남아 있다.
24. **`#104`의 GraphQL 실행 E2E 를 수행하지 않았다.** SDL 파싱·컨트롤러 매핑·스키마 검증까지만 확인했다. 실제 요청 실행과 관리자 화면 브라우저 E2E는 #107·#108 범위다.
25. **`#104`의 미디어 참조 DB UNIQUE 를 추가하지 않았다.** 중복 판정 조합은 `(cnt_oid, rev_oid, field_key, media_oid)` 이고 서비스 사전 검사만 방어선이므로 동시 요청이 중복을 만들 수 있다. DB UNIQUE 추가는 `HIGH` 위험 별도 승인 대상이다.
26. **`#105`의 관리자 GraphQL `CmsPreviewToken` 타입은 `tokenHash` 를 그대로 노출한다.** 해시 노출 금지 규칙(§5.10.7)은 **공개 검증 응답**에 대한 것이고, 관리자 조회 타입은 기존 관리 그리드 계약(`cms.previewtoken.ui.info.js`)을 유지하기 위해 그대로 두었다. 원문은 `CmsPreviewTokenIssued` 타입으로만 노출한다. 해시를 관리 화면에서도 감추려면 `now-cm-webui` 공통 모듈 변경이 필요해 별도 승인 대상이다.
27. **`#105`의 `CmsPreviewTokenEventListener` 는 Spring 빈으로 등록되어 있지 않아 이벤트 이력이 기록되지 않는다.** §14-12번과 동일한 성격이며, 등록은 런타임 이력을 바꾸므로 별도 승인 대상이다.
28. **`#105`의 공개 REST 오류 응답은 HTTP 500 + `CmmDTO.Response` 다.** 공통 예외 처리 규약(`GlobalErrorRestExceptionHandler`)을 따른 결과이며, `ACCESS_DENIED` 를 HTTP 403 으로 구분하는语义적 상태 코드는 운영(#108) 범위로 남긴다.
29. **`now-cm-webui` 의 `cms.contentpreview.gql.query.js` 는 구형 모델(`previewToken`·`useYn`) 잔재다.** 사용처가 없고 현행 DBML(`item_status`·`token_hash`)과 어긋난다. 이번 이슈 범위 밖이라 정리하지 않았다.
30. **`#105`의 통합 검증은 단일 스키마 인메모리 H2 다.** 다중 Schema 격리·운영 DB 잠금 동작과 동일함을 보장하지 않는다. 공개 검증 경로의 테넌트 식별(예: host 매핑)도 별도 설계 대상이다.

이 항목은 후속 이슈의 완료 조건 또는 별도 이슈로 추적한다.

## 15. 아직 결정되지 않은 설계 질문

1. 콘텐츠 유형(`PAGE`, `POST`, `DOC`, 기타)의 authoritative registry와 추가 절차를 무엇으로 둘 것인가?
2. `PUBLISHED → DRAFT` 전환 시 기존 live revision을 유지할지, 즉시 비공개할 것인가? → **#94에서 확정:** 새 초안 저장은 기존 live를 보존한다. 실제 공개 라우팅·제공 정책은 별도 계약이다.
2-1. `REVIEW → DRAFT`(리뷰 반려)와 `ARCHIVED → DRAFT`(복구/재작성)에서 **일반 저장 경로가 해당 전이를 수행해도 되는가?** → **#94에서 확정(§5.2.1): 하지 않는다.** 두 전이는 각각 리뷰 이력과 복구 전용 operation의 몫이다. 일반 저장이 수행하면 리뷰 이력 없이 리뷰가 취소되고 보관 상태가 조용히 해제된다. `REVIEW`·`ARCHIVED` 콘텐츠 저장은 `INVALID_STATUS`로 거부한다.
2-2. **콘텐츠 DTO 를 "메타 + 리비전" 단일 타입으로 넓힐 것인가?** → **#98에서 확정(§5.2.1): 넓히되 충돌하지 않는 필드만 넣는다.** `now_cms_cnt_rev` 의 본문·SEO 9개 필드만 `CmsContent.DTO` / `Input` 에 넣고, 양쪽 테이블에 모두 존재하는 `cnt_title` / `cnt_summary` 는 메타 값으로 유지한다. 서버 파생값(`version_no`)과 자기참조(`cnt_oid`)는 넣지 않는다. 저장 단위는 DBML상 항상 "메타 1건 + 리비전 1건"이므로 결합 래퍼 타입(`DraftInput` / `DraftDTO`)은 불필요하다.
2-3. **단건 조회와 목록 조회가 같은 DTO 를 쓰면서 본문 채움 여부가 달라지는 계약을 유지할 것인가?** → **#98에서 임시 확정(§5.2.1): 유지한다.** 단건은 draft 리비전으로 채우고 목록은 채우지 않는다(N+1 방지). 목록 화면의 본문 표시 요구가 생기면 조회 전용 DTO 분리나 조인 쿼리로 별도 결정한다.
3. 예약 발행과 웹훅 전달의 트랜잭션 경계 및 outbox 필요성은 무엇인가? → **일부 해결(§5.3.3)**: 예약 발행은 발행 이벤트 상태 전이와 `live_rev_oid`/`cnt_status` 갱신을 **같은 트랜잭션 경계**에 두기로 확정했다. 웹훅 전달의 outbox 필요성은 별도 이슈 범위로 남는다.
4. ~~다국어 기본 route가 locale별로 하나여야 하는지, 콘텐츠 전체에서 하나여야 하는지 어떻게 해석할 것인가?~~ → **해결됨(§5.6.3)**: locale별 1건으로 해석한다.
5. 분류와 게시판의 slug 변경이 기존 URL 참조에 미치는 정책은 무엇인가?
6. media 참조는 실제 now-flm 파일 삭제와 연동하여 정리할 것인가? → **일부 해결(§5.9.8)**: 이번 이슈에서는 정리 작업을 수행하지 않고 **읽기 전용 조회 계약**(`listByMedia`)만 제공한다. 실제 정리는 `now-flm` 소유의 미디어 삭제 정책과 함께 결정해야 한다. CMS가 주기적으로 삭제를 실행하면 CMS가 `now-flm`의 소유권을 침범한다.
7. CMS InterService를 capability별로 나눌 것인가, aggregate별로 묶을 것인가?
8. tenant와 사용자 정보가 GraphQL/REST/InterService 경계를 통과할 때 canonical 전달 형식은 무엇인가?
9. 워커가 `RUNNING` 상태에서 프로세스 크래시로 중단되었을 때, stale `RUNNING` 이벤트를 자동 회수할 것인가? (§5.3.2에서 수동 재큐잉으로만 복구하도록 임시 결정)
10. 게시판의 부모가 비활성화되거나 삭제되어 고아(orphan) 게시판이 되었을 때, 자식 게시판을 루트로 승격할 것인가, 아니면 고아 상태를 유지할 것인가? (§5.7.3에서 승격하지 않기로 임시 결정)
11. `now_cms_board`의 `board_slug` UNIQUE가 `(board_type, board_slug)`이므로, 같은 slug를 다른 타입으로 사용할 수 있다. URL 관점에서 slug의 유일성 계약은 타입을 무시해야 하는가?
12. `now_cms_taxon`에는 slug UNIQUE 제약이 없고 비유일 인덱스만 있다. 서비스 사전 검사만으로는 동시 요청이 중복을 만들 수 있다. DB UNIQUE를 추가할 것인가, 아니면 `(taxon_type, taxon_slug)` 대신 slug 없이 분류를 식별할 것인가?
13. `now_cms_taxon`에도 `board_slug`와 같은 타입별 유일성 계약 문제가 있다. `taxon_slug`도 URL 식별자로 쓰이는가, 아니면 `taxon_code`가 유일키인가?
14. 분류의 부모가 비활성화되거나 삭제되어 고아(orphan) 분류가 되었을 때, 자식 분류를 루트로 승격할 것인가, 아니면 고아 상태를 유지할 것인가? (§5.8.3에서 승격하지 않기로 임시 결정)
15. ~~분류 트리에 경로·깊이 컬럼(`full_path`/`node_depth`)을 추가해 게시판(§5.7)처럼 자료구조적 경로를 저장할 것인가, 아니면 현재처럼 조회 시 계산할 것인가?~~ → **#103에서 해결됨(§5.8.1·§5.8.2):** **저장형으로 확정했다.** DBML v1.5 에 `full_path` · `node_depth` · `sort_order` 가 이미 존재하고 엔티티가 상속 매핑한다. 경로·깊이·정렬 계산은 공통 트리 서비스가 담당하며 게시판(§5.7)과 동일한 구조다. 최대 깊이 16, 경로 길이 500.
16. `now_cms_cnt_media_ref`에도 UNIQUE 제약이 없다. 중복 판정 조합은 `(cnt_oid, rev_oid, field_key, media_oid)`인데, 서비스 사전 검사만으로는 동시 요청이 중복을 만들 수 있다. DB UNIQUE를 추가할 것인가? → **#104에서 결정(§5.9.4·§14-25번): 추가하지 않는다.** DBML 변경은 `HIGH` 위험 별도 승인 대상이며 잔여 위험으로 기록한다.
17. `field_key`의 형식 규칙을 어떻게 둘 것인가? 현재는 자유 형식을 허용하지만 `body_format`이 `HTML / MARKDOWN / JSON` 3종이라 포맷별 해석기가 필요할 수 있다. 포맷별 필드 키 규칙을 정의할 것인가? → **#104에서 결정(§5.9.7): 포맷별 규칙을 두지 않는다.** `og_image` 만 리비전 스냅샷 일치 규칙을 갖는다.
18. 본문 문자열에 참조 미디어가 실제 등장하는지 검증할 것인가? → **#104에서 결정(§5.9.7): 검증하지 않는다.** 포맷별 본문 해석기가 필요하고 파싱 실패가 저장을 막으면 안 된다.
19. `now_flm_attach`의 `biz_type`에 CMS용 값(예: `CMS.CONTENT`)을 추가해 파일 첨부 매핑을 함께 관리할 것인가, 아니면 `now_cms_cnt_media_ref`만으로 충분한가? → **#104에서 결정(§5.9): `now_cms_cnt_media_ref` 만으로 충분하다고 보아 flm 스키마는 변경하지 않았다.** 후속 결정은 필요 시 별도 이슈로 한다.
20. `database/dbml/cms.dbml`의 `now_cms_cnt_media_ref` Note가 `[현행화 미대상] entity 미존재`라고 되어 있으나 entity는 이미 존재한다. 이 주석을 정정할 것인가? → **#104에서 정정했다.** 헤더·절 주석·Note 를 현행화했고 컬럼·인덱스·FK 정의는 바꾸지 않았다. DBML 인덱스 3종은 JPA `@Index` 로도 선언해 개발 환경 스키마와 대응시켰다.
21. 미리보기 토큰 해시에 **HMAC(서버 시크릿 기반)**을 적용할 것인가? 현재는 단순 SHA-256을 쓴다. HMAC을 쓰면 토큰 해시에 대한 사전 공격(offline dictionary)이 막히지만 서버 시크릿 관리·회전 정책이 추가로 필요하다. (§5.10.2) → **#105에서 현행 유지**: 단순 SHA-256 + DB UNIQUE 조회를 그대로 쓴다. 해시 유틸(`CmsPreviewTokenHash`)이 한곳에 있어 이후 교체 비용은 낮다.
22. 토큰 해시 비교를 **타이밍 안전(timing-safe)**하게 바꿀 것인가? 현재는 DB UNIQUE 인덱스 기반 조회로 일치 여부를 판단한다. (§5.10.6) → **#105에서 현행 유지**: 조회 기반 비교는 상수 시간 비교가 아니지만, 비교 대상이 고확률 난수 해시이므로 사전 계산 공격에 필요한 표가 만들어지지 않는다. 전용 비교 경로가 필요해지면 별도 결정한다.
23. 만료된 토큰을 **같은 원문으로 재발급할 수 없어야 하는가?** `token_hash` UNIQUE 때문에 현재는 재발급이 불가능하고 새 난수 토큰을 발급해야 한다. (§5.10.5) → **#105에서 확정**: 동일 원문 재발급은 허용하지 않는다. 해시 충돌(실질적으로 256비트 난수 충돌)이 나면 새 난수로 1회 재시도한다.
24. 만료·폐기된 토큰의 **주기 정리 작업**을 언제 얼마나 자주 수행하고, 정리 후 이력을 어디에 남길 것인가? 현재는 정리 작업을 수행하지 않고 `listExpired` 조회 계약만 제공한다. (§5.10.8) → **#105에서 현행 유지**: 정리 작업은 아직 하지 않는다. 보존 기간 정책이 정해지면 후속 이슈에서 다룬다.
25. 미리보기 토큰의 **발급 권한**을 now-am의 어떤 resource/action 문자열로 표현할 것인가? 현재는 서버 소유 tenant 주입 + tenant 경계 검증만 수행한다. (§11.1과 동일 성격의 후속 보안 이슈) → **#105에서 현행 유지**: 서버 결정 tenant 와 소유권 검증까지만 수행하고, now-am 리소스 문자열은 도입하지 않았다. 후속 보안 이슈에서 확정한다.
26. `now_cms_webhook_event`에 UNIQUE 제약이 없다. 중복 판정 조합은 `(webhook_oid, event_type, payload)`인데 서비스 사전 검사만으로는 동시 요청이 중복을 만들 수 있다. DB UNIQUE를 추가할 것인가? (§5.4.2)
27. CMS 도메인 이벤트를 구독 webhook에 **자동 브로드캐스트**할 것인가? 현재는 `enqueue`를 명시 호출한다. 자동화하면 outbox 패턴이 필요하고 트랜잭션 경계 문제가 생긴다. (§5.4.9)
28. `webhook_secret`을 **암호화 저장**할 것인가? 현재는 평문 저장한다. 키 관리·회전 정책이 정해지면 암호화가 필요하다. (§5.4.6)
29. webhook URL의 **SSRF**를 어떻게 방어할 것인가? 현재는 HTTPS만 요구하고 사설 주소도 허용한다. 내부망 전용 endpoint를 위해 허용하지만, 허용 목록 정책이 필요할 수 있다. (§5.4.6)
30. `webhook_url`의 **화이트리스트**를 둘 것인가? (§29와 동일 성격)
31. 전달 payload의 **크기 한도**와 `response_body` 보관 한도를 어떻게 정할 것인가? 현재는 응답 본문만 8KB로 제한한다. (§5.4.7)
32. `event_types`에 **사용자 정의 이벤트 타입**을 허용할 것인가? 현재는 `CmsConst.WebhookEventType`의 8종만 허용한다. (§5.4.6)
33. 리뷰 승인/반려에 어떤 now-am resource/action 문자열을 쓸 것인가? `GqlSchemaMappingAspect` 가 `GQL:CmsContentMutation.approveReview` 같은 경로를 만들지만 리소스 등록이 없어 검사가 통과된다. (§11.1, §14-15번)
34. CMS 화면의 리뷰 이력 탭은 **콘텐츠별 필터**와 **범용 목록** 중 어느 형태인가? 현재는 범용 `list(searchParam)` 를 사용해 콘텐츠 필터가 없다. (§14-16번)
35. `now_cms_content_review` 의 `update_user`·`update_time` 을 운영 DB 에 반영하는 절차는 무엇인가? (§14-17번)
36. 리뷰 이력의 `update_user`·`update_time` 을 아예 매핑하지 않을 것인가? DBML v1.5 는 두 컬럼을 명시했고 JPA 스키마에도 존재하지만 리뷰 이력은 불변이므로 값은 항상 NULL 이다. (§5.5.1)

이 질문은 구현 전에 도메인 책임자가 결정하거나 해당 기능 이슈의 승인 단계에서 명시적으로 남겨 두어야 한다.
