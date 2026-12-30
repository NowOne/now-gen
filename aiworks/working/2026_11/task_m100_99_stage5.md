# CMS 콘텐츠 워크플로우·리뷰 이력 구현 Stage 5 완료보고서

## 1. 작업 식별·승인 상태

- 이슈: [#99](https://github.com/NowOne/now-msa/issues/99) `[CMS] 콘텐츠 워크플로우·리뷰 이력 구현`
- 마일스톤: GitHub `V1.0.0` (플랫폼 번호 2), 문서 식별자 `m100`
- 브랜치: `local/task99`
- 이번 Stage: **Stage 5 — 통합·회귀·문서 현행화**
- 승인 근거: 사용자 대화 메시지 `승인` (2026-11-07) → `모두 승인` (2026-11-07)
- 시스템 날짜: `2026-11-07` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261107`

## 2. Stage 목표

전체 회귀를 돌리고 `now-cms/GLOSSARY.md` 를 현행 계약에 맞추고, 최종 결과보고서를 작성한다.

## 3. 변경 내용

### 3.1 `now-cms/GLOSSARY.md` 현행화

| 절 | 변경 |
| --- | --- |
| §5.2 | 리뷰 축이 일반 전이 맵과 **별개**의 엄격한 맵으로 구현됨을 명시 |
| §5.5.1 (신규) | 리뷰 액션의 구현 계약 — 규칙 맵·검증 위치·실행 경로·전이 구현·원자성·insert-only·조회·영속성·권한 경로 |
| §9.2 | 리뷰 조회 `cmsContent.reviews(cntOid)`, 리뷰 Mutation 3종의 `request: CmsContentReviewRequest!` 계약, 리뷰 이력 Mutation 루트 부재(리비전과 동일 처리)를 명시 |
| §13.2 | #99가 수행한 검증 범위를 6개 축으로 추가(규칙·전이·원자성·동시성·insert-only·공개 계약·DBML 대응) |
| §14 | 10번(`item_status`) 사실 정정, 11번(`hrGroup`) **해소** 표시, 12번에 리뷰 리스너 추가, 15~18번 신규(역할 권한·이력 탭 필터·운영 DDL·GraphQL E2E) |
| §15 | 33~36번 신규 설계 질문 4건 |

### 3.2 최종 결과보고서

`aiworks/report/2026_11/task_m100_99_report.md` 작성.

### 3.3 오늘 할 일 갱신

`aiworks/todos/2026_11/todo_20261107.md` 의 #99 행 갱신.

## 4. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `graphify update .` | **PASS** | 40,945 nodes · 103,125 edges · 2,436 communities. `graphify-out` 은 git 비추적이라 커밋 대상 없음 |
| `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-inter-default:test` | **PASS** | now-cms 5모듈 **113건 통과 / 실패 0** |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests "…CmsContentGraphQlContractTest" --tests "…CmsGraphqlSchemaTest"` | **기준선 유지** | 계약 **11건 통과 / 실패 0**. 스키마 **3건 통과 · 1건 실패**(첫 누락 `resolve`, #101~#106 operation 부재) |
| `node scripts/export-cms-queries.cjs` | **PASS** | exit 0, 등록 쿼리 **81건** |
| `node .opencode/skills/dbml-gen/scripts/dbml-sync.mjs diff --table <CMS 13개>` | **PASS** | CMS 11개 테이블 `OK DBML and GenTest declarations agree`. `now_cms_taxon`·`now_cms_board` 는 **기존 드리프트**(타입/길이, #85·#87 유래)로 범위 밖 |
| `git diff --check` | **PASS** | 공백 오류 0건 |
| `git status --short` | **PASS** | 변경 파일이 Stage 5 대상(문서 3개)뿐. `dist/` 재생성 없음, `graphify-out` 비추적 |

- **미실행**: 관리자 서버 기동 E2E(#108), 브라우저 E2E(#107), DDL 적용, GenTest 실행(금지), `:now-cm:now-cm-gen:test` 전체(금지), 루트 `build`/`test`(금지).

## 5. 최종 누적 결과

| 항목 | 값 |
| --- | --- |
| 커밋 | **9건** (`9d1961808` 기준) |
| 변경 파일 | **38개** (소스·리소스 30 + 문서 8) |
| 코드 변화 | +2,937 / −156 |
| now-cms 테스트 | **113건 통과 / 실패 0** (착수 시점 81건, 신규 32건) |
| 관리자 서버 계약 테스트 | **11건 통과 / 실패 0** (착수 시점 7건, 신규 4건) |
| 관리자 서버 스키마 테스트 | 잔존 실패 **2건 → 1건** |
| 등록 CMS 쿼리 | 79건 → **81건** |
| DBML | `cms.dbml` v1.4 → **v1.5** (2줄 추가) |
| graphify | 40,945 nodes |

## 6. 변경 파일 (3개)

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/GLOSSARY.md` | §5.2 · §5.5.1(신규) · §9.2 · §13.2 · §14 · §15 현행화 |
| `aiworks/report/2026_11/task_m100_99_report.md` | **신규** — 최종 결과보고서 |
| `aiworks/todos/2026_11/todo_20261107.md` | #99 행 갱신 |

## 7. 위험·미해결 사항

1. **관리자 서버 스키마 테스트 잔존 1건** — `cmsSchema_shouldDeclareContentDomainOperations` 가 `resolve`(#76 라우팅)에서 멈춘다. #101~#106 에서 해소된다.
2. **미해결 8건** — 최종 보고서 §8 참조(역할 권한·이력 탭 필터·이벤트 리스너 미등록·`item_status` DDL 갭·브라우저 E2E·운영 DDL 반영·단건/목록 비대칭·`get(oid)` 소유권).
3. **CMS 13개 중 2개 테이블의 기존 DBML↔GenTest 드리프트** — `now_cms_taxon`(타입·길이), `now_cms_board`(타입). #85·#87 유래의 기존 문제이며 범위 밖이다.
4. **관리자 화면 브라우저 E2E 미수행** — 쿼리 등록과 응답 형태 대조까지만 확인했다.

## 8. Skill Router 결과

```yaml
phase: FINAL_REVIEW
issue: 99
milestone: m100
classification:
  taskTypes: [NEW_FEATURE, ARCHITECTURE, TEST, DOCUMENTATION]
  risk: HIGH
  rationale: '이슈 위험도 HIGH 유지'
approvedScope: 'Stage 5 — GLOSSARY 현행화 · 최종 보고서 · todo 갱신 · graphify update'
selectedSkills:
  - name: code-review
    phase: FINAL_REVIEW
    reason: '누락·회귀·설계 정합성 점검'
    verifiedInstalled: true
  - name: verification-planning
    phase: FINAL_REVIEW
    reason: '전체 회귀와 기준선 대조'
    verifiedInstalled: true
  - name: hyper-waterfall
    phase: FINAL_REVIEW
    reason: '최종 보고서와 승인 요청'
    verifiedInstalled: true
requiredChecks:
  - 'now-cms 113건 통과'
  - '관리자 서버 계약 11건 통과'
  - '잔존 실패 1건 확인'
  - 'export 81건, dbml-sync CMS 11/13 일치'
  - 'graphify update 완료'
approvalGate: FINAL_APPROVAL
missingSkills: []
notes:
  - 'Router 출력은 제안이며 승인 증거가 아님'
```

## 9. 다음 단계 진입 조건

- 최종 보고서 승인 (`FINAL_APPROVED`)
- 별도 승인 후 `local/task99` → `local/devel` → `devel` → `origin/devel` 통합·push
- Issue #99 종료

## 10. 이번 Stage 결과 및 요청할 승인

- **수행**: `now-cms/GLOSSARY.md` 6개 절 현행화(§5.5.1 신규 포함), 최종 결과보고서 작성, todo 갱신, `graphify update .` 실행, 전체 회귀·기준선 대조.
- **검증**: now-cms **113건 통과**, 관리자 서버 계약 **11건 통과**, 스키마 **3건 통과 1건 실패**(기준선), `export-cms-queries` 81건, `dbml-sync` CMS 11/13 일치, `graphify update` 40,945 nodes, `git diff --check` PASS.
- **미실행**: 브라우저 E2E, 관리자 서버 기동 E2E, DDL 적용, GenTest 실행, 커밋·push·merge·Issue 종료.
- **현재 상태**: `FINAL_REPORT_DRAFTED`.

### 요청할 승인

1. **최종 결과보고서 승인** — `aiworks/report/2026_11/task_m100_99_report.md` 를 승인해 주십시오.
2. **merge·push·Issue #99 종료 허용 범위 지정** — `local/task99` → `local/devel` → `devel` → `git push origin devel` 순서가 기본안입니다. Issue #99 는 `gh issue close 99 --reason completed` + 최종 코멘트(구현·검증·잔여 한계·통합 상태)입니다.
