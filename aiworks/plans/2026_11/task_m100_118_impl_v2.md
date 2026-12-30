---
mode: INTERACTIVE
---

> **2026-11-20 실행 기준**: 아래 이전 초안 대신 기존 사용자 구현을 보완한다.
> 1. 매핑 어댑터에서 SearchParam 검색/정렬을 콘텐츠 경로로 해석하고 DISTINCT 콘텐츠 및 COUNT DISTINCT를 DB에서 조회한다. 분류/활성 연결은 검색 OR 여부와 무관하게 AND로 적용한다.
> 2. `cmsContent.listWithPageByTaxon(searchParam)` SDL/클라이언트 쿼리 및 페이지 연결. 분류 미선택은 기존 전체 콘텐츠 조회.
> 3. 실제 H2 서비스 테스트로 리비전별 중복·페이지·총건수·검색·정렬·비활성 제외를 검증하고 JS/SDL 정합성 검사를 실행한다.
> revOid 삭제·재생성·공용 모듈 변경 및 기존 서버 IN 설계는 적용하지 않는다. 사용자 구현 지시로 위 범위 실행, 최종 승인 별도.

# CmsContentTaxon 화면 개편 v2 — 구현계획서 (Stage 1~3)

> 수행계획서: `aiworks/plans/2026_11/task_m100_118_v2.md` (v2) · 위험도 HIGH · Task Tiering Full(분리 문서)

## Stage 1 — 서버 DTO·어댑터·계약 확장

**목표**: 매핑 DTO 가 ManyToOne 으로 콘텐츠를 담고, taxon 별 콘텐츠 목록 operation 이 생긴다.

1. `CmsContentTaxon.DTO` 에 `CmsContent.DTO cmsContent` (작업지시자 변경분 채택) — 필드 주석 추가.
2. `CmsContentTaxonJPAdapterRepository.convertToDTO`:
   - `entity.getCmsContent()` 로 `CmsContent.DTO` 조립.
   - **출처 정정**: `oid`·`itemStatus`·`deleteUser`·`deleteTime`·`insertUser`·`insertTime`·`updateUser`·`updateTime` 은 **콘텐츠 엔티티** 기준.
   - `compOid` 는 콘텐츠 엔티티에 없으므로 세팅하지 않는다(하위 DTO 기본값).
   - `cmsContent` 가 null 이면 null 유지(방어).
3. `DefaultCmsContentTaxonService.listContentWithPageByTaxon(String taxonOid, SearchParam searchParam)`:
   - `taxonOid` 가 비면 → taxon 필터 없이 `cmsContentRepository.listWithPage(searchParam)` (초기 상태 = 전체 콘텐츠).
   - 비어 있지 않으면:
     a. `SearchParam` 으로 `taxonOid` EQUAL + `itemStatus` ENABLED 매핑 목록 조회(기존 `listByTaxon` 과 동일 조건).
     b. 각 매핑의 `getCmsContent().getOid()` 로 **distinct 콘텐츠 OID 집합** 생성(콘텐츠 기준·리비전 무시).
     c. 집합이 비면 → 빈 결과(0건).
     d. 전달된 `searchParam` 에 `oid` IN(집합) 조건을 합쳐 `cmsContentRepository.listWithPage(...)` 호출.
   - 정렬·검색·페이지·총건수는 **CmsContent 기준**(그리드가 요구하는 동작 유지).
4. 서비스 인터페이스(`CmsContentTaxonService`) · Gql 서비스(`CmsContentTaxonGqlService` / `DefaultCmsContentTaxonGqlService`) · 컨트롤러(`CmsContentTaxonQueryGqlController`)에 동일 시그니처로 연결.
5. SDL `cms.contenttaxon.graphqls`:
   - `type CmsContentTaxon` 에 `cmsContent: CmsContent` 추가.
   - `type CmsContentTaxonQuery` 에 `listContentWithPageByTaxon(taxonOid: String!, searchParam: SearchParam): CmsContentResult` 추가.

**검증**: `:now-cms:now-cms-service-default:test` · `:now-cms:now-cms-graphql-service-default-controller:test` · `scripts/verify-cms-webui.sh`

**보고서**: `aiworks/working/2026_11/task_m100_118_stage5.md`

## Stage 2 — 웹 UI 적용 (목록 쿼리 교체 · oid IN 제거)

**목표**: 우측 목록이 서버 operation 으로 taxon 필터되고, 클라이언트 `oid IN` 조립이 사라진다.

1. `cms.contenttaxon.gql.query.js`:
   - `cmsContentTaxonProps` 에 `cmsContent { oid cntTitle cntType cntStatus itemStatus draftRevOid liveRevOid }` selection 추가.
   - `listContentWithPageByTaxonCmsContentTaxon` 쿼리 등록(변수 `taxonOid`, `searchParam`).
2. `admin.cms.contenttaxon.js`:
   - `cmsContentGrid.getExtGqlQuery = function(type) { if(type === 'listWithPage') return innerJS.gql.getQuery('listContentWithPageByTaxonCmsContentTaxon'); return null; }`
   - `processGqlVariables` 로 `taxonOid` 변수를 목록 조회에 주입(미선택이면 null → 서버가 전체 조회).
   - `loadTaxonContentOids` / `listDataCustom` 의 `oid IN` 조립 **삭제**.
   - 트리 선택 → `selectedTaxonOid` 저장 → `cmsContentGrid.reload(true)`.
   - 매핑 모달: `listWithPageCmsContentTaxon` 기반 페이지 조회(cntOid + itemStatus ENABLED) + 제목 표시 컬럼 추가.
3. locale ko/en: 필요 문구만 조정(키 1:1 유지).

**검증**: `node --check` · ko/en 키 비교 · `minifyJS` · `verify-cms-webui.sh`

**보고서**: `aiworks/working/2026_11/task_m100_118_stage6.md`

## Stage 3 — 통합 검증·최종 보고

**목표**: 회귀 없음 확인, 문서 마감, 최종 승인 요청.

1. `./gradlew :now-cms:now-cms-service-default:test` · `:now-cms:now-cms-graphql-service-default-controller:test` 재실행.
2. `scripts/verify-cms-webui.sh` (SSOT SDL ↔ gql.query.js 1:1 포함) → PASS 14 / FAIL 0 유지.
3. `./gradlew :now-cm:now-cm-webui:minifyJS` → dist 재생성(커밋 대상: 계획서 v2 승인 범위에 명시).
4. `graphify update .`.
5. `aiworks/report/2026_11/task_m100_118_report.md` v2 갱신 · `aiworks/todos/2026_11/todo_20261119.md` 갱신.
6. 작업지시자 화면 확인 안내 → 최종 승인 요청.

**보고서**: `aiworks/working/2026_11/task_m100_118_stage7.md` + 최종 결과보고서 v2

## 단계별 승인 게이트

| Stage | 진입 조건 | 종료 시 요청 |
|---|---|---|
| 1 | 수행계획서 v2 + 구현계획서 v2 승인 | Stage 1 완료 승인 |
| 2 | Stage 1 승인 | Stage 2 완료 승인 |
| 3 | Stage 2 승인 | 최종 승인(통합·push·Issue 종료는 별도) |

## 변경 파일 요약(허용 목록)

- 서버: `CmsContentTaxon.java` · `CmsContentTaxonJPAdapterRepository.java` · `CmsContentTaxonService.java` · `DefaultCmsContentTaxonService.java` · `CmsContentTaxonGqlService.java` · `DefaultCmsContentTaxonGqlService.java` · `CmsContentTaxonQueryGqlController.java` · `cms.contenttaxon.graphqls`
- 웹 UI: `cms.contenttaxon.gql.query.js` · `admin.cms.contenttaxon.js` · `cms_message_ko.js` · `cms_message_en.js` · (dist 번들)
- 문서: 계획 v2 2종 · stage5~7 · 최종 보고서 v2 · todo
