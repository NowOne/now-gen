# 개발 환경과 이전 배포 자료

처음 준비할 때는 [AI 개발 환경 설치와 확인](../../docs/now-gen/tools.md)을 따른다. [Graphify 설치](../../docs/now-gen/tools.md) · [도구 선택 설치](../../docs/now-gen/tools.md)

현재 명령은 [저장소 명령 폴더](../../.opencode/commands/)와 [등록된 스킬](../../docs/now-gen/tools.md#skills)을 확인한다. 아래 내용은 환경별 설정을 비교할 때 참고한다. 실제 소스 생성은 [현재 생성 절차와 승인 조건](../../docs/now-gen/patterns.md)을 따른다.

DBML 생성 규칙은 [현재 실행 스킬](../../.opencode/skills/dbml-gen/SKILL.md)과 [참조 문서](../../.opencode/skills/dbml-gen/references/)에서 관리한다. 아래 배포 예시와 참조 문서는 이전 환경 재현용으로 보존한다. 비교 기준은 저장소 커밋 `417de965c`다.

| 구분 | 참고 파일 |
|---|---|
| 런타임 메모 | [설치 기록](install.md) · [OpenCode 설정 예시](opencode/oh-my-opencode-slim.json) |
| 이전 명령 | [todaytodo](opencode/commands/todaytodo.md) · [todaytodo2](opencode/commands/todaytodo2.md) · [todaygit](opencode/commands/todaygit.md) |
| DBML 배포 예시 | [설명](opencode/skills/dbml-gen/SKILL.md) · [배포 파일](../prompt/dbml-gen-opencode-skill-ko.zip) · [동기화 스크립트](opencode/skills/dbml-gen/scripts/dbml-sync.mjs) |
| 이전 생성기 참조 | [입력 규칙](opencode/skills/dbml-gen/references/dbml-mapping.md) · [GenTest](opencode/skills/dbml-gen/references/gentest-pattern.md) · [실행 순서](opencode/skills/dbml-gen/references/execution-workflow.md) · [동기화](opencode/skills/dbml-gen/references/sync-procedure.md) · [예시](opencode/skills/dbml-gen/references/example.md) |

[이전 자료](../archive/README.md) · [작업 공간](../README.md)
