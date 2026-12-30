# #334 V1.1.0 · local/task334 · R3 세션 확인과 HR 화면 분리

#278 로그인 필터가 검증하는 세션 SID와 사용자·회사·로그인 시각, 업무 페이지 접근 검사, CSRF를 대조했다. 기존 브라우저 경로 중 HR HTML만 소유자 세 값을 함께 제공했다. 10:04 별도 승인을 받은 두 Java 파일을 추가했다. GET /adm/api/session은 ADMIN과 지정 메뉴 권한을 확인하고 no-store 응답으로 기존 소유자, 재로그인 구분용 SID 해시, CSRF만 전달한다. DB·스키마·배포 변경 없음. session.ts에서 특정 업무 경로와 HTML 파싱을 제거했다. app.ts가 업무명을 전달하며 실제 GraphQL 읽기와 Studio 권한을 별도로 유지한다.

- hyper-waterfall, skill-router, tdd, java-coding-standards. 서버 RED 404 → MockMvc 3/3·spotlessCheck PASS. 무인증·세션 없음 401, 관리자 권한 없음 403, 같은 계정의 HR 403과 허용 메뉴 am-menu 200, 비루트·재로그인 대조. build/334/java-green3.log. pnpm codegen:check·typecheck·lint·format:check·test 99/99·build PASS.
- 모의 Chrome 단일 관찰. 기준 2493aa3da 목록 62ms HTML 2+GraphQL 1, 복귀 168ms HTML 7+GraphQL 3. 변경 후 목록 47ms 세션 2+GraphQL 1, 복귀 167ms 세션 2+GraphQL 3, HR HTML 0. 복귀는 고정 대기 150ms 포함, 성능 결론 제외. 중간 세션 요청 6회 실패를 표시·저장이 없는 복귀 요청 묶음의 전후 확인으로 줄였다. 일반 읽기·쓰기의 전후 검사는 유지한다. R1·R2 전부 재통과. Playwright 강제 포커스로 hidden=false인 시험을 보완해 실제 탭 숨김과 복귀도 확인했다.
- 실제 격리 JAR M7 단계 1~3 PASS. build/334/m71~m73/jar-browser.log. 익명·복제 탭·로그아웃·재로그인·GraphQL 권한 회수, /sample 회사 전환과 이전 응답 폐기, 뒤로 가기·초안 접근 차단·자산 복원·AJAX 대조. 다음은 R4·R5 및 누적 검사.

Full HIGH BATCH. 단계 범위 대조 및 전체 도메인 quick·gate 통과. 중간 독립 검증 대상 아님. 커밋 대조는 상태 파일에 기록한다.
검사 후보 45930982bb6dc717621057242f15ac0310f930ab, 근거 aiworks\quiality\2026-12-19\hyper-waterfall\10-01-15_all\2026-12-19_10-20-31_stage\evidence.json
