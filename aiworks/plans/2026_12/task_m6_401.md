---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_401.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 변경, 생성기, 의존성 변경, 원격 변경, 통합, 파일 삭제·이동'
---

# #401 Grid 다중 선택과 페이지 복원

## 1. 승인 범위

[Issue #401](https://github.com/NowOne/now-msa/issues/401) 처리와 Batch 실행 지시를 최초 승인으로 기록한다. HIGH · Full, 기본 예산 적용. local/task401 기준 b6c4e1853. now-ui/now-js/src/ui/grid/index.ts와 adapters/datatables.ts, now-ui/now-js/examples/verify-widgets.mjs, docs/architecture/now-js.md, 이 계획과 aiworks/report/2026_12/task_m6_401_report.md만 변경한다.

## 2. 한 단계로 구현하고 복구

공통 API 변경이므로 단일 선택을 기본으로 유지하고 DataTables 이벤트와 행 복원을 어댑터에 한정한다. CmDataTable의 선택 설정, CmGrid의 태그 삭제와 복원, 현재 목록 조회 의미를 비교한다. 다중 선택은 키와 표시 문자열만 보관한다. 기존 업무 화면과 A2UI는 옵션 없이 유지한다. 선택 거부와 응답 경합으로 화면과 키가 어긋날 위험을 직접 검사한다. 복구 승인 시 구현 커밋 한 건을 되돌린다.

1. AC-01 기존 단일 선택과 getSelected, 선택 모드와 체크박스 옵션을 확인한다.
2. AC-02 행·체크박스·태그 양방향 연결과 중복 방지를 검사한다.
3. AC-03 A와 B를 페이지별로 선택하고 정렬·재조회·페이지 전환 후 A 삭제와 전체 해제를 검증한다.
4. AC-04 현재 목록과 키·위치 조회, 미존재와 검색 변경 규약을 문서화한다.
5. AC-05 거부·키보드·중복·지연 응답·재생성을 Chrome으로 검사한다.

변경 전후 python -B scripts/worktree.py ui와 examples/verify-{widgets,entities,renderer,editing,locales}.mjs로 단위·패키지 JS/TS·업무·A2UI를 비교한다. widgets 추가 시 체크박스 미생성 실패를 확인한 후 구현하고 같은 검사를 반복한다. 누적 scope와 check_workflow, UI 외부 검사 및 독립 FINAL 판정 후 보고한다.
