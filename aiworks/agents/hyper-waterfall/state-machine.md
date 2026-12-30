# 검증 기반 상태 전이

[Tier별 실행](workflow.md#task-tiers)에 따라 최초 승인 범위 안에서 계획을 점검하고 각 단계의 검증 결과로 진행한다. 계획 작성, 단계 전환, 범위 안의 수정·재검증에는 사용자 응답을 기다리지 않는다. INTERACTIVE와 BATCH에 같은 기준을 적용하며 Batch는 [허용 범위와 예산](batch-mode.md#batch-advance)도 확인한다.

Light는 상태 파일 없이 [기록 한 건](workflow.md#light-result)에 최초 승인, 한 단계의 [필수 검사](verification.md#stage-check), 해당하는 독립 검증과 최종 승인을 남긴다. 보류와 통합 조건은 동일하다.

<a id="transitions" name="transitions"></a>

## 상태 전이표

Standard·Full은 [영향별 검사](quality.md)를 적용한다. 마지막 단계에서만 누적 stage와 final을 대조하고 최종 보고서 작성 후 커밋 전에 report를 실행한다. LOW와 도메인 밖 작업은 해당 기술의 필수 검사를 적용한다. 모든 전이는 hold=NONE, 승인 범위와 필수 검사 충족을 전제로 한다. 자체 검사와 독립 판정을 구분한다.

| 현재 상태 | 다음 상태 | 전제 조건 |
|---|---|---|
| ISSUE_REGISTERED | BRANCH_CREATED | 공식 Issue, 최초 승인 원본과 브랜치 생성 권한 확인 |
| INTERNAL_REGISTERED | BRANCH_CREATED | [번호 없는 내부 작업](workflow-state-manager.md#internal)의 요청·주제·기준 커밋, 최초 승인 원본과 브랜치 생성 권한 확인 |
| BRANCH_CREATED | TASK_PLAN_DRAFTED | 대화형·Batch 모두 [최초 기준선](quality.md#initial-baseline)을 확인한 뒤 [통합계획](workflow.md#task-tiers)에 구현 범위와 검증 방법 포함 |
| TASK_PLAN_DRAFTED | PLAN_CHECKED | 대화형·Batch 모두 [계획 점검](workflow.md#plan-check) 통과 |
| PLAN_CHECKED | STAGE_IMPLEMENTING | 1단계의 범위와 기준선 확인 |
| STAGE_IMPLEMENTING | STAGE_CHECKING | 현재 단계 구현 완료, [단계 검사](verification.md#stage-check) 시작 |
| STAGE_CHECKING | STAGE_VERIFIED | 독립 STAGE 대상이 아닌 경우. 자체 PASS 후 기록·커밋 및 대상 일치 확인 |
| STAGE_CHECKING | VERIFICATION_PENDING | 독립 STAGE 대상만. 자체 PASS 후 커밋 전 후보 고정 |
| VERIFICATION_PENDING | VERIFYING | [대상과 범위](verification.md#target)를 확인하고 독립 검증자에게 `verify` 위임 |
| VERIFICATION_PENDING | VERIFICATION_COMPLETED | 위임 불가 시 BLOCKED 기록 후 보류 |
| VERIFYING | VERIFICATION_COMPLETED | [판정과 증거](verification.md#verdict) 기록 |
| VERIFICATION_COMPLETED | STAGE_VERIFIED | 자체 PASS와 독립 STAGE PASS 후 기록·커밋 및 대상 일치 확인 |
| STAGE_VERIFIED | STAGE_IMPLEMENTING | 다음 단계가 있고 해당 범위 실행 가능. 직전 결과 보존 후 단계 번호 증가 |
| STAGE_VERIFIED | VERIFICATION_PENDING | Standard MEDIUM·Full의 마지막 단계. 모든 단계 통과 확인 후 누적 FINAL 대상 고정 |
| STAGE_VERIFIED | FINAL_REPORT_DRAFTED | Standard LOW만. 모든 단계의 자체 PASS 확인 후 최종 보고 작성 |
| VERIFICATION_COMPLETED | FINAL_REPORT_DRAFTED | 전체 변경의 유효한 FINAL PASS를 최종 보고서에 반영 |
| FINAL_REPORT_DRAFTED | FINAL_APPROVED | 검증 근거와 실제 대상 재대조 후 해당 결과에 대한 작업지시자의 최종 승인 확인 |
| FINAL_APPROVED | MERGED | 검증 유효성 재확인 및 별도 승인된 로컬 통합 완료. 원격 push 권한은 별도 확인 |
| MERGED | ISSUE_CLOSED | 공식 Issue만. 통합 검증 성공과 해당 Issue 종료 승인 확인 후 실제 종료 확인 |
| MERGED | INTERNAL_COMPLETED | 번호 없는 내부 작업만. 최종 승인 대상과 통합 결과 대조, 통합 검증 성공과 결과 기록 확인 |

내부 작업의 종료 근거는 [내부 식별 기준](workflow-state-manager.md#internal)에 따른다. 두 경로 모두 통합 검증 실패 시 MERGED에서 보류한다. 원격 반영과 작업 트리·브랜치 정리는 각각 명시적으로 허용된 범위에서 실행한다.

독립 FINAL 대상 공식 이슈는 실제 최종 승인 시 기존 상태 본문에 `FINAL_APPROVED <승인한 보고서 커밋 SHA>`를 기록한다. 이슈 종료·작업 트리 정리 전에 [승인·검증 근거](../../../docs/now-gen/tools.md#quality)를 `python -B scripts/report_pilot.py check <이슈 키>`로 한 번 대조한다. 실패하면 원본과 대조하고 원인을 해소한다. 필수 검사 누락·수동 기록 손실·오판·추적 실패가 있으면 자동 쓰기를 중단한다. 자체 검사 대상은 기존 결과 기록을 사용한다. 통계 수집은 승인·종료 조건에 포함하지 않는다.

<a id="holds" name="holds"></a>

## 검증 실패와 범위 변경

[테스트 우선 구현](workflow.md#test-first)의 의도한 RED에서만 현재 구현을 계속한다. 나머지 실패·미실행은 해당 단계의 완료 처리와 커밋, 다음 단계, 최종 승인 요청 및 통합을 막는다. 이미 만든 커밋과 회차별 증거는 보존한다.

- **FAIL** — 원인과 재현 방법을 기록한다. 승인 범위 안이면 영향받은 단계의 STAGE_IMPLEMENTING으로 돌아가 [재검사 기준](quality.md#retry)을 적용한다. FINAL 실패 시 수정 후 누적 FINAL을 새 회차로 판정한다.
- **BLOCKED** — 마지막 상태를 유지하고 hold에 BLOCKED, hold_reason에 원인과 재개 조건을 기록한다. 복구 후 [재검사 기준](quality.md#retry)을 적용한다. 중단된 독립 검증은 VERIFICATION_PENDING부터 새 회차로 재개한다.
- **CHANGE_PENDING** — 최초 권한을 넘는 변경은 `workflow.hold=CHANGE_PENDING`에 범위·위험과 필요한 결정을 남긴다. 해당 권한을 확인한 뒤 계획과 검사 항목을 다시 점검한다. Batch는 [중단·재개 조건](batch-mode.md#batch-stop)을 함께 적용한다.

보류 중에는 원인 확인과 허용된 복구만 진행한다. 원인이 해소되면 해제 근거를 남기고 `hold=NONE`으로 이어간다. [대상 대조](workflow-state-manager.md#verification)에서 판정이 무효가 되면 영향받는 단계의 검사와 독립 판정, 최종 승인을 PENDING으로 되돌린다. 이미 최종 승인을 받은 뒤라도 변경된 결과는 재검증 후 다시 최종 승인을 받는다.

<a id="approval-evidence" name="approval-evidence"></a>

## 승인 근거

[AGENTS.md](../../../AGENTS.md) §3에 따라 실제 승인 메시지를 대상·버전·범위와 대조한다. 최초 승인이 계획 작성까지만 허용하면 그 범위를 지킨다. 테스트·CI 통과, Router 제안, 상태 값, 피드백 부재를 사용자 승인으로 기록하지 않는다.

승인 증거 표에는 `approver`, `artifact`, `version`, `scope`, `source`(대화 또는 Issue 원본), 확인 가능한 `approvedAt`을 기록한다. 확인할 수 없는 값은 추정하지 않는다. Batch는 [기록 기준](batch-mode.md#batch-evidence)에 따라 승인 범위와 사용자 지정 제한을 승인 행에, 자동 적용한 예산은 상태 본문에 기록한다.
