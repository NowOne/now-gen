# Hyper-Waterfall 독립 검증 단계 편입 · LOW

2026-12-14 · Light · 별도 Issue 없는 운영 규칙 변경 · 기준 `local/devel`의 `a2bfcf67c`

- 변경 — [verify](../../../.agents/skills/verify/SKILL.md)를 [최종 승인 요청 직전](../../agents/hyper-waterfall/verification.md#scope)으로 옮겼다. LOW는 자체 검증만 수행한다. Standard MEDIUM과 Full은 기본 1회 전체 검증하며 예외 중간 검증·재검증 내역은 Issue당 한 파일에 누적한다. Light MEDIUM은 요청 시 기존 기록을 사용한다.
- 확인 — 스킬 6개 형식, 운영 문서와 스킬 28개의 로컬 링크 295개(절 참조 143개), 상태 전이표 23행, YAML과 보고서 표, `git diff --check`를 자체 점검했다. LOW의 최종 보고 경로와 일반 단계 커밋 후 전체 검증 경로를 구분해 확인했다.
- 범위 — Light LOW로 별도 독립 검증을 실행하지 않았다. 운영 지침만 변경해 Gradle과 Graphify를 생략했다. 실제 Issue 상태와 CI는 변경하지 않았다.
- 승인 — 작업지시자의 편입·간소화 및 LOW 제외 요청을 반영했다. 최종 승인 대기 중이다.
