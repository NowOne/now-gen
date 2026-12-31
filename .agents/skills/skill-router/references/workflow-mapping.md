# 단계별 스킬 선택 기준

[Hyper-Waterfall](../../../../aiworks/agents/hyper-waterfall/workflow.md#task-tiers)이 정한 [호출 시점](../../../../aiworks/agents/hyper-waterfall/integration-contract.md#router-timing)에 [작업 유형별 후보](routing-rules.md)를 좁힌다. Light는 착수 시 구현·검사와 해당하는 독립 검증까지 함께 선택하고 아래 표의 시점에 실행한다.

| 단계 | 스킬이 필요한 경우 |
| --- | --- |
| `INTAKE` | 요구사항이나 범위에 미결 질문이 있으면 이를 해소할 스킬을 선택한다. |
| `TASK_PLAN` | 통합계획에서 영향과 수락 조건, 모듈 경계와 테스트 전략을 함께 확인한다. |
| `STAGE_N` | 최초 승인 범위의 NEW_FEATURE·BUG_FIX는 `tdd`를 선택하고 [RED → GREEN → 회귀 검증](../../../../aiworks/agents/hyper-waterfall/workflow.md#test-first) 순서를 적용한다. 오류 재현에 진단이 필요하면 먼저 원인을 좁힌다. `tdd`가 미설치된 환경에서도 같은 구현 순서를 따른다. |
| `VERIFICATION` | [적용 조건](../../../../aiworks/agents/hyper-waterfall/verification.md#scope)에 해당하는 최종 승인 직전 또는 지정된 중간 단계에서만 [verify](../../verify/SKILL.md)를 별도 검증자에게 배정하도록 요청한다. 자체 테스트·리뷰로 대체할 수 없다. |
| 영향 검사 | [검사 범위](../../../../aiworks/agents/hyper-waterfall/quality.md)에 해당하는 명령만 requiredChecks에 추가한다. 최종 리뷰는 독립 검증이나 마지막 자체 검사에 포함한다. |
| 모든 단계 | 다른 AI가 진행 중인 세션을 인수할 때만 [todaytodo 인계 기준](../../../../aiworks/agents/hyper-waterfall/workflow-state-manager.md#handoff)에 따라 `handoff`를 사용한다. |

후보를 선택하거나 재개 근거가 부족하면 설치 목록과 실제 `SKILL.md`의 이름·설명·본문을 확인해 단계 목적에 맞는 스킬만 선행 조건 순으로 선택한다. 독립 검증이 필요한 시점에 `verify`가 없으면 `missingSkills`에 적고 BLOCKED를 반환한다. 그 밖의 필요한 스킬이 없으면 일반 절차로 대체하거나 설치 승인을 요청한다.

선택한 스킬이 승인 범위·문서 정책·DBML 규칙과 충돌하면 [프로젝트 규칙](../../../../AGENTS.md)을 우선하고 충돌을 보고한다. 범위 확대나 다음 단계 진입이 필요하면 [상태 전이 규칙](../../../../aiworks/agents/hyper-waterfall/state-machine.md)을, 무인 실행 범위는 [Batch 운영 규칙](../../../../aiworks/agents/hyper-waterfall/batch-mode.md)을 확인한다.
