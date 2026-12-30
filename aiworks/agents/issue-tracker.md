# 로컬 이슈와 PRD

공식 작업 식별과 원격 변경은 [Issue 운영 규칙](hyper-waterfall/issue-provider.md)을 따른다. 작업 재개에 쓰는 로컬 상태 파일은 [상태 관리 규칙](hyper-waterfall/workflow-state-manager.md)에 따라 `aiworks/.scratch/workflow/state/`에 둔다.

## 규칙

- 스킬에서 이슈 발행(`publish`)을 요청하면 `aiworks/scratch/<feature-slug>/`에 로컬 초안을 만든다.
- PRD는 `aiworks/scratch/<feature-slug>/PRD.md`에 둔다.
- 구현 이슈는 `aiworks/scratch/<feature-slug>/issues/<NN>-<slug>.md`에 둔다. 번호는 `01`부터 시작한다.
- triage 상태는 각 이슈 파일 상단 근처의 `Status:` 라인에 기록한다. 상태 문자열은 `aiworks/agents/triage-labels.md`를 따른다.
- 코멘트와 대화 이력은 파일 하단 `## Comments` 섹션에 추가한다.

## 이슈 조회

로컬 초안은 전달받은 기능 경로나 파일로 찾는다. 공식 Issue 번호가 주어지면 지정된 플랫폼과 프로젝트에서 조회한다. 초안의 일련번호는 기능 디렉터리 안에서만 사용한다.
