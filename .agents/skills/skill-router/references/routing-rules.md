# 작업 분류 및 Skill 후보 규칙

실제 변경에 해당하는 유형을 모두 기록하고 후보를 합친다. 여러 유형에 걸친 스킬은 한 번만 후보에 넣는다.

| 작업 유형 | 신호 | Skill 후보 |
|---|---|---|
| NEW_FEATURE | 신규 기능·엔드포인트 | grill-with-docs, to-spec, tdd, code-review |
| BUG_FIX | 재현 가능한 오류 | diagnosing-bugs, tdd, code-review |
| REFACTOR | 외부 동작 유지·구조 변경 | codebase-design, tdd, code-review |
| ARCHITECTURE | 모듈 경계·인터페이스 설계 | domain-modeling, codebase-design, code-review |
| DATABASE | DBML·JPA·마이그레이션 | domain-modeling, tdd, code-review |
| SECURITY | 인증·인가·암호화·CSP | diagnosing-bugs, tdd, code-review, 프로젝트 보안 Skill |
| TEST | 테스트 추가·개선 | tdd |
| DOCUMENTATION | 설명·가이드 | 문서 작성·검토 스킬 |
| PERFORMANCE | 병목·처리량·메모리 | diagnosing-bugs, tdd, code-review |

후보 중 이번 단계에 사용할 스킬은 [단계별 선택 기준](workflow-mapping.md)에서 정한다.
