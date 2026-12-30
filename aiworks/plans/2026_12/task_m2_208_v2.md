---
mode: BATCH
batch:
  approved_stages: 2-3
  scope: 'aiworks/plans/2026_12/task_m2_208_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #208 수행계획서 v2 — 본문 상한으로 범위 축소

[수행계획서 v1](task_m2_208.md)의 기록은 보존한다. 사용자 결정은 “Stage 1의 세션 변경을 되돌리고, #208은 본문 크기 제한 개선만 진행”하는 범위다. 나머지 수락 조건·예산·중단 조건은 v1을 적용한다. 원격 Issue 본문은 변경하지 않는다.

## 4. 남은 단계

- **Stage 2:** 이미 완료했던 Stage 1의 세션 변경만 원복한다. 기존 `getSession()`으로 확보한 실제 세션 ID를 유지하고, 요청 ID를 세션 ID로 대신 쓰지 않는다. Stage 1에서만 추가한 테스트를 제거한다. 이어서 v1에 정의된 동기 원시 본문의 실제 읽기 상한을 검증한다. 세션 스키마, 이력 저장 및 소비자는 변경하지 않는다.
- **Stage 3:** 폼·multipart·기존 암호 래퍼의 회귀를 검증하고, 기존 모듈 테스트 11건을 포함한 전체 모듈 검증과 보고를 완료한다. 세션 생성 억제는 최종 달성 항목에서 제외하고 이유를 보고한다.

## 5. 허용 파일 목록

- v1 §5의 기존 소스·테스트 파일. `CmRequestContextFilter.java`, `CmRequestContextFilterTest.java`는 고정 기준 `4c32cfac4` 상태로 복구하는 작업에만 허용된다.
- v1에 정의된 계획·todo·Stage 보고·최종 보고·Workflow State 경로.
- 이 범위 변경 기록 `aiworks/plans/2026_12/task_m2_208_v2.md` 및 `aiworks/plans/2026_12/task_m2_208_impl_v2.md`.

선행 중단 보고 초안의 미추적 파일은 보존하며 Stage 커밋에는 포함하지 않는다.
