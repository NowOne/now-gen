> **이전 명령 예시** · 이 파일은 당시 동작을 비교하는 자료다. 실행할 때는 [현재 명령](../../../../.opencode/commands/todaygit.md)과 [todaygit 스킬](../../../../.agents/skills/todaygit/SKILL.md)의 인자와 승인 범위를 확인한다.

# /todaygit 명령어 정의

지정된 규칙에 따라 지금까지의 작업 내역을 정리하고 브랜치를 병합합니다.

## [핵심 지시 사항]
"지금까지 작업한 내용 전부 하나로 squash 해서 커밋해주고, task 브랜치이면 local/devel 브랜치에 머지까지 마무리해줘."

## [에이전트 실행 가이드라인]
1. **상태 체크**: 현재 브랜치 이름(`git branch --show-current`)과 변경 이력을 확인합니다.
2. **전체 Squash 커밋**: 
   - 작업 브랜치의 미푸시된 커밋들과 Staged 변경 사항을 `git reset --soft` 등을 활용해 **단 하나의 완성된 커밋**으로 `squash`하여 커밋 메시지와 함께 반영합니다.
3. **조건부 머지 (Task 브랜치일 때만)**:
   - 현재 브랜치명에 `task`가 포함되어 있다면, 즉시 `local/devel` 브랜치로 이동(`checkout`)한 뒤 방금 커밋한 task 브랜치를 `merge`하고 워크플로우를 종료합니다.
