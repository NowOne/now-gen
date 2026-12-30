---
provider: github
project: NowOne/now-msa
issue: 232
milestone: m2
version: 3
risk: HIGH
status: TASK_PLAN_APPROVED
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_232_v3.md §5 허용 파일 목록'
  budget:
    max_minutes: 15
    max_files: 30
    max_commits: 6
  forbidden: '구현·테스트·Graphify 재실행 · Issue 조작 · push/merge · 삭제 · 의존성 변경 · 자동 포맷'
---

# #232 v3 — 최종 문서 정리 추가예산 승인 계약

## 1. 명시적 승인 근거
사용자 최신 `승인`은 직전의 “승인 확인 시점부터 문서 정리 예산 15분 추가, 최종 상태·보고서·todo·최종 문서 커밋만 수행” 요청에 대한 응답이다. 확인 시각은 `2026-12-10T16:04:19+0900`, 이번 승인 창 종료는 `16:19:19+0900`이다.

## 2. 예산·이력 보존
기존 120분 창 `11:29:58~13:29:58+0900`의 만료 사실을 보존한다. 이번 15분은 별도 승인 창이며 기존 시간을 소급 연장하거나 135분 연속 예산·새 120분으로 기록하지 않는다. 파일 30개·커밋 6개 상한은 기존 작업의 누적 Git 기준을 유지한다.

## 3. 허용 작업·상태 전이
기존 검증·리뷰·Stage 3 커밋 `f06d502a9a80f980d79bb812c5f13c1f3d47c2f3`의 근거와 게이트를 확인해 Stage 3 자동 승인 기록을 마치고 `FINAL_REPORT_DRAFTED`로 이동한다. 최종 보고·todo·상태를 정리하고 최종 문서 커밋만 수행한다. `approved_stages: 1-3`은 기존 단계 승인 이력이며 이번 창에서 단계 구현·검증을 재실행하지 않는다.

## 4. 변경하지 않는 계약
v1/v2 수행·구현계획, 테스트 소스·수락 기준, 전체 144건·V5·V6 및 두 축 리뷰의 기존 증거는 변경하지 않는다. 새 구현이 없으므로 구현계획 v3 신설·구현 승인 재요청은 불필요하다. 코드·빌드·의존성 불변 조건에서만 기존 증거를 재사용한다.

## 5. 허용 파일 목록
- `aiworks/plans/2026_12/task_m2_232_v3.md`
- `aiworks/report/2026_12/task_m2_232_report.md`
- `aiworks/todos/2026_12/todo_20261210.md`
- `.scratch/workflow/state/task_github_232.md`

## 6. 중단·최종 승인
이번 창 또는 누적 상한 초과·범위 이탈·증거 불일치 시 BLOCKED로 중단한다. 원본 저장소·소스 수정, 테스트·Gradle·Graphify 재실행, Issue·push·merge·삭제·의존성 변경·자동 포맷은 금지한다. `final_report`·`issue_close`는 PENDING이며 이 계약은 사용자 최종 결과 승인이나 통합 승인이 아니다.
