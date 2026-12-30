# 최종 결과보고서 — #118 CmsContentTaxon 화면 개편 (taxon 트리 + 콘텐츠 목록)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | #118 (github / NowOne/now-msa) — `[CMS] CmsContentTaxon 화면 개편 — taxon 트리 + 콘텐츠 목록` |
| Milestone | m100 (V1.0.0) |
| 작업 브랜치 | `local/task118` (기준 `7f1707e1f`) · 로컬 전용 |
| 수행·구현계획서 | `aiworks/plans/2026_11/task_m100_118.md` v1 (Standard Task · MEDIUM · 4단계) |
| 작업 유형 / 위험도 | `NEW_FEATURE` / `MEDIUM` — 서버 소스·GraphQL SDL·DBML 무변경 |

## 2. 결과 요약

`/adm/cms-content-taxon` 화면을 **좌측 taxon 트리 + 우측 CmsContent 목록** 구조로 개편했다.

- 좌측: CmsTaxon 분류 트리(선택 전용). taxon CRUD 는 기존 `adminCmsTaxon` 화면이 담당(D5).
- 우측: CmsContent 목록. 기존 `CmsContentGrid` info 를 그대로 재사용해 검색·등록·수정·삭제·상세·리뷰 요청/승인/반려·미리보기·리비전 이력·리뷰 이력까지 **CmsContent 의 모든 기능**을 보유(D1·D3 요구사항).
- 트리 노드 선택 시 `cmsContentTaxon.listByTaxon` → `cntOid` 집합 → `SearchParam OpType.IN`(`oid IN [...]`)으로 목록을 필터링. **선택한 분류만**(자손 누적 없음)·**활성(ENABLED) 연결만**·**리비전 무시/콘텐츠 기준**(cntOid 중복 제거)(D2~D4).
- 트리 미선택 시 필터 없음 = 전체 콘텐츠(D7).
- 기존 콘텐츠-분류 매핑 CRUD 는 같은 화면 안의 **매핑 모달**로 통합(D6). `remove(oid)` 대신 `connect`·`unlink`·`reorder` 명시 인자 mutation 만 사용(서버 `idToDTO` 결함 회피).
- 페이지 로직은 `admin.cms.contenttaxon.js` 1개 파일에 독립 구현(D8, 1 페이지 = 1 pagejs).

## 3. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cm/now-cm-webui/src/main/resources/templates/admin/adminCmsContentTaxon.html` | 좌측 `cmSimpleTree`(CmsTaxon) + 우측 `cmGrid`(CmsContent) + 리비전/리뷰 이력 모달 + 매핑 모달 |
| `.../base/pagejs/cms/admin.cms.contenttaxon.js` | taxon 트리·taxon 필터·콘텐츠 모든 기능·리뷰/미리보기/이력·매핑 모달 로직 전체 |
| `.../base/locales/cms_message_ko.js` · `_en.js` | `cmsContentTaxon` 네임스페이스 문구 17개(ko/en 1:1) |
| `.../dist/js/nowjs.locales.min.js` · `.map` | `minifyJS` 재생성 산출물(§5 참조) |
| `aiworks/plans/2026_11/task_m100_118.md` · `aiworks/working/2026_11/task_m100_118_stage{1..4}.md` · `aiworks/report/2026_11/task_m100_118_report.md` · `aiworks/todos/2026_11/todo_20261119.md` | 계획·단계 보고·최종 보고·todo |

무변경(금지 목록 준수): `base/ui/cm/*` · `base/js/*` · `base/gql/*` · `base/info/cms/*` · `now-cms/**` · `docs/db/dbml/*` · `graphqlall/cms/*` · URL 매핑 XML · H2 init SQL.

## 4. 검증 결과

| 항목 | 명령 | 결과 |
|---|---|---|
| 문법 | `node --check admin.cms.contenttaxon.js` | 통과 |
| i18n | ko/en 키 비교 | 17 vs 17 · 불일치 0 |
| 번들 | `./gradlew :now-cm:now-cm-webui:minifyJS` | BUILD SUCCESSFUL |
| 정합성 | `scripts/verify-cms-webui.sh` | PASS 14 / FAIL 0 (기준선 회귀 없음) |
| 회귀 | `./gradlew :now-cms:now-cms-service-default:test` | BUILD SUCCESSFUL |
| 그래프 | `graphify update .` | 완료 |
| 화면 | 관리자 서버 기동 후 수동 확인 | 작업지시자 확인 대기 |

## 5. 계획서 대비 이탈 사항

1. **dist 번들 커밋** — 계획서 §4.2 는 dist 커밋 금지로 적었으나, 관리자 화면은 locale 을 `dist/js/nowjs.locales.min.js` 로만 로드한다(`adminlayout.html:88`). 미포함 시 신규 문구가 키 문자열로 노출된다. 저장소 선례(#109·#110)도 dist 재생성 커밋을 사용한다 → **별도 chore 커밋으로 분리**했고, 통합 여부는 승인 대기.
2. **Stage 1~3 일괄 구현** — 작업지시자 지시로 순차 구현 후 일괄 보고.

## 6. 잔여 위험·후속 과제

| ID | 내용 | 처리 |
|---|---|---|
| R1 | 대량 `oid IN` 비용 | 서버 조인 쿼리 도입 이슈로 분리 |
| R3 | 목록 로직 중복(`admin.cms.content.js` ↔ `admin.cms.contenttaxon.js`) | D8 의도된 선택. 중복 제거는 후속 과제 |
| R5 | `revOid` = `draftRevOid` | 발행본 기준 연결이 필요하면 후속 결정 |
| R8 | 활성 중복 connect 는 서버 거절 | 확정 동작 |
| R11 | 화면 동작 검증 | 작업지시자 확인 대기 |

## 7. 작업지시자 확인 방법

1. 관리자 서버 기동 후 `/adm/cms-content-taxon` 진입.
2. 좌측 트리 미선택 상태 → 우측에 전체 콘텐츠 표시 확인.
3. 트리의 특정 분류 선택 → 목록이 해당 분류 연결 콘텐츠만으로 좁혀지는지 확인(다른 분류 선택 → 교체).
4. 행 액션의 `분류 연결` → 매핑 모달이 열리고 해당 콘텐츠의 활성 연결(분류·리비전·정렬·상태)이 보이는지 확인.
5. `선택 분류에 연결` → 연결 후 목록/모달 반영 확인(동일 분류 재연결 시 서버 중복 오류 메시지 확인).
6. `연결 해제` → 확인 후 모달 목록에서 사라지는지, `정렬 순서 변경` → sortOrder 반영 확인.
7. 기존 기능 회귀 확인: 검색·등록·수정·삭제·상세·리뷰 요청/승인/반려·미리보기·리비전 이력·리뷰 이력.

## 8. 남은 승인 게이트

- Stage 1~4 완료 승인(본 보고)
- dist 번들 포함 여부 결정
- 통합(`local/task118` → `local/devel` → `devel`)·push·Issue 종료는 별도 승인

## 9. v2 추가 (2026-11-20, 작업지시자 지시 반영)

작업지시자가 서버 ManyToOne 활용 설계를 지시해 v1(클라이언트 `oid IN` 조립)을 v2로 보완했다.

- `CmsContentTaxon.DTO` 에 `CmsContent.DTO cmsContent` 추가 → 어댑터가 `CmsContentTaxonEntity.cmsContent` ManyToOne 로 콘텐츠를 채운다.
- 신규 `cmsContent.listWithPageByTaxon(searchParam)` → `CmsContentTaxonService.listContentByTaxon` → 어댑터가 **ManyToOne INNER join + DISTINCT 선택 + COUNT DISTINCT** 로 콘텐츠 기준 목록·총건수를 만든다. 콘텐츠 필드 검색·정렬을 지원하고 `taxonOid`·`itemStatus=ENABLED` 은 항상 AND 다.
- 웹UI는 그리드 `getExtGqlQuery` 로 전용 operation 을 사용하며 **클라이언트 `oid IN` 조립 코드를 삭제**했다.
- `revOid`·DBML·연결 mutation·공용 모듈은 지시에 따라 유지했다(삭제 여부는 후속 결정).

검증: `now-cms-service-default` / `now-cms-graphql-service-default-controller` / `now-cms-persistence-jpa` 테스트 BUILD SUCCESSFUL · `verify-cms-webui.sh` PASS 14 / FAIL 0 · `minifyJS` BUILD SUCCESSFUL · `graphify update .` 완료.

자세한 내용은 `aiworks/working/2026_11/task_m100_118_stage5.md` 를 참조한다.

## 10. v3 추가 (2026-11-20, 작업지시자 지시 반영)

작업지시자가 "입력에 콘텐츠를 담아 보내고 서버가 콘텐츠와 분류 연결을 동시에 만들면 논리가
simple해지지 않을까" 라고 지시해 등록 경로를 한 번의 호출로 합쳤다.

- `CmsContentTaxon.Input.cmsContent` 추가 → `cmsContentTaxon.add(input)` 한 번으로
  **콘텐츠 + 최초 리비전 + 선택한 분류 연결** 이 만들어진다.
- 서버: `DefaultCmsContentTaxonGqlService.add` 가 입력을 분기해
  `CmsContentTaxonService.addWithContent`(단일 트랜잭션)로 위임한다. 콘텐츠 저장이 실패하면
  연결 저장도 롤백된다. 서버 소유 값(회사·소유자)은 콘텐츠 저장 경로와 같은
  `CmsContentGraphQlInput` 규칙으로 강제한다.
- 웹UI: 목록 등록이 `cmsContentTaxon.add` 로 전송되고, 클라이언트의 후속 연결 호출
  (`globalSuccessCallBack` 오버라이드)을 삭제했다.
- `CmsContentTaxon.Input.cmsContent` 의 타입은 `CmsContent.DTO` 가 아니라 `CmsContent.Input` 이다.
  GraphQL 입력 바인딩이 setter 대상 타입에만 값을 넣기 때문에 `DTO`(setter 없음)로는
  바인딩되지 않는다.

검증: `now-cms-service-default` 테스트 BUILD SUCCESSFUL(신규 테스트 포함) ·
`verify-cms-webui.sh` PASS 14 / FAIL 0 · `minifyJS` BUILD SUCCESSFUL. E2E 는 서버 재기동 후 확인.

자세한 내용은 `aiworks/working/2026_11/task_m100_118_stage6.md` 를 참조한다.

## 11. v3 E2E 결과 (2026-11-20)

- 등록은 `addCmsContentTaxon` **1회 호출**로 끝난다. 변수 = `{ taxonOid, sortOrder, cmsContent:{...} }`,
  응답 = 생성된 매핑(`cntOid`·`revOid`·`itemStatus: ENABLED`). 클라이언트의 후속 connect 호출이 없다.
- 등록 직후 목록에 새 콘텐츠가 **바로 보인다**.
- 존재하지 않는 분류로 등록하면 `DATA_NOT_FOUND(taxonOid)` 로 거절되고 **콘텐츠도 만들어지지 않는다**
  (콘텐츠 생성과 연결 생성이 같은 트랜잭션).
- 발견한 잔여 결함 2건(S6-4 삭제된 콘텐츠가 분류 목록에 남음, S6-5 `cntTitle LIKE` 검색이 0건)은
  `aiworks/working/2026_11/task_m100_118_stage6.md` §6 에 기록했다. 작업지시자 결정 대기.

## 12. v4 추가 (2026-11-20, N+1 제거)

작업지시자 승인("적용")으로 목록 조회의 N+1 을 제거했다.

- 원인: 매핑 목록 쿼리는 콘텐츠를 JOIN 하지만 fetch join 이 아니어서, EAGER 연관
  (`CmsContentTaxonEntity.cmsContent`) 초기화가 행마다 별도 SELECT 로 일어났다.
- 조치: `CmsContentTaxonJPAdapterRepository` 에 `allowFetchJoin` override 추가(도메인 어댑터 1곳,
  공통 모듈 `AbstractJPAAdapter` 무변경). 매핑→콘텐츠가 ManyToOne(to-one)이라 페이징과 함께
  fetch 해도 행이 늘지 않는다.
- 측정(관리자 서버 SQL 로그): 매핑 목록 10건 조회 **13 → 3**, taxon 콘텐츠 목록 **4 → 3**.

자세한 내용은 `aiworks/working/2026_11/task_m100_118_stage7.md` 를 참조한다.
