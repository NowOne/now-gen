---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m0_322.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영·공유 DB, 제품·번들 소스 수정, 업무 쓰기, 이슈 변경, push/merge'
---

# #322 HR 세 화면의 읽기 기준 고정 · Standard MEDIUM

## 1. 허용 범위

[전체 #320](https://github.com/NowOne/now-msa/issues/320)과 [#322](https://github.com/NowOne/now-msa/issues/322) 원문·댓글은 2026-12-18 02:34 KST 조회해 상태 파일에 보관했다. #321 통합 512b8f4fb1c60c458a1f4558d36254aac7f1531e 기준이다. 기준 JAR을 실행해 조회 결과와 차이를 기록한다. 계약·서버·DB·화면·기존 테스트는 보존한다.

- 관리 파일은 이 계획, `aiworks/todos/2026_12/todo_20261218.md`, `aiworks/.scratch/workflow/state/task_github_322.md`, `aiworks/working/2026_12/task_m0_322_stage1.md`, `aiworks/working/2026_12/task_m0_322_stage2.md`, `aiworks/working/2026_12/task_m0_322_verify.md`, `aiworks/report/2026_12/task_m0_322_report.md`다.
- 결과는 `docs/reference/now-js-hr-baseline.md`와 `docs/manual/webui/now-js-migration.md`의 연결, `aiworks/working/2026_12/task_m0_322/`의 재현용 Fixture 실행기·Gradle 초기화·브라우저 검사 및 비식별 결과로 한정한다. 재현은 격리된 build 아래 복사한 JAR, 테스트 출력과 임시 H2만 사용한다. 인증 정보, 원본 응답과 개인 데이터는 보관하지 않는다.
- 조건을 충족하지 못하면 후속 전환을 보류한다. 복원은 시험 프로세스를 종료하고 표본 인자 없는 기본 JAR을 확인한다. 단계별 커밋을 복원 단위로 둔다.

## 2. 순서와 검증

1. 기본·선택 JAR의 SHA256과 자산, 과거 빌드 후 제품 변경 여부를 확인한다. `python -B project-test e2e hr --offline`와 `python -B project-test e2e a2ui --offline`을 별개로 실행하고 실제 검사 수와 잔존 실패를 기록한다.
2. 실제 선택 JAR에서 동일한 H2 HR·관리 계정·한국어 조건으로 세 화면의 GET, 메뉴 AJAX 지원, 초기·선택·검색·빈 목록·해제·재진입과 제한 계정 거부를 확인한다. 연구소 6명과 직무 1명의 소속 ID 집합·총건수, 부서·사용자·직무 키, 요청 수·표시와 미지원 차이를 비교한다. 기본 JAR 복귀, 문서 검사와 근거 대조까지 수행한다.

문서·격리 조사이므로 제품 품질 도메인 변경은 없다. `python -B scripts/quality/waterfall.py baseline|stage|final|report --base 512b8f4fb1c60c458a1f4558d36254aac7f1531e --offline`을 각 시점에 적용하고 대상이 없으면 위 실제 검사를 적용한다. 신규 제품 구현은 없다. 별도 검증자는 FINAL에서 원문·댓글, 전체 변경, 실행 전후 커밋·트리를 확인하고 두 E2E 및 동일 JAR의 비교·거부·재진입·기본 복귀를 독립 실행한다. 증거와 판정은 `aiworks/working/2026_12/task_m0_322_verify.md` 한 건에 기록한다. PASS 후 최종 보고와 승인을 요청한다.
