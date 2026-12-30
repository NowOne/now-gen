# Hyper-Waterfall 사용자 가이드

## 1. Issue로 작업 시작하기

채팅에 플랫폼, 프로젝트, Issue 번호와 이번에 맡길 범위를 적습니다. 아래 번호와 마일스톤은 예시이므로 실제 작업 값으로 바꿔 쓰세요.

**번호 없는 내부 작업을 맡길 때**

> 내부 작업으로 이 대화의 1~5번 개선안 구현·검증·단계별 로컬 커밋을 승인해. 최종 결과를 보여줘.

기존 내부 작업이면 “검사 범위 개선 건, 마지막 승인 범위에서 이어가”처럼 주제를 알려주세요. 에이전트는 [원본 요청과 기준 커밋](../../agents/hyper-waterfall/workflow-state-manager.md#internal)을 대조합니다. 공식 Issue가 있는 작업에는 아래 형식을 사용합니다.

**GitHub에서 공개 API 변경을 맡길 때**

> GitHub `NowOne/now-msa` #125, 마일스톤 m100이야. 공개 API 응답 변경 건인데, 기존 호출자의 호환성을 유지해줘. 응답 매핑과 관련 호출자 변경, 계약·회귀 테스트, 단계별 로컬 커밋까지 승인해. 최종 검증 결과를 보여줘.

**GitLab에서 작은 문구를 고칠 때**

> GitLab `group/subgroup/now-msa` #126, 마일스톤 m100이야. 안내 문구의 ‘조히’를 ‘조회’로 고치고 화면에서 확인하는 범위를 승인해. LOW Light로 변경 전후, 화면에서 확인한 결과, 승인 상태를 짧은 기록 한 건에 남겨줘.

MEDIUM Light는 결과보고서 한 건에서 [수락 ID별 입력과 실제 결과](../../agents/hyper-waterfall/workflow.md#acceptance-id)를 확인합니다. 기능·버그 수정이라면 [같은 테스트의 수정 전 실패와 수정 후 통과](../../agents/hyper-waterfall/workflow.md#test-first), 회귀 검사 결과를 함께 봅니다.

OpenCode에서 플랫폼과 프로젝트를 이미 지정했다면 `/todaytodo 125`로 시작할 수도 있습니다. [명령 사용법](../../../.opencode/commands/todaytodo.md) · [Light 위험도별 기록](../../agents/hyper-waterfall/workflow.md#light-result)

## 2. 계획과 단계 결과 확인하기

최초 승인에 구현과 검증을 포함하면 계획서나 단계보고서에 따로 답할 필요가 없습니다. Standard와 Full은 통합계획 한 건으로 수락 조건과 검사 항목을 대조합니다. 계획 작성까지만 맡겼다면 그 지점에서 멈춥니다. [Tier별 실행](../../agents/hyper-waterfall/workflow.md#task-tiers)

GitHub #125의 응답 매핑을 바꿀 때는 [단계 검사](../../agents/hyper-waterfall/verification.md#stage-check)에서 다음과 같이 판단합니다.

| 확인 결과 | 다음 동작 |
| --- | --- |
| 기존 호출자와 새 응답의 정상·오류·경계 사례 통과 | 필요한 독립 검증을 마치고 커밋과 검사 대상을 대조한 뒤 다음 단계로 진행합니다. |
| 기존 호출자가 새 응답을 읽지 못함 | 호환성을 복구하고 [재검사 기준](../../agents/hyper-waterfall/quality.md#retry)에 따라 확인합니다. |
| 명령이 성공했지만 계약 테스트가 0건 실행됨 | 테스트 선택 조건을 고쳐 다시 실행합니다. 실행 여부를 확인할 수 없으면 보류합니다. |

**Batch 예시** — OpenCode의 `/todaytodo 127 batch`로 무인 실행을 지정할 수 있습니다. 허용 범위와 Batch 실행을 승인하면 예산을 따로 묻지 않습니다. 지정하지 않은 항목에는 [기본 예산](../../agents/hyper-waterfall/batch-mode.md#batch-input)을 적용합니다.

Batch에서는 [시작 문서와 최종 결과보고서](../../agents/hyper-waterfall/batch-mode.md#batch-documents)만 받습니다. 예를 들어 m100의 #127은 `task_m100_127.md`에 범위와 계획을 담고 `task_m100_127_report.md`에서 검증 판정과 남은 위험을 확인합니다. 단계 기록은 내부 상태로 관리합니다.

> #127에 명시한 파일과 작업 기록에 한해 변경·검증·로컬 커밋을 Batch로 승인해. 최종 보고서를 보여줘.

기본 상한은 적극 실행 120분, 파일 35개, 커밋 6개입니다. 예를 들어 “실행 시간은 90분까지”라고 덧붙이면 시간 상한만 바뀝니다. 재개할 때는 앞서 사용한 양을 이어서 계산합니다. 상한을 늘릴 때는 승인이 필요합니다.

### 도메인별 자동 검사

HR 조직, AM 권한 등 등록 도메인과 호출자의 변경을 평소처럼 요청하면 에이전트가 [기준선 측정부터 대시보드 갱신](../../agents/hyper-waterfall/quality.md)까지 실행합니다. 예를 들어 “AM 권한 부여 기간을 수정하고 관련 테스트와 최종 검증 결과를 보여줘”라고 요청합니다. 별도의 품질 명령을 입력할 필요가 없습니다.

보고서에서 `KNOWN`은 기존 실패나 생략이 남아 있다는 의미입니다. 변경 대상에 포함된 실패는 해결한 뒤에만 진행합니다. 공통 기반이나 검사 선정·판정 로직을 변경하면 전체 도메인을 검사합니다. 문서만 바꾸는 작업은 문서 검사 절차를 따릅니다.

### 독립 검증 결과 읽기

평소처럼 작업을 요청하면 됩니다. 단계마다 구현자가 자체 검증을 수행합니다. Standard MEDIUM과 Full에서는 모든 단계의 검사와 커밋 대조가 끝나면 별도 검증자가 `verify`로 전체 변경을 한 번 확인합니다. 그 결과를 최종 보고서에서 검토한 뒤 승인합니다.

- **LOW**는 Light와 Standard 모두 자체 검증만 수행합니다. 독립 검증 보고서는 없습니다.
- **Light MEDIUM**은 요청할 때만 검증하며 기존 기록에 결과를 남깁니다.
- **중간 독립 검증**은 LOW를 제외하고 직접 요청한 단계나 계획 점검에서 지정한 CRITICAL 주요 단계에서만 추가합니다. [적용 기준](../../agents/hyper-waterfall/verification.md#scope)

예를 들어 대화형에서 #127이 마일스톤 m100의 Standard MEDIUM 4단계 작업이면 네 단계를 모두 마친 뒤 최초 기준부터 전체 변경을 검증합니다. [검증 보고서](../../agents/hyper-waterfall/templates/verification-report.md)는 `task_m100_127_report.md`에 포함합니다.

- **PASS**이면 최종 보고서에 결과와 근거를 담아 최종 승인을 요청합니다. Batch에서도 최종 승인과 통합은 별도입니다.
- **FAIL**이면 완료한 커밋을 유지하고 영향받는 부분을 수정합니다. 영향받은 단계의 검사를 거쳐 전체를 다시 검증하고 같은 파일에 결과를 추가합니다.
- **BLOCKED**이면 검증자나 실행 환경 등 부족한 조건부터 해결합니다. Batch는 재개 전에 남은 예산과 허용 범위를 확인합니다.

## 3. 대화가 끊기거나 검증에 실패했을 때

이전 Worktree에 예전 명령이나 스킬이 남아 있으면 `local/devel`의 현재 todaytodo가 있는 원본 저장소에서 호출하고 작업 중인 Issue를 지정합니다. 명령을 시작한 폴더와 실제 수정할 Worktree는 달라도 됩니다. 예를 들어 승인된 Batch 작업에 `/todaytodo 127`을 입력하면 계획서·상태·승인 원본을 대조하고 기존 승인 범위에서 이어갑니다. GitHub #125라면 다음처럼 요청합니다. [재개 절차](../../agents/hyper-waterfall/workflow-state-manager.md#resume)

> GitHub `NowOne/now-msa` #125를 재개해줘. `aiworks/.scratch/workflow/state/task_github_125.md`와 실제 브랜치, 보고서, 마지막 승인 대화를 대조해서 내가 지금 검토할 문서를 알려줘.

같은 Issue에 본작업과 후속 수정이 있으면 작업 목표, 실제 브랜치·HEAD와 마지막 승인 내용을 비교합니다. 하나로 확인되면 그대로 진행합니다. 둘 다 가능하면 “원래 기능 개발과 후속 수정 중 어느 작업을 이어갈까요?”처럼 구분에 필요한 질문만 합니다.

예를 들어 `stage: 2`, `state: STAGE_CHECKING`이면 2단계의 필수 검사 결과와 후보 트리를 확인합니다. 결과가 누락됐거나 검증한 코드가 달라졌으면 다시 검사합니다. 이전 양식의 승인 기록만으로 검사를 통과할 수 없습니다. [보류와 재개 기준](../../agents/hyper-waterfall/state-machine.md#holds)

테스트 실패로 `hold: BLOCKED`가 표시되었다면 “#125의 2단계에서 실패한 테스트 이름과 오류, 같은 단계에서 다시 검증할 방법을 알려줘”라고 요청합니다.

Light 작업 #126은 “앞선 문구 수정 승인 대화와 실제 변경을 확인하고, 기존 LOW 기록이 있으면 그 파일에 이어줘”라고 요청합니다.

### 다른 AI가 이어받을 때

현재 AI에게 “이 작업을 다른 AI에게 넘겨줘”라고 요청하면 `handoff`로 임시 메모를 만들고 경로를 알려줍니다. 메모에는 Worktree·HEAD, 마지막 승인 범위, 다음 검증만 담습니다. 다음 AI에게 Issue와 메모 경로를 알려주면 실제 작업 위치와 승인 원본을 대조해 재개합니다. 같은 AI와 계속 작업할 때는 평소처럼 `todaytodo`를 사용합니다. [인계 기준](../../agents/hyper-waterfall/workflow-state-manager.md#handoff)

## 4. 결과 확인과 작업 종료

최종 보고서에서 수락 조건별 결과와 남은 위험을 확인합니다. 아래는 #125의 최종 검토부터 종료까지 각 시점에 보내는 답장 예시입니다. [통합·종료 조건](../../agents/hyper-waterfall/state-machine.md#transitions) · [플랫폼별 명령](../../agents/hyper-waterfall/issue-provider.md)

1. **최종 보고서를 확인한 뒤** — “#125 최종 보고서 v1과 계약 테스트 결과를 확인했어. 최종 결과를 승인해.”
2. **로컬 통합을 진행할 때** — “#125 작업 브랜치를 `local/devel`에 통합하는 것을 승인해. 통합 검증 결과를 알려줘.”
3. **Issue를 닫을 때** — “통합 검증 결과를 확인했어. GitHub `NowOne/now-msa` #125 종료를 승인해.”
