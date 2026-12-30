# AI 작업 공간

**[작업 번호로 찾기](records/README.md) · [일자별 기록](records/dates.md) · [요청과 승인](../docs/now-gen/workflow.md#entry) · [이전 작업 재개](#resume) · [문서 보관 규칙](manual/document-policy.md)**

일반 작업은 [저장소 규칙](../AGENTS.md)에 따라 결과만 전달한다. 이 공간은 기존 기록을 찾거나 별도로 요청한 자료를 보관할 때 사용한다. 현재 제품 동작은 [프로젝트 위키](../docs/now-gen/README.md), 기능별 완료 여부는 [요구별 이관 판정과 수락 조건](../docs/now-gen/requirements/README.md)에서 확인한다.

V1.1.0을 진행한다면 [요구별 우선순위와 범위](../docs/now-gen/requirements/README.md) → [270~276 작업 기록](records/200-276.md#range-270) → [이후 작업 검색](records/README.md#search) 순으로 확인한다.

## 무엇을 하려는가?

| 작업 | 시작할 곳 | 이어서 확인할 자료 |
|---|---|---|
| 작업을 맡거나 이어받기 | [실행 범위](../docs/now-gen/workflow.md#entry) · [이전 작업 재개](#resume) | [기존 기록](records/README.md) · [오늘 할 일](todos/) |
| 결과 확인 | [완료 기준](../docs/now-gen/requirements/done.md) | [검사 선택](../docs/now-gen/tools.md#quality) · [과거 결과](report/README.md) |
| 이슈를 제안하거나 의견 반영 | [로컬 초안](scratch/README.md) · [이슈 작성](agents/issue-template.md) | [피드백](feedback/README.md) · [외부 PR 검토](pr/README.md) · [공식 이슈 운영](agents/hyper-waterfall/issue-provider.md) |
| 코드 품질과 설계 근거 조사 | [평가 방법과 회차별 결과](agents/evaluation/reports/README.md) | [도메인 분석](analysis/README.md) · [기술 조사](tech/README.md) · [실험과 초안](draft/README.md) |
| AI 개발 환경 준비 | [개발 도구와 검사](../docs/now-gen/tools.md) | [Graphify](../docs/now-gen/tools.md) · [도구 선택](../docs/now-gen/tools.md) · [저장소 스킬 등록표](../docs/now-gen/tools.md#skills) |
| AI에 요청할 내용 준비 | [프롬프트와 요구사항 예시](prompt/README.md) | [개발 환경 예시](coding-agent/README.md) · [이전 자료와 경로 변경](archive/README.md) |

<a id="resume"></a>

## 개발자와 AI가 작업을 이어받을 때

`now_gen`에서 원래 요청과 현재 변경을 대조한다. 기존 코드와 검사 결과로 확인되는 내용은 그대로 활용하고 달라진 조건과 남은 작업만 확인한다. 원격 반영이나 운영 변경 권한은 이전 기록의 예시에서 추론하지 않는다.

과거 계획·단계 보고서와 [Hyper-Waterfall 가이드](manual/hyper-waterfall/README.md)는 해당 절차를 명시적으로 요청하거나 이전 기록을 해석할 때만 참조한다.

| 비슷한 경로 | 구분 |
|---|---|
| [`scratch/`](scratch/README.md) | 팀이 공유하는 기능별 PRD와 이슈 초안. 폴더 안의 순번은 기능별로 다시 시작한다. |
| `.scratch/workflow/state/` | Git에서 제외하는 개인 재개 상태. 다른 환경에서는 [승인과 작업 기록](agents/hyper-waterfall/workflow-state-manager.md#resume)으로 대조한다. |
| [`quiality/`](quiality/README.md) | 도구가 쓰는 실제 경로다. 날짜별 실행 결과는 로컬에 남고 공유할 판정과 근거는 보고서에 적는다. |

[구체적인 작업 사례](records/README.md#example) · [운영 규칙과 기록 위치](manual/document-policy.md) · [과거 소스 복원 없이 읽기](archive/sources.md)
