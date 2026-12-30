# CmsContentTaxon 화면 개편 v3 최종 결과보고서 — 리비전 기준(관리자) / 라이브 기준(일반 사용자)

> Issue: [#120](https://github.com/NowOne/now-msa/issues/120) (신규 등록) · 선행 [#118](https://github.com/NowOne/now-msa/issues/118)
> 브랜치: `local/task120` · 위험도 HIGH · Task Tiering Full(수행·구현 계획서 분리) · 모드 Interactive
> 수행계획서: `aiworks/plans/2026_11/task_m100_118_v3.md` · 구현계획서: `aiworks/plans/2026_11/task_m100_118_impl_v3.md`
> 선행 보고서(v2): `aiworks/report/2026_11/task_m100_118_report.md`

## 1. 작업지시자 지시(원문)

> "admin(관리자): Taxon 과 content 연결을 rev_oid 사용(리비젼)
> 일반 사용자: Taxon 과 content 연결은 live_oid사용(라이즈) . 이렇게 구현"

## 2. 확정 결정과 구현 결과

| # | 결정 | 구현 결과 | 위치 |
|---|---|---|---|
| D1 | 관리자 = 매핑 `rev_oid`, 공개 = 콘텐츠 `liveRevOid` | 관리자 기준을 구현. 어댑터가 제목·요약을 **리비전 값**으로 채움 | `CmsContentTaxonJPAdapterRepository.getJoinName`·`convertToDTO` |
| D2 | 콘텐츠 수정 시 활성 매핑 `rev_oid` 갱신 | 같은 트랜잭션에서 일괄 갱신 | `DefaultCmsContentService.save` → `CmsContentTaxonRepository.updateRevOidByCntOid` |
| D3 | 응답 = `cmsContent` + `cmsContentRevision` | DTO·어댑터·SDL 모두 반영 | `CmsContentTaxon.DTO`, `cms.contenttaxon.graphqls` |
| D4 | 공개(live) 조회 | **이번 범위 제외**(결정) — 후속 이슈 | — |
| D5 | 항상 선택 taxon 기준, 전체 목록 보기 미지원 | 화면에서 미선택 시 서버 호출 차단 + 안내 | `admin.cms.contenttaxon.js` |
| D6 | 기존 operation 유지 | 유지. 신규 operation 은 불필요(사유 아래) | `cms.content.graphqls` |
| D7 | `CmTreeNaviGrid` 리팩터 | **별도 이슈**로 분리 | — |
| D8 | 리비전 검색·정렬 | 서버가 `cntTitle` 등 콘텐츠 필드를 리비전 경로로 해석(dotted 규칙과 결합) | `getJoinName` |
| D9 | 삭제 = 매핑 해제, 콘텐츠 삭제는 CmsContent 자체 기능 | 유지 | `DefaultCmsContentTaxonService.remove` |
| D10 | 콘텐츠 수정과 매핑 갱신이 같은 트랜잭션 | `@Transactional` 서비스 내부에서 수행 | `DefaultCmsContentService` |
| D13 | 삭제 콘텐츠도 표시 + 상태 컬럼 구분 | 매핑이 활성인 한 목록에 남고 `itemStatus` 컬럼으로 구분 | `CmsContentGrid.itemStatus` |
| D14 | 신규 이슈 번호로 작업 | 이슈 #120 · 브랜치 `local/task120` | GitHub |

## 3. 변경 파일

**서버**

- `now-cms-cmm/.../dto/CmsContentTaxon.java` — `cmsContentRevision` 추가
- `now-cms-persistence/.../CmsContentTaxonRepository.java` — `updateRevOidByCntOid` 선언
- `now-cms-persistence-jpa/.../repository/CmsContentTaxonJPARepository.java` — 활성 매핑 `rev_oid` 일괄 갱신 JPQL
- `now-cms-persistence-jpa/.../CmsContentTaxonJPAdapterRepository.java` — 리비전 fetch join · 조인 경로 재지정 · DTO 조립 · rev 갱신
- `now-cms-service-default/.../DefaultCmsContentService.java` — 수정 시 활성 매핑 `rev_oid` 갱신(동일 트랜잭션)
- `now-mvc-server/now-admin-mvc-server/.../graphqlall/cms/cms.contenttaxon.graphqls` — `cmsContentRevision` 필드

**웹 UI**

- `base/info/cms/cms.contenttaxon.gql.query.js` — `cmsContent` · `cmsContentRevision` selection
- `base/info/cms/cms.contenttaxon.ui.info.js` — 표시 전용 컬럼 `revCntTitle`
- `base/pagejs/cms/admin.cms.contenttaxon.js` — taxon 선택 선행(미선택 시 조회 차단 + 안내)
- `base/info/cms/cms.taxon.gql.query.js` — `listFlatCmsTaxon` 등록(기존 결함 보정)
- `base/locales/cms_message_ko.js` · `_en.js` — 안내·컬럼 제목 키
- `dist/js/*` — `minifyJS` 재생성(adminlayout 이 dist 번들을 로드하므로 필수)

**문서** — 계획 v3 2종 · stage8~10 · 본 보고서 · todo

## 4. 검증 결과

| 대상 | 결과 |
|---|---|
| `:now-cms:now-cms-cmm:test` | PASS |
| `:now-cms:now-cms-persistence-jpa:test` | PASS |
| `:now-cms:now-cms-service-default:test` | PASS (신규 4건 포함) |
| `:now-cms:now-cms-graphql-service-default:test` | PASS |
| `:now-cms:now-cms-graphql-service-default-controller:test` | PASS |
| `:now-mvc-server:now-admin-mvc-server:test --tests *CmsGraphqlSchemaTest*` | PASS (SDL ↔ WebUI 쿼리 정합) |
| `node --check` (pagejs·info·gql.query·locale) | 오류 0 |
| `:now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL |
| `spotlessCheck` (cmm·persistence·persistence-jpa·service-default) | PASS |
| `graphify update .` | 완료 |

**기준선 제외(이번 변경과 무관, 기준 커밋 `0cc35c843` 에서도 동일 실패)**

| 대상 | 실패 |
|---|---|
| `now-cms-inter-default` `DefaultCmsContentMediaRefInterServiceTest` | 3건 |
| `now-cm-data` `DefaultMapDataServiceTest` | 1건 |
| `now-cm-graphql-controller` `GqlSchemaMappingAspectTest` | 7건 |

`scripts/verify-cms-webui.sh` 는 이 환경에 bash/WSL 이 없어 **미실행**이다. 동일 목적의 Java 테스트(`CmsGraphqlSchemaTest`)로 SDL↔WebUI 쿼리 정합을 검증했다.

## 5. 커밋

| 커밋 | 내용 |
|---|---|
| `0cc35c843` | docs: v3 수행·구현 계획서 확정(이슈 #120, 결정 반영) |
| `b2c00b471` | feat: 서버 도메인(리비전 기준 해석 + rev 갱신) |
| `2702eb2a3` | feat: 관리자 taxon 화면을 리비전 기준 목록으로 전환 |

## 6. 계획 대비 변경(근거)

- **신규 operation 추가 → 추가하지 않음.** 관리자 목록 operation `cmsContent.listWithPageByTaxon` 은 이미 CmsContentTaxon 어댑터를 거치므로 Stage 1 어댑터 변경만으로 리비전 기준 semantics 가 성립한다. 동일 동작 operation 을 늘리면 두 operation 이 갈라질 위험이 있어 **필드 추가만** 했다. (Stage 9 보고서 참조)
- **`listFlatCmsTaxon` 등록** — `cm.cms.js` 통합 실행 경로가 참조하던 미등록 쿼리 결함 보정(이번 화면 경로 밖이지만 같은 화면군 결함).

## 7. 잔여·후속

| ID | 내용 | 처리 |
|---|---|---|
| R1 | 일반 사용자(live_oid) 기준 taxon 조회 | D4 — 후속 이슈 필요 |
| R2 | `innerJS.ui.CmTreeNaviGrid` 기반 UI 구조 리팩터 | D7 — 후속 이슈 필요 |
| R3 | 화면 동작 확인(관리자 서버 기동 → taxon 선택 → 리비전 제목·상태 표시) | 작업지시자 확인 필요 |
| R4 | 기존 v1/v2 커밋이 `local/devel` 에 남아 있음 | 통합 전략은 통합 단계에서 결정 |
| R5 | 기준선 실패 3건(위 표) | 별도 과제 |

## 8. 최종 승인 요청

Stage 1~3 구현·검증을 마쳤습니다. 통합·push·Issue 종료는 별도 승인 범위이므로, 위 내용 확인 후 지시 부탁드립니다.

> **2026-11-21 승인 반영**: 작업지시자가 최종 승인 후 **이슈 #120 완료(CLOSED) 처리**를 지시했다.
> 통합(local/devel 병합)·push 는 승인 범위 밖이므로 수행하지 않았다.
