---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_405.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '통합·원격 변경·서버·DB·기존 WebUI 변경, 파일 삭제·이동, 의존성 변경'
---

# #405 설정 기반 공통 폼

## 1. 승인 범위

[이슈](https://github.com/NowOne/now-msa/issues/405) §7과 2026-12-21 Batch 지시. local/task405 기준 2c52fb4ce, 공통 입력 계약 Full HIGH. 이 계획과 aiworks/report/2026_12/task_m6_405_report.md, docs/architecture/now-js.md, now-ui/now-js 아래 src/ui/form/*.ts, src/pages/hr/{hr-user,hr-dept}.ts, src/pages/hr/shared/{entities,user-meta,hr-admin}.ts, src/styles/style.css, src/i18n/{ko,en}/*.json, src/validation/entity.ts, examples/verify-actions.mjs, test/forms.test.mjs.

## 2. 구현과 검증

한 단계에서 상세 입력 차단 실패를 재현한 뒤 기존 entityFields와 bindCrudForm을 확장한다. 조회·저장 계약에 맞춘 업무 예외를 분리하고 recordEditor의 조회 취소 및 저장 잠금을 공유한다. AC-01 설정 순서·검증과 값 보호, AC-02 사용자·메타·부서 동작과 대상 격리, AC-03 취소·오류·중복 전송 방지, AC-04 선택 복원·늦은 응답·한영 상태, AC-05 소비자와 문서 검증을 확인한다.

기준선 worktree.py ui --install 198건 통과. 같은 UI 검사 및 Chrome actions, editing, entities, widget-state, 격리 H2 관리자 JAR, workflow와 영향 검사 후 고정 커밋 독립 검증. 복구는 별도 승인 후 단계 커밋 단위로 수행한다.
