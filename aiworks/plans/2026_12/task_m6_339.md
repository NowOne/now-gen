---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_339.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DB·DDL, 소스 변경·생성, 원본 삭제, 이슈 조작, push/merge'
---
# #339 S0 기존 구현 분석과 복원 기준

[공식 이슈](https://github.com/NowOne/now-msa/issues/339) · 마일스톤 6 · local/task339 · 기준 18bd09eab · Standard MEDIUM. 채팅에서 “승인해. #339 전체 작업 진행해줘. batch  모드”로 계획·기록·시험·단계 커밋을 승인했다. 예산은 기본값이다.

## 1 허용 파일

aiworks 아래 plans/2026_12/task_m6_339.md, todos/2026_12/todo_20261219.md, working/2026_12/task_m6_339_{stage1,stage2,verify}.md, report/2026_12/task_m6_339_report.md 및 무시된 .scratch/workflow/state/task_github_339.md. 시험 도구와 원시 기록은 build/339 아래에 격리하고 재현 절차와 익명 시험 결과를 보고서에 보존한다.

## 2 검사와 복원

1. S0-01은 설계 ID 37개와 최초 경로 535개를 Git 트리와 양방향 대조한다. 소비자, 담당 S, 판정, SHA, 미검증 범위 누락과 중복은 0건이어야 한다. M9 기본 5/6, 보류와 조건부, M10 미완료를 분리한다. 폐기는 호출부와 대안을 기록한다.
2. S0-02는 #332의 보존본을 읽기 전용으로 사용한다. 같은 H2 시험 자료·회사·계정으로 기본 → 선택 → 기본을 루트와 /nowjs-check에서 실행한다. MVC·A2UI·선택 앱 직접 진입과 메뉴 재진입의 선택, 조회 ID·건수·요청 수, 로그인·자산과 SHA-256을 비교한다. 표본 6/1과 서버 관찰을 구분하고 실패 조합은 원인과 재개 조건을 적는다. 제품 변경이 없어 기록만 교정한다.
3. 각 단계 git diff --cached --check, python -B scripts/check-docs.py, python -B scripts/quality/waterfall.py stage --base 18bd09eab370eb0b8fdcaea47c7294f782152e64. 문서만 변경하므로 도메인 없음. baseline/final/report 적용 여부도 확인한다. 회귀는 같은 문서 검사와 복원 전후 조회 비교다. 구현 변경이 없어 RED/GREEN 및 Graphify 갱신은 생략한다.
4. 독립 verify FINAL에서 두 단계 누적 diff, ID·경로 집계, JAR 해시·브라우저 기록과 복원 결과, 위 검사 및 범위를 검토하고 §1의 verify 파일에 남긴다. 최종 승인은 별도다.
