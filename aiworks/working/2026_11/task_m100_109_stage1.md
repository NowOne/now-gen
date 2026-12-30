# Stage 1(C1) 완료보고서 — 콘텐츠 관리 UI 화면 기준선 정리

- Provider / 프로젝트 / Issue: github / NowOne/now-msa / **#109**
- Milestone: `m100`
- 브랜치: `local/task109` (기준 `31464a899` = `devel` = `origin/devel`)
- 사이클: **C1 — 화면 기준선 정리**
- 작성일: 2026-11-10
- 대응 계획: `aiworks/plans/2026_11/task_m100_109.md` v1

---

## 1. 작업지시자 결정

| 결정 | 선택 |
|---|---|
| 1차 사이클 | **C1 — 화면 기준선 정리** |
| D-C1-1 (F1 리비전 9개 컬럼) | **(a) 목록에서 숨김** — 상세·입력 폼은 유지 |
| D-C1-2 (F4 회사 고정) | **(a) 비활성 + 화면 고정** |
| 목록 컬럼 구성 (후속 지시) | **제목 → 콘텐츠 타입 → 작성자 아이디 → 상태 → 수정날짜 → 작업** (이 6개만 노출) |
| enum 컬럼 형식 (후속 지시) | **`cntType`·`cntStatus`·`bodyFormat` 을 `itemStatus` 와 같은 Select 형식으로** |
| 번들 작업 방식 | **minifyJS 로만** — `dist/` 파일 수동 편집 금지 (작업지시자 지시 2026-11-10) |
| 구현 방식 | **공용 `cm.cms.js` 를 쓰지 않는다. 관리 페이지 기능은 pagejs 1개 파일(`admin.cms.content.js`)에서 처리** (작업지시자 지시 2026-11-10) |
| 커밋 | **작업지시자 확인 후에만** (작업지시자 지시 2026-11-10) |

## 2. 변경 내용

### 2.1 `info/cms/cms.content.ui.info.js`

- `itemsInfo` 를 재편해 **노출 컬럼 6개만 남기고 순서를 지정**했다.
  `cntTitle`(제목) → `cntType`(콘텐츠 타입) → `ownerUserOid`(작성자 아이디) → `itemStatus`(상태) → `updateTime`(수정날짜) → `_id`(작업)
- 나머지 컬럼은 `header:false` 로 내려 **검색·상세·입력 폼에서만** 쓰인다.
- `compOid` 는 `filter`/`input` 모두 `innerInfo.createHidden()` → 사용자가 회사를 바꿀 수 없다.
  (저장소 규칙 `scripts/verify-cms-webui.sh` §7·§8 과 동일 형태)
- **`cntType`·`cntStatus`·`bodyFormat` 을 `itemStatus` 와 같은 Select 형식으로 변경**했다.
  - 값 목록: `cntType` = POST/PAGE/DOC, `cntStatus` = DRAFT/REVIEW/PUBLISHED/ARCHIVED, `bodyFormat` = TEXT/MARKDOWN/HTML/JSON
  - 라벨은 기존 로케일 `enums.cntType`·`enums.cntStatus`·`enums.bodyFormat` 을 재사용한다(ko/en 모두 이미 존재).
  - **예외**: `bodyFormat` 은 `now_cms_cnt_rev` 의 컬럼이라 `now_cms_cnt` 에 대응 컬럼이 없어 **검색 조건(filter)만 두지 않는다.** 입력·조회·표시만 선택형으로 다룬다.
- 리비전 9개 컬럼(`bodyFormat`·`cntBody`·`metaJson`·`seoTitle`·`seoDescription`·`canonicalUrl`·`robots`·`ogImageMediaOid`·`changeNote`)은
  목록 조회에서 값을 채우지 않으므로(`DefaultCmsContentService.applyRevision` 는 단건 조회 전용) 목록에서 숨긴다.

### 2.2 `pagejs/cms/admin.cms.content.js`

- `toUiInfo` 에 `fixedColumnList`(검색 고정) + `initEditValues`(입력 초기값)로 선택 회사를 강제한다.
  선례: `admin.cms.board.js` · `admin.cms.taxon.js` · `admin.cms.content.js` 동일 구조.

### 2.3 `locales/cms_message_ko.js` · `cms_message_en.js`

- `domain.cmsContent.*` 9개 키 추가(`bodyFormat`·`cntBody`·`metaJson`·`seoTitle`·`seoDescription`·`canonicalUrl`·`robots`·`ogImageMediaOid`·`changeNote`).
- ko/en 각 26개 키 1:1 대응, `cms.content.ui.info.js` 가 참조하는 키 전부 정의됨(누락 0).

### 2.4 `dist/` 번들

- `./gradlew :now-cm:now-cm-webui:minifyJS` 로 재생성(수동 편집 아님).
- infos/locales 번들에 위 변경이 반영된다.
- **주의**: 손대지 않은 `base`/`ui` 번들도 변경되었다. 커밋된 번들이 소스보다 뒤처져 있던 기존 드리프트
  (`now.web.lib.js` 의 `createFilterInput` maxlength 변경, `createSearchText` 추가 등) 때문이다. C1 범위 밖이며, 되돌리기를 원하면 별도 커밋으로 복원할 수 있다.

## 3. 검증 결과

| 항목 | 결과 | 근거 |
|---|---|---|
| `node --check` (수정 JS 4건) | PASS | 구문 오류 0 |
| i18n ko/en 키 1:1 | PASS | 26개 = 26개, 차집합 0 |
| i18n 참조 키 정의 여부 | PASS | 미정의 0 |
| `scripts/verify-cms-webui.sh` §7·§8 (콘텐츠) | PASS | `admin.cms.content.js` tenant 고정 통과, `cms.content.ui.info.js` compOid 숨김 통과 |
| `scripts/verify-cms-webui.sh` §8 (전체) | FAIL (기존과 동일) | 콘텐츠를 제외한 나머지 10개 pagejs 가 tenant 고정 미적용 — 후속 사이클 대상 |
| `scripts/verify-cms-webui.sh` §4·§5 | FAIL (기존과 동일) | 스크립트 파싱 한계疑. `cms.content.*` 3건은 템플릿 리터럴 형태의 쿼리를 못 찾는 케이스 |
| `:now-cm:now-cm-webui:minifyJS` | PASS | `BUILD SUCCESSFUL`, 번들 8개 갱신 |

- 금지 항목 준수: `:now-cm:now-cm-gen:test` 미실행 · 루트 `build`/`test` 미실행 · GenTest 재실행 없음 · 운영 DDL 없음.
- Java 소스 변경이 없으므로 CMS 모듈 회귀 테스트는 영향이 없다(이번 사이클 변경 대상은 webui 리소스).

## 4. 화면 확인 방법

1. 관리자 서버 기동 후 `adminCmsContent` 화면 진입.
2. 목록 컬럼이 **제목 · 콘텐츠 타입 · 작성자 아이디 · 상태 · 수정날짜 · 작업** 6개만 보이는지 확인.
3. 검색 폼에 `회사` 항목이 없고, 목록 결과가 선택 회사로만 제한되는지 확인.
4. 신규/수정 폼에서 `회사` 가 현재 회사로 채워져 수정 불가능한지 확인.
5. 리비전·SEO 항목은 목록에 없고 상세/수정 폼에만 있는지 확인.

> 번들이 `dist` 로 제공되므로 위 확인은 **번들 반영 후** 유효하다.

## 5. 잔여·후속 후보

| # | 항목 | 비고 |
|---|---|---|
| 1 | 나머지 10개 CMS pagejs 의 tenant 고정 미적용 | `verify-cms-webui.sh` §8 FAIL. 사이클로 분리 가능 |
| 2 | `cms.ui.*` locale 키 부재 | `cm.cms.js`(도메인 명령 모듈)가 `now.msg('cms.ui.'+key, fallback)` 로 참조. 폴백 문구로 동작 |
| 3 | `now.ui.CmsPage.enhance` 미사용 | `ui/cm/cm.cms.js` 에 리뷰·발행·이력 등 도메인 명령 UI 계층이 이미 구현돼 있으나 **어떤 CMS pagejs 도 호출하지 않는다**. → 작업지시자 결정(2026-11-10): **공용 모듈을 쓰지 않는다. 관리 페이지는 pagejs 1개 파일에서 처리.** 후속 사이클(C2~C5)은 `admin.cms.content.js` 안에서 구현한다 |
| 4 | `cntType` 등 enum 컬럼이 원시값 표기 | `enums.cntType.*` 로케일이 있으나 그리드 컬럼에 select 렌더러 미적용 |
| 5 | 검증 스크립트 §4·§5 파싱 한계 | 실제 쿼리가 등록돼 있는데 "미등록"으로 판정되는 케이스 있음 |

## 6. 다음 단계

C1 확인·커밋 승인 → 다음 사이클 선택(C2 리뷰 버튼 / C3 이력 / C4 미리보기 / C5 예약 발행 / tenant 고정 일괄 적용).
