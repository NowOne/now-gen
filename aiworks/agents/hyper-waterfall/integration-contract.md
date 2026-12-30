# Hyper-Waterfall ↔ Skill Router 계약

Router 호출은 논리적 위임이다. 별도 호출 API가 없는 환경이면 [Skill Router](../../../.agents/skills/skill-router/SKILL.md)를 읽고 지침대로 판단한다.

<a id="router-timing" name="router-timing"></a>

## Skill Router 호출 시점

| Tier | 최초 선택 | 단계 전환·재개 |
| --- | --- | --- |
| Light | 착수 시 1회. 최초 승인 범위를 정할 때 한 단계 전체의 스킬과 필수 검사·독립 검증 조건을 정한다. | 조건이 그대로이고 근거가 충분하면 재호출 없이 기존 선택을 이어 쓴다. |
| Standard·Full | 현재 단계에 맞춰 선택한다. | 각 단계 진입·재개 시 규칙 버전·설치 목록 등 기존 입력을 대조하고 그 단계의 차이만 적용한다. |

Light는 재개할 때 [작업 대상과 승인 원본](workflow-state-manager.md#resume)을 대조한다. 다음 조건에 해당할 때만 영향을 받는 항목을 다시 선택한다.

- **범위 변경** — 작업 유형, 변경 경로, 소비자, 수락 조건이 바뀌었다.
- **위험도 변경** — 영향이 달라지면 [위험도와 Tier](workflow.md#task-tiers)를 다시 정한다. [Light 범위](workflow.md#light-scope)를 벗어나면 새 Tier의 절차로 전환한다.
- **승인 범위 변경** — 허용할 경로·작업·권한이 달라졌다. 범위를 넓히기 전에 [추가 승인](state-machine.md#approval-evidence)을 받는다. 같은 범위에서 계획대로 승인받으면 기존 선택을 유지한다.
- **검증 요청 변경** — 작업지시자의 명시적 요청(`independentVerificationRequested`)이나 지정 단계가 달라졌다. Light MEDIUM에서 독립 검증 요청이 추가되면 기존 승인과 [진행 중 요청 반영 절차](quality.md#late-verify)를 확인한다. 중간 검증에는 단계와 근거를 지정한다.
- **재개 근거 부족** — 기록이 없거나 규칙 버전·설치 환경이 달라 기존 선택의 유효성을 확인하기 어렵다. 세션 인수 시 필요한 스킬의 설치 여부를 확인한다. 승인 원본이 불명확하면 [보류](state-machine.md#holds)한다.

**공통** — 모든 Tier에서 최초·최종 승인, 수락 조건, [단계 검사](verification.md#stage-check)와 [독립 검증 적용표](verification.md#scope)를 유지한다. 기존 선택을 써도 [검사 근거](quality.md)는 실제 후보와 대조한다. 검사 실패만 있으면 [재검사](quality.md#retry)하고, 새 영향이 확인되면 범위와 위험도를 다시 판정한다.

최초 선택의 입력과 근거를 [기존 기록](task-state-template.md)에 한 번 남긴다. Light는 [기록 한 건](workflow.md#light-result)을 쓴다. 결과가 바뀌면 이유와 차이만 덧붙인다.

### 독립 검증 실행

[적용표](verification.md#scope)에 해당하면 주관자가 선택된 `verify`를 독립 검증자에게 위임한다. Light는 검증 시점에 도달했다는 이유만으로 Router를 다시 호출하지 않는다. 검증자 또는 `verify`가 없으면 [BLOCKED](verification.md#verdict)로 보류한다.

`phase: VERIFICATION`은 기존 작업 유형을 유지하고 Tier·위험도·전체 구현 완료 여부·검증 범위(FINAL 또는 예외 STAGE)와 근거를 사용한다. 선택 시 Router는 `verify` 설치 여부와 필수 검사를 반환하고, 주관자는 실제 위임과 독립 판정을 확인한다.

## 입력 예시

다음은 구현계획 단계의 입력 예시다. 번호 없는 작업에는 [내부 식별 필드](workflow-state-manager.md#internal)를 사용한다.
```yaml
provider: github # 또는 gitlab
project: NowOne/now-msa
issue: 71
milestone: m100
phase: TASK_PLAN
tier: FULL
consumers: [기존 API 호출자]
independentVerificationRequested: false
taskTypes: [NEW_FEATURE, DATABASE]
risk: HIGH
changedPaths: [now-cms/, database/]
acceptanceCriteria: [기존 API 호환]
approvedScope: [설계 검토, 구현, 계약 테스트]
availableSkills: [domain-modeling] # 해당 스킬의 설치를 확인한 경우의 예시
```

## 출력 예시

```yaml
classification:
  taskTypes: [NEW_FEATURE, DATABASE]
  risk: HIGH
  rationale: DB 스키마 변경
selectedSkills:
  - name: domain-modeling
    phase: TASK_PLAN
    reason: 도메인 관계 및 DB 변경 검토
    verifiedInstalled: true
requiredChecks: [DBML 영향도, 기존 데이터 호환성, 단일 스키마 기준 동작]
approvalGate: NONE
missingSkills: []
notes: []
```
[단계별 선택 기준](../../../.agents/skills/skill-router/references/workflow-mapping.md)에서 설치를 확인한 항목만 `selectedSkills`에 `verifiedInstalled: true`로 반환한다. 필요한 후보의 설치를 확인할 수 없으면 `missingSkills`에 기록한다. `approvalGate`는 최초 승인 전 `INITIAL`, 검증을 마친 최종 보고 시 `FINAL`, 그 사이에는 `NONE`이다. 주관자는 `requiredChecks`를 [계획 점검](workflow.md#plan-check)과 [단계 검사](verification.md#stage-check)에 반영한다. `NONE`은 실행 범위를 넓히거나 검증을 생략할 권한을 주지 않는다.
