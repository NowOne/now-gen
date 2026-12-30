# #162 Stage 1 — 오프라인 기준선과 소비자 확인

- `m100` · `local/task162` · 기준 `a7f7db064`. `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build --dry-run` 및 동일 명령의 실제 실행 모두 종료 0. 생성·서버·외부 연동 태스크 없음. 실제 빌드 9개 작업, XML 기준 테스트 49건 통과, 실패·오류·건너뜀 0. 로그 `%LOCALAPPDATA%/Temp/opencode/task162-stage1-{dry,build}.log`.
- `EntityInfo.getFieldList()`와 `AbstractSourceGenerator.java:86–88`의 반환 별칭을 추적했다. 저장소 내 주요 소비자는 순회하거나 크기를 읽는다. `git grep`과 생성 테스트의 생성자 호출 후 사용 조사에서 구조 변경 의존을 확인하지 못했다. 생성 테스트는 실행하지 않았다.
- `FieldInfoJson`이 `FieldInfo`를 상속하므로 `FieldInfo` 계약은 변경하지 않는다. 외부 프로젝트에서 반환 목록을 수정하는지는 미검증이며, 읽기 전용 반환으로 바뀌는 점을 최종 보고에 명시한다.
