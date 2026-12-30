---
mode: INTERACTIVE
---

# CmsContentTaxon 화면 개편 v3 — 구현계획서 (Stage 1~4)

> 수행계획서: `aiworks/plans/2026_11/task_m100_118_v3.md` (v3) · 위험도 HIGH · Task Tiering Full(분리 문서)
> 핵심: **관리자 taxon 목록 = 매핑 `rev_oid`(지금 수정하는 리비전) 기준**, 항상 선택 taxon 기준 조회(D5).
> 일반 사용자(live_oid) 조회는 **이번 범위 제외**(D4) → 후속 이슈.
> UI 구조 리팩터(`CmTreeNaviGrid`)는 **별도 이슈**(D7).

## Stage 1 — 서버 도메인(리비전 기준 해석 + rev 갱신)

**목표**: 관리자 taxon 목록이 매핑 `rev_oid`(작업 리비전) 기준 내용을 보여주도록 한다.

1. `CmsContentTaxon.DTO` 에 `CmsContentRevision.DTO cmsContentRevision` 추가(필드 주석 포함).
2. `CmsContentTaxonJPAdapterRepository`:
   - `getFetchJoin` 에 `cmsContentRevision` 추가(LEFT 또는 INNER — 매핑 `rev_oid` NOT NULL FK 이므로 INNER 가정, H7 검증).
   - `getJoinName` 을 **리비전 기준**으로 재지정: `cntTitle`·`cntSummary`·`bodyFormat`·`cntBody`·`metaJson`·`seoTitle` … → `cmsContentRevision`, `cntType`·`cntStatus`·`ownerUserOid`·`draftRevOid`·`liveRevOid` → `cmsContent` (콘텐츠 상태는 콘텐츠 기준 유지).
   - `convertToDTO`: 제목·요약·본문 등 **리비전 값**으로 채우고, `oid`·`cntType`·`cntStatus`·`ownerUserOid`·`itemStatus`·감사필드는 **콘텐츠 엔티티 기준** 유지. `cmsContentRevision` DTO 별도 조립.
   - 신규 저장 메서드: `cnt_oid` 기준 활성(ENABLED) 매핑 `rev_oid` 일괄 갱신.
3. `DefaultCmsContentTaxonService`:
   - 관리자용 목록: `listContentByTaxon`(기존 이름 유지) — **선택 taxon 기준** 매핑 row, 리비전 내용 포함. taxon 미선택(=빈 값) 조회는 호출하지 않는다(화면 단계에서 차단).
   - 기존 `listByTaxon(taxonOid)`(매핑 DTO 목록)은 유지.
4. `DefaultCmsContentService.save`(수정 경로): 새 draft 리비전 생성 직후 **동일 트랜잭션**에서 활성 매핑 `rev_oid` 갱신(D2·D10). `@Transactional` 사용.
5. 공개(live) 기준 조회 — **이번 Stage 범위 밖**(D4).

**검증**: `:now-cms:now-cms-service-default:test` (관리자 리비전 기준 / rev 갱신 / 중복·카운트) · `:now-cms:now-cms-persistence-jpa:test`
**보고서**: `aiworks/working/2026_11/task_m100_118_stage8.md`

## Stage 2 — GraphQL 계약(신규 operation · SDL 필드)

**목표**: 관리자/공개 두 기준을 GraphQL 로 노출한다(기존 operation 유지).

1. SDL `cms.contenttaxon.graphqls`:
   - `type CmsContentTaxon` 에 `cmsContentRevision: CmsContentRevision` 추가.
   - `CmsContentTaxonQuery` 에 관리자용 신규 operation 추가(명칭은 구현 시 확정 — 예: `listWithPageByTaxonRevision`).
2. 공개(live) 기준 operation — **이번 범위 제외**(D4).
3. Gql 서비스(`CmsContentTaxonGqlService` · `DefaultCmsContentTaxonGqlService` · `CmsContentGqlService` · `DefaultCmsContentGqlService`)와 컨트롤러(`CmsContentTaxonQueryGqlController` · `CmsContentQueryGqlController`)에 동일 시그니처로 연결.
4. 기존 `listWithPageByTaxon` 은 **그대로 유지**(호환).

**검증**: `:now-cms:now-cms-graphql-service-default-controller:test` · `CmsGraphqlSchemaTest`(admin 서버) · `scripts/verify-cms-webui.sh`
**보고서**: `aiworks/working/2026_11/task_m100_118_stage9.md`

## Stage 3 — 관리자 UI(조회 교체 · taxonOid 기록 · rev 갱신 경로)

**목표**: taxon별 목록을 리비전 기준으로 표시하고, 입력·수정 시 taxonOid 를 함께 기록한다.

1. `cms.contenttaxon.gql.query.js`: 관리자용 신규 쿼리 등록(리비전 selection 포함).
2. `cms.content.ui.info.js` / `cms.contenttaxon.ui.info.js`: 리비전 컬럼에 `searchPrefix: 'cmsContentRevision'` 지정, `taxonOid` hidden 입력 필요 시 추가(공용 info 공유 화면 영향 확인 후).
3. `admin.cms.contenttaxon.js`:
   - 목록 쿼리를 Stage 2 신규 operation 으로 교체(`getExtGqlQuery`).
   - **taxon 선택 선행**(D5): 미선택 상태에서는 목록을 조회하지 않고 "분류를 선택하세요" 안내만 표시(기존 "미선택 시 전체 콘텐츠 조회" 동작 제거).
   - `transformItemToRemote` 로 입력·수정 시 `taxonOid` + `revOid`(작업 리비전) 전달.
   - 삭제(DELETED) 콘텐츠도 표시하고 **상태 컬럼**으로 구분(D13).
   - 수정 후 `rev_oid` 갱신 경로 반영(서버가 자동 갱신하면 UI 는 값만 정리).
   - `listFlatCmsTaxon` 참조 결함 처리: `cms.taxon.gql.query.js` 에 등록 또는 `listTreeCmsTaxon` 로 대체.
4. locale ko/en: 키 1:1 유지로 필요 문구만("분류를 선택하세요" 등).
5. `minifyJS` 로 dist 재생성.

**검증**: `node --check` · ko/en 키 비교 · `scripts/verify-cms-webui.sh` · `minifyJS`
**보고서**: `aiworks/working/2026_11/task_m100_118_stage10.md`

## Stage 4 — 통합 검증·최종 보고

1. 서버·영속·GraphQL 테스트 재실행.
2. `scripts/verify-cms-webui.sh` → PASS 14 / FAIL 0 유지.
3. `graphify update .`.
4. `aiworks/report/2026_11/task_m100_118_report.md` v3 갱신 · `aiworks/todos/2026_11/todo_20261121.md` 갱신.
5. 작업지시자 화면 확인 안내 → 최종 승인 요청.

**보고서**: `aiworks/working/2026_11/task_m100_118_stage11.md` + 최종 결과보고서 v3

## (별도 이슈) UI 구조 리팩터(`innerJS.ui.CmTreeNaviGrid`)

- 작업지시자 결정(2026-11-21): **이번 이슈 범위 밖**. 별도 이슈로 분리한다.
- 참고: `admin.cms.contenttaxon.js` → `CmTreeNaviGrid` 기반 재구성. `admin.cms.contentboard.js:68` 선례 참조.
- 제약: `CmsContentGrid` 에 `taxonOid` 컬럼이 없어 `toGrid.filter` 주입 불가(`cm.ui.common.js:1303` 무음 no-op) → 필터는 pagejs 유지.
- 트리 CRUD 통합은 분류 CRUD 별도 화면 결정(D5)을 바꾸므로 별도 승인 필요.

## 단계별 승인 게이트

| Stage | 진입 조건 | 종료 시 요청 |
|---|---|---|
| 1 | 수행계획서 v3 + 구현계획서 v3 승인 | Stage 1 완료 승인 |
| 2 | Stage 1 승인 | Stage 2 완료 승인 |
| 3 | Stage 2 승인 | Stage 3 완료 승인 |
| 4 | Stage 3 승인 | 최종 승인(통합·push·Issue 종료는 별도) |

## 변경 파일 요약(허용 목록)

- 서버: `CmsContentTaxon.java`(DTO) · `CmsContentTaxonJPAdapterRepository.java` · `CmsContentTaxonRepository.java` · `CmsContentTaxonService.java` · `DefaultCmsContentTaxonService.java` · `DefaultCmsContentService.java` · `CmsContentInterService.java` · `DefaultCmsContentInterService.java` · Gql 서비스/컨트롤러 4종 · `cms.contenttaxon.graphqls` · `cms.content.graphqls`
- 웹 UI: `cms.contenttaxon.gql.query.js` · `cms.content.ui.info.js` · `cms.contenttaxon.ui.info.js` · `admin.cms.contenttaxon.js` · `cms.taxon.gql.query.js` · `cms_message_ko.js` · `cms_message_en.js` · (dist 번들)
- 문서: 계획 v3 2종 · stage8~11 · 최종 보고서 v3 · todo
