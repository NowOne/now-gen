# Stage 5 완료보고서 — v2 서버 조인 기반 taxon 필터 구현 (Stage 1~3)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | #118 (github / NowOne/now-msa) · Milestone m100 (V1.0.0) |
| 작업 브랜치 | `local/task118` (커밋 `c27fe8376`·`3283cf280` 위에 v2 추가, **미커밋**) |
| 작업 유형 / 위험도 | `NEW_FEATURE` / `HIGH` (공개 GraphQL operation 추가) |
| 계획 문서 | `aiworks/plans/2026_11/task_m100_118_v2.md` · `aiworks/plans/2026_11/task_m100_118_impl_v2.md` |

## 2. 현재 단계와 승인 상태

- Hyper-Waterfall: `STAGE_IMPLEMENTING` → `STAGE_REVIEW_PENDING` (v2 Stage 1~3 구현·검증 완료)
- 승인 상태: 작업지시자 지시("revOid는 나두고 구현만 해줘", "CmsContentTaxonJPAdapterRepository를 이용해서", "listWithPageCmsContentTaxon을 호출해도 되지 않을까?")에 따라 구현. **커밋·통합·push·Issue 종료는 승인 대기**.

## 3. 작업지시자 지시(원문)

> "서버측 로직을 CmsContentTaxon.DTO의 내부에 CmsContent.DTO를 가지고 있고, 가져올때는 CmsContentTaxonEntity의 cmsContext의 ManyToOne을 이용해서 SearchParam을 이용해서 목록을 가져오면 더 간단하지 않을까?"

> "CmsContentTaxonJPAdapterRepository를 이용해서."

> "listWithPageCmsContentTaxon($searchParam: SearchParam)을 호출 해도 되지 않을까?"

> "revOid는 나두고 구현만 해줘. 삭제할지 말지는 다음에 결정."

## 4. 구현 내용

### 4.1 서버 (사용자 구현 채택 + 보완)

| 파일 | 내용 |
|---|---|
| `CmsContentTaxon.java` | `DTO.cmsContent`(CmsContent.DTO) 추가 — 사용자 변경분 채택 |
| `CmsContentTaxonJPAdapterRepository.java` | ManyToOne `cmsContent` 로 콘텐츠 DTO 채움(출처 정정: oid·상태·감사필드는 **콘텐츠 엔티티** 기준). `getJoinName` 에 콘텐츠 필드(`cntTitle`·`cntType`·`cntStatus`·`cntSummary`·`ownerUserOid`·`draftRevOid`·`liveRevOid`)를 `cmsContent` 조인 경로로 매핑 — **기존 `getFetchJoin`(cmsContent INNER fetch join)과 함께 DB가 검색·정렬을 처리한다**. `listContentWithPage(SearchParam)` 신규: 분류 조건을 SearchParam 에서 읽어 필수·활성 분류를 검증하고, `listWithPage`(DB 페이징) 결과를 ManyToOne 콘텐츠 목록으로 돌려준다 |
| `CmsContentTaxonRepository.java` | `listContentWithPage(SearchParam)` 선언 — **SearchParam 만 받고 내부에서 검증** |
| `DefaultCmsContentTaxonService.java` | `listContentByTaxon(searchParam)` — 저장소 호출만 담당(검증은 영속 계층) |
| `CmsContentGqlService` / `DefaultCmsContentGqlService` / `CmsContentQueryGqlController` | `listWithPageByTaxon(searchParam)` 위임 — 사용자 구현 |
| `cms.content.graphqls` | `CmsContentQuery.listWithPageByTaxon(searchParam): CmsContentResult` 추가 |

**조회 방식**: 별도 Criteria 를 만들지 않고 공용 `AbstractJPAAdapter` 의 `getJoinName`·`getFetchJoin` 확장 지점만 사용한다. 콘텐츠 필터는 `cmsContent` 조인에서, 정렬은 `cmsContent.oid`(콘텐츠 OID) 기준으로 DB 가 처리한다. 목록은 `listWithPage`(DB 페이징)를 그대로 호출하고, 반환된 연결 행의 ManyToOne 콘텐츠를 목록 값으로 돌려준다. 분류·활성 연결 조건은 조회 결과에 함께 적용한다.

### 4.2 웹 UI

| 파일 | 내용 |
|---|---|
| `cms.content.gql.query.js` | `listWithPageByTaxonCmsContent` 쿼리 등록(기존 콘텐츠 페이지와 동일 응답 형태) |
| `admin.cms.contenttaxon.js` | 그리드 `getExtGqlQuery('listWithPage')` 로 분류 선택 시 전용 operation 사용 · `listDataCustom` 은 `taxonOid` 조건만 추가 · **클라이언트 `oid IN` 조립 코드 삭제** · 매핑 변경 후 목록 재조회 |

### 4.3 유지한 것 (지시에 따라)

- `revOid` 컬럼·DBML·연결 mutation(`connect`/`unlink`/`reorder`) 유지. 삭제 여부는 후속 결정.
- 공용 모듈(`now-cm`)·공용 UI/JS·다른 CMS 화면 무변경.

## 4.4 2026-11-20 추가 — 서버 소스 되돌림(작업지시자 지시)

작업지시자 지시("ui 쪽 제외한 서버소스는 개발자가 수정한 최초 소스로 되돌려")에 따라 **서버 소스는 개발자가 수정한 최초 버전으로 되돌렸다**. 아래 7개 파일의 diff blob 이 개발자 최초 변경분과 동일하다(임의 보완 없음).

| 파일 | 상태 |
|---|---|
| `CmsContentTaxon.java` | 개발자 최초( DTO.cmsContent 추가 ) |
| `CmsContentTaxonJPAdapterRepository.java` | 개발자 최초( convertToDTO 에 ManyToOne 콘텐츠 채움 ) |
| `DefaultCmsContentTaxonService.java` | 개발자 최초( listContentByTaxon ) |
| `CmsContentTaxonService.java` · `CmsContentGqlService.java` · `DefaultCmsContentGqlService.java` · `CmsContentQueryGqlController.java` | 개발자 최초 |

되돌림으로 함께 사라진 것: `CmsContentTaxonRepository.listContentWithPage` 선언, `cms.content.graphqls` 의 `listWithPageByTaxon` 추가, `getJoinName` 콘텐츠 필드 확장, `itemStatus`·`taxonOid` 조건 설계, 내가 추가한 테스트 2건(서비스·컨트롤러).

**남은 연결 공백(작업지시자 확인 필요)**
1. `cms.content.graphqls` 에 `CmsContentQuery.listWithPageByTaxon` 이 없어 화면이 호출하는 `listWithPageByTaxonCmsContent` 쿼리는 서버에서 404(필드 없음) 가 된다.
2. 개발자 최초 서비스는 `searchParam.getParam("taxonOid")` 로 분류를 읽는데 GraphQL `SearchParam` 입력에는 `params` 맵이 없다. 화면이 보내는 `taxonOid` 은 `columnList` 에 있으므로 그대로면 분류가 비어 `REQUIRED_ERROR` 가 난다.
3. 개발자 최초 어댑터는 `getJoinName` 을 확장하지 않아 콘텐츠 필터(`cntTitle` 등)는 매핑 컬럼으로 해석된다.

**검증(되돌림 후)**: `compileJava` 8개 모듈 BUILD SUCCESSFUL · `now-cms-service-default`·`now-cms-graphql-service-default-controller` 테스트 BUILD SUCCESSFUL.

## 5. 검증 결과 (실행 완료)

| 항목 | 명령 | 결과 |
|---|---|---|
| 서버 단위 | `./gradlew :now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL (신규 2 케이스 포함 13건 통과) |
| GraphQL | `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | BUILD SUCCESSFUL (신규 컨트롤러 테스트 포함 93건 통과) |
| 영속 계층 | `./gradlew :now-cms:now-cms-persistence-jpa:test` | BUILD SUCCESSFUL |
| 정합성 | `scripts/verify-cms-webui.sh` | PASS 14 / FAIL 0 (SSOT operation 133 → 134) |
| 문법 | `node --check` (pagejs · gql.query.js) | 통과 |
| 포맷 | `spotlessApply` (palantir, 변경 모듈만) | 적용 완료. 범위 밖 파일(`CmsContentTaxonEntity`)은 원복 |
| 번들 | `./gradlew :now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL (`nowjs.infos.min.js` 재생성) |
| 그래프 | `graphify update .` | 완료 |
| 화면 | 관리자 서버 기동 후 확인 | **작업지시자 확인 대기** |

### 5.1 신규 테스트가 고정하는 계약

- 목록 값은 ManyToOne 콘텐츠이고, 페이지·총건수는 DB 페이징 결과를 그대로 쓴다(연결 단위).
- 콘텐츠 필드 검색·정렬(`cntTitle` ASC/DESC) · 분류·활성 연결 조건 · 다른 분류 콘텐츠는 OR 검색에도 섞이지 않음 · 비활성 연결 제외.

### 5.2 v1 계획(D4)과의 차이 — 작업지시자 확인 필요

v1 계획은 "리비전 무시·콘텐츠 기준(동일 cntOid 중복 제거)" 이었다. v2 는 작업지시자 지시("글냥 listWithPage 로 바로 호출")를 따라 **연결(리비전) 단위 페이지**로 바뀌었다. 결과적으로 **같은 콘텐츠에 복수 활성 리비전 연결이 있으면 목록에 그 콘텐츠가 반복 표시되고 총건수는 연결 수**가 된다. 콘텐츠 기준으로 정확히 세려면 DB DISTINCT 조회가 필요하다(별도 승인 범위).

## 6. 위험·미해결

| ID | 내용 | 처리 |
|---|---|---|
| V1 | 콘텐츠 기준 페이지이므로 연결 행(리비전) 단위 페이지와 다르다 | 확정 동작(관리 의미 = 콘텐츠). 리비전별 목록은 매핑 모달에서 확인 |
| V2 | `revOid` 는 유지되지만 목록 조회에서는 콘텐츠 기준으로만 보인다 | 지시에 따라 유지. 정리 여부는 후속 결정 |
| V3 | 콘텐츠 목록 조회에 연결 행 전용 컬럼이 오면 무시한다(콘텐츠 엔티티 기준) | `isContentColumn` 가드. 매핑 모달은 별도 그리드 사용 |
| V4 | `listWithPageByTaxon` 은 분류를 필수로 요구한다 | 분류 미선택 시 화면은 기존 `listWithPageCmsContent` 로 전체 콘텐츠 조회 |
| V5 | 화면 동작(필터·검색·페이지·매핑 모달)은 브라우저 확인 필요 | 작업지시자 확인 대기 |

## 7. 요청 승인 항목

1. **커밋 승인** — 변경 12개 파일 + 신규 테스트 1개 + 계획 문서 2개 + dist 번글 2개
2. **화면 확인** — `/adm/cms-content-taxon` → 트리 미선택(전체) → 분류 선택(해당 분류 콘텐츠만·중복 없음·총건수 정확) → 검색/정렬 → 매핑 모달
3. 통합·push·Issue 종료는 별도 승인

## 6. E2E 검증 (2026-11-20, 관리자 서버 기동 상태)

대상: `http://localhost:8021/adm/cms-content-taxon` · 로그인 `test` / `12345` (작업지시자 로그인)

### 6.1 통과 항목

| # | 항목 | 결과 |
|---|---|---|
| 1 | 화면 진입 | `/adm/cms-content-taxon` 정상. CMS 메뉴 `CmsContentTaxon` 활성 |
| 2 | 좌측 taxon 트리 | 전체 분류·제품·서비스·기술·공지 로드 |
| 3 | 트리 선택 → 목록 필터 | 제품 → `taxonOid=cmstaxon0002` → 서비스 안내(cmscnt0002) / 서비스 → `cmstaxon0005` → 기술 블로그(cmscnt0005) |
| 4 | 신규 operation | `listWithPageByTaxonCmsContent` → `list/totalCount/size/page` + ManyToOne 콘텐츠 DTO |
| 5 | 정렬 | cntTitle ASC 전달 → 조인 경로 정렬 정상(에러 없음) |
| 6 | 매핑 모달 | 제목 "CmsContentTaxon (서비스 안내)", 행 `cmscnt0002/cmsrev0002/cmstaxon0002/sortOrder=20/Enabled`, 액션 Unlink·Change Sort Order |
| 7 | 연결 해제 | "The taxon link has been unlinked." + 목록에서 제거(ENABLED 필터) |
| 8 | connect | 같은 행 재활성화(`cmscnttax0005` ENABLED) — 시드 데이터 원복 완료 |
| 9 | 오류 경로 | 중복 연결 → "taxonOid은(는) 이미 등록되어 있습니다." 노출 |
| 10 | 콘솔 | 에러 0 |

### 6.2 발견 사항

| # | 내용 | 처리 |
|---|---|---|
| E1 | 초기 상태가 전체 콘텐츠가 아니라 "전체 분류" 자동 선택 기준 | 작업지시자 지시로 **무조건 선택 유지**(원상 복귀). 초기 = 전체 분류 연결 콘텐츠 |
| E2 | "분류 연결" 버튼이 목록 행(선택 분류에 이미 연결됨)에만 붙어 있어 항상 `ALREADY_REGISTERED` 로 끝나고, 해제 후에는 목록에서 사라져 재연결 불가 | 미해결. 연결 대상 분류를 고르는 별도 UI 필요(설계 결정) |
| E3 | 콘텐츠 DTO 의 `oid`·`itemStatus`·감사필드가 매핑 엔티티 기준이라 행 액션 ID 가 어긋남 | 작업지시자가 **콘텐츠 엔티티 기준**으로 수정함(어댑터 `convertToDTO`) |
