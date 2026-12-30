# #156 Stage 1 — 오프라인 기준선

- `m100` · `local/task156` · 기준 `7593babd9`.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:build --dry-run`: 종료 0. 대상 모듈의 빌드·포맷·테스트만 계획됐고 생성·외부 연동 작업은 없었다.
- 같은 명령에서 `--dry-run` 제외: 종료 0, 7개 작업 실행. XML 기준 기존 테스트 25건 통과(11+10+4), 실패·오류·건너뜀 0.
- 증거: `now-cm/now-cm-cache/build/test-results/test/TEST-*.xml`, `%LOCALAPPDATA%/Temp/opencode/task156-stage1-{dry,build}.log`.
- 소스 변경 없음. 다음 단계에서 공개 `remove` 호출에 합성 키와 실패 예외를 주입해 SLF4J 호출을 관찰한다.
