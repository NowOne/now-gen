# #156 최종 결과보고서 — 무효화 실패 로그 키 원문 제거

**Batch Stage 1~3 완료, 최종 승인 대기.** `m100` · `local/task156`. `AbstractBaseCaffeineCache.remove`의 실패 로그에서 키와 예외 원문을 제거하고 작업 메시지와 예외 클래스명만 남겼다. 캐시 동작, 공개 API, 운영·테스트 의존성, L2 및 AM은 변경하지 않았다.

- 기준선 25건 통과(`89f9842c3`). 로그 회귀 테스트로 기존 키 노출을 재현했고, 수정 후 선택 테스트 11건과 Spotless 통과(`27a3f5041`).
- 최종 오프라인 모듈 빌드 종료 0, 테스트 26건 통과, 실패·오류·건너뜀 0. Graphify 종료 0, HTML 미생성. 명령과 증거는 [Stage 3 보고서](../../working/2026_12/task_m100_156_stage3.md)에 기록했다.
- 실제 운영 로그나 공유 DB는 검증하지 않았다. 통합·push·Issue 종료는 별도 승인 대상이다.

## Stage 2 중단 이력

**당시 중단 사유:** 수정된 `logger.error` 호출 줄바꿈이 Spotless 기준과 달랐다.

- `m100` · `local/task156` · Stage 2 `BLOCKED`. 기준선 25건 통과 및 마지막 완료 커밋 `89f9842c3`.
- 테스트 먼저 실행 시 기존 코드의 SLF4J 호출 인자가 기대와 달라 종료 1. 수정 후 `AbstractBaseCaffeineCacheLoggingTest` 1건 및 `DefaultCmCacheTest` 10건 통과, 실패·오류·건너뜀 0. 증거는 대상 모듈 `build/test-results/test/TEST-*.xml`.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:spotlessCheck`: 종료 1, `AbstractBaseCaffeineCache.java` 호출 한 곳의 줄바꿈 위반. 증거: `%LOCALAPPDATA%/Temp/opencode/task156-stage2-{red,green,spotless}.log`.
- 최초 실패 때 추가 소스 수정·커밋 없이 중단했다.
- 승인 후 호출을 세 줄로 배치했다. 선택 테스트 태스크는 성공했으나 새 세 줄에 LF가 생겨 Spotless는 종료 1이었다. 로그 `task156-stage2-retry.log`에서 내용은 동일하고 줄 끝만 LF에서 CRLF로 바뀌어야 함을 확인했다. 재중단했고 커밋은 없다.
- 두 번째 승인 후 CRLF만 맞추고 선택 테스트와 Spotless를 재실행했다. 종료 0, 선택 테스트 11건 통과를 확인하고 Stage 2를 커밋했다.
