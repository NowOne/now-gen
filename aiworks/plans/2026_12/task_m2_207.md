---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_207.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #207 수행계획서 v1 — REST 요청 암호 정책을 서버에서 강제

## 1. 기준과 승인 상태

- 2026-12-06 · `github:NowOne/now-msa#207` · `m2`(V1.0.0) · 담당자 `NowOne`.
- `local/task207` / `../wt/task207/now-msa` / 기준 `71f46f1a29c656e7c4eb8579a02fdd5fec9aacac`.
- `HIGH` / `SECURITY`, `BUG_FIX`, `TEST`. 공통 모듈의 암호화 계약이므로 수행·구현계획서를 분리한다. 이 문서의 Stage 범위는 승인 대기 중이다.
- `AGENTS.md`, `now-cm/AGENTS.md`, `docs/manual/architecture.md`, `docs/manual/source-generation-workflow.md`, `GLOSSARY-MAP.md`를 참조했다. `now-cm/GLOSSARY.md`는 없다. 원본 Worktree의 기존 Graphify 탐색 결과를 참고했으며 작업 Worktree에는 그래프가 없어 Git·소스로 확인했다. 원본의 미추적 평가는 변경하거나 작업 Worktree에 복사하지 않았다.

## 2. 목표와 기본 정책안

`AbstractHttpDataCryptoService.decryptParameter`에서 REST 암호화 요청에 대해 서버가 허용하는 인증 암호 정책을 강제한다. 범용 `CryptoService`, GraphQL 암호화 계약 및 사용자 인증·인가를 바꾸지 않는다.

기본안은 기존 REST 기본값인 `ARIA_GCM_NOPAD`와 호환용 `AES_GCM_NOPAD`를 서버 허용 목록으로 제한하고, 선택값이 없는 기존 요청의 기본 모드는 유지하는 것이다. 인증 암호의 태그 검증을 유지하고 기존 별도 MAC이 제공되는 경우 그 검증 계약도 보존한다. 정책에 없는 값은 처리하지 않는다. 정상 클라이언트 계약이 이 기본안으로 보존되지 않으면 범위를 임의로 확대하지 않고 중단한다. 이 정책안은 구현계획의 상세 설계나 승인에 갈음하지 않는다.

## 3. 수락 조건

1. 서버가 허용한 인증 암호 정책만 REST 경계에서 적용되고, 정책 밖 요청의 실패 처리가 일관된다.
2. 저장소에서 확인할 수 있는 호출자와 기존 기본값의 호환성을 근거와 함께 기록한다. 확인할 수 없는 외부 소비자는 명시하고, 필요한 전환 절차를 보고한다.
3. 임시 키와 로컬 테스트 대역으로 정상 REST 왕복과 정책 검증을 확인한다. 기존 GraphQL 왕복을 별도 회귀 확인한다.
4. 운영 키·서비스·DB, 원격 호출, 인증·인가 변경, 암호 공용 모듈 변경 없이 대상 모듈 테스트·빌드와 코드 검토로 검증한다.

## 4. 단계와 검증

| Stage | 작업 | 통과 기준 |
|---|---|---|
| 1 | 호환성 근거 및 정상 REST 계약을 고정한다. Servlet 테스트 런타임에 필요한 경우 기존 버전의 모듈 의존성만 사용한다. | 기존 기본 모드와 승인 후보의 정상 왕복을 임시 키로 확인한다. 실제 모듈 테스트가 1건 이상 실행되고 실패 0건이어야 한다. |
| 2 | REST 서버 허용 정책을 구현하고 방어 계약을 검증한다. | 정책 허용·거부, 인증 태그 검증 및 기존 MAC 검증 계약이 테스트로 확인된다. Stage 1 회귀 실패 0건. |
| 3 | GraphQL 회귀 테스트를 추가하고 호환성·전환 조건을 정리한다. | 대상 범위 최종 빌드·Spotless·전체 모듈 계약 테스트 통과. 보고서에 실제 증거, 미검증 소비자 및 롤백 범위를 기록한다. |

기준선: 해당 Worktree에서 `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain --dry-run`과 같은 명령의 `--dry-run` 없는 빌드 모두 종료 `0`. 실행 계획에 생성/게시 작업이 없었고 실제 빌드는 24개 태스크 실행, 컴파일·Spotless 통과, 테스트 `NO-SOURCE`(0건)였다. 근거: 로컬 임시 로그 `task207-baseline-dry.log`, `task207-baseline-build.log`. Stage 검증도 이 프로젝트에 한정하고 모듈 테스트 XML 건수·실패 및 실제 명령·종료 코드를 보관한다.

검증 결과는 Orchestrator가 확인한다. 운영 프록시·클라이언트, 실제 운영 키, 전체 저장소 테스트 및 생성 테스트는 사용하지 않는다. 소스 변경 뒤에는 프로젝트 규정에 따라 HTML 없이 Graphify를 갱신하되 생성 파일을 Stage 커밋에 포함하지 않는다. 그래프 갱신의 실패·부재는 근거를 기록하고 Batch 강제 중단 규칙을 적용한다.

## 5. 예상 영향 범위 — 허용 파일 목록

- `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/abst/AbstractHttpDataCryptoService.java`
- `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/http/service/abst/AbstractHttpDataCryptoServiceTest.java`
- `now-cm/now-cm-webmvc/build.gradle` — 필요 시 테스트 런타임에 기존 Servlet API 버전 연결만 허용.
- `aiworks/todos/2026_12/todo_20261206.md`
- `aiworks/plans/2026_12/task_m2_207.md`, `aiworks/plans/2026_12/task_m2_207_impl.md`
- `aiworks/working/2026_12/task_m2_207_stage1.md`, `aiworks/working/2026_12/task_m2_207_stage2.md`, `aiworks/working/2026_12/task_m2_207_stage3.md`
- `aiworks/report/2026_12/task_m2_207_report.md`
- `.scratch/workflow/state/task_github_207.md` — Git에서 제외된 실행 상태.

공개 API 시그니처, DB·DBML, 공용 암호 모듈, GraphQL 운영 소스, 관리자 서버·프런트 설정, 의존성 버전은 범위 밖이다. Stage 단위 로컬 커밋이 추적·롤백 단위이며 실제 롤백은 별도 승인한다.

## 6. 진행 및 중단

수행계획 승인 후 구현계획을 작성하고, 구현계획 명시 승인까지 소스 수정이나 커밋을 하지 않는다. Batch 자동 진행의 전제는 승인 범위, 검증 종료 0, 실패·회귀 0건, 허용 파일 준수, Stage 커밋 완료다. Batch 강제 중단 조건에 해당하면 다음 Stage로 가지 않고 상태와 근거를 남긴다. 구현이 끝나도 최종 승인, 통합(merge·push), Issue 종료는 별도 승인 대상이다.
