# AI 작업 공간

**[작업 번호로 찾기](records/README.md) · [일자별 기록](records/dates.md) · [문서 보관 규칙](manual/document-policy.md)**

**“GitHub #2 개발해줘”**처럼 요청하면 AI가 [PRD와 이슈](agents/issue-tracker.md)를 찾아 [저장소 규칙](../AGENTS.md)에 따라 구현하고 검증한다. CMS V1.1.0의 범위와 이슈 순서는 [CMS PRD](../docs/requirements/cms-v110.md)에서 확인한다.

## 무엇을 하려는가?

| 작업 | 시작할 곳 | 이어서 확인할 자료 |
|---|---|---|
| 작업을 맡거나 이어받기 | [실행 범위](../docs/guide/workflow.md#entry) · [이전 작업 재개](#resume) | [공식 이슈 확인](agents/issue-provider.md) · [기존 기록](records/README.md) |
| 결과 확인 | [완료 기준](../docs/requirements/done.md) | [검사 선택](../docs/guide/tools.md#quality) · [과거 결과](report/README.md) |
| 이슈를 제안하거나 의견 반영 | [기능 요청 양식](../.github/ISSUE_TEMPLATE/기능-요청.md) | [요구 색인](../docs/requirements/README.md) · [피드백](feedback/README.md) |
| 코드 품질과 설계 근거 조사 | [평가 방법과 회차별 결과](agents/evaluation/reports/README.md) | [도메인 분석](analysis/README.md) · [실험과 초안](draft/README.md) |
| AI 개발 환경 준비 | [개발 도구와 검사](../docs/guide/tools.md) | [저장소 스킬 등록표](../docs/guide/tools.md#skills) |
| AI에 요청할 내용 준비 | [프롬프트와 요구사항 예시](prompt/README.md) | [개발 환경 예시](coding-agent/README.md) |

<a id="resume"></a>

## 개발자와 AI가 작업을 이어받을 때

해당 Worktree에서 원래 요청과 현재 변경을 대조한다. 기존 코드와 검사 결과로 확인되는 내용은 그대로 활용하고 달라진 조건과 남은 작업만 확인한다. 원격 반영이나 운영 변경 권한은 이전 기록의 예시에서 추론하지 않는다.

| 비슷한 경로 | 구분 |
|---|---|
| [`scratch/`](scratch/README.md) | 등록 전 선택적으로 작성한 초안과 과거 기록. 현재 작업 범위와 상태는 공식 이슈에서 확인한다. |
| [`quiality/`](quiality/README.md) | 도구가 쓰는 실제 경로다. 날짜별 실행 결과는 로컬에 남고 공유할 판정과 근거는 보고서에 적는다. |

[구체적인 작업 사례](records/README.md#example)
