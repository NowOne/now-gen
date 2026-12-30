> **이전 명령 예시** · 이 파일은 당시 동작을 비교하는 자료다. 실행할 때는 [현재 명령](../../../../.opencode/commands/todaytodo.md)과 [todaytodo 스킬](../../../../.agents/skills/todaytodo/SKILL.md)의 인자와 승인 범위를 확인한다.

Hyper-Waterfall을 사용해 $ARGUMENTS에 지정된 Issue를 진행해줘.

1. AGENTS.md와 Hyper-Waterfall Skill을 준수해.
2. 현재 시스템 날짜를 기준으로 yyyy_mm, yyyymmdd를 변환해.
3. Git Remote에서 GitHub/GitLab Provider와 프로젝트를 식별하고, Issue를 조회하여 마일스톤을 확인해.
4. aiworks/todos와 기존 Workflow 상태·계획서·보고서·승인 이력을 확인해.
5. [todaytodo 스킬](../../../../.agents/skills/todaytodo/SKILL.md)에 따라 최초 승인과 기존 검사 결과를 대조하고 Workflow State Manager와 Skill Router를 적용해.
6. 최초 승인 범위에서 계획을 점검하고 단계별 테스트와 검증을 통과하면 커밋한 뒤 바로 이어가.
7. 범위 안의 실패는 수정·재검증하고, 완료 시 검증 근거와 함께 최종 승인을 요청해.

Provider·프로젝트·Issue·마일스톤을 확인할 수 없으면 임의로 추정하지 말고 사용자에게 확인해.
