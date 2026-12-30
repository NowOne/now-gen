# #98 최종 결과보고서 — CMS 콘텐츠 DTO 평탄화 및 add/edit 계약 복구

## 1. 작업 식별·승인 이력

| 항목 | 내용 |
| --- | --- |
| Provider / 프로젝트 / Issue | `github` / `NowOne/now-msa` / [#98](https://github.com/NowOne/now-msa/issues/98) |
| Issue 제목 | `[CMS] 콘텐츠 DTO 평탄화 및 add/edit 계약 복구` |
| Issue 상태 | `OPEN` (종료 승인 대기) |
| 라벨 | `feature` / `요구사항` / `CMS` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task98` (2026-11-07 02:02, `local/task94` HEAD `8d1388804` 에서 신규 생성) |
| 실행 단계 | 4단계 (구현계획서 5단계 → SDL↔리졸버 동시 교체 필요로 3·4번 통합) |
| 작성일 | 2026-11-07 (작업 시작 2026-11-07) / v1 — 2026-11-07 작성 |
| 현재 상태 | `FINAL_APPROVED` — **최종 승인 완료(2026-11-07)**. **merge·push·Issue #98 종료 완료**(§11) |

### 1.1 승인 이력

| 차수 | 승인 내용 | 대상 |
| --- | --- | --- |
| 1차 | **수행계획 v1 승인** + 구현계획서 작성 허가 + §3.4 미확정 3건 기본안 확정 | `aiworks/plans/2026_11/task_m100_98.md` v1 |
| 2차 | **구현계획 v1 승인** + Stage 1 소스 수정·커밋 허용 | `aiworks/plans/2026_11/task_m100_98_impl.md` v1 |
| 3차 | **Stage 1 결과 승인** + Stage 2 소스 수정·커밋 허용 | `aiworks/working/2026_11/task_m100_98_stage1.md` |
| 4차 | **Stage 2 결과 승인** + Stage 3 소스 수정·커밋 허용 | `aiworks/working/2026_11/task_m100_98_stage2.md` |
| 5차 | **Stage 3 결과 승인** + Stage 4 소스 수정·커밋 허용 | `aiworks/working/2026_11/task_m100_98_stage3.md` |
| 6차 | **Stage 4 결과 및 최종 결과보고서 승인** + merge·push·Issue 종료 범위 지정 | 본 보고서 |
| 7차 | **merge·push·Issue #98 종료 승인** ("승인. 1. 2 모두 처리") — §11 통합 수행 근거 |

### 1.2 작업지시자 결정

| 결정 | 내용 |
| --- | --- |
| DTO 형태 (2026-11-07) | "권장안 — 충돌 없는 9개만 `CmsContent.DTO` 에 추가" |
| 브랜치 (2026-11-07) | "기존 #94 브랜치에 이어서 진행" → 이후 "local/task98 브랜치 만들고 진행해줘" 로 변경. `local/task98` 을 `local/task94` HEAD 에서 신규 생성 |
| 재사용·교체 (2026-11-07) | #94 산출물(Content·Revision 저장 경로)은 **재사용**. DTO 경계와 공개 계약만 교체 |

## 2. 문제 정의

#94 가 CMS 콘텐츠 저장 경로(메타 1건 + 새 리비전 1건)를 구현한 결과 세 가지 문제가 생겼다.

| # | 문제 | 원인 |
| --- | --- | --- |
| P1 | **관리자 CMS 콘텐츠 화면에서 저장할 수 없다** | 공통 그리드 쓰기 쿼리 이름 규칙(`'add' + entityName`)이 `addCmsContent` 을 요구하지만, `CmService.add(DTO)`/`edit(DTO)` 계약이 `UNSUPPORTED_OPERATION` 으로 막혀 있었고 UI 등록도 제거됐다 |
| P2 | **리비전 없는 결합 타입이 과하다** | `now_cms_cnt_rev` 의 `cnt_body`·`version_no`·`cnt_title` 가 모두 NOT NULL 이므로 **리비전 없는 콘텐츠는 데이터 모델로 표현 불가**하다. 그런데도 메타와 리비전을 분리해 담는 `DraftInput`/`DraftDTO` 래퍼를 두고 있었다 |
| P3 | **조회 화면이 본문을 보려면 별도 조회가 필요하다** | 콘텐츠 메타와 리비전 본문이 별개 DTO로 반환되어 관리자 조회·편집 화면이 2회 이상 조회해야 했다 |

## 3. 해결 내용

### 3.1 DTO 경계 — 충돌 없는 9개만 평탄화

`now_cms_cnt_rev` 의 본문·SEO 컬럼 9개를 `CmsContent.DTO` / `Input` 에 추가했다.

| 필드 | 출처 컬럼 |
| --- | --- |
| `bodyFormat` | `now_cms_cnt_rev.body_format` |
| `cntBody` | `now_cms_cnt_rev.cnt_body` |
| `metaJson` | `now_cms_cnt_rev.meta_json` |
| `seoTitle` | `now_cms_cnt_rev.seo_title` |
| `seoDescription` | `now_cms_cnt_rev.seo_description` |
| `canonicalUrl` | `now_cms_cnt_rev.canonical_url` |
| `robots` | `now_cms_cnt_rev.robots` |
| `ogImageMediaOid` | `now_cms_cnt_rev.og_image_media_oid` |
| `changeNote` | `now_cms_cnt_rev.change_note` |

**추가하지 않은 값과 근거**

| 값 | 사유 |
| --- | --- |
| `cntTitle` / `cntSummary` | 두 테이블에 **모두 존재**한다. 메타 값으로 유지한다. 저장 경로가 메타 제목·요약을 리비전 스냅샷과 같은 값으로 기록하므로 불일치하지 않는다 |
| `versionNo` | 서버가 발급하는 파생값 |
| `cntOid` | 자기참조(콘텐츠 자신의 OID) |

### 3.2 저장 경로 — `add` / `edit` 복구

`CmService.add(DTO)` / `edit(DTO)` 공통 계약을 그대로 쓰면서, **항상 새 리비전 1건**을 만들게 했다.

```
add(dto)  ─┐
           ├─→ save(dto, creating) ─→ ① 검증 ② OID 판정
edit(dto) ─┘                            ③ 비관적 잠금 조회(소유권·상태·동시수정)
                                         ④ 버전 할당(max+1) ⑤ 리비전 insert
                                         ⑥ draft_rev_oid 이동 ⑦ 이벤트 발행
```

- `now_cms_cnt_rev` 가 NOT NULL 이므로 **리비전 없는 저장은 존재하지 않는다.** 예외 경로를 만들지 않는다.
- **원자성**: 리비전 insert 와 포인터 이동이 같은 서비스 트랜잭션에 있다. 실패하면 함께 롤백되고 **버전 번호도 소비되지 않는다.**
- **포인터 소유권 유지**: `draft_rev_oid` 만 저장 경로가 이동한다. `live_rev_oid` 는 발행 전환 전용 operation 만 변경한다.
- **동시 수정 충돌**: `draftRevOid` 를 **기대값으로만** 사용하고 저장 결과는 서버가 결정한다. 별도 `expectedDraftRevOid` 필드를 만들지 않는다.
- **제목 단일화**: 리비전 입력과 메타 입력이 같은 필드가 되었으므로 "리비전 제목 우선" 규칙이 사라졌다. 메타 값을 리비전 스냅샷에도 그대로 기록한다.

### 3.3 읽기 경로 — 단건만 채운다

| 경로 | 채움 대상 |
| --- | --- |
| `get(oid)` / `getContent(compOid, oid)` | **작업중 리비전**(draft) |
| `list` / `listWithPage` / `count` / `countAll` | **채우지 않음** — N+1 조회와 본문 TEXT 로딩 회피 |
| InterService `getLiveContent(compOid, oid)` | **서비스중 리비전**(live) — 공개 렌더링 |

`applyRevision()` 하나가 저장·단건조회·live조회 세 경로를 모두 처리한다. 관리자(draft)와 공개(live) 두 포인터를 단일 DTO 에 섞지 않는다.

### 3.4 공개 계약 교체

| 대상 | 이전 | 이후 |
| --- | --- | --- |
| GraphQL 저장 Mutation | `addWithRevision` / `editWithRevision` | **`add(input: CmsContentInput!)`** / **`edit(input: CmsContentInput!)`** |
| GraphQL 입력 타입 | `CmsContentDraftInput { content, revision, expectedDraftRevOid }` | **`CmsContentInput`** (단일 타입, 9개 필드 포함) |
| `CmsContent` / `CmsContentInput` 타입 | 16개 필드 | **25개 필드** (9개 추가) |
| InterService | 읽기 4종 | **읽기 5종** (`getLiveContent` 추가) |
| cmm 타입 | `CmsContent.DraftInput` / `DraftDTO` | **제거** |
| 서비스 계약 | `saveWithRevision(DraftDTO)` | **`add(DTO)` / `edit(DTO)`** (공통 `CmService` 상속) |
| UI 쿼리 | `addWithRevisionCmsContent` (제거됨) | **`addCmsContent` / `editCmsContent`** (공통 그리드 표준 이름) |

### 3.5 영속성 경계 고정

`CmsContent.DTO` 에 대응 컬럼이 없는 9개 필드가 생긴 것을 어댑터 JavaDoc 에 고정했다.

- 이 어댑터는 9개 필드를 **쓰지도 읽지도 않는다.** 채움은 `service-default` 책임이다.
- 이 9개 필드는 **검색 컬럼으로 쓸 수 없다.** `AbstractJPAAdapter.resolvePath()` 가 엔티티 속성 기준으로 찾기 때문이다. UI 그리드에서 `filter` 를 지정하지 않는다.

## 4. DBML 대응

**DBML 은 변경하지 않았다.** `docs/db/dbml/cms.dbml` v1.4 가 그대로 SSOT 다.

| 테이블 | 대응 | 상태 |
| --- | --- | --- |
| `now_cms_cnt` | `CmsContentEntity` | 4개 인덱스 반영 (Stage 2) |
| `now_cms_cnt_rev` | `CmsContentRevisionEntity` | `(cnt_oid, version_no)` UNIQUE, `idx_now_cms_cnt_rev_comp_cnt_insert_time`, `body_format` 기본값 `HTML` 반영 (Stage 2) |
| `now_cms_cnt_rev` 의 9개 컬럼 | `CmsContent.DTO` 의 9개 필드 | **1:1 대응.** DTO 는 두 테이블을 함께 담는 뷰이며, 서비스 계층이 리비전에서 채운다 |

## 5. 변경 규모

| 계층 | 파일 | 변경 내용 |
| --- | --- | --- |
| cmm | `CmsContent.java` | 9개 필드 추가, `DraftInput`/`DraftDTO` 제거 |
| service | `CmsContentService.java` | `add`/`edit` 계약 신규 선언, `getLiveContent` 추가, `saveWithRevision` 제거 |
| service-default | `DefaultCmsContentService.java` | `add`/`edit` 구현, 공통 `save()`, `applyRevision()`, `get` 오버라이드, `getLiveContent` |
| service-default | `CmsContentGuard.java` | `validateSaveCommand(CmsContent.DTO)` 로 교체, `assertNewContent`/`assertExistingContent` 추가 |
| persistence-jpa | `CmsContentJPAdapterRepository.java` | 9개 필드 비대응·검색 불가 JavaDoc 고정 |
| inter / inter-default | `CmsContentInterService.java`, `DefaultCmsContentInterService.java` | `getLiveContent` 추가·위임 |
| graphql-service(-default) | `CmsContentGqlService.java`, `DefaultCmsContentGqlService.java` | `saveWithRevision` 제거 |
| graphql-controller | `CmsContentMutationGqlController.java`, `CmsContentGraphQlInput.java` | `add`/`edit` operation, 서버 소유 값 강제 |
| SDL | `cms.content.graphqls` | 9개 필드, `add`/`edit`, `CmsContentDraftInput` 제거 |
| WebUI JS | `cms.content.gql.query.js`, `cms.content.ui.info.js`, `cms.contentrevision.gql.query.js` | 표준 쿼리 복원, 본문·SEO 항목 추가 |
| 문서 | `now-cms/GLOSSARY.md` | §5.2.1 · §9.1 · §9.2 · §13.2 · §14 · §15 현행화 |
| 테스트 | 6개 파일 | 신규 11건 추가, 기존 4건 대체 |

**총 21개 소스·리소스 파일 + 1개 문서 + 6개 테스트 파일.**

## 6. 커밋 이력

| Stage | 내용 | 커밋 |
| --- | --- | --- |
| 계획 | 수행계획 v1 | `4780a0b29` |
| 계획 | 구현계획 v1 (5단계) | `1d48103f1` |
| 1 | `CmsContent.DTO`/`Input` 에 리비전 9개 필드 추가, `CmsContentDraftTest` → `CmsContentDtoTest` | `6700172ee` |
| 2 | `add`/`edit` 저장 경로 복구, `applyRevision()` 단일 채움 지점, 가드·어댑터 경계 고정 | `0c3633ebb` |
| 3 | 읽기 경로(draft/live) + GraphQL 계약 교체 + UI JS | `e7ea62ba2` |
| 4 | 회귀 검증 + GLOSSARY 현행화 + 최종 결과보고서 | (본 보고서 커밋) |

## 7. 검증 결과

### 7.1 now-cms 전체 — 81건 통과, 실패 0

| 명령 | 결과 |
| --- | --- |
| `:now-cms:now-cms-cmm:test` `:now-cms:now-cms-persistence-jpa:test` `:now-cms:now-cms-service-default:test` `:now-cms:now-cms-graphql-service-default-controller:test` `:now-cms:now-cms-inter-default:test` `--rerun-tasks` | **BUILD SUCCESSFUL — 81건 통과, 실패 0** (기준선 70건 + 신규 11건) |

### 7.2 관리자 서버 계약·스키마 — 계약 7건 통과, 잔존 실패 2건(기준선 동일)

| 명령 | 결과 |
| --- | --- |
| `:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest --tests CmsGraphqlSchemaTest` | 계약 **7건 통과**. 스키마 **4건 중 2건 실패 = 기준선과 동일** |

### 7.3 UI·그래프·형식

| 명령 | 결과 |
| --- | --- |
| `node scripts/export-cms-queries.cjs` | exit 0, 등록 쿼리 **79건** (변경 없음) |
| `graphify update .` | exit 0, **40,605 nodes**, 102,290 edges, 2,467 communities (git 비추적) |
| `git diff --check` | PASS |

### 7.4 신규·변경 테스트

| 테스트 | 검증 내용 |
| --- | --- |
| `CmsContentDtoTest` (5건) | 9개 필드 round-trip · 메타 컬럼과 이름 비충돌 · **DTO/Input 의 리비전 대응 필드가 정확히 9개이고 `versionNo`·`cntOid` 가 없음**(반사 API 불변) · 변환 후 불변성 · 빌더 생성 |
| `DefaultCmsContentServiceTest` (22건) | `add`/`edit` 가 리비전 1건 + 포인터 이동 · OID 판정(최초/수정) · 필수값 검증 · 저장 결과 본문 채움 · **단건 조회는 draft 로 채움** · **목록 조회는 리비전을 조회하지 않음** · `getLiveContent` 는 live 로 채움 · 미게시 시 본문 없음 |
| `CmsContentTransactionIntegrationTest` (6건) | 트랜잭션 원자성 · 부분 실패 롤백 · **버전 번호 미소비** · UNIQUE/NOT NULL 위반 |
| `CmsContentGqlControllerTest` (14건) | 로그인·컨텍스트·회사 검증 · 위조 값 거부 · **최초 저장에 `draftRevOid` 존재 시 거부** · **수정에서 기대값 보존** · 서버 소유 값 주입 |
| `DefaultCmsContentInterServiceTest` (7건) | `getLiveContent` 위임 |
| `CmsContentGraphQlContractTest` (7건) | SDL↔컨트롤러 1:1 · `CmsContentInput` 9개 필드 · `CmsContentDraftInput` 제거 |

## 8. 잔존 실패·미해결 사항

### 8.1 잔존 실패 2건 (기준선과 동일, 신규 실패 0건)

| 테스트 | 사유 | 처리 |
| --- | --- | --- |
| `CmsGraphqlSchemaTest.webuiQueries_shouldValidateAgainstCmsSchema` | CMS 화면 4개(Board·Taxon)가 `hrGroup` Mutation 필드를 참조하는데 조립 스키마에 `hrGroup` 루트가 없다 | Board/Taxon/HR 도메인 영역. 범위 밖 |
| `CmsGraphqlSchemaTest.cmsSchema_shouldDeclareContentDomainOperations` | #75~#82 CMS 도메인 operation 미구현 | 폐기된 이슈 영역. **#98 이 추가한 `add(input: CmsContentInput!)`/`edit(input: CmsContentInput!)` 단언은 통과** |

이 테스트를 축소해 통과시키지 않았다.

### 8.2 미해결 6건

1. **관리자 화면 실제 E2E 미수행** — `addCmsContent`/`editCmsContent` 등록과 SDL 계약은 확인했지만 로그인된 브라우저 세션을 통한 실제 저장 동작은 검증하지 않았다.
2. **`get(oid)` 에 회사 소유권 검사가 없다** — 공통 `AbstractBaseQueryGqlController.get` → `service.get(oid)` 경로이며 CMS만의 소유권 검증을 넣지 않았다. 공통 13개 aggregate 가 공유하는 경로라 CMS만 다르게 하면 정합성이 깨진다. Schema-per-Tenant 격리가 실제로 막아 주는지는 운영 검증이 필요하다.
3. **단건/목록 본문 채움 비대칭** — 같은 DTO 타입이 조회 경로에 따라 다른 필드 집합을 갖는다. 목록 화면 UX 결정과 함께 검토 대상.
4. **`item_status` NOT NULL 갭** — `now_cms_cnt`·`now_cms_cnt_rev` 의 `item_status` 가 DBML `not null` 과 다르다. 공통 `AbstractEntity` 수정이 필요해 `now-cm` 공통 모듈 영향이라 범위 밖.
5. **이벤트 리스너 빈 미등록** — `CmsContentEventListener`·`CmsContentRevisionEventListener` 가 Spring 빈으로 등록되지 않아 이벤트 이력이 기록되지 않는다.
6. **`hrGroup` 스키마 부재** — CMS 화면 4개(Board·Taxon)가 스키마 검증을 통과하지 못한다.

### 8.3 폐기된 이슈 번호 결합 지점 (별도 정리 대상)

| 지점 | 내용 |
| --- | --- |
| `CmsGraphqlSchemaTest` | #74~#82 단언. #98 이 `add`/`edit` 부분을 갱신했지만 나머지 #75~#82 는 그대로다 |
| `now-cms/GLOSSARY.md` | #77·#80·#83 참조 10곳. 이번 작업 범위 밖 |
| `aiworks/{report,working}/2026_10/task_m100_7x_*.md` | 과거 이력 문서. **구현 근거로 인용 금지** (해당 구현은 `7cf8bac1f` 소스 초기화로 제거됨) |

## 9. 후속 CMS 재구현 인수인계

### 9.1 #94 인수인계 대비 변화

`aiworks/report/2026_11/task_m100_94_report.md` §10 의 인수인계를 이어받는다. 이번 작업으로 다음이 달라졌다.

| 항목 | #94 인수인계 당시 | #98 이후 |
| --- | --- | --- |
| Content·Revision 저장 경로 | `saveWithRevision(DraftDTO)` 전용 | **`add(DTO)`/`edit(DTO)` 로 공통 계약 복구.** 결합 래퍼 제거 |
| 관리자 화면 저장 | 불가(등록 제거) | **표준 등록 복구.** 단, 브라우저 E2E 미수행 |
| InterService | 읽기 4종 | **읽기 5종** (`getLiveContent`) |
| GLOSSARY §5.2.1 | 결합 입력 기준 | **단일 DTO 기준 + 본문 채움 범위** |
| 관리자 콘텐츠 화면 저장 기능 미작업 (미해결 1건) | 미해결 | **해소** (GLOSSARY §14 9번) |

### 9.2 다음 이슈가 지켜야 할 기준 (#94 + #98 가 확립한 것)

- **계층**: `cmm` → `persistence`(SPI) → `persistence-jpa` → `service` → `service-default` → `inter`/`inter-default` → `graphql-service`/`-default`/`-default-controller`(+SDL) → `now-cm-webui`.
- **규칙 배치**: 상태 전이·소유권·포인터 소유권·서버 소유 값 강제는 `service-default` 의 가드 계층(`CmsContentGuard`)에 모은다. persistence 계층은 저장만 담당한다.
- **DTO 규칙**: aggregate DTO 가 두 테이블을 함께 담을 때 **충돌하지 않는 필드만** 넣는다. 양쪽에 모두 있는 컬럼(`cnt_title`/`cnt_summary`)은 메타로 유지하고, 파생값·자기참조는 넣지 않는다.
- **검증**: 계층별 최소 검증 + 통합(동시성·원자성) + 계약(SDL↔컨트롤러). 도메인 규칙은 단위 테스트, 제약·동시성은 실제 DB 통합 테스트로 분리한다.
- **금지**: `:now-cm:now-cm-gen:test` 전체, 루트 `build`/`test`, GenTest 재실행, `now-cm-webui` `dist/` 재생성.

### 9.3 브랜치 상태 (통합 전 스냅샷, 2026-11-07 03:44)

`origin/devel` 은 `8037d45dd` (#94 착수 기준점) 에 있었다. 세 브랜치 모두 **미push** 상태였다.

| 브랜치 | 커밋 수 | 내용 |
| --- | --- | --- |
| `local/task98` | 18 | #94 커밋 11건 + **#98 커밋 7건** (`4780a0b29` `1d48103f1` `8d1388804` `6700172ee` `0c3633ebb` `e7ea62ba2` `d31923957`) |
| `local/task94` | 14 | #94 커밋 11건 + #98 **계획 커밋 3건**만 포함. #98 구현 커밋은 없다 |
| `local/devel` | 11 | #94 커밋 11건만. #98 커밋은 없다 |

## 10. 이번 작업 결과 및 최종 승인 요청

- **수행**: Issue #98 등록 → 수행계획 v1 → 구현계획 v1 → 4개 Stage 구현·검증·보고 → GLOSSARY 현행화 → 최종 결과보고서.
- **검증**: now-cms **81건 통과, 실패 0**. 관리자 서버 계약 **7건 통과**, 스키마 **잔존 실패 2건은 기준선과 동일**(신규 실패 0건). `export-cms-queries` 79건. `graphify update .` 40,605 nodes. `git diff --check` PASS.
- **미실행**: 관리자 화면 브라우저 E2E, `now-cm-webui` `dist/` 재생성, push·merge·Issue 종료.
- **현재 상태**: `FINAL_REPORT_DRAFTED`.

### 요청할 최종 승인

1. **최종 결과보고서 승인** — 본 보고서를 승인해 주십시오.
2. **merge·push·Issue 종료 범위 지정** — 별도 승인 대상입니다.
   - `local/task98` → `local/devel` (`--no-ff`) → `devel` (`--no-ff`) → `git push origin devel` 순서가 기본안입니다.
   - Issue 종료는 `gh issue close 98 --reason completed` + 한계 기록 코멘트입니다.
   - 어느 단계까지 수행할지 지정해 주십시오. 진행 전에 대상 브랜치와 커밋 목록을 다시 제시드립니다.

## 11. 통합 결과 (2026-11-07, 최종 승인 후 수행)

### 11.1 승인 근거

작업지시자 메시지 **"승인. 1. 2 모두 처리"** (2026-11-07)로 최종 결과보고서 승인과 merge·push·Issue #98 종료가 함께 승인되었다.

### 11.2 수행 내역

| 순서 | 작업 | 결과 |
| --- | --- | --- |
| 1 | `git checkout local/devel` → `git merge local/task98 --no-ff` | 머지 커밋 `479625836` |
| 2 | 통합 브랜치에서 now-cms 5개 모듈 회귀 재실행 | **81건 통과, 실패 0** |
| 3 | `git checkout devel` → `git merge local/devel --no-ff` | 머지 커밋 `f937c1d63` |
| 4 | `git push origin devel` | `8037d45dd..f937c1d63` 반영 성공 |
| 5 | `gh issue comment 98` + `gh issue close 98 --reason completed` | `state=CLOSED`, `stateReason=COMPLETED`, `closedAt=2026-11-07T07:04:10Z` |

### 11.3 통합 후 브랜치 상태

| 브랜치 | 위치 | 상태 |
| --- | --- | --- |
| `devel` / `origin/devel` | `f937c1d63` | **동기화 완료** |
| `local/devel` | `479625836` | 로컬 전용. `devel` 로 반영됨 |
| `local/task98` | `5f685c6d6` + §11 기록 커밋 | 로컬 전용. 작업 추적용 |
| `local/task94` | `8d1388804` | 로컬 전용. `local/task98` 에 의해 대체됨 |

`local/task*` 과 `local/devel` 은 원격 push 하지 않는다. `devel` 만 push 했다.
