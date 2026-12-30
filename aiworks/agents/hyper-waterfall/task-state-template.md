---
schema_version: 2
provider: ""
project: ""
issue: null
internal_id: ""
milestone: ""
branch: ""
title: ""
task_types: []
risk: ""
workflow:
  state: ISSUE_REGISTERED
  stage: 0
  total_stages: 0
  mode: INTERACTIVE
  hold: NONE
  hold_reason: ""
quality:
  domains: []
  base: ""
  phase: ""
  status: PENDING
  evidence: ""
  dashboard: ""
stage_check:
  result: PENDING
  candidate_tree: ""
  verified_commit: ""
  evidence: ""
verification:
  required: null
  scope: ""
  stage: 0
  attempt: 0
  plan_version: ""
  base_commit: ""
  head_commit: ""
  candidate_tree: ""
  verified_commit: ""
  verifier: ""
  result: PENDING
  report: ""
approvals:
  initial: PENDING
  final_report: PENDING
  issue_close: PENDING
updated_at: ""
next_action: "작업 식별자·브랜치·승인 근거 확인"
---

# 작업 상태 — {provider}:{project} Issue #{issue} 또는 내부 작업 {internal_id}

> 상태 필드와 작성 순서는 [상태 갱신 절차](workflow-state-manager.md)를 참조한다.

## 0. 작업 출처

[내부 작업](workflow-state-manager.md#internal)은 요청 원본·주제·최초 기준 SHA를 대조하고 Issue 종료 행을 미대상으로 표시한다.

- 요청 원본과 최초 기준 SHA(내부):
- Provider:
- Project:
- Issue URL:
- PR/MR URL:

## 1. 목표

통합계획의 [수락 ID](workflow.md#acceptance-id)와 링크를 적는다. 기대값과 설계 본문은 계획에서 관리한다.

## 2. 산출물

통합계획과 최종 보고 경로를 한 번 기록한다.

## 3. 승인 증거

[승인 근거](state-machine.md#approval-evidence)에 따라 작성한다. Batch는 최초 승인 행에 무인 실행 범위와 사용자 지정 제한을 적는다. [실행 예산과 항목별 출처](batch-mode.md#batch-evidence)는 표 아래에 기록한다.

| 종류 | 상태 | 승인 범위 | 대상 문서/버전 또는 커밋 | 승인자 · 명시적 승인 출처 | 확인 시각 |
|---|---|---|---|---|---|
| 최초 작업 | PENDING | - | - | - | - |
| 최종 보고 | PENDING | - | - | - | - |
| Issue 종료 | PENDING | - | - | - | - |

## 4. Skill Router 결과

[선택 기준](integration-contract.md#router-timing)에 따라 최초 근거를 한 줄로 적고 선택이 달라질 때만 변경된 입력·이유와 스킬·검사 차이를 덧붙인다. 승인 범위·수락 조건·설치 목록·근거는 원본을 참조한다. Light는 기존 기록 한 건을 쓴다.

> 최초 예시 · 규칙 커밋 `{SHA}` · 승인 §3 최초 행 · 수락 AC-01@계획 버전 · 단계 TASK_PLAN · 경로 계획 §2 · consumers 기존 호출자 · tier STANDARD · 위험도 MEDIUM · independentVerificationRequested false · 스킬 `tdd` · requiredChecks AC-01 회귀

변경 예시로 Light MEDIUM에서 명시적 요청이 추가되면 요청 원본과 `false → true`, `+verify`, 기준선 옵션 점검 결과만 덧붙인다. 경로·소비자가 늘면 Tier와 필수 검사를 다시 결정한다. 선택이 같아도 검사 원본은 [근거 재사용 조건](quality.md)에 따라 대조한다.

## 5. 검증 결과

[단계 기록](workflow.md#stage-report)에 따라 실행 원본을 연결한다. RED와 GREEN의 같은 사례 ID, 실패 이유와 통과 근거를 보존한다.

| 단계·회차·수락 ID | 계획 버전·기준 커밋 | 후보 트리 | 자체 판정·근거 | 실제 커밋·대조 | 다음 행동 |
|---|---|---|---|---|---|

### 5.1 독립 검증 이력

[기록 기준](workflow-state-manager.md#verification)에 따라 최초 기준 커밋과 회차를 보존한다. LOW는 독립 검증을 생략한다.

| 회차 | 단계·범위 | 계획 버전 | 기준 커밋·HEAD·후보 트리 | 검증자 | 판정·보고서 | 실제 커밋·대조 결과 |
| --- | --- | --- | --- | --- | --- | --- |

## 6. 상태 변경 이력
| 시각 | 이전 state/hold | 변경 state/hold | 전이 조건 및 증거 | 기록자 |
|---|---|---|---|---|

## 7. 재개 확인

[시작 및 재개 절차](workflow-state-manager.md#resume)에 따라 확인한 결과와 다음 행동을 기록한다.
