# Workflow State Manager — YAML Front Matter + Markdown

## 1. 원칙

상태 파일을 사용하는 Tier는 [Tier별 실행](workflow.md#task-tiers)에서 확인한다. 공식 Issue마다 `aiworks/.scratch/workflow/state/task_{provider}_{issue}.md` 한 건을 사용한다. 같은 플랫폼의 여러 프로젝트를 다루면 슬래시를 안전한 구분자로 바꾼 프로젝트 식별자를 파일명에 추가한다.

한 에이전트만 상태 파일을 편집하고 다른 에이전트는 조회한다. YAML에는 현재 상태를, 본문에는 승인·검증·전이 이력을 기록한다. [상태 템플릿](task-state-template.md)을 복사할 때 본문의 상대 링크는 새 위치에 맞춘다.

<a id="internal" name="internal"></a>

### 번호 없는 내부 작업

요청자가 저장소 안의 작업을 직접 맡긴 경우 요청 원본·주제·최초 기준 커밋으로 대상을 고정한다. 공식 Issue 번호가 빠졌거나 후보가 여러 개면 먼저 대상부터 확인한다. 내부 작업은 [주제별 브랜치와 Worktree](git-worktree.md)를 사용한다. 같은 주제가 겹치면 주제에 내부 ID를 붙인다.

- 최초 착수 시 `internal_id`에 저장소 안에서 중복되지 않는 착수 시각 14자리(`yyyyMMddHHmmss`)를 문자열로 고정한다. 충돌하면 기존 건과 대조한 뒤 다른 건일 때만 다음 초의 빈 ID를 선택한다. 착수 월·ID를 재개에도 유지한다. 문서 파일명은 [파일명 규칙](../../manual/document-policy.md)에 맞춰 `task_m0_{internal_id}.md`와 `task_m0_{internal_id}_report.md`를 쓴다.
- Standard·Full은 위 상태 폴더에 `task_internal_{internal_id}.md`를 한 건 둔다. `provider: internal`, `project`는 저장소 식별자, `issue: null`, `milestone: m0`, `workflow.state: INTERNAL_REGISTERED`, `approvals.issue_close: NOT_APPLICABLE`로 시작한다. 출처에는 요청 원본과 기준 SHA를 적는다. Light는 보고서 한 건에 동일한 식별 근거만 남긴다.
- 재개 시 요청 원본·주제·기준 SHA와 작업 이력을 대조한다. 구형 내부 작업은 기존 ID·파일과 승인 근거를 보존한다. 공식 Issue로 전환하려면 새 식별자와 승인 범위를 확인한다. 내부 건의 권한을 자동으로 옮기지 않는다.
- 최종 승인과 통합 권한을 각각 대조한다. [통합 검증 후 종료](state-machine.md#transitions) 근거는 기존 기록에 남긴다. 내부 작업은 공식 Issue 종료 명령과 공식 키 전용 대조 명령을 생략하고 승인본과 최신 대상·판정·Git 원본을 직접 비교한다.


## 2. Front Matter 필드

| 필드 | 기록 기준 |
| --- | --- |
| `schema_version` | 정수 2 |
| `provider`, `project`, `issue`, `internal_id` | [Issue 식별 규칙](issue-provider.md)에 따른 플랫폼·프로젝트·공식 Issue 번호(정수) 또는 [내부 작업](#internal)의 `internal_id`와 식별자 |
| `milestone`, `branch` | `m{숫자}`, [실제 작업 브랜치](git-worktree.md) |
| `title`, `task_types`, `risk` | 작업 제목, [작업 유형](../../../.agents/skills/skill-router/references/routing-rules.md) 배열, [위험도](../../../.agents/skills/skill-router/references/risk-policy.md) |
| `workflow.state`, `workflow.hold`, `workflow.hold_reason` | [정식 상태](state-machine.md#transitions)와 [보류 유형·사유](state-machine.md#holds). 보류가 없으면 `NONE`과 빈 문자열 |
| `workflow.stage`, `workflow.total_stages` | 구현 전 단계 번호와 계획 확정 전 총단계 수는 각각 0. 구현 중에는 점검한 계획의 총단계 수와 현재 번호(1부터 시작)를 기록 |
| `workflow.mode` | 기본값 `INTERACTIVE`. Batch 요청·재개 시 [모드 판정](batch-mode.md#batch-mode) 적용 |
| `quality` | [AM 자동 검사](quality.md)의 최초 기준 SHA(`base`), 최근 실행 단계·판정(`phase`, `status`), 실행 근거와 HTML 경로(`evidence`, `dashboard`). 미대상은 NOT_APPLICABLE로 기록 |
| `stage_check` | [단계 검사](verification.md#stage-check)의 `result`(PENDING·PASS·FAIL·BLOCKED), `candidate_tree`(후보 전체 해시), `verified_commit`(대조한 실제 커밋), `evidence`(본문 또는 보고서의 검사 근거) |
| `verification` | [현재 검증 대상·회차·판정](#verification). `approvals`와 별도로 관리 |
| `approvals` | 최초 작업(`initial`), 최종 보고(`final_report`), Issue 종료(`issue_close`)의 PENDING·APPROVED·REJECTED. [내부 작업](#internal)의 Issue 종료는 NOT_APPLICABLE이다. 별도 권한은 본문에 기록 |
| `updated_at`, `next_action` | 실제 확인 시각(가능하면 ISO 8601 오프셋 포함), 다음에 허용된 행동 |

미확인 값은 템플릿 기본값으로 둔다. 계획 점검과 단계 검사는 승인 증거와 분리한다.

<a id="resume" name="resume"></a>

## 3. 재개 대상과 승인 대조

신규·재개 여부와 다음 행동은 아래 순서로 판정한다. 대조가 끝날 때까지 읽기 전용으로 확인한다. 다른 AI에게서 [인계 메모](#handoff)를 받았다면 메모에 적힌 Worktree와 승인 원본부터 조회한다.

1. **운영 규칙 버전** — 작업지시자가 지정한 규칙 버전이 있으면 우선한다. 기존 작업에 기록된 규칙 커밋이 있으면 그 버전을 사용하고, 지정·기록이 없으면 저장소의 로컬 통합 브랜치(`git rev-parse local/devel`)를 기본으로 삼는다. 작업 코드의 HEAD와 규칙 커밋은 따로 확인한다. 이전 Worktree에서는 `git show <규칙 커밋>:<저장소 상대 경로>`로 해당 버전의 스킬·참조 문서를 읽는다. 규칙 확인을 위해 checkout·merge하거나 작업 파일을 바꿀 필요는 없다. 지정한 버전을 읽을 수 없으면 그 참조를 알리고 어떤 버전을 적용할지만 확인한다.
2. **지정 커밋 우선** — 커밋이나 작업 ID가 주어지면 그 기록과 연결된 Worktree부터 읽는다. 축약 SHA는 `git rev-parse --verify --end-of-options <SHA>^{commit}`으로 확정한다. [공식 이슈의 플랫폼·프로젝트·번호](issue-provider.md) 또는 [내부 요청·주제·최초 커밋](#internal), 실제 브랜치·경로·HEAD, 승인 원본과 검증 대상을 대조한다. 후속 커밋·병합은 이력과 실제 diff로 확인한다. 대상이 하나로 확정되면 아래 3~5번을 이어간다.
   - **후보 탐색** — 지정 정보가 없거나 후보가 모호할 때, 경로·이력 불일치 또는 근거 부족 시 `git worktree list --porcelain`과 후보별 계획·보고서·상태 원본으로 넓혀 대조한다. 현재 폴더에 상태 파일이 없다는 이유만으로 신규 착수하지 않는다.
3. **마지막 승인 범위** — 선택한 작업의 마지막 [승인 원본](state-machine.md#approval-evidence)을 대상 계획 버전·단계·허용 변경·마지막 검증 결과와 대조한다. Batch는 [재개 기준](batch-mode.md#batch-mode)에 따라 실행 전 예산 승인만 대기했다면 기본값을 적용해 진행하고, 실행 이력이 있으면 기존 상한·누적 사용량과 잔여 예산을 대조한다. 구형 상태 파일의 `source_scope: APPROVED`나 누락된 모드 값만으로 현재 권한을 정하지 않는다. 대화·Issue 등 확인 가능한 승인 원본으로 해당 항목만 복원한다. 규칙 버전이 달라져도 기존 승인의 범위는 그대로다.
4. **검증** — 단계별 검사·대조 기록과 적용하는 규칙 버전의 [검증 기록과 실제 대상](#verification)을 대조한다. 종료된 작업에 새 규칙을 소급하지 않는다.
5. **다음 행동** — 대상과 권한이 특정되면 승인된 다음 행동을 진행한다. 이미 완료된 작업이면 완료 상태를 알린다. 기존 작업의 흔적 없이 신규 착수가 확인되면 해당 Tier의 착수 절차를 따른다. 후보가 겹치거나 요청한 재개 대상을 찾을 수 없을 때만, 작업 목표·브랜치 등 후보를 가르는 정보를 묻는다. 대상이 확실하고 승인 근거만 부족하면 그 행동만 보류하고 필요한 승인만 확인한다.

규칙 출처·커밋, 선택한 Worktree·HEAD, 마지막 승인 범위는 기존 대화나 기록에 한 줄로 남긴다. 상태 파일을 쓰는 Tier는 기존 재개 확인란과 `next_action`을 갱신한다. Light는 [기존 작업 기록 한 건](workflow.md#light-result)을 이어 쓴다. 스킬은 [호출 기준](integration-contract.md#router-timing)에 맞춰 재사용한다.

<a id="legacy" name="legacy"></a>

### 구형 상태를 새 규칙으로 재개할 때

기존 TODO_RECORDED와 IMPL_PLAN_DRAFTED는 승인 범위와 원본을 보존한 채 통합계획으로 대조하고 점검 누락만 보완한다.

기존 기록을 보존하고 새 규칙이 적용되는 진행 중인 작업만 `schema_version: 2`로 옮긴다. 확인 가능한 최초 승인 원본에서 `initial`과 허용 범위를 복원한다. 기존 `source_change`, `task_plan`, `implementation_plan`, `current_stage`, `batch_approval`은 과거 이력에만 남긴다. Batch의 기존 `approved_stages`와 예산·금지 사항은 그대로 제한으로 적용한다.

- `TASK_PLAN_APPROVED`·`IMPL_PLAN_APPROVED` 또는 계획 검토 대기 중이면 필요한 문서를 보완하고 [계획 점검](workflow.md#plan-check)부터 진행한다.
- `STAGE_REVIEW_PENDING`·`STAGE_APPROVED`이면 실제 커밋과 해당 단계 검사 근거를 대조한다. 근거가 충분하면 `STAGE_VERIFIED`로 이어간다. 부족하면 `STAGE_CHECKING`에서 재검사한다. 이미 일치하는 커밋은 다시 만들지 않는다.
- 그 밖의 상태도 검사 근거가 없으면 해당 단계부터 다시 확인한다. 승인 대기만을 이유로 둔 보류는 원본 권한이 충분할 때 해제한다. 검증 실패나 별도 권한 부족에 따른 보류는 유지한다.

### 이전 상태 파일 확인

재개할 때 새 경로에 상태 파일이 없으면 같은 Worktree의 이전 비추적 경로 `.scratch/workflow/state/`도 확인한다. 이슈와 승인 원본을 대조한 후 후속 갱신은 `aiworks/.scratch/workflow/state/`에만 기록한다. 두 위치에 서로 다른 상태가 있으면 승인 원본과 실제 브랜치를 먼저 대조한다.

## 4. 상태 갱신 순서

1. [상태 전이표](state-machine.md#transitions)에서 전제 조건을 확인하고 관련 산출물과 검증 결과를 먼저 갱신한다. 상태에는 [재개에 필요한 값과 원본 참조](workflow.md#stage-report)만 남긴다.
2. 전이 조건이 충족되면 본문에 [승인 근거](state-machine.md#approval-evidence)와 이전·이후 상태를 기록한다. 같은 편집에서 YAML의 `workflow`, `quality`, `stage_check`, `verification`, `approvals`, `updated_at`, `next_action`을 갱신한다.
3. 다음 단계에 진입하기 전에 현재 단계의 검사·대조 결과를 본문에 보존한다. 새 단계의 `stage_check`는 템플릿 기본값으로 초기화한다. 현재 단계의 재검사도 이전 결과를 보존하고 PENDING에서 시작한다. 변경이 최초 범위를 벗어나면 [범위 변경 절차](state-machine.md#holds)를 적용한다.

### 4.1 Batch 모드 갱신 규칙

신규 Standard·Full은 [두 문서 기준](../../manual/document-policy.md#verification-report)을 따른다. `stage_check.evidence`는 상태 본문 또는 실행 원본을 가리키고 `verification.report`에는 최종 결과보고서 경로를 고정한다. 최초 작성 전에는 검증 회차와 보류 근거를 상태 본문에서 확인한다. 예전 파일의 누락만으로 재작업하지 않는다.

요청·재개 시 [모드 판정](batch-mode.md#batch-mode), 단계 종료 시 [단계 진행 기록](batch-mode.md#batch-evidence), 중단 시 [Batch 중단 절차](batch-mode.md#batch-stop)를 따른다.

<a id="verification"></a>

## 5. 독립 검증 기록과 재개

- [적용 기준](verification.md#scope)에 따라 `verification.required`에 최종 검증 필요 여부를 기록한다. Standard LOW는 false, Standard MEDIUM과 Full은 true다. 누락·null은 미확정이다. LOW는 회차를 열지 않으며 나머지 검증 필드는 기본값으로 둔다.
- 착수 시 작업 분기 기준 커밋을 본문에 고정한다. 일반 단계에서는 회차를 만들지 않는다. 독립 검증을 시작할 때만 `attempt`를 Issue 단위로 1씩 올리고 `stage`, `scope`(FINAL 또는 STAGE), `plan_version`, `base_commit`, `head_commit`, `candidate_tree`를 기록한다. `result=PENDING`으로 시작하고 이전 검증자·검증 커밋은 이력에 보존한다.
- `verifier`에 검증자 식별자를, `result`에 PASS·FAIL·BLOCKED를 기록한다. `report`는 [동일한 보고서 경로](../../manual/document-policy.md#verification-report)를 계속 사용한다. 경로 미승인 등으로 기록할 수 없으면 상태 본문에 근거를 남기고 보류한다. 승인 후 같은 파일에 보완한다.
- `verified_commit`은 FINAL에서 검증한 구현 커밋, STAGE에서 후보와 일치하는 실제 단계 커밋이다. 중간 PASS는 해당 단계에만 유효하다. 재개·최종 승인 요청·통합 전에 모든 단계의 검사 결과와 커밋, 필수 독립 검증의 마지막 회차와 보고서, 계획·명령, [실제 변경](verification.md#target)을 대조한다. 최종 검증은 최초 기준부터 누적한 FINAL만 인정한다.
- 진행 중인 검증은 동일 대상·검증자와 실행 상태를 확인해 이어간다. 필요한 증거가 누락되거나 일치하지 않으면 [보류와 재검증](state-machine.md#holds)을 적용한다. 구형 기록은 적용 규칙과 원본으로 복원하고 기존 회차별 파일은 보존한다. 증거 없이 PASS나 미적용으로 간주하지 않는다.

## 6. 한계

Markdown은 동시 편집이나 미승인 실행을 차단하지 않는다. 비추적 `aiworks/.scratch/`의 상태 파일이 사라지면 작업 원본(공식 Issue 또는 내부 요청)·Git 기록과 실제 승인 메시지로 재구성한다.

<a id="handoff" name="handoff"></a>

## 다른 AI에게 세션을 넘길 때

진행 중인 작업을 다른 AI가 인수할 때만 보내는 쪽에서 `handoff`를 호출한다. 같은 AI의 재개, 단계 전환, 승인 대기, 통합은 기존 절차로 진행한다. 인계 메모는 OS 임시 디렉터리에 저장하고 그 경로를 전달한다. 본문은 다음 세 항목으로 한정한다.

- **Worktree·HEAD** — 작업 중인 Worktree의 실제 경로와 그곳에서 `git rev-parse HEAD`로 확인한 커밋.
- **마지막 승인 범위** — 확인된 단계·허용 작업과 승인 원본의 위치. 승인 대기 중인 행동은 그 상태를 표시한다.
- **다음 검증** — 이어서 실행할 검증 명령 또는 확인 방법과 기대 결과. 남은 검증이 없으면 ‘없음’으로 적는다.

받는 AI는 메모를 단서로 [재개 대상과 승인 원본](#resume)을 대조한다. Light의 저장소 기록은 기존 한 건에만 이어 쓴다.
