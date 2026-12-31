---
name: skill-router
description: Light는 착수 시 한 번, 이후에는 재선택 조건을 충족할 때만 스킬과 필수 검사를 고른다. Standard·Full은 단계 진입·재개 시 대조한다.
---

# Skill Router

[호출 기준](../../../aiworks/agents/hyper-waterfall/integration-contract.md#router-timing)을 따른다. Light는 작업 범위·위험도·승인 범위·검증 요청이 달라지거나 재개 근거가 부족할 때만 다시 선택한다. 같은 조건의 재개·재검사에는 기존 선택을 적용한다. Standard·Full은 단계 진입·재개 시 입력을 대조한다.

최초 선택과 변경된 범위에만 아래 순서를 적용한다.

1. 변경 대상과 소비자 영향을 확인하고 [작업 분류표](references/routing-rules.md)에서 작업 유형과 후보 스킬을 찾는다.
2. [위험도 정책](references/risk-policy.md)에서 위험도, 판단 근거, 최소 검증을 정한다. [검사 범위](../../../aiworks/agents/hyper-waterfall/quality.md)에 따라 중복된 명령을 합치고 새 실행과 재사용 근거를 구분한다.
3. [단계별 선택 기준](references/workflow-mapping.md)을 수락 조건과 승인 범위에 맞춰 적용한다. Light는 한 단계 전체를, Standard·Full은 현재 단계를 기준으로 삼는다.
4. [독립 검증 적용표](../../../aiworks/agents/hyper-waterfall/verification.md#scope)에 해당할 때만 `VERIFICATION`에서 실행할 [verify](../verify/SKILL.md)를 선택한다.
5. 선택 결과는 [입출력 계약](../../../aiworks/agents/hyper-waterfall/integration-contract.md#출력-예시)에 따라 반환한다.

작업 상태와 승인은 [Hyper-Waterfall](../../../aiworks/agents/hyper-waterfall/workflow.md#workflow-roles)이 관리한다. 에이전트·모델 배정은 실행 환경이 담당한다.
