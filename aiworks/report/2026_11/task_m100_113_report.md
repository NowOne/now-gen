# 최종 결과보고서 — Issue #113 [CMS] 콘텐츠-게시판 연결 관리 UI 페어 프로그래밍 구축

- issue: https://github.com/NowOne/now-msa/issues/113
- branch: `local/task113` (base `1769f2e2c`)
- milestone: V1.0.0 (m100)
- mode: INTERACTIVE / task_tiering: STANDARD (MEDIUM) / work_type: NEW_FEATURE / risk: MEDIUM
- 수행계획서: `aiworks/plans/2026_11/task_m100_113.md`
- 작업 기록: `aiworks/todos/2026_11/todo_20261114.md`

---

## 1. 목표와 결과

`CmsContentBoard`(콘텐츠-게시판 연결) 관리 화면을 `now-hr` 의 `HrGroupUser` 화면 구조를 참조해 구현했다.

| 사이클 | 결과 |
|---|---|
| C1 화면 기준선 정리 | 완료 |
| C2 트리 + 그리드 배선 | 완료 (관리자 서버 실측) |
| C3 커스텀 행 액션 | 완료 |
| C4 i18n 정리 | 완료 |
| C5 검증·정리 | 완료 |

---

## 2. 구현 내용

### 2.1 화면 골격

```
┌───────────────┬──────────────────────────────────┐
│ CmsBoard 트리  │ CmsContentBoard 그리드             │
│ (navi)        │ (선택한 게시판의 콘텐츠 연결 목록)  │
└───────────────┴──────────────────────────────────┘
```

`HrGroupUser`(좌측 `HrGroup` 트리 + 우측 `HrGroupUser` 그리드)와 1:1 대응한다.

| 선례(HrGroupUser) | 본 작업(CmsContentBoard) |
|---|---|
| 좌측 `HrGroup` 트리 | 좌측 `CmsBoard` 트리 |
| `toGrid.filter = { 'oid':'groupOid' }` | `toGrid.filter = { 'oid':'boardOid' }` |
| `toGrid.edit = { 'oid':'groupOid' }` | `toGrid.edit = { 'oid':'boardOid' }` |
| `userOid` ← HrUser 선택 모달 | `cntOid` ← CmsContent 선택 모달 |

### 2.2 파일별 변경

| 파일 | 내용 |
|---|---|
| `base/info/cms/cms.contentboard.ui.info.js` | itemsInfo·validate 재정의, 행 단위 액션 렌더러 |
| `base/pagejs/cms/admin.cms.contentboard.js` | `CmTreeNaviGrid` 배선, 콘텐츠 선택 모달, 대표 지정·해제 |
| `base/locales/cms_message_ko.js` · `_en.js` | 도메인 키 · 액션 · 문구 |
| `templates/admin/adminCmsContentBoard.html` | 좌우 2단 배치 + CmsContent 선택 모달 fragment |
| `docs/manual/webui/build-screen.md` | §8 번들(dist) 규칙 개정 |
| `now-cms/GLOSSARY.md` | §5.7.10 관리자 화면 계약 신설 |

### 2.3 목록·입력 기준

| 항목 | 처리 | 근거 |
|---|---|---|
| `compOid` | hidden (목록 비노출) | 저장소 관례(`cms.board`·`cms.content` 등) + 검증 스크립트 정합 |
| `cntOid` | hidden + 모달 선택 입력, edit 는 readonly | 서버 `edit` 가 `(cntOid, boardOid)` 로 기존 행을 찾아 `oid` 일치를 요구 |
| `cntTitle` | 목록 표시 컬럼(신규) | 서버 미반환이라 `cntOid` 로 대체 표시(B8) |
| `boardOid` | hidden — 트리에서 자동 입력 | `toGrid.edit` |
| `sortOrder` | 목록 비노출 + `defaultSortList` ASC | D-9(a) |
| `primaryYn` | 목록 표시 + **등록 폼에만** 스위치 | D-5(a) |
| `itemStatus` | 목록 표시 + 검색 select. 입력 없음 | 서버가 `connect` 로 ENABLED 고정 / `unlink` 이 DISABLED 전환 |
| `remove` | `false` | 서버 `remove(oid)` 는 `REQUIRED_ERROR` (아래) |
| 액션 | 상세 · 대표 지정 · 해제 | 공용 `row-remove-btn` 는 사용 불가 |

### 2.4 서버 계약과의 정합

| 화면 동작 | 호출 | 서버 동작 |
|---|---|---|
| 등록(연결) | 공용 그리드 add → `addCmsContentBoard` | 서버 `add` → `connectCommand` 위임 |
| 대표 지정 | `setPrimaryCmsContentBoard(cntOid, boardOid)` | 콘텐츠 잠금 안에서 기존 대표 해제 후 대상 `Y` 지정 |
| 연결 해제 | `unlinkCmsContentBoard(cntOid, boardOid)` | 물리 삭제 아닌 `DISABLED` 전환 |

**`remove(oid)` 를 쓰지 않는 이유** — 공용 컨트롤러의 `idToDTO` 는 `oid`·`update_user` 만 채운다.
`remove(dto)` → `unlink(dto.cntOid, dto.boardOid)` → 두 값이 `null` → `REQUIRED_ERROR`.
그래서 화면이 전용 operation 을 직접 호출한다.

---

## 3. 검증

| 항목 | 결과 |
|---|---|
| `node --check` (info · pagejs · locale ko/en) | PASS — 오류 0 |
| ko/en i18n 키 1:1 | PASS — 285 ↔ 285, 불일치 0 |
| `:now-cm:now-cm-webui:minifyJS` | PASS — BUILD SUCCESSFUL |
| `scripts/verify-cms-webui.sh` | PASS — 11 / FAIL 3 (기존 기준선 동일, 신규 FAIL 0) |
| CMS 모듈 전체 테스트 | PASS — 463건 실패 0 |
| 행 액션 렌더링 (노드 결정적 검증) | PASS — ENABLED/DISABLED × 대표/일반 4케이스 |
| 호출 쿼리 ↔ SDL | PASS — 쿼리 2종 등록 확인, 변수 선언 일치 |
| 관리자 서버 실측 | C2 시점 PASS — 아래 참조 |

### 관리자 서버 실측 (`http://localhost:8021/adm/cms-content-board`)

| 확인 항목 | 결과 |
|---|---|
| 좌측 트리 | 게시판 5노드, **제목만** 표시(추가 정보 컬럼 없음) |
| 트리 선택 → 그리드 필터 | `filter-CmsContentBoard-boardOid` 변경 + 서버 SQL `where board_oid=?` → 고객센터 선택 시 `cmscnt0005` 1건만 표시 |
| 등록 폼 | `boardOid=cmsboard0002`(트리 자동 입력) · `cntOid` 모달 선택 · `primaryYn` 스위치 |
| 콘텐츠 선택 모달 | 10건 표시, 체크박스 선택 → OK → `cntOid=cmscnt0001` / 제목 `회사 소개` |
| 등록 요청 | 기존 활성 연결 → 서버 `ALREADY_REGISTERED_VALUE` 거부(예약 동작) |
| 콘솔 오류 | 없음 |

**미실행 항목과 사유**: C3(행 액션)의 화면 실측은 **비밀번호를 변경하지 말라는 지시** 때문에 진행하지 못했다.
개발용 H2 는 시드 비밀번호의 변경 시각이 비어 있어 로그인마다 강제 비밀번호 변경이 걸리고, 이를 마쳐야 GraphQL 세션이 활성화된다.
C3 는 노드 단위 렌더링 검증 + 쿼리/SDL 정합 검증으로 대신 확인했다.

---

## 4. 작업 중 발견해 바로잡은 것

| 번호 | 내용 | 처리 |
|---|---|---|
| B9 | `dist/` 번들이 추적 대상에서 빠져 있고 `processResources` 가 `minifyJS` 에 의존 → 빌드 산출물 | 매뉴얼 §8 개정(커밋하지 않는다) |
| D-7 정정 | `compOid` "제거" 제안은 저장소 관례·검증 스크립트와 충돌 | 숨김 유지로 정정, 검증 FAIL 2건 해소 |
| — | `dist` 만 커밋된 상태에서 소스 변경 유실(#110 시 사례) | 이번 작업은 소스만 커밋 |

---

## 5. 남은 필요 항목 (별도 이슈 대상)

| 번호 | 항목 | 권고 |
|---|---|---|
| B8 / B13 | `cntTitle` 서버 조인이 없다 | `HrGroupUser.userName` 과 같은 어댑터 조인 + SDL + 쿼리 props. **공개 GraphQL API 변경**이라 별도 승인 필요 |
| B10 | `scripts/verify-cms-webui.sh` 의 compOid 규칙이 #112 이후 기준에 맞지 않음(9개 파일 FAIL 잔존) | 검증 스크립트 개정 |
| B12 | 관리자 로그인 뷰 이름 기본값 `/admin/loginForm` 의 앞 슬래시가 jar 클래스패스에서 500 유발 | 기본값 수정 또는 prefix 처리 |
| B14 | 개발용 H2 시드 비밀번호의 변경 시각이 비어 있어 로그인마다 강제 비밀번호 변경 | 시드 데이터 보완 |

---

## 6. v2 · 게시판 트리 | 콘텐츠 목록 · 즉시 발행 (2026-11-14)

v1 의 "매핑 관리" 화면을 "게시판에 콘텐츠를 올리면서 곧바로 공개하는" 화면으로 재설계했다.

| 항목 | 내용 |
|---|---|
| 화면 골격 | 좌측 게시판 트리(제목만) \| 우측 콘텐츠 목록(조인 컬럼 `cntTitle`·`cntType`·`cntStatus`·`cntSummary`·`ownerUserOid`) |
| 서버 | `CmsContent.DTO`·`CmsContentBoard.DTO` 확장 · 어댑터 조인 값 채움 · `publishImmediately` · `connectAndPublish` · GraphQL 확장 |
| 즉시 발행 경로 | `DRAFT → REVIEW → PUBLISHED` 2단 전이. 자기리뷰 금지(4-eyes)만 우회하고 상태 전이·행 잠금·소유권·리비전 검사·리뷰 이력은 유지 |
| 실측 | 트리·목록·등록 즉시 live·상세 보기·제목 검색·해제·대표 지정 통과. 실측 결함 3건 수정(REVIEW 즉시 발행 / 제목 검색 `LIKE_BOTH` / 비활성 행 버튼) |
| 검증 | CMS 모듈 468건 실패 0 · `verify-cms-webui.sh` PASS 11 FAIL 3(기준선 동일) |

---

## 7. v3 · 일반 게시판 기능(글 작성·수정·삭제) (2026-11-16)

v2 의 "기존 콘텐츠를 골라 연결"을 **"게시판에 글을 직접 작성"** 으로 바꿨다. 수행계획서는 `aiworks/plans/2026_11/task_m100_113_v3.md` 다.

### 7.1 구현 내역

| 영역 | 내용 |
|---|---|
| 서버 | `CmsContentBoardService` 에 `createPost`·`updatePost`·`deletePost` 추가. 작성·공개·연결은 한 트랜잭션 |
| 서버 소유 값 | `cnt_type`=POST · `body_format`=HTML · 소유자=작업자 |
| 요약 | 사용자 입력 우선, 없으면 서버가 `cntBody` 앞 200자에서 도출(태그 제거 후, 잘리면 `…`) — `CmsPostSummary` |
| 수정 | 새 리비전(version+1) → 즉시 재발행. 고칠 수 있는 값은 `cntTitle`·`cntBody` 뿐이고 나머지는 서버가 이전 라이브 리비전 값을 유지 |
| 삭제 | 물리 삭제 없음. 콘텐츠 행 상태 `DELETED` 전환 + 이 게시판 연결 `DISABLED` 전환. 다른 게시판 연결은 유지 |
| GraphQL | `CmsContentBoardMutation` 에 3개 operation · 입력 타입 3종(`CmsPostCreateInput`·`CmsPostUpdateInput`·`CmsPostDeleteInput`) |
| 화면 | 입력 폼을 제목·요약·본문으로 재구성 · 행 액션에 수정·삭제 추가 · 본문을 서버에서 가져와 수정·상세 폼에 채움 · 콘텐츠 선택 모달 제거 |
| 문서 | `now-cms/GLOSSARY.md` §5.7.10 개정 · §5.7.12 신설 |

### 7.2 검증

| 항목 | 결과 |
|---|---|
| CMS 모듈 전체 테스트 | **479건 실패 0** (기존 468 + 신규 11) |
| `node --check` (info · pagejs · gql.query · ko/en) | 오류 0 |
| ko/en i18n 키 1:1 | 302 ↔ 302, 불일치 0 |
| `:now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL |
| `scripts/verify-cms-webui.sh` | PASS 11 / FAIL 3 — 기준선 동일 |
| 관리자 서버 실측 | 아래 7.3 |

### 7.3 관리자 서버 실측 (2026-11-16)

| 확인 항목 | 결과 |
|---|---|
| 글 작성 | 제목·본문 입력 → 등록 → 목록에 `Published` · `Posting`(POST) · 작성자 `testoid` 로 표시 |
| 요약 자동 도출 | 요약 입력란을 비우면 본문에서 `실측 본문` 요약이 서버 생성 |
| 수정 | 폼에 제목·본문·요약이 서버 값으로 채워짐. 본문·제목 수정 → 등록 → **같은 행이** 수정 반영되고 `Published` 유지 · `draft_rev_oid == live_rev_oid` (새 리비전 발행) |
| 수정 후 요약 | 요약 입력 비우면 **새 본문**에서 다시 도출(`실측 본문 수정`) |
| 삭제 | 확인 후 삭제 → 콘텐츠 `item_status=DELETED`(논리 삭제, `cnt_status` 는 `PUBLISHED` 유지) · 이 게시판 연결 `Disabled` · 다른 게시판 연결 유지 |
| 상세 보기 | 본문(`Content Body`)이 서버에서 가져와 표시됨 |
| 행 액션 | 활성 행 = 상세·수정·해제·삭제, 대표 지정은 이미 대표인 행에서 숨김 / 비활성 행 = 상세만 |
| 콘솔 오류 | 없음 |

### 7.4 검증 단계의 `compOid` 제거 (2026-11-16 작업지시자 지시)

CMS 는 회사값을 저장하지 않는다(#112 에서 `comp_oid` 컬럼 제거). 그래서 **검증 단계에서 `compOid` 를 다루지 않도록** 정리했다.

| 구분 | 내용 |
|---|---|
| 서버 검증 | `CmsContentGuard.validateSaveCommand` 의 `compOid` 필수 검사 제거 · `DefaultCmsRouteService.validateRequired` 의 `compOid` 검사 제거 |
| 화면 검증 | CMS 화면 validate 규칙 11개(`CmsContentValidate`·`CmsRouteValidate`·`CmsTaxonValidate`·`CmsWebhookValidate`·`CmsWebhookEventValidate`·`CmsContentMediaRefValidate`·`CmsContentPubEventValidate`·`CmsContentReviewValidate`·`CmsContentRevisionValidate`·`CmsContentTaxonValidate`·`CmsPreviewTokenValidate`)에서 `compOid` required 규칙·메시지 제거 |
| 유지한 것 | DTO·GraphQL SDL·화면 입력 항목의 `compOid` 필드(호환 필드) · **요청 컨텍스트(스키마) 검증**(미리보기 토큰 발급은 컨텍스트 회사가 없으면 거부) · 검증 스크립트 규칙 |
| 테스트 | 컴포즈 저장·라우트 저장의 회사 값 누락이 더 이상 거부되지 않음을 검증하도록 갱신 · CMS 모듈 479건 실패 0 |

### 7.5 실측에서 발견해 고친 것

| # | 발견 | 수정 |
|---|---|---|
| 1 | **수정이 `DATA_VALIDATE_ERROR` 로 실패** — `updatePost` 가 저장 명령을 라이브 리비전 값에서만 만들어 회사 값(호환 필드)이 비었고 저장 검증을 통과하지 못했다 | 요청의 회사 값을 쓰고 없으면 라이브 값으로 채우도록 수정 + 회귀 테스트 2건 |
| 2 | **빠르게 확정하면 수정이 아니라 새 글이 작성될 수 있다** — 본문 로딩 전에는 입력 모드가 `add` 인 채로 남는다 | 본문 로딩 동안 확정 버튼을 막고, 폼을 열기 직전에 입력 모드를 `edit` 로 확정 |

### 7.6 남은 필요 항목 (별도 이슈 대상)

| 번호 | 항목 |
|---|---|
| B10 | `scripts/verify-cms-webui.sh` 의 compOid 규칙이 #112 이후 기준과 불일치(9개 파일 FAIL 잔존) |
| B12 | 관리자 로그인 뷰 이름 기본값 `/admin/loginForm` 의 앞 슬래시가 jar 클래스패스에서 500 유발 |
| B14 | 개발용 H2 시드 비밀번호의 변경 시각이 비어 있어 로그인마다 강제 비밀번호 변경(작업지시자 설정으로 우회 중) |
| B15 | 즉시 발행이 자기리뷰 금지(4-eyes)를 우회한다(GLOSSARY §5.2·§5.7.11·§5.7.12 에 기록) |
| B16 | ~~`compOid` 는 저장 컬럼이 아니라 호환 필드인데 저장 검증은 이를 필수로 본다(#112 이후 잔재)~~ → **해결(2026-11-16)**: 작업지시자 지시로 서버 저장 검증(`CmsContentGuard`·`DefaultCmsRouteService`)과 관리자 화면 validate 규칙 11개에서 `compOid` 검증을 제거 |

---

## 8. 최종 산출물

- 이슈: #113
- 커밋: `ab4feb350`(C1) · `f51274590`(C2) · `7e5b78f0b`(C3) · C4·C5 커밋
  · v2: `d1bd5c2c6`(구현) `3fd967357`·`8babb738b`(기록) `8e2808cef`(실측 결함 수정) `9e3bcb7a0`(비밀번호 변경 우회 설정)
  · v3: `8a9cde52b`(서버) `ae8761297`(수정 결함) `e1eecd81c`(화면)
- 변경 파일: 서버 8개 · 화면 5개 · 문서 5개
- `dist/` 번들은 커밋하지 않음(빌드 산출물)
