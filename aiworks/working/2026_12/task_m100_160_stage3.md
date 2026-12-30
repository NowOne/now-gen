# #160 Stage 3 — 최종 검증

- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build :now-cm:now-cm-data-jpa:build --rerun-tasks`: 종료 0, 18개 작업 실행, 포맷·패키징 통과. XML data 49건, data-jpa 43건, 실패·오류·건너뜀 0. 로그 `%LOCALAPPDATA%/Temp/opencode/task160-stage3-build.log`.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`: 종료 0, 39,637 노드·94,016 에지, HTML 미생성. SQL 파서 누락과 일부 추출 경고는 그래프 한계이며 산출물은 커밋하지 않는다.
- 생산 소스·설정·DB 변경 없이 테스트 두 파일과 문서만 변경했다. 페이지 비교표는 [최종 결과보고서](../../report/2026_12/task_m100_160_report.md)에 있다.
