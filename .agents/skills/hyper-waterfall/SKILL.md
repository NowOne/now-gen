---
name: hyper-waterfall
description: now-msa의 GitHub 또는 GitLab Issue나 번호 없는 내부 작업에 착수하거나 기존 작업을 재개할 때 Tier별 계획·승인·검증·통합을 관리한다. Light는 착수 시 한 번 스킬을 선택한다.
---

# Hyper-Waterfall

[착수·재개 표](../../../aiworks/agents/hyper-waterfall/workflow.md#entry)에서 조회·검토, 신규 구현, 재개, 승인·통합 중 요청한 행동부터 확인한다.

[호출 기준](../../../aiworks/agents/hyper-waterfall/integration-contract.md#router-timing)에 따라 [Skill Router](../skill-router/SKILL.md)의 선택을 [검사 범위](../../../aiworks/agents/hyper-waterfall/quality.md)에 반영한다. Light는 승인한 조건을 유지하고, 재선택 사유가 생긴 항목만 다시 고른다. Standard·Full은 단계 진입·재개 시 대조한다.

승인·상태 전이·통합 권한은 [주관자](../../../aiworks/agents/hyper-waterfall/workflow.md#workflow-roles)가 관리한다.
