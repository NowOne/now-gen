> **이전 명령 예시** · 이 파일은 당시 동작을 비교하는 자료다. 실행할 때는 [현재 명령](../../../.opencode/commands/todaytodo.md)과 [todaytodo 스킬](../../../.agents/skills/todaytodo/SKILL.md)의 인자와 승인 범위를 확인한다.

# /todaytodo 명령어 정의

## 목적
1. `AGENTS.md`의 규칙과 절차를 준수하여 `aiworks/todos` 파일에 명시된 오늘 할 일을 처리합니다. 
2. 명령어 실행 시 입력된 인자($ARGUMENTS)에 따라 작업 범위를 결정하고 알맞은 Git 브랜치를 생성합니다.

## 실행 절차 및 프롬프트 가이드라인
1. **컨텍스트 확인**: `AGENTS.md`와 `aiworks/todos` 파일을 읽고 파악하세요.
2. **대상 식별 ($ARGUMENTS)**:
   - 날짜 계산 규칙: `yyyy_mm`은 현재 시스템 날짜 기준(예: 2026년 10월인 경우 `2026_10`)으로 치환하여 적용합니다.
   - 인자가 `all`이거나 비어있다면: `aiworks/todos/2026_10`(현재 연월)에 있는 오늘의 할 일 전체를 대상으로 잡습니다.
   - 인자가 `#36`처럼 특정 번호나 키워드라면: `aiworks/todos` 내에서 해당 식별자(예: #36)를 가진 요구사항만 타겟으로 지정합니다.
   - 인자가 `#36`처럼 특정 번호나 키워드라면 GitHub 이슈 $ARGUMENTS를 조회한 후에 작업을 합니다.
3. **새 브랜치 생성**: `AGENTS.md`에 기술된 브랜치 명명 컨벤션(예: `local/task36` 등)을 식별하고, 절차에 맞추어 시작.
4. **작업 및 규칙 이행**: 타겟팅된 할 일 요구사항을 `AGENTS.md` 지침에 맞춰 완벽하게 구현 및 수정하세요.
5. **`git commit` 규칙**: 최초 승인 범위에서 [단계 검사](../../agents/hyper-waterfall/verification.md#stage-check)를 통과하면 커밋하고 바로 다음 단계로 진행한다.
