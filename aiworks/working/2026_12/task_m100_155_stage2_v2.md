# #155 수정 Stage 2 — AM 캐시 우회 검증

AM 역할·권한·메뉴 빈만 저장하지 않는 캐시로 연결했다. 빈 이름과 관리자 등록, 비 AM 캐시 배선을 유지했다.

최초 선택 테스트는 4건 통과했지만 Spotless가 신규 두 파일의 LF 줄바꿈을 거부했다. 재승인 후 두 파일을 CRLF로만 바꿨으며 코드 내용은 동일하다.

`.\gradlew.bat --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests com.nowone.web.mvc.spring.config.AmCacheBypassTest :now-am:now-am-inter-default:spotlessCheck :now-mvc-server:now-admin-mvc-server:spotlessCheck`: dry-run 및 실제 실행 모두 종료 0. 선택 테스트 4건 실행, 실패·오류·건너뜀 0. 철회 후 접근 거부, 원본 예외에서 이전 권한 미사용, AM 빈 등록 및 다른 캐시 유지가 확인됐다. 실제 공유 DB·다중 JVM은 검증하지 않았다.

증거: 관리자 모듈의 `build/test-results/test/TEST-com.nowone.web.mvc.spring.config.AmCacheBypassTest.xml`, `%LOCALAPPDATA%/Temp/opencode/task155-stage2-format-retry-{dry-run,validation}.log`.
