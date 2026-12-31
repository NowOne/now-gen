---
name: verify
description: Hyper-Waterfall 최종 승인 요청 전에 구현 전체를 독립 검증한다. LOW는 제외한다. 지정된 중간 검증과 재검증에도 사용한다.
---

# 독립 검증

[프로젝트 운영 규칙](../../../AGENTS.md)과 [독립 검증 절차](../../../aiworks/agents/hyper-waterfall/verification.md)를 읽고 [적용 시점](../../../aiworks/agents/hyper-waterfall/verification.md#scope)을 확인한다. LOW는 직접 호출해도 독립 검증 없이 자체 검증 절차를 안내한다. 대상 작업은 구현에 참여하지 않은 별도 에이전트 또는 세션이 검증한다.

1. 구현자가 이 스킬을 호출했다면 독립된 검증자에게 [검증 대상](../../../aiworks/agents/hyper-waterfall/verification.md#target)을 전달한다. 스스로 판정하지 않는다. 검증자를 확보하지 못하면 `BLOCKED`와 필요한 조치를 반환한다.
2. 검증자는 [원본 요구사항](../../../aiworks/agents/hyper-waterfall/verification.md#target)과 승인된 범위를 확인하고 기준 커밋부터 검증 대상까지 직접 대조한다. 구현자의 완료 보고에 의존하지 않고 [필수 검사](../../../aiworks/agents/hyper-waterfall/verification.md#checks)의 원본을 대조하고 [재사용 기준](../../../aiworks/agents/hyper-waterfall/quality.md)에 따라 핵심 사례와 근거가 부족한 항목만 직접 재실행한다. [단계 검사](../../../aiworks/agents/hyper-waterfall/verification.md#stage-check)의 실제 실행 증거와 실행 전후 대상 일치를 확인한다.
3. 업무 코드, 기존 테스트, 계획, 승인·상태 파일과 Git 이력을 변경하지 않는다. 테스트 삭제·완화, 생성 작업, 운영 환경·공유 데이터 변경은 금지한다. 독립 테스트는 승인된 격리 범위에서만 추가한다.
4. [판정 기준](../../../aiworks/agents/hyper-waterfall/verification.md#verdict)에 따라 `PASS`, `FAIL`, `BLOCKED` 중 하나와 근거를 [보고서 양식](../../../aiworks/agents/hyper-waterfall/templates/verification-report.md)으로 작업 주관자에게 반환한다. 필요한 검사를 완료하지 못하면 PASS를 줄 수 없다. Batch는 진입 전에 확보한 작업 원본(공식 Issue 또는 내부 요청)을 사용하고 추가 외부 접근이 필요하면 중단한다.
5. 검증자는 결함을 직접 수정하거나 사용자 승인 처리·커밋·병합·이슈 종료를 수행하지 않는다. 수정 후에는 [재검사 기준](../../../aiworks/agents/hyper-waterfall/quality.md#retry)을 따른다.
