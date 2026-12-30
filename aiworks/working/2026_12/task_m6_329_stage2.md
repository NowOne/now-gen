# #329 Stage 2 — A2UI 실행기와 HR 선택 Binding

공식 HR 템플릿을 검증한 후 선택 앱을 시작한다. Surface가 끝나면 실행 동작을 해제하고, Tree의 선택을 Grid 조회 및 소속 편집 groupOid에 한 번 전달한다. 기존 HR 서비스와 편집기를 그대로 사용한다.

- Surface 수명·등록되지 않은 동작·거부 문서·중복 선택·해제·종료 테스트 RED 2/2 (신규 API 미구현) 이후 GREEN 2/2. 전체 Vitest 73/73, typecheck/codegen, lint, 포맷, app/lib 빌드, 독립 JS/TS 소비자 PASS.
- 실제 관리자 선택 JAR: 루트 및 /nowjs-check 모두 6→1 조회와 재진입, 기존 자산 및 신규 앱 HTTP 200 확인. build/329/{root,app}/jar.json.
- 실제 전용 JAR 통합 검사: build/329/{m6-root,m6-app}/m6.json. 부서 선택 요청 중복 0, 해제 뒤 지연 결과 0, 비루트 Surface 종료 뒤 지연 결과 0, 재진입 6명. 기존 #328 사용자 선택·초점·390px·ko/en·상세 및 소속 추가·수정·해제, 응답 유실·중복·무권한 쓰기 차단·계정 및 별도 소속·감사 보존·복구 통과. 임시 H2와 루프백 JAR만 사용했다.
- 구형 nowone.page/1 bindDepartment는 등록된 departments→members 관계에서만 v2 binding으로 변환된다. A2JsTreeUI 등 지원하지 않는 업무 위젯은 신규 선택 실행기의 전환 대상에서 제외된다. 기존 실행기 및 공식 61개 템플릿 등록 근거는 보존한다.
- 348,709바이트 공식 카탈로그의 관련 계약을 포함한 신규 앱 빌드 그룹으로 인해 번들 minify 581.70kB, gzip 135.69kB(Vite 500kB 안내). 동작 검증을 통과했으며 독립 배포/성능 수락은 후속 M10에서 판정한다.
- 전 도메인 stage quick/gate/boundaries/architecture PASS. 증거 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-18_23-52-51_stage/evidence.json.
