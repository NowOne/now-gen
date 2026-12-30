# #163 Stage 2 — 빈 치환 맵 회귀 수정

- `StringVarUtil`의 두 치환 경로에서 빈 맵 조기 반환을 제거하고 null 맵만 `Map.of()`로 정규화했다. null 템플릿 반환, 맵 전용 조회, 구분자 및 Commons Text 치환 설정을 유지했다.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.template.StringVarUtilTest`: 수정 전 34건 중 예상 단언 실패 16건, 종료 1. 수정 후 실제 실행 34건 통과, 실패·오류·건너뜀 0, 종료 0.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:spotlessCheck`: 종료 0. 절대 경로로 승인 파일 두 개만 포맷했으며 `git diff --check`도 통과했다.
- 증거: `%LOCALAPPDATA%/Temp/opencode/task163-stage2-{red,green}.{log,xml}` 및 `task163-stage2-spotless.log`. 생성기와 외부 서비스는 실행하지 않았다.
