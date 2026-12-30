---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_206_v4.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v4 — #206 기록 보존을 위한 파일 예산 조정

[v1](task_m2_206.md), [v2](task_m2_206_v2.md), [v3](task_m2_206_v3.md)의 예산 변경분이다. 누적 파일 32개에는 1~3단계 커밋의 26개와 남은 Stage 4 파일 6개가 포함된다. 변경 내역을 삭제하지 않고 개정 문서 2개와 최종 보고서 1개를 남기기 위해 파일 상한만 30에서 35로 변경한다. 기존 120분 실행 예산과 6커밋 상한은 초기화하거나 늘리지 않는다.

## 5. 허용 파일 목록

- v1~v3 §5의 기존 목록을 모두 유지한다. 소스·테스트·설정의 추가 변경은 허용하지 않는다.
- 관리 산출물에 이 파일과 `aiworks/plans/2026_12/task_m2_206_impl_v4.md`, `aiworks/report/2026_12/task_m2_206_report_v4.md`를 추가한다. 기존 중단 보고서는 그대로 보존한다.
- 기존에 승인된 Stage 1~3은 재개하지 않는다. 남은 Stage 4는 기존 검증 근거와 범위를 다시 대조한 뒤 이미 승인된 변경만 로컬 커밋한다. 최종 결과 승인, 통합(merge·push) 및 Issue 종료를 별도로 요청한다.
