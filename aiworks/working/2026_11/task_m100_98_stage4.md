# CMS 콘텐츠 DTO 평탄화 및 add/edit 계약 복구 Stage 4 완료보고서

## 1. 작업 식별·승인 상태

| 항목 | 내용 |
| --- | --- |
| Issue | [#98](https://github.com/NowOne/now-msa/issues/98) `[CMS] 콘텐츠 DTO 평탄화 및 add/edit 계약 복구` |
| 마일스톤 | GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100` |
| 작업 브랜치 | `local/task98` (HEAD `e7ea62ba2` 기준) |
| 현재 단계 | `STAGE_IMPLEMENTING` (stage 4) → 완료 후 `STAGE_REVIEW_PENDING` |
| 승인 상태 | 수행계획 v1 · 구현계획 v1 · Stage 1~3 · **Stage 4 소스 수정·커밋 허용** 모두 APPROVED |
| 이전 커밋 | `6700172ee` (S1) · `0c3633ebb` (S2) · `e7ea62ba2` (S3) |

## 2. Stage 목표

전체 회귀를 다시 돌려 회귀가 없음을 확정하고, `now-cms/GLOSSARY.md` 를 현행 계약에 맞게 현행화하며, 최종 결과보고서를 작성한다.

## 3. 구현계획서 대비 단계 수 조정

| 계획서 | 실제로 실행한 단계 | 비고 |
| --- | --- | --- |
| Stage 1 DTO 경계 정합 | **Stage 1** | 동일 |
| Stage 2 쓰기 경로 | **Stage 2** | 동일 |
| Stage 3 읽기 경로 | **Stage 3** (읽기 경로 + GraphQL 계약 교체로 확장) | SDL 과 리졸버가 반드시 함께 바뀌어야 하므로 분리하면 스키마가 어긋난다 |
| Stage 4 GraphQL 계약 교체 + UI | ↑ Stage 3 에 흡수 | — |
| Stage 5 통합·회귀·문서 | **Stage 4** | 동일 |

실행 단계 수는 **4단계**다. 분리할 수 없었던 2개 Stage 를 하나로 묶은 것이며, 단계 수 조정은 각 단계 종료 시 빌드·테스트가 green 이라는 원칙을 지키기 위한 것이다.

## 4. 회귀 검증 결과

### 4.1 now-cms 전체 (5개 모듈)

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 03:20 | `:now-cms:now-cms-cmm:test` `:now-cms:now-cms-persistence-jpa:test` `:now-cms:now-cms-service-default:test` `:now-cms:now-cms-graphql-service-default-controller:test` `:now-cms:now-cms-inter-default:test` `--rerun-tasks` | **BUILD SUCCESSFUL (1m 44s) — 81건 통과, 실패 0** |

| 테스트 클래스 | 건수 | 실패 |
| --- | --- | --- |
| `CmsContentDtoTest` | 5 | 0 |
| `CmsContentAdapterRepositoryTest` | 4 | 0 |
| `CmsContentRepositoryLockTest` | 3 | 0 |
| `CmsContentRevisionConstraintTest` | 6 | 0 |
| `CmsContentSchemaBaselineTest` | 3 | 0 |
| `CmsContentGuardTest` | 5 | 0 |
| `CmsContentTransactionIntegrationTest` | 6 | 0 |
| `DefaultCmsContentRevisionServiceTest` | 6 | 0 |
| `DefaultCmsContentServiceTest` | 22 | 0 |
| `CmsContentGqlControllerTest` | 14 | 0 |
| `DefaultCmsContentInterServiceTest` | 7 | 0 |
| **합계** | **81** | **0** |

기준선 70건 → 81건 (신규 11건). **회귀 0건.**

### 4.2 관리자 서버 계약·스키마 테스트

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 03:24 | `:now-admin-mvc-server:test --tests CmsContentGraphQlContractTest --tests CmsGraphqlSchemaTest` | 11건 중 2건 실패 — **기준선과 동일** |

| 테스트 | 결과 | 사유 |
| --- | --- | --- |
| `CmsContentGraphQlContractTest` | **7건 통과** | SDL↔컨트롤러 1:1 대응, `add`/`edit` 입력에 9개 필드, 구형 타입 제거 |
| `CmsGraphqlSchemaTest.webuiQueries_shouldValidateAgainstCmsSchema` | **실패(기준선 동일)** | hrGroup 미정의 쿼리 4건(`changeParentOrderCmsBoard` `changeUseYnCmsBoard` `changeParentOrderCmsTaxon` `changeUseYnCmsTaxon`). Board/Taxon/HR 영역이며 범위 밖 |
| `CmsGraphqlSchemaTest.cmsSchema_shouldDeclareContentDomainOperations` | **실패(기준선 동일)** | 첫 누락 `submitReview`(#75 계열). #98 이 추가한 `add(input: CmsContentInput!)` / `edit(input: CmsContentInput!)` 단언은 **루프 전에 배치되어 통과** |

**신규 실패 0건.** 이 테스트를 축소해 통과시키지 않았다.

### 4.3 UI 쿼리·부작용

| 시각 | 명령 | 결과 |
| --- | --- | --- |
| 2026-11-07 03:24 | `node scripts/export-cms-queries.cjs` | exit 0, 등록 쿼리 **79건** (변경 없음) |
| 2026-11-07 03:24 | `git checkout -- .../nowjs/2.0.0/dist/js/` | 관리자 서버 테스트가 재생성한 `dist/js/nowjs.*.min.js` 8개 **HEAD 복원** |
| 2026-11-07 03:26 | `graphify update .` | exit 0 — **40,605 nodes**, 102,290 edges, 2,467 communities (`graphify-out/` 은 git 비추적이라 커밋 대상 아님) |
| 2026-11-07 03:26 | `git diff --check` | PASS (exit 0) |

## 5. `now-cms/GLOSSARY.md` 현행화

| 절 | 변경 |
| --- | --- |
| **§5.2.1** 콘텐츠 저장 경로 | 저장 진입점을 `CmsContent.DraftInput`/`DraftDTO` → **단일 `CmsContent.DTO`** 로 변경. 충돌 필드(`cntTitle`/`cntSummary`)와 제외 필드(`versionNo`/`cntOid`)의 사유를 명시. 동시 수정 충돌 키를 `expectedDraftRevOid` → **`draftRevOid`(기대값)** 로 변경. **본문 채움 범위**(단건=draft 채움 / 목록=미채움 / 공개=live)를 신설 |
| **§9.1** InterService | 읽기 **4종 → 5종**(`getLiveContent` 추가). 쓰기 capability 설명에서 `saveWithRevision` → `add`/`edit` |
| **§9.2** GraphQL | 저장 Mutation을 `add(input: CmsContentInput!)` / `edit(input: CmsContentInput!)` 로 변경. `draftRevOid` 규칙(최초 저장 존재 시 거부 / 수정 기대값) 명시. 서버 소유 값 거부 목록에서 `cnt_oid` 제거(해당 필드 자체가 없음) |
| **§13.2** 기능별 최소 검증 | **#98 검증 범위 절** 신설 — 단일 DTO 저장 경로·읽기 경로·DTO 경계 불변·공개 계약 교체·관리자 화면 E2E 미수행 명시 |
| **§14** 확인된 계약 공백 | 9번(관리자 화면 저장 기능 미작동)을 **해소 표시**. 13번(`get(oid)` 소유권 검사 없음)·14번(단건/목록 본문 채움 비대칭) **신규 2건 추가** |
| **§15** 미확정 설계 질문 | 2-2번(DTO 평탄화 범위)·2-3번(단건/목록 채움 비대칭 유지) **신규 추가** |

## 6. 변경 파일

| 파일 | 변경 |
| --- | --- |
| `now-cms/GLOSSARY.md` | §5.2.1 · §9.1 · §9.2 · §13.2 · §14 · §15 현행화 |
| `aiworks/working/2026_11/task_m100_98_stage4.md` | 본 보고서 (신규) |
| `aiworks/report/2026_11/task_m100_98_report.md` | 최종 결과보고서 (신규) |
| `aiworks/todos/2026_11/todo_20261107.md` | #98 행 갱신 |

## 7. 위험·미해결 사항

1. **관리자 화면 실제 E2E 미수행**: `addCmsContent` / `editCmsContent` 등록과 SDL 계약은 확인했지만, 로그인된 브라우저 세션을 통한 실제 저장 동작은 검증하지 않았다.
2. **`get(oid)` 소유권 검사 없음**: 공통 베이스 경로라 CMS만 다르게 하지 않았다. 운영 검증 대상(GLOSSARY §14 13번).
3. **단건/목록 본문 채움 비대칭**: 같은 DTO 타입이 조회 경로에 따라 다른 필드 집합을 갖는다(GLOSSARY §14 14번).
4. **관리자 서버 스키마 테스트 기존 실패 2건**: #75~#82 operation 부재와 hrGroup 스키마 부재. 범위 밖.
5. **미해결 (이번 Stage 범위 밖)**: `item_status` NOT NULL 갭(`now-cm` 공통) · 이벤트 리스너 빈 등록 · `CmsGraphqlSchemaTest` 의 #75~#82 단언 정리(폐기된 이슈 번호) · `GLOSSARY.md` 의 #77·#80·#83 참조 정리 · 목록 조회의 본문 채우기.

## 8. Skill Router 결과

```yaml
phase: FINAL_REVIEW
classification:
  taskTypes: [TEST, DOCUMENTATION]
  risk: MEDIUM
  rationale: '회귀 검증과 문서 현행화. 소스 동작 변경 없음'
selectedSkills:
  - name: code-review
    phase: FINAL_REVIEW
    reason: '공개 계약 변경 누락·구형 잔존·문서 불일치 최종 검토'
    verifiedInstalled: true
  - name: verification-planning
    phase: FINAL_REVIEW
    reason: '회귀 판정 기준(81건 통과·잔존 실패 2건 기준선 동일) 확정'
    verifiedInstalled: true
requiredChecks:
  - 'now-cms 5개 모듈 81건 통과'
  - '관리자 서버 계약 7건 통과 + 잔존 실패 2건 기준선 동일'
  - 'export-cms-queries 79건 정상'
  - 'graphify update 완료'
  - 'GLOSSARY 6개 절 현행화'
approvalGate: FINAL_APPROVAL
missingSkills: []
notes:
  - 'Router 출력은 제안이며 승인 증거가 아님'
```

## 9. 다음 단계 진입 조건

최종 승인(`FINAL_APPROVED`)을 받으면 통합(merge·push)과 Issue 종료는 **별도 승인 범위**다.

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: now-cms 전체 81건 회귀 재실행 · 관리자 서버 계약·스키마 테스트 · `export-cms-queries` · `graphify update .` · `now-cms/GLOSSARY.md` 6개 절 현행화(§5.2.1 · §9.1 · §9.2 · §13.2 · §14 · §15) · 최종 결과보고서 작성.
- **검증**: now-cms **81건 통과, 실패 0**. 관리자 서버 계약 **7건 통과**, 스키마 **잔존 실패 2건은 기준선과 동일**(신규 실패 0건). `export-cms-queries` 79건. `graphify update .` 40,605 nodes. `dist/` 8개 HEAD 복원. `git diff --check` PASS.
- **미실행**: 관리자 화면 브라우저 E2E, push·merge·Issue 종료.
- **현재 상태**: `STAGE_REVIEW_PENDING` (최종 보고서 초안 완료).

### 요청할 승인

1. **Stage 4 결과 및 최종 결과보고서 승인** — `aiworks/report/2026_11/task_m100_98_report.md` 를 검토해 주십시오.
2. **merge·push·Issue 종료 여부 결정** — 별도 승인 범위입니다. 진행하려면 대상 브랜치와 범위를 지정해 주십시오.
