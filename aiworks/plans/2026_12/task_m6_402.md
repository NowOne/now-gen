---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_402.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 변경, 소스 생성, 의존성 변경, 원격 변경, 통합, 파일 이동·삭제'
---

# #402 Tree 선택과 노드 조작

## 1. 범위

[공식 요구](https://github.com/NowOne/now-msa/issues/402) 처리와 Batch 지시를 최초 승인으로 삼는다. 공통 UI 공개 계약 HIGH Full. local/task402 기준 43876b965. 이 계획, aiworks/report/2026_12/task_m6_402_report.md, docs/architecture/now-js.md, now-ui/now-js 아래 src/ui/tree/index.ts, src/ui/tree/adapters/wunderbaum.ts, examples/verify-widgets.mjs만 변경한다. 기본 예산을 적용한다.

## 2. 구현 전 대응표와 수락 조건

| CmTree · CmWubTree | createTree와 검증 대상 |
|---|---|
| 활성화와 selectMode | 기존 activate/getSelected 유지. checkbox, multi/hier, setChecked/getChecked/checkState로 계층 전파·부분·지연 선택 |
| addNode/editNode/removeNode | 같은 이름으로 키·부모 검증 후 화면과 하위 선택 동기화 |
| disableNode/enableNode/enableAllNodes | 같은 이름으로 상하 범위 지정, 활성화·체크·이동 차단 |
| 지연 조회·경로 표시 | reloadNode, expand/collapse, reveal로 가지 격리, 중복·취소·오류 검사 |
| 이동 | 기존 over drop 유지. moveNode와 move.save로 treeModel의 before/after 계산, 깊이·순환·거부·저장 실패 검사 |

업무 화면이 권한과 저장을 맡고 위젯은 로컬 상태를 관리한다. 조회 권한과 #298의 서버 계약은 그대로 둔다.

## 3. 단일 단계

기준선 python -B scripts/worktree.py ui --install 및 Chrome examples/verify-{widgets,entities,renderer,editing,locales}.mjs 통과 후 widgets에서 체크 API 부재를 확인한다. 타입과 어댑터를 함께 구현하고 문서를 갱신한다. ui와 Chrome 반복으로 JS/TS·업무·A2UI 호환성을 검사한다. scope --impact와 check_workflow 및 독립 FINAL 후 보고한다. 복구 승인 시 구현 커밋 한 건을 되돌린다.
