---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_400.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---
# [#400](https://github.com/NowOne/now-msa/issues/400) Tree와 Grid 구현 분리

Standard MEDIUM. 공개 계약을 유지하는 단일 UI 모듈 리팩토링이며 두 위젯의 비동기 처리와 A2UI 소비자를 함께 확인한다. 기준 b4ff1910b에서 Vitest 34파일 196건, Chrome verify-widgets 직접·레지스트리 8건과 선언 빌드 통과. 예산은 Batch 기본값이다.

## 1. 승인 범위

설계 문서 `docs/architecture/now-js.md`, now-ui/now-js 아래 `src/ui/tree/adapters/wunderbaum.ts`, `src/ui/grid/adapters/datatables.ts`, `examples/verify-widgets.mjs` 및 이 계획과 `aiworks/report/2026_12/task_m6_400_report.md`. 기존 표와 트리의 기능 대응은 읽기 전용 비교로 보고한다. 기능 추가, 기존 WebUI 변경, 배포는 제외한다.

## 2. 구현과 검사

1. AC-01. 설계에 클래스 선택과 공개 경계를 명시한다. Chrome에서 분리 호출·중복 해제·요청 경합의 계약을 먼저 고정한다. AC-02. Tree 초기화, 지연 로딩, 펼침·필터와 선택 상태를 분리하고 동일 검사를 반복한다.
2. AC-03. Grid의 요청 완료와 취소, 페이지·정렬, 선택, 언어 변경과 해제를 분리한다. AC-04. 두 생성 함수의 선언과 기존 소비자 호출을 대조한다. 각 전환 뒤 타입과 브라우저를 확인한다.

누적 pnpm typecheck, lint, format:check, test, build, test:consumer 및 Chrome verify-widgets, verify-renderer, 업무 화면 검사와 문서 검사를 수행한다. 최종 후보의 필수 UI 원본은 vitest와 browser다. 독립 검증 후 결과를 기록한다. 회귀 시 다음 단계로 진행하지 않고 해당 단계만 수정·재검증하며 승인된 복구 시 단계 커밋 단위로 되돌린다.
