# #327 M4-04 부서 사용자 조회 통합 단계 검증

## 대상과 구현

- 기준 `3ff6a3640428112121d9b14e25cf7c5194951f58`, 선행 M4-03 `dd4dd94216bddc564d635978b9abe91f9726adf8`. 승인된 읽기 전용 HR 조회에 필요한 `src/department-users.js`의 기존 오류 코드 변환 함수 공개·재사용을 계획에 명시했다. 표본 함수의 기존 동작은 그대로 유지한다.
- 실제 관리자 인증 소유자(회사·사용자·로그인 시점), 엔드포인트 및 CSRF의 요청 시작/응답 적용 시점 일치 확인. 페이지 소유자나 인증 문맥이 바뀌면 진행 중인 Tree/Grid 요청을 취소하고 목록·선택을 비운다. 업무 데이터를 브라우저 저장소에 보관하지 않는다. 개발 미리보기는 합성 데이터이며 실제 업무 조회는 관리자 JAR의 인증 소유자 정보를 사용한다.
- 왼쪽 Wunderbaum, 부서 보조 선택·해제, 오른쪽 직무 코드 검색, 서버 페이지·정렬 및 단일 행 선택 Grid. 동일한 부서 활성화 이벤트는 요청 한 건으로 연결된다. 실제 관리자 GET과 메뉴 POST 선택 인자, Manifest 기반 동일 출처 브리지와 root별 생명주기, 뒤로/앞으로 및 BFCache 재연결을 구현했다. 선택 앱에서 수정·삭제 UI가 나타나지 않는다.
- 기존 원본 base 및 dist/js, 서버 소스·DB·Schema·A2UI 카탈로그는 변경하지 않았다. `local/devel`은 착수 이후 #279 작업 커밋으로 `2cca3f345fad8a8654578d1a33350ed4b6e4322a`까지 전진했다. #327 최초 고정 기준을 유지하며 최종 승인 시 새로운 기준 및 #279 변경의 실제 영향을 대조한다.

## 실제 실행 결과

- RED 종전 JAR에서 신규 `.nowjs-tree`가 누락되어 실패(`build/327/m4-04-red.log`). 초기 통합 JAR에서는 Tree와 보조 선택의 접근성 이름 중복을 발견했다. 분리 후 두 컨텍스트에서 동일 시험 통과. 언어 전환 후 후속 draw가 이전 언어 제목으로 돌아가는 사례도 실제 Chrome으로 재현·수정했다. 최종 통합 시험에서 en 키보드 재조회와 새 제목 유지 검증.
- 소속 페이지가 totalCount/offset에 비해 일부 행을 누락하는 사례 RED 1건, 마지막 부분 페이지와 정확한 행 수 조건 보강 후 GREEN 7/7. 전체 패키지 49/49, codegen check/typecheck/lint/format, 앱·표본·공개 라이브러리 빌드, 독립 JS/TS 소비 검사 PASS.
- 최종 실제 관리자 앱 JAR 격리 검증 `build/327/run-6730810034920494542/{root,app}.json`, 루트와 `/nowjs-check` 결과 동일. 초기 소속 요청 0. #322 6개 ID 전체 일치, joboid05 1개(b18df99c8a86), 미일치 0개, 초기화 6개, 실제 서버 페이지 4+2 및 ASC/DESC, 검색 필터의 page 0 복귀. 같은 부서 재클릭 0회 추가 요청, 1조작 1회, 선택 해제 0행, A→B 뒤 A 늦은 응답 폐기, cancel·owner 변경 시 빈 목록, 재진입·뒤로/앞으로 초기 상태, IME·필수/readonly·오류 복구, 도움말 초점 복귀, 390px, ko/en 및 관리자 테마, BFCache 모두 PASS. 제한 계정 GET에는 신규 소속 요청 0, 직접 API ACCESS_DENIED.
- #322 기존/A2UI/표본 및 기본 복원 JAR 실행 `build/322/run-5612760386833797694/{vite,default}.json`: 기존 초기 소속 1회, A2UI 0회, 표본 자체 0회(동시 기존 1회). 소속 ID 6→1 및 빈/재진입 일치. 기존/A2UI 동일 노드 재클릭/해제 활성 6행 유지, 표본 0행, 신규는 명시 해제 0행. 기본 JAR 기본 경로와 접근 거부 회귀 통과.
- JAR 자산 대조 `build/327/assets.json`: #278 통합 JAR과 비교한 레거시 원본 535개, dist/js 4개와 설정·HR 기존 페이지 스크립트 전체 해시 일치. 표본 자산 2개, 앱 3개(Manifest JS/CSS와 POST 브리지), 기본 JAR 선택 산출물 없음. 신규 번들·CSS에 jsTree 0, A2UI catalog check PASS. 변경된 HR Thymeleaf는 선택 앱과 기존 화면의 가드 두 줄. 실제 M1 기존 JAR 검증 1/1, `build/327/m1-app/jar.json`과 Manifest 응답 해시 일치, 두 번 진입 6→1 및 정확한 GraphQL 요청 수.
- Graphify 최종 갱신 53,316 노드 및 133,164 간선, 문서 검사 격리 도구 준비 후 errors=0(232페이지, 7,613링크, 61화면). 기본 패키지 환경에 `graphql-core` 누락으로 첫 문서 검사 미실행, 매뉴얼의 build/docs-tools 설치 후 성공.
- 기존 M3 실행 검증 1/1(`build/326/run-8355819092965331/app.json`). 390px(350/350), 1280px(990/990) 영역 내 스크롤 범위, 기존 셸 계산 스타일 불변, Dialog 분리·초점·폭·재연결 확인. M4 자체 실 JAR 검증에서 기존 M2/M3 조회·취소·오류·언어·조합·권한 정책을 `listWithPage` 계약에 맞춰 다시 실행했다. 기존 M2/M3의 역사적 `list` 모의 응답 시험은 보존했다.
- 공식 `python -B project-test e2e hr --offline` PASS 1/1, `build/test-evidence/20261218-183505-a3c2d5ea/summary.json`. 공식 `python -B project-test e2e a2ui --offline` PASS 1/1, 실패·누락·건너뜀 0, `build/test-evidence/20261218-183522-dbb4879a/summary.json`, 실제 `a2ui/trace.json` 화면 61개. #322의 40개 입력 당시 실패 이력을 유지하고 현재 #323 개선으로 기본·확장 매핑 검증이 정식 통과했음을 확인했다.
- 기존 A2UI 공개 카탈로그의 `A2JsTreeUI`는 호환성 영역에 남아 있으며 변경 경로에 포함되지 않는다. 신규 now-js는 jsTree 등록·의존성·어댑터·전용 CSS를 추가하지 않고 동작은 Wunderbaum으로 연결한다.
- 최종 JAR에서 기존 Select의 런타임 등록 주체와 버전을 재대조(`build/327/run-9135767507053658007/root.json`). Select 4.1.1, 실제 `base/extlib/datatables/js/dataTables.select.min.js` 요청 1개 및 `select.dataTables.js` 래퍼 요청 0개. 기존 Wunderbaum 스타일 2개, 오래된 jsTree 스타일·이미지 요청 0개, 연구소 6행 정상. 신규 Select의 이벤트 수는 Stage3의 실제 선택 1회·해제 1회 근거를 유지한다.
- 전체 도메인 품질 stage PASS(quick/gate/boundaries/architecture), `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/2026-12-18_18-39-24_stage/evidence.json`. 실제 승인 범위 33개 파일, 단계 커밋 4개 및 최종 보고·독립 보고 2개 파일 예산 잔여.
