# [#392](https://github.com/NowOne/now-msa/issues/392) 부서 사용자 화면의 Thymeleaf 본문과 라우터 연동

[실행 계획](../../plans/2026_12/task_m6_392.md) · Full HIGH · Batch · 기준 9dd0c5f74e4d0ca77eebe666e762e05ce3e08fb8

## 변경과 복원

기존 MVC 권한 처리 후 정상 화면 이름·요청 경로·방법이 일치하고 SPA를 패키징한 경우에만 `/adm/hr-dept-user?ui=nowjs`가 새 화면을 선택한다. GET은 Vite 자산과 부서 사용자 원본을 함께 보내고 POST는 같은 템플릿의 frag-content를 보낸다. 첫 화면을 그대로 사용하고 후속 응답은 세션, 출처, 콘텐츠 유형과 정적 구조를 확인한 뒤 교체한다. 실패 시 주소의 ui와 menu 매개변수를 제거하고 다시 연다.

관리자 번들은 타 업무에 HR 전용 조회를 먼저 요청하지 않는다. HR 데이터 요청에는 회사와 로그인 세대가 일치하는 화면별 증명을 적용한다. 새 서버 주소, 권한 정책, DBML, GraphQL 스키마, 기존 JS 번들 변경은 없다.

## 검사 근거

로컬 build/392 아래 원본을 보존했다. Node 24.24.0, pnpm 10.34.10을 사용했다.

| 구분 | 근거와 결과 |
| --- | --- |
| 변경 전후 | contract/fragment.json과 repair-root 및 repair-ctx의 fragment.json에서 기본·A2UI·선택 화면의 GET 문서와 CSRF POST 본문 모두 200. 변경 후 선택 화면에만 표식이 있다. |
| AC-01 | 양쪽 경로에서 직접 진입과 새로고침의 초기 본문 POST 0회, 소속 목록 0회, 0행이다. 세션과 부서 트리 조회는 별도다. 레거시 스크립트를 차단한 채 연구소 6행 → 해제 0행 → 재선택 6행 → joboid05 1행을 확인했다. 메뉴와 뒤로·앞으로 이동은 합계 3회 POST다. |
| AC-02 | 잘못된 버전·모듈·중복 루트·실행 태그·이벤트 속성 거부, 교체 전 화면 분리와 새 DOM 유지 확인. 느린 응답 취소와 중복 이동은 라우터 단위 검사로 확인했다. |
| AC-03 | 편집 중 뒤로 가기를 취소한 뒤 입력 유지. 로그인 HTML·회사 변경·메뉴 권한 회수 후 본문과 대화상자 0건. 제한 계정은 초기 0행 및 수정 버튼 활성 0건. 소속 조회 시 HTTP 403 및 GraphQL ACCESS_DENIED 직후에도 보호 DOM과 부서명 0건. 의도한 403에 해당하는 Chrome 네트워크 진단을 경로별 1건씩 구분했고 나머지 콘솔 오류는 0건이다. 관리자 예제에서 공통 코드 직접 진입 HR 권한과 데이터 요청 0건, 조회 도중 HR 권한 거절 시 화면 노출 0건. |
| UI와 소비자 | python -B scripts/worktree.py ui 기준 29파일 176건 → 30파일 177건. ui403.log와 표본·관리자·게시본·작업 공간·세션 브라우저 검사 통과. 작업 공간과 세션은 설치된 playwright-core를 표준 입력에서 연결했다. |
| Java와 회귀 | red.log의 선택 뷰 실패를 재현한 뒤 green2.log의 A2uiAdminViewTest와 양쪽 Spotless 통과. full-before.log와 full-after.log의 관리자 256건 → 258건, compare.log에서 기존 사례 상태·실패 유형·메시지 동일, 신규 2건 통과. WebUI test는 NO-SOURCE다. |
| 실행 JAR | 격리 H2의 NowJsViteJarTest.packagedSpaUsesRegisteredGet, 후보 JAR SHA-256 08FCBBF855A000E40E21E632ADF6A881036163EF3789EC73B9A21F86C4E1CA93. |

## 전체 도메인 품질 검사

공통 빌드 설정이 바뀌므로 11개 도메인에 대해 격리 기준선, 단계 검사와 최종 검사를 실행했다. aiworks/quiality/2026-12-20/hyper-waterfall/20-43-01_all의 원본을 기준으로 기준선 1,131건, Gate 583건, 모듈 경계 11건, 아키텍처 3건, 최종 Full 1,131건, 계약 11건과 추가 표본 71건이 각 실행에서 통과했다. Python 검사 124건 통과. 실행 간 중복 사례는 합산하지 않았다.

## 한계와 남은 위험

관리자 전체 비교 명령은 전후 모두 실패했다. `python -B scripts/worktree.py gradle --offline :now-mvc-server:now-admin-mvc-server:test --rerun`에서 CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments가 adminCmsContent의 `param.nowJsApp != null` 평가에서 실패한다. 범위 밖 CMS는 변경하지 않았다. 조건부 브라우저 검사 5건은 양쪽 일반 실행에서 생략됐고, 그중 SPA JAR 검사를 별도로 실행했다.

별칭 메뉴, 로그인 응답, 회사 전환과 권한 회수는 브라우저에서 응답을 대체했다. 실제 메뉴 API는 여전히 HR 권한을 전제로 한다. 타 업무는 관리자 예제에서만 확인했다. 운영 환경, 다른 회사로의 실제 로그인 전환, 전체 쓰기 작업은 검증하지 않았다. 통합 시 Graphify를 갱신한다. #387은 보류 상태다.

## 검증 1회차 · FINAL

- 검증 HEAD 47094c8b296bad5fa4e434546aa693dbbda71fc7 · 트리 41a1f08901bc1bbb314dedd3a7329297f7d0fec6
- 판정 FAIL
- 구현 미참여 검증자 /root/verify392. 2026-12-20 21시 08분 16초부터 21시 09분 35초까지 Windows, Node 24, Chrome의 local/task392에서 검증했다. 시작·종료 시 기준 대비 14파일, 인덱스와 작업 파일이 검증 트리와 일치했다.
- AC-01과 AC-02 통과. final-root와 final-ctx 초기 0회, 선택·해제·재선택·필터 6→0→6→1, 이동 POST 3회. AC-03에서 세션 증명 직후 소속 목록 요청을 HTTP 403으로 대체하면 선택 목록과 트리에 부서명이 남는 문제를 2회 재현했다.
- 첫 JAR에서 red403으로 재현 후 세션 접근 계층에서 소속 조회와 변경의 권한 거절을 화면 폐기로 연결했다. 추가 세션 조회와 쓰기 재전송은 하지 않는다. 브라우저 테스트에 HTTP 403 및 HTTP 200의 GraphQL 권한 거절을 추가했다. 두 번째 후보에서는 이 두 파일만 수정했다. Java 코드와 템플릿이 같아 해당 단위 검사와 비교 XML은 재사용했다. UI·소비자·브라우저와 전체 도메인 단계 및 최종 검사는 다시 수행했다.

## 검증 2회차 · FINAL

- 검증 HEAD 9015650087f741d90f87c07926e6606fc70ea2ec · 트리 e81c51e03a3079f414a4d9f2af5bf0fbec1c2a84
- 판정 PASS
- 구현에 참여하지 않은 /root/verify392가 2026-12-20 21시 20분 54초부터 21시 21분 19초까지 Windows, Node 24, Chrome에서 재검증했다. local/task392의 승인 범위는 [계획 1절](../../plans/2026_12/task_m6_392.md)과 같다. 시작·종료 시 기준 대비 14개 파일, HEAD와 트리, 인덱스와 작업 파일 일치. 미추적 파일과 공백 오류가 없다.
- AC-01 PASS. repair-root와 repair-ctx의 첫 본문 POST·소속 조회 0회, 6→0→6→1행, 후속 본문 POST 3회와 기존 기본·A2UI 응답을 확인했다.
- AC-02 PASS. 출처·CSRF·단일 루트 검사와 라우터 취소·교체에 대한 1회차 근거를 양쪽 실행 JAR의 재검사와 대조했다.
- AC-03 PASS. 같은 격리 브라우저에서 HTTP 403, HTTP 403과 후속 세션 거절, HTTP 200의 GraphQL ACCESS_DENIED 세 경우를 검증자가 직접 재실행했다. 각 경우 실패 요청 1회, 보호 DOM 0개, 접근 거절 문구만 남았다. 미저장 이탈 취소, 회사 변경과 메뉴 회수, 타 업무 사전 조회 분리도 통과했다.
- 검증자는 ui403.log와 브라우저 5개 시나리오 묶음의 원본을 확인하고 compare.py로 기존 실패와 생략 사유를 대조했다. 21-16-52_stage와 21-20-36_final의 트리와 PASS를 대조했다. 실제 회사 변경, 운영 환경과 전체 쓰기 시나리오는 위 한계와 같다.

최종 승인 및 local/devel 통합은 작업지시자의 결정 후 진행한다.
