# #334 구현계획
각 단계에서 Chrome 격리 응답과 실제 공개 함수를 사용해 변경 전 RED와 동일 입력 GREEN을 대조한다. 기존 97건 회귀와 타입, 포맷, 린트, 빌드 및 전체 품질 검사를 수행한다.
1. R1·R2. 같은 소유자와 권한일 때 화면을 유지하고 복귀 시 실제 조회 권한을 검증한다. 만료·변경·거부 시 즉시 폐기한다. 지연 저장·결과 미확정 잠금, 선택 경합, 검색 제출과 저장 후 재조회 분리 5건을 확인한다.
2. R3. #278 계약과 실제 사용자·회사·로그인 시점 및 CSRF 출처를 대조한다. HR HTML 요청과 지연 전후, 권한 거부·탭·회사 및 Studio를 검증한다. 서버 계약 부족 시 기존 보호 수준을 유지하고 필요한 변경과 근거를 별도로 기록한다.
3. R4·R5. 카탈로그 오류 두 건, Grid 선언과 미리보기, 입력당 Draft 쓰기 1회 검증. 동일한 검증과 DOM 접근만 공통화한다. 서버 변경과 범용 계층 도입 제외.
전체 검사에 pnpm codegen:check/typecheck/lint/format:check/test/build/build:sample/test:consumer, 카탈로그, HR·A2UI·tenant E2E, 기본·표본·선택 JAR 및 기존 자산과 복원, 저장·감사·이벤트, Graphify 및 독립 FINAL 대조를 포함한다. 실측되지 않은 조건은 PASS에서 제외한다.
2026-12-19 10:04 KST 범위 추가 승인 “서버 조회 경로와 테스트까지 승인하고 BATCH 계속”. R3은 관리자 서버의 인증된 소유자·CSRF 전용 no-store GET과 테스트(now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java, now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/controller/AdminSessionControllerTest.java)까지 허용. 기존 권한·CSRF 정책을 유지하고 DB·Schema·배포 변경은 제외한다.
2026-12-19 11:01 KST 추가 승인 “템플릿 경로 수정과 회귀 시험까지 승인하고 BATCH 계속 진행해줘.” FINAL 1회차 DEF-03에 한해 now-cm/now-cm-webui/src/main/resources/templates/a2ui/admin.html의 GET·AJAX 부트스트랩 URL 및 aiworks/working/2026_12/task_m6_329/probe.cjs의 게시본 경로와 두 표 구분 검사까지 포함한다. 루트와 /case의 실제 선택 JAR에서 HTTP 200, 두 경로, Revision 4와 소속 6명 및 AI 읽기 전용을 확인한다. 기존 base·dist/js, DB·스키마·배포는 변경하지 않는다.
