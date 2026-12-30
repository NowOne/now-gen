# #327 M4-03 DataTables 서버 페이징과 정렬 단계 검증

- M4-02 ef971b422 기반. DataTables 3.1.4, Select 4.1.1, 기본 CSS 3.1.4 고정. npm 잠금 파일에서 Select와 CSS 패키지가 같은 DataTables 단일 버전을 참조한다. ESM Select 등록 소스 `dataTables.select.mjs`는 `datatables.net` import 후 확장의 4.1.1 등록. 기존 관리자 `adminlayout.html`은 `dataTables.select.min.js`(4.1.1)를 실제 선언하고 `select.dataTables.js`는 jQuery 스타일 래퍼로 신규 코드에 참조하지 않는다.
- `createGrid` 공통 API와 서버-side DataTables 어댑터. 실제 draw·start/length를 0 기반 페이지로 변환, 정렬 허용 열만 전달, 선택 해제 및 조회 취소, 필터의 페이지 초기화, 외부 검색 조건이 적용된 총건수 의미에 따라 recordsTotal/recordsFiltered에 서버 총건수 사용. 늦은 이전 draw 및 dispose 후 응답 폐기.
- RED 실제 Chrome 동적 import 실패. 동일 테스트 GREEN `build/327/grid.json`: 첫 4행, 실제 next 버튼 두 번째 2행, 총 6/6, 필터 reset page 0, job DESC, 늦은 이전 응답이 최신 1행을 덮지 않음, clear 시 중단·0행 및 widget dispose. 실제 Select 이벤트 선택 r0 1회, 해제 1회. 초기 서버 요청 0. 이전 #327 직접 실제 GraphQL의 동일 4+2 페이지 ID·총건수와 실측. 통합 UI에서 다시 실제 JAR 조회 확인 예정.
- pnpm typecheck·lint·format·전체 Vitest 48/48 PASS.
- Graphify 갱신 PASS 53,290 노드 및 133,087 간선. 전체 품질 stage PASS(quick/gate/boundaries/architecture), 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/2026-12-18_18-13-27_stage/evidence.json`.
