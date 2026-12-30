# #163 Stage 1 — 기준선과 치환 소비자 확인

- `m100` · `local/task163` · 기준 `a9e793a5e`. `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build --dry-run` 및 `--dry-run`을 제외한 실제 빌드: 각각 종료 0. 생성·배포·서버 실행 없음. 실제 빌드 9개 작업 및 테스트 56건 통과, 실패·오류·건너뜀 0. 로그 `%LOCALAPPDATA%/Temp/opencode/task163-stage1-{dry,build}.log`.
- `ProjectGenerateService.java:349–353`은 `prefix`, `projectName`을 담은 맵을 사용하고, `:332`의 이전 호출은 주석이다. `AbstractSourceGenerator.java:123–126`으로 연결되는 `processTemplate` 호출을 검색했고, 명시적 null/빈 맵 호출이나 이전 원문 반환에 의존한다는 계약은 확인하지 못했다.
- 생성기 본체는 읽기 전용으로 조사했다. 잠재적 동적 빈 맵과 외부 소비자의 실행 결과는 검증하지 않았다. Stage 1에는 Java 변경이 없다.
