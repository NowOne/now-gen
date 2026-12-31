---
name: todaytodo
description: now-msa Issue를 Hyper-Waterfall로 착수하거나 재개할 때 사용한다.
---

# Hyper-Waterfall 작업 실행

호출 형식은 `todaytodo <issue> [batch]`이다.

공식 Issue 번호(`1000` 또는 `#1000`)와 선택 인자 `batch`를 받는다. 잘못된 인자만 다시 묻는다. [착수·재개 표](../../../aiworks/agents/hyper-waterfall/workflow.md#entry)에서 작업과 승인 범위를 대조하고 [Hyper-Waterfall](../hyper-waterfall/SKILL.md)로 이어간다.

<a id="handoff" name="handoff"></a>

다른 AI에게 넘길 때만 [인계 절차](../../../aiworks/agents/hyper-waterfall/workflow-state-manager.md#handoff)를 읽는다.
