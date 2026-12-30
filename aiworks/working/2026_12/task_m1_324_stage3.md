# #324 · M1-03 선택 빌드와 JAR 자산 격리

- 대상 local/task324 · Full HIGH BATCH · 기존 선택 표본 `nowJsVite`와 신규 앱 `nowJsApp`은 독립 선택한다. 신규 TypeScript 진입 src/app.ts, Vite dist/app·Manifest, Gradle 생성 리소스 및 Thymeleaf 조각을 연결했다. 기존 JavaScript 표본은 dist/sample/Vite WebJar 경로로 유지한다. 두 플래그 동시 선택 시 신규 URL의 표본 루트는 하나다.
- RED: 기존 소스에서 `bootJar -PnowJsApp=true` 실제 JAR에 신규 Manifest가 없음을 확인했다. 구현 후 5개 JAR을 같은 도구로 순차 빌드하고 비교했다. 기존 Gradle 데몬의 Node 25 PATH 오류는 고정 Node 24.24.0/pnpm 10.34.10 환경의 `--no-daemon`으로 해소했다.
- 기존 #323과 5개 JAR의 base 535개, dist/js 4개, 설정 해시 일치. 기본 시작과 기본 복귀 JAR SHA256이 완전히 동일하다. 선택 앱·표본·동시 선택에는 지정 산출물만 존재한다. JAR 비교 도구: [compare_jars.py](task_m1_324/compare_jars.py).

| 빌드 | JAR SHA256 앞 12자리 | 기존 표본 자산 | 신규 앱 자산 |
| --- | --- | ---: | ---: |
| 기본 시작 | d0dd246d15af | 0 | 0 |
| 기존 선택 | f9eca215417a | 2 | 0 |
| 신규 선택 | ba57848dd389 | 0 | 2 |
| 둘 다 선택 | 1990754dcea8 | 2 | 2 |
| 기본 복귀 | d0dd246d15af | 0 | 0 |

- 비루트 Context Path 검사에서 기존 A2UI Grid 타임아웃과 404가 기본/신규 선택 양쪽에서 재현됐다. 신규 앱 자체는 6→1 조회와 JS/CSS 200이었다. 기존 HR 페이지 스크립트의 Context Path 미생성도 발견해 해당 화면 GET/POST Thymeleaf URL 표현식만 보완했다. 이후 Context Path의 app JS/CSS, 네 기존 JS의 직접 GET 결과를 실제 JAR 해시와 대조했다. 신규 앱 2회 방문당 부서 2회, 소속 목록 4회(6→1 각각), 루트 1개. 로그인 시 /favicon.ico 404는 기본과 선택 JAR 동일하며 이후 앱에서 추가 오류 0. 기존 A2UI 비루트 전체 동작은 별도 비교 실패로 기록했고 루트의 기존/A2UI 회귀를 별도 실행했다. 수정 후 비루트 HR 페이지 JS 5건 모두 /nowjs-check 아래 HTTP 200 및 직접 GET SHA256 19aed6a40875… 일치.
- Java 검증 코드 Palantir 포맷 규칙을 적용했다. 초기 한 줄의 포맷 실패를 직접 수정 후 `spotlessJavaCheck` 통과. 최종 패키지 잠금 설치·typecheck/lint/format/test 2/2/build/build:sample/test:consumer 통과. 독립 소비 도구는 pnpm 실행 경로를 재사용하도록 보완하고 lint·독립 소비를 재실행했다. 문서 검사 232페이지·7605링크 오류 0. Graphify 최종 증분 갱신 성공(52858노드,132278간선), 기존 추출 제한 경고 보존.
- 브라우저 실행 근거: build/324/browser-context-login-baseline/jar.json, browser-app-context-verified/jar.json, browser-legacy-sample/jar.json, browser-new-app/jar.json, browser-combined/jar.json, browser-default-return/jar.json. 재현 명령은 개발 가이드 및 각 단계 로그에 남겼다.

- 공식 소비자 HR E2E: `python -B project-test e2e hr --offline` 1통과·0실패·0건너뜀·0누락, build/test-evidence/20261218-104210-d4339ae2/summary.json. 기본 복귀 JAR 기존·A2UI 화면 연구소 6→joboid05 1 및 관리자 메뉴 POST 200 확인.

- 도메인별 단계 검사 all PASS, 후보 트리 b363224b0901b0d5589adfa25917c169f6519fcd. quick {'PASS': 320}; gate {'PASS': 567}; boundaries {'PASS': 10}; architecture {'PASS': 3} 확인. 근거 aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_10-48-42_stage/evidence.json 및 index.html.
- 단계 자체 검사 PASS. 최종 누적 품질 검사와 별도 독립 FINAL 검증으로 진입한다.
