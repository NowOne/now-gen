---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_403.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 변경, 원격 변경, 통합, 생성, 의존성 변경, 파일 이동·삭제'
---

# #403 공용 위젯과 업무 화면

## 1. 승인과 범위

[공식 이슈](https://github.com/NowOne/now-msa/issues/403) 2026-12-21 22:53 KST 확인. 작업지시자의 #403 Batch 및 설계 반영 요청. 공용 계약 변경 Full HIGH, 기본 예산. local/task403 기준 5f7efe918. 이 계획과 aiworks/report/2026_12/task_m6_403_report.md, docs/architecture/now-js.md 및 now-ui/now-js 아래 다음 파일을 허용한다.

- src/ui/grid/{index,entity-grid,adapters/datatables}.ts, src/ui/tree/{index,entity-tree,adapters/wunderbaum}.ts
- src/data/{grid,tree}.ts, src/ui/form/entity.ts, src/i18n/messages.ts, src/a2ui/{renderer,widgets}.ts
- src/pages/{am/shared/am-admin-page,hr/hr-user,hr/shared/hr-admin-page}.ts
- examples/verify-{widget-state,entities,renderer}.mjs, test/entity-widgets.test.mjs

## 2. 구현과 검사

한 단계로 두 위젯과 소비자를 함께 검증한다. 서버·권한·패키지 공개 범위는 유지한다.

1. AC-01 업무 정책 → 업무용 설정 → 데이터 규칙 → 어댑터 순으로 분리한다. §13·17·19에 우선순위와 결과표, 예시를 적는다.
2. AC-02 Chrome에서 3건 중 마지막 쪽 삭제 시 2건 복원, 실패 시 0건과 오류, 선택 해제 1회, 40노드 원격 탐색 추가 요청 0건을 먼저 실패로 확인한다. 재요청은 한 번만 허용하고 교체와 해제를 구분한다.
3. AC-03 태그 없는 다중 키 복원, 체크와 활성 분리, 전체 모델 기반 깊이 검사 및 저장 확정 후 순서와 부분 조회를 시험한다. 기존 drop을 유지한다.
4. AC-04 제목·언어·정렬 이벤트를 어댑터에서 처리하고 편집 거부와 한영 전환을 확인한다.

기준선 python -B scripts/worktree.py ui --install 및 Chrome widgets, entities, renderer, editing, locales. 단위 196건 통과. 변경 후 pnpm typecheck, lint, format:check, test, build, test:consumer와 위 Chrome 및 widget-state 두 회, python -B scripts/check-docs.py, check_workflow.py 및 waterfall.py scope --impact로 확인한다. 등록 도메인이 있으면 기준선과 stage, final, report 및 대시보드를 대조한다. 고정 커밋에 verify 독립 검증 후 결과보고서만 커밋한다. 회귀 시 승인 후 구현 커밋 단위로 복원한다.
