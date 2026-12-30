---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m8_334.md §2'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DDL · Issue 조작 · push/merge · 승인된 조회 경로·템플릿 외 서버/DB/Schema 변경'
quality:
  domains: [all]
---
# #334 M8 선행 안정화 수행계획
## 1. 최초 승인과 기준
“#320을 참고해서 #334 BATCH 모드로 진행해줘.” 2026-12-19 KST, [#320](https://github.com/NowOne/now-msa/issues/320) 및 [#334](https://github.com/NowOne/now-msa/issues/334) 조회. #330 이후 2493aa3da 기준 local/task334, V1.1.0, Full HIGH. 통합·종료는 별도 승인. 원문은 build/334/issue.md 보관.
## 2. 허용 범위
- now-ui/now-js/src 아래 app.ts, main.js, session/session{,.test}.ts, network/transport{,.test}.ts, domains/hr/{department-users,membership,membership-editor,membership-write,user-picker,membership-preview,session}.ts, ui/tree/{index,adapters/wunderbaum}.ts, a2ui/{document,document.test,studio-panel,studio-transport,studio,studio.test}.ts 및 관련 회귀 검사.
- 이 계획과 _impl, aiworks/todos/2026_12/todo_20261219.md, aiworks/working/2026_12/task_m8_334/probe.cjs, 같은 접두사의 _stage1~3, _verify, aiworks/report/2026_12/task_m8_334_report.md와 로컬 상태·검증 출력. 기존 자산·패키지 불변.
- 2026-12-19 10:04 KST 범위 추가 승인 “서버 조회 경로와 테스트까지 승인하고 BATCH 계속”. R3은 관리자 서버의 인증된 소유자·CSRF 전용 no-store GET과 테스트(now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java, now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/controller/AdminSessionControllerTest.java)까지 허용. 기존 권한·CSRF 정책을 유지하고 DB·Schema·배포 변경은 제외한다.
- 2026-12-19 11:01 KST 추가 승인 “템플릿 경로 수정과 회귀 시험까지 승인하고 BATCH 계속 진행해줘.” FINAL 1회차 DEF-03에 한해 now-cm/now-cm-webui/src/main/resources/templates/a2ui/admin.html의 GET·AJAX 부트스트랩 URL 및 aiworks/working/2026_12/task_m6_329/probe.cjs의 게시본 경로와 두 표 구분 검사까지 포함한다. 루트와 /case의 실제 선택 JAR에서 HTTP 200, 두 경로, Revision 4와 소속 6명 및 AI 읽기 전용을 확인한다. 기존 base·dist/js, DB·스키마·배포는 변경하지 않는다.
## 3. 검증 및 복원
waterfall.py baseline → 각 stage → final → report (--domain all, 시작 SHA 고정). 실제 JAR·브라우저와 모의를 구분하고 최종 후보는 독립 verify로 확인한다. 실패 시 단계 진행 보류, 승인된 이전 JAR과 화면 선택으로 복귀하며 미확정 쓰기 자동 재실행 금지. SSO 실서버는 #320 별도. #331 착수 제외.
