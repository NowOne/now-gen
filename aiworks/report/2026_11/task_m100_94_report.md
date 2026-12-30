# #94 최종 결과보고서 — CMS 콘텐츠 메타·리비전·draft/live 포인터

## 1. 식별·승인·현재 상태

| 항목 | 내용 |
| --- | --- |
| Provider / 프로젝트 / Issue | `github` / `NowOne/now-msa` / [#94](https://github.com/NowOne/now-msa/issues/94) |
| 제목 | `[CMS] 콘텐츠 메타·리비전·작업중/서비스중 포인터 구현` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task94` (기준 `local/devel@8037d45dd`) |
| 작업 유형 / 위험도 / Tier | `NEW_FEATURE`+`DATABASE`+`ARCHITECTURE`+`TEST`+`DOCUMENTATION` / `HIGH` / **Full Task** |
| 소스 기준 커밋 | `22ac7e166`(Stage 4) → Stage 5 검증·문서 현행화 |
| 작성일 | 2026-11-07 (작업 시작 2026-11-06) / v2 — 2026-11-07 Stage 6 정정 반영 |
| 현재 상태 | `FINAL_APPROVED` — **최종 보고서 승인 완료(2026-11-07)**. merge·push·Issue 종료 미수행(별도 승인 대상) |

### 1.1 승인 이력

| 차수 | 승인 내용 |
| --- | --- |
| 1차 | 수행계획 v1(`aiworks/plans/2026_11/task_m100_94.md`) + 구현계획서 작성 허가 |
| 2차 | 구현계획 v1(`aiworks/plans/2026_11/task_m100_94_impl.md`, 5단계) + Stage 1 착수·소스 수정·커밋 허용 |
| 3차 | Stage 1 결과 + Stage 2 착수·소스 수정·커밋 허용 |
| 4차 | Stage 2 결과 + Stage 3 착수·소스 수정·커밋 허용 |
| 5차 | Stage 3 결과 + Stage 4 착수·소스 수정·커밋 허용 |
| 6차 | Stage 4 결과 + Stage 5 착수·소스 수정·커밋 허용 |
| 7차 | **최종 결과보고서 승인** (2026-11-07). 단일 Schema 기준의 #94 구현 결과와 §7 미해결·실패 한계를 함께 승인 |
| 8차 | 정정 지시 **"CmsContentDraft를 CmsContent.DraftInput / CmsContent.DraftDTO로 합치면"** (2026-11-07). 공개 계약·동작을 바꾸지 않는 내부 타입 통합으로 Stage 6 에서 반영 |
| — | **merge·push·Issue 종료 승인은 아직 없다.** 원격 통합이 필요하면 push 대상 브랜치와 Issue 종료 범위를 구체적으로 지정한 뒤 별도 승인 범위에서 수행한다. |

## 2. 작업 개요

2026-11-03~04 에 진행했던 동일 Issue 작업은 `8037d45dd`에서 전부 제거되었다. 그 산출물의 승인 이력은 남아 있지 않아 승인으로 승계하지 않고, **신규 작업**으로 5단계(Stage 1~5)를 새로 진행했다.

현재 CMS 소스는 `7cf8bac1f`(cms 소스 생성으로 다시 초기화)로 생성 기본형 CRUD 상태였고, 목표 DBML(`docs/db/dbml/cms.dbml` v1.4)은 이미 `now_cms_cnt.draft_rev_oid`/`live_rev_oid`와 `now_cms_cnt_rev.(cnt_oid, version_no)` UNIQUE를 정의하고 있었다. **DBML은 한 줄도 바꾸지 않았고**, 코드만 DBML에 정합시켰다.

## 3. 구현된 업무 계약

### 3.1 저장 경로

콘텐츠 저장 단위는 **"콘텐츠 메타 1건 + 새 리비전 1건"**이며 리비전 없는 저장 경로는 서비스 계층에서 차단된다.

| 단계 | 처리 | 근거 |
| --- | --- | --- |
| 검증 | 명령·필수값(회사·사용자·타입·제목·본문) | `DATA_VALIDATE_ERROR` |
| 잠금 | 수정이면 콘텐츠 행 `PESSIMISTIC_WRITE` 조회 | `CmsContentJPARepository.findByOidForUpdate` |
| 소유권·상태 | 회사 일치, 편집 가능 상태, 예상 draft 일치 | `ACCESS_DENIED` / `INVALID_STATUS` / `DATA_VALIDATE_ERROR` |
| 버전 | 잠금 안에서 `max(version_no)+1`, 최초 저장은 1 | DB UNIQUE `uq_now_cms_cnt_rev_cnt_oid_version_no` 가 최종 방어선 |
| 리비전 | insert (OID·버전·감사값은 서버 결정, `body_format` 기본값 `HTML`) | 롤백 |
| 콘텐츠 | 저장/갱신 + `draft_rev_oid` 이동. `live_rev_oid` 보존 | 롤백 |
| 이벤트 | `CmsContent.Event`(ADD/EDIT) + `CmsContentRevision.Event`(ADD) | 커밋 후 리스너 |

**원자성**: 리비전 insert와 포인터 이동이 같은 트랜잭션에 있어 부분 실패 시 함께 롤백된다. **버전 번호도 소비되지 않는다**(할당이 롤백되므로 다음 저장이 같은 번호를 얻는다).

**저장 명령 타입**: 결합 입력은 `CmsContent.DraftInput`, 서비스가 다루는 불변 명령은 `CmsContent.DraftDTO` 다. 둘 다 `CmsContent` aggregate 하위 정적 중첩 타입이다(저장소 공통 규칙 #90 준수). `CmsContent.DraftInput.toDTO(compOid, userOid)` 가 회사·소유자·감사값·포인터·버전 번호를 복사하지 않는다. GraphQL SDL 타입 이름 `CmsContentDraftInput` 은 Java 타입 이름과 독립적이므로 변경하지 않았다.

### 3.2 포인터 소유권

| 값 | 변경 주체 | 규칙 |
| --- | --- | --- |
| `draft_rev_oid` | 저장 경로만 | 저장 성공 시 새 리비전 OID로 이동 |
| `live_rev_oid` | **발행 전환 전용 operation 만** | 일반 저장 경로는 불일치 시 거부 |
| `cnt_status` | 서버 결정 | 최초 `DRAFT`. 저장 시 `DRAFT`/`PUBLISHED`에서만 `DRAFT`로 내림 |
| `item_status` | 삭제 경로만 | 논리 삭제(`DELETED`), 리비전 이력·포인터 보존 |

### 3.3 상태 전이 해석

전이 맵(`CmsConst.ContentStatus.ALLOWED_TRANSITIONS`)에 `REVIEW → DRAFT`(리뷰 반려)·`ARCHIVED → DRAFT`(복구)가 있어도 **일반 저장 경로는 수행하지 않는다.** 두 전이는 전용 operation의 몫이며, 일반 저장이 수행하면 리뷰 이력 없이 리뷰가 취소되고 보관 상태가 조용히 해제된다. 이 해석은 `now-cms/GLOSSARY.md` §5.2.1 과 §15 에 반영했다.

게시 전이는 `isAllowedTransition(from, PUBLISHED)` 를 따르므로 **`REVIEW`에서만** 성립한다.

### 3.4 append-only

`CmsContentRevisionService` 의 `add`/`edit`/`remove`/`addAll` 과 리비전 GraphQL Mutation 타입을 제거했다. 리비전은 콘텐츠 저장 경로에서만 만들어진다. `CmsContentService` 의 범용 `add`/`edit` 도 `UNSUPPORTED_OPERATION` 으로 차단했다.

### 3.5 공개 계약

| 계층 | 계약 |
| --- | --- |
| GraphQL Mutation | `cmsContent.addWithRevision(input: CmsContentDraftInput!)`, `cmsContent.editWithRevision(input: CmsContentDraftInput!)`, `cmsContent.remove(oid: String!)` |
| GraphQL Query | `cmsContent.revisions(cntOid): [CmsContentRevision]` (버전 오름차순 목록) |
| GraphQL 입력 | `CmsContentDraftInput { content, revision, expectedDraftRevOid }` — 회사·사용자·감사값·상태·포인터·버전번호는 받지 않는다 |
| InterService | `CmsContentInterService` — 콘텐츠 단건·live 리비전·draft 리비전·리비전 이력 **읽기 4종**. 쓰기 capability 없음 |

GraphQL 진입점은 서버 소유 값을 강제한다. 위조된 회사·사용자·감사값은 `ACCESS_DENIED`, 위조된 상태·포인터·버전 번호·리비전 OID·`cnt_oid` 는 `DATA_VALIDATE_ERROR` 로 거부한다.

## 4. DBML 대응 결과

| DBML 정의 | 반영 |
| --- | --- |
| `now_cms_cnt` 인덱스 4종 | `@Table(indexes=...)` 반영 |
| `now_cms_cnt_rev` `(cnt_oid, version_no)` UNIQUE | `@UniqueConstraint` 반영 |
| `now_cms_cnt_rev` 인덱스 1종 | 반영 |
| `now_cms_cnt_rev.version_no` `not null` | `nullable=false` 반영 |
| `cnt_oid` → `now_cms_cnt.oid` 참조 | 물리 FK 없음(DBML도 주석으로만 기술). 소속 정합성은 서비스 검증 |
| `item_status` `not null` (전 테이블) | **미반영 — #94 범위 밖.** 공통 `AbstractEntity` 매핑 수정 필요 |

## 5. 검증 결과

| 구분 | 결과 |
| --- | --- |
| now-cms Java 테스트 | **70건 통과, 실패 0** (CMM 4, persistence-jpa 16, service-default 32, graphql-controller 12, inter-default 6) |
| 관리자 서버 계약 테스트 | `CmsContentGraphQlContractTest` 6건 통과 (신규) |
| 관리자 서버 스키마 테스트 | 4건 중 2건 실패 — **기준선과 동일**(아래) |
| 모듈 컴파일 | now-cms 6개 모듈 + 관리자 서버 BUILD SUCCESSFUL |
| UI 쿼리 추출 | `node scripts/export-cms-queries.cjs` exit 0, 79건 |
| 동시 저장 | 2스레드 경합에서 커밋 버전 `{1,2,3}`, 중복 없음 |
| 부분 실패 롤백 | 콘텐츠 insert 를 PK 충돌로 주입 → 리비전 0건·콘텐츠 1건(부분 상태 없음) |
| 버전 미소비 | 거부된 저장 다음 정상 저장이 `{1,2}` 로 이어짐 |
| `graphify update .` | 종료 0 — 40,429 nodes / 101,914 edges / 2,471 communities. `graphify-out/` 은 git 비추적이라 커밋 대상 없음 |

### 5.1 잔존 실패 2건 (기존 실패, #94 범위 밖)

- `webuiQueries_shouldValidateAgainstCmsSchema` — `hrGroup` Mutation 필드가 조립 스키마에 없어 Board/Taxon 화면 쿼리 4건이 검증 실패. HR 도메인 스키마 부재에서 기인하며 #75~#82 operation 복구와 별개다.
- `cmsSchema_shouldDeclareContentDomainOperations` — #75~#82 operation이 SDL 에 없어 실패. #94의 `addWithRevision`/`editWithRevision` 단언은 충족된다.

두 실패는 **Stage 3 원본을 `git stash` 로 되돌려 재실행**해 기준선을 확정했고, Stage 4·5 결과와 **동일**함을 확인했다(신규 실패 0건). 테스트를 축소해 통과시키지 않았다.

## 6. 단계별 산출물·커밋

| 단계 | 결과 | 커밋 | 보고서 |
|---|---|---|---|
| 1 | H2 테스트 기반·스키마 기준 증거·`CmsContentGuard` 신설, DBML 갭 2건 확인 | `8dfd3401f` | [Stage 1](../../working/2026_11/task_m100_94_stage1.md) |
| 2 | 인덱스·UNIQUE·NOT NULL 반영, 잠금 조회·이력/최대버전 쿼리, 논리 삭제, SPI 5종 | `af62038c4` | [Stage 2](../../working/2026_11/task_m100_94_stage2.md) |
| 3 | 저장 경로·발행 전환·이력 조회, append-only 차단, 원자성 검증 | `9e2a67b58` | [Stage 3](../../working/2026_11/task_m100_94_stage3.md) |
| 4 | SDL 2개 개정, 컨트롤러 교체·리비전 Mutation 삭제, 위조 검사, InterService 2개 모듈, UI JS 최소 호환 | `22ac7e166` | [Stage 4](../../working/2026_11/task_m100_94_stage4.md) |
| 5 | 전체 회귀 재실행, 동시성·롤백 재확인, GLOSSARY 현행화, graphify 갱신 | `056a35470` | [Stage 5](../../working/2026_11/task_m100_94_stage5.md) |
| 6 (정정) | `CmsContentDraft` → `CmsContent.DraftInput`·`CmsContent.DraftDTO` 정적 중첩 타입 통합 | (본 보고서 커밋) | [Stage 6](../../working/2026_11/task_m100_94_stage6.md) |

계획: [수행계획](../../plans/2026_11/task_m100_94.md) v1, [구현계획](../../plans/2026_11/task_m100_94_impl.md) v1.

## 7. 미해결·별도 이슈 대상

1. **발행 전환의 end-to-end 미검증.** `REVIEW` 로 도달하는 리뷰 승인 경로가 없다(#75 리뷰 이력이 `7cf8bac1f` 소스 초기화로 제거). 저장소 계층에서 전이·원자성·소유권까지는 검증했지만 실제 "리뷰 승인 → 발행" 흐름은 입증하지 못했다.
2. **관리자 CMS 콘텐츠 화면의 저장 기능이 동작하지 않는다.** 공통 그리드 쓰기 쿼리 이름 규칙(`'add' + entityName`)이 `addCmsContent` 을 요구하지만 리비전 없는 저장은 금지되므로 해당 등록을 제거했다. 화면 재작성은 **후속 UI 이슈**다.
3. **GraphQL 실제 요청 실행 미검증.** SDL↔컨트롤러 계약은 SDL 파싱 + 리플렉션으로, 위조 검사는 단위 테스트로 검증했다. 실제 요청 실행과 관리자 서버 기동 E2E는 수행하지 않았다.
4. **`item_status` NOT NULL 갭.** 공통 `now-cm` `AbstractEntity` 수정 필요로 #94 범위 밖에서 남겼다.
5. **`hrGroup` 스키마 부재.** Board/Taxon/HR 영역이며 #94 범위 밖이다.
6. **이벤트 리스너 빈 미등록.** `CmsContentEventListener`·`CmsContentRevisionEventListener` 가 어디에도 빈으로 등록되어 있지 않아 이벤트 이력이 기록되지 않는다. 등록은 런타임 이력을 바꾸므로 별도 승인 대상이다.
7. **테넌트 격리 미입증.** Schema-per-Tenant 이므로 `comp_oid` 비교만으로 격리를 입증하지 않는다. H2 단일 Schema 기준이다.
8. **운영 DB·운영 DDL 미적용.** 운영 스키마와 데이터는 변경하지 않았다.
9. **UI 번들 미반영.** `now-cm-webui` `dist/` 재생성·반영은 별도 승인 작업으로 남긴다.
10. **InterService 실제 소비 코드 없음.** 계약과 위임 구현만 제공했다.

## 8. 부작용·복구 기록

- `now-cm-webui` `dist/js/nowjs.*.min.js` 가 관리자 서버 테스트 실행마다 재생성되어 **매번 HEAD 로 복원**했다. `dist/` 번들은 커밋하지 않는다.
- `spotlessApply` 가 범위 밖 파일을 자동 재포맷하는 경우가 반복돼, 범위 밖 파일은 매번 HEAD 로 복원했다.
- 기준선 확인을 위한 `git stash push -u` → 기준선 실행 → `git stash pop` 과정에서 `dist/` 충돌로 stash 가 유지되었으나, `git diff stash@{0}` 로 실제 작업 내용 일치를 대조 확인한 뒤 정리했다. **작업 손실 없음.**
- 저장소 초기 상태는 clean 했고, 사용자 변경을 reset·revert 한 사례는 없다.

## 9. 최종 승인 요청

**단일 Schema 기준의 #94 소스·테스트 구현 결과와 위 미해결·실패·제외 한계를 포함한 최종 보고서 승인을 요청한다.** 전체 CMS 또는 운영 배포 준비 완료 승인이 아니다.

- 최종 승인 전에는 Issue 완료 처리·merge·push·Issue 종료를 하지 않는다.
- 원격 통합이 필요하면 브랜치·미커밋 산출물 처리·push 대상 및 Issue 종료를 구체적으로 확인한 뒤 별도 승인 범위에서 수행한다.

### 9.1 승인 결과

- **2026-11-07: 최종 결과보고서 승인 완료.** 단일 Schema 기준의 구현 결과와 §7 의 미해결 10건·잔존 실패 2건을 함께 승인 받았다.
- **아직 승인되지 않은 것**: merge, push, Issue #94 종료. 세 항목은 원격 통합 범위에 따라 별도 승인이 필요하다.
  - 이후 지시로 **Issue #94 종료만** 수행했다(2026-11-07, `completed`). merge·push는 수행하지 않았다.

## 10. 후속 CMS 재구현 인수인계 (2026-11-07 결정)

### 10.1 확정된 방향

1. **#73~#93(CMS 이전 이슈 시리즈)은 폐기**한다. CMS 재구현은 기존 이슈 번호를 재사용하지 않고 **새 이슈로 차례로 등록**해 진행한다.
2. **#94 산출물(Content·Revision)은 재사용한다.** 이미 검증 완료(테스트 70건 통과)되어 재구현의 출발점이 된다.
3. **재구현 방식은 "생성 기본 CRUD 유지 + 규칙 계층 교체"**다. 업무 규칙·제약·상태 전이·서버 소유 값 강제를 얹는 점진적 교체이며, 교체 전까지 해당 aggregate의 기존 쓰기·조회 동작은 유지된다.

### 10.2 현재 상태 스냅샷 (2026-11-07, `local/task94@1d43ae666` 기준)

| 영역 | 현재 상태 |
| --- | --- |
| DBML | v1.4, **13개 테이블**. `now_cms_cnt_media_ref` 의 헤더 주석("entity 미존재")은 실제 엔티티가 존재하므로 **오래된 주석**이며 재구현 시 정정 대상 |
| 엔티티·cmm DTO | 13개 모두 존재. **생성 기본 CRUD** 상태 |
| 도메인 규칙 구현 | **`CmsContent`·`CmsContentRevision` 2개만**(#94). 나머지 11개는 규칙 없음 |
| GraphQL SDL | `graphqlall/cms/` 13개 파일. Content/Revision 만 전용 operation 보유 |
| InterService | `CmsContentInterService` 1개(#94). 나머지 없음 |
| WebUI | 관리자 템플릿 13개, CMS GraphQL JS 29개. **Content 화면 저장 기능은 미작동**(후속 UI 과제) |
| 테스트 | CMS 70건(#94) + 관리자 서버 계약 6건. 나머지 11개 aggregate 는 테스트 없음 |
| 이벤트 | CMS 이벤트 리스너 2종은 **Spring 빈 미등록** |

### 10.3 이전 이슈 번호와의 결합 지점 (재구현 시 반드시 정리)

| # | 지점 | 처리 |
| --- | --- | --- |
| 1 | `now-mvc-server/now-admin-mvc-server/src/test/.../CmsGraphqlSchemaTest.java` | `#74~#82` operation 존재를 단언한다. 폐기된 이슈 번호에 묶인 검증이므로 재구현 사이클에 맞춰 재작성해야 한다 |
| 2 | `now-cms/GLOSSARY.md` | `#77`·`#80`·`#83` 참조 10곳. 이슈 번호 의존 서술을 재구현 결정으로 교체해야 한다 |
| 3 | `aiworks/report/2026_10/task_m100_7x_*.md`, `aiworks/working/2026_10/task_m100_7x_*.md` | 과거 이력 문서. **구현 근거로 인용하지 말 것**(해당 구현은 `7cf8bac1f` 소스 초기화로 제거됐다) |
| 4 | `now-mvc-server/.../sql/h2/init-am-data.sql` | CMS 메뉴 시드 13종. 화면 계약과 묶여 있어 화면 재작업과 함께 갱신한다 |
| 5 | `now-cm-webui` `dist/` 번들 | CMS 화면 변경 시 **재생성 금지**(기존 UI 등록 소실 위험이 확인된 이력). 원본 JS만 수정한다 |

### 10.4 새 이슈가 지켜야 할 기준 (#94에서 확립한 것)

- **계층**: `cmm` → `persistence`(SPI) → `persistence-jpa`(Entity·Repository·어댑터) → `service`(계약) → `service-default`(규칙) → `inter`/`inter-default`(공개 계약) → `graphql-service`/`-default`/`-default-controller`(+SDL) → `now-cm-webui`(최소 호환).
- **규칙 배치**: 상태 전이·소유권·포인터 소유권·서버 소유 값 강제는 `service-default` 의 가드 계층(`CmsContentGuard`)에 모은다. persistence 계층은 저장만 담당한다.
- **검증**: 계층별 최소 검증 + 통합(동시성·원자성) + 계약(SDL↔컨트롤러). 도메인 규칙은 단위 테스트, 제약·동시성은 실제 DB 통합 테스트로 분리한다.
- **금지**: `:now-cm:now-cm-gen:test` 전체 실행, 루트 `build`/`test`, GenTest 재실행, `now-cm-webui` `dist/` 재생성.

### 10.5 브랜치 상태

- `local/task94` — **미push·미merge** (로컬 전용). 커밋 10건: `8dfd3401f`, `af62038c4`, `9e2a67b58`, `22ac7e166`, `056a35470`, `2c299fe90`, `78b789a0c`, `e6bbdf8a2`, `c96cb9851`, `1d43ae666`.
- **다음 이슈가 시작하기 전에 통합 방식(merge·push)을 결정해야 한다.** 미통합 상태로 새 이슈를 시작하면 작업 브랜치가 분기된 상태가 된다.
