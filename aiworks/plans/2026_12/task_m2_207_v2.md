---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_207_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #207 수행계획서 v2 — Stage 1 테스트 의존성 범위 보완

이 문서는 [수행계획서 v1](task_m2_207.md)을 유지하고 승인된 변경만 덧붙인다. 2026-12-06 15:22 KST, 작업지시자의 “승인” 답변으로 기존 `now-cm-crypto-bc` 테스트 전용 연결과 Stage 1~3 Batch 재개를 확인했다. 기존 Stage·수락 기준·예산·중단 조건은 그대로다.

## 5. 허용 파일 목록

v1 §5의 파일 목록을 유지하고 다음 범위만 추가한다.

- `now-cm/now-cm-webmvc/build.gradle`: 기존 Servlet API 연결 외에 `testImplementation project(':now-cm:now-cm-crypto-bc')` 한정 허용. 운영 의존성·버전·제공 모듈 소스 변경은 금지한다.
- `aiworks/plans/2026_12/task_m2_207_v2.md`, `aiworks/plans/2026_12/task_m2_207_impl_v2.md` 및 중단 기록을 보존한 뒤 작성할 `aiworks/report/2026_12/task_m2_207_report_v2.md`.
