---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_404.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '통합·원격 변경·서버·DB·기존 WebUI 번들 변경, 삭제·이동, 의존성 변경'
---

# #404 사용자 행과 부서 노드의 작업 메뉴

## 1. 승인 범위

2026-12-21 작업지시자의 [#404](https://github.com/NowOne/now-msa/issues/404) Batch와 설계 반영 지시. local/task404 기준 fa266665f, 공통 계약 Full HIGH, 기본 예산. 이 계획과 aiworks/report/2026_12/task_m6_404_report.md, docs/architecture/now-js.md 및 now-ui/now-js에서 아래 파일을 대상으로 한다.

- legacy.config.mjs, 변환 전용 모듈, src/generated/webui.json의 변환 데이터, src/validation/entity.ts
- src/ui/action-menu.*, src/ui/grid/{index,entity-grid,adapters/datatables}.ts, src/ui/tree/{index,entity-tree,adapters/wunderbaum}.ts
- src/pages/hr/hr-user.ts, hr-dept.ts, src/i18n/{ko,en}/common.json, src/styles/style.css
- test/actions.test.mjs, examples/verify-actions.mjs

## 2. 수락 조건과 검사

한 단계에서 AC-01 원본 설정 변경 및 미지원 진단 실패를 확인한 뒤 변환과 타입, 공통 메뉴, 업무 연결, 설계 대응표 순으로 반영한다. AC-02 화면의 oid를 정렬·페이징과 재렌더 뒤에도 한 번만 전달한다. 열기만으로 조회·선택·이동이 발생하지 않아야 한다. AC-03 삭제·루트 추가와 미연결 작업은 차단하며 추가 작업과 권한 차이, AC-04 한영·키보드·재진입·선택 복원을 검사한다.

기준선 python -B scripts/worktree.py ui --install 단위 197건. 변경 후 pnpm typecheck, lint, format:check, test, build, test:consumer, build:spa 및 Chrome actions, entities, editing, widget-state, renderer 등 두 회와 문서·workflow·영향 검사를 수행한다. 등록 도메인은 waterfall 단계 검사를 적용한다. 고정 커밋 독립 verify 후 보고한다. 복구는 별도 승인 후 단계 커밋을 되돌린다.
