# Stage 10 완료보고서 — 관리자 UI(리비전 기준 목록 · taxon 선택 선행 · 상태 구분)

> Issue: [#120](https://github.com/NowOne/now-msa/issues/120) · 브랜치 `local/task120` · Stage 3

## 1. 목표

관리자 taxon 화면이 (1) 리비전 내용을 보여주고, (2) taxon 을 선택한 뒤에 목록을 조회하며,
(3) 삭제된 콘텐츠도 상태로 구분해 보이도록 한다.

## 2. 변경 내용

| 파일 | 변경 |
|---|---|
| `base/info/cms/cms.contenttaxon.gql.query.js` | `cmsContentTaxonProps` 에 `cmsContent { ... }` · `cmsContentRevision { oid cntOid versionNo cntTitle cntSummary bodyFormat changeNote }` selection 추가 |
| `base/info/cms/cms.contenttaxon.ui.info.js` | 표시 전용 컬럼 `revCntTitle` 추가(정렬·검색 대상 아님, `row.cmsContentRevision.cntTitle` 렌더) |
| `base/pagejs/cms/admin.cms.contenttaxon.js` | **taxon 선택 선행(D5)**: `cmsContentGrid.reload` 을 감싸 미선택 상태에서는 서버를 호출하지 않고 안내 토스트만 표시. `getExtGqlQuery` 의 전체 조회 분기 제거(선택 후에는 taxon 쿼리만 사용) |
| `base/info/cms/cms.taxon.gql.query.js` | `listFlatCmsTaxon` 등록 — `cm.cms.js` 통합 실행 경로가 참조하던 미등록 쿼리 결함 보정 |
| `base/locales/cms_message_ko.js` · `_en.js` | `cmsContentTaxon.selectTaxonFirst`(안내) · `domain.cmsContentTaxon.revCntTitle`(컬럼 제목) 추가 |
| `dist/js/*` | `minifyJS` 재생성 — `adminlayout.html` 이 base/infos/locales/ui 번들을 실제 로드하므로 **재생성이 필수** |

## 3. 결정 반영

| 결정 | 반영 |
|---|---|
| D3 응답 구성 | 매핑 목록 쿼리가 `cmsContent` + `cmsContentRevision` 를 함께 받아 리비전 제목을 표시 |
| D5 taxon 선택 선행 | 미선택 시 조회 차단 + 안내. 트리 첫 노드 자동 선택이 있으면 곧바로 해당 분류 목록이 표시된다 |
| D9 삭제 의미 | 삭제(DELETED) 콘텐츠는 매핑이 활성인 한 목록에 남고, `itemStatus` 컬럼으로 구분 표시된다(기존 결함 S6-4 를 "숨김"이 아니라 "상태 구분"으로 해소) |
| D13 삭제 콘텐츠 표시 | 위와 동일. 콘텐츠 삭제 시 매핑은 비활성화되지 않으므로 삭제 콘텐츠도 조회된다 |

## 4. 검증

| 대상 | 결과 |
|---|---|
| `node --check` (pagejs·info·gql.query·locale 4+2개) | 오류 0 |
| `:now-mvc-server:now-admin-mvc-server:test --tests *CmsGraphqlSchemaTest*` | PASS (SDL ↔ WebUI 쿼리 정합) |
| `:now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL (dist 재생성) |

> `scripts/verify-cms-webui.sh` 는 이 환경에 bash/WSL 이 없어 실행하지 못했다.
> 대신 동일 목적의 Java 테스트(`CmsGraphqlSchemaTest`)로 SDL↔WebUI 쿼리 정합을 검증했다.

## 5. 잔여

- 화면 동작 확인(관리자 서버 기동 → taxon 선택 → 목록의 리비전 제목·상태 표시)은 작업지시자 확인 대상.
- 일반 사용자(live_oid) 기준 조회(D4)와 `CmTreeNaviGrid` UI 구조 리팩터(D7)는 후속 이슈.

## 6. 다음 단계

Stage 4 — 통합 검증·최종 보고.
