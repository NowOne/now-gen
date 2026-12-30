# #155 수정 Batch 최종 보고 — AM 캐시 우회

**수정 범위 완료, 최종 승인 대기.** 역할·권한·메뉴 조회 키를 삭제 키와 맞춘 개발자 변경을 `9c3fb5aff`로 보존했고, AM 빈 세 개의 우회 구현은 `4eae5f60d`로 분리했다. 다른 캐시 배선은 유지했다.

재승인 후 신규 Java 두 파일의 LF를 CRLF로만 바꿨다. 선택 테스트 재실행 4건 통과(실패·오류·건너뜀 0), 대상 Spotless 종료 0. 권한 철회 후 접근 거부와 원본 오류 시 이전 권한 미사용을 격리 테스트로 확인했다. `GRAPHIFY_VIZ_NODE_LIMIT=0`으로 Graphify 갱신 종료 0, HTML 미생성. 정확한 명령과 증거는 [Stage 2](../../working/2026_12/task_m100_155_stage2_v2.md), [Stage 3](../../working/2026_12/task_m100_155_stage3_v2.md)에 기록했다.

실제 공유 DB·다중 JVM, 배포 후 조회 부하, 기존 세션·진행 요청은 검증하지 않았다. 공통 L2 삭제 실패·재적재·TTL·그룹 삭제도 해결하지 않았다. v1 재현 테스트는 작업 공간에 보존했으며 수정 Batch 커밋에서 제외했다. #155는 종료하지 않는다.

## Stage 2 최초 중단 이력

**당시 중단 사유:** 관리자 서버 Spotless에서 신규 `AmNoOpSolidCache.java`, `AmCacheBypassTest.java`의 포맷 위반을 보고했다.

- `m100` · `local/task155` · 수정 Stage 2 `BLOCKED`. Stage 1 개발자 변경 및 보고서 커밋은 `9c3fb5aff`.
- `.\gradlew.bat --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.AmCacheBypassTest`: 종료 0. XML 4건 통과, 실패·오류·건너뜀 0.
- `.\gradlew.bat --offline --console=plain :now-am:now-am-inter-default:spotlessCheck :now-mvc-server:now-admin-mvc-server:spotlessCheck`: 종료 1. 관리자 서버 `spotlessJavaCheck` 실패.
- 증거: `now-mvc-server/now-admin-mvc-server/build/test-results/test/TEST-com.nowone.web.mvc.spring.config.AmCacheBypassTest.xml`, `%LOCALAPPDATA%/Temp/opencode/task155-stage2-{test,spotless}.log`.
- 당시 Stage 2 변경을 미커밋으로 보존했다. 이후 재승인 및 검증을 거쳐 위와 같이 완료했다.
