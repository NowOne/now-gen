# Hyper-Waterfall 운영 문서 이동과 스킬 확인

2026-12-14 · Light · LOW · 별도 이슈 없는 저장소 운영 문서 변경 · 기준 `a2bfcf67c`

- 변경 — [스킬 진입점](../../../.agents/skills/hyper-waterfall/SKILL.md)은 기존 이름과 위치를 유지했다. [작업 절차](../../agents/hyper-waterfall/workflow.md)와 이미 이동된 참조 문서 7개를 같은 경로에서 읽도록 수정했다. [독립 검증 절차](../../agents/hyper-waterfall/verification.md)와 [보고서 양식](../../agents/hyper-waterfall/templates/verification-report.md)도 연결했다.
- 확인 — Codex의 `skills/list`를 새로 조회해 관련 스킬 6개가 활성화됐고 프로젝트 오류가 없음을 확인했다. 6개 모두 `quick_validate.py`를 통과했다. 운영 문서와 스킬 28개에서 로컬 링크 241개와 그중 절 참조 98개를 확인했다. 깨진 링크는 이동 직후 72개에서 0개로 줄었다. 기존 절차·참조 7개의 본문 보존, YAML 예시와 상태 기본값, `git diff --check`도 확인했다.
- 범위 — OpenCode 명령 3개의 스킬 경로는 유효하다. 로컬 `opencode api --standalone skill.list`는 이동 전후 모두 빈 목록을 반환해 자동 등록은 확인하지 못했다. 운영 코드 변경이 없어 Gradle과 Graphify는 실행하지 않았다.
- 승인 — 작업지시자의 이동 및 검증 요청으로 진행했다. 최종 승인 대기 중이다.
