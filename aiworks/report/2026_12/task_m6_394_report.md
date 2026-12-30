# [#394](https://github.com/NowOne/now-msa/issues/394) 신규 WebUI JavaScript 의존성 제거

[실행 계획](../../plans/2026_12/task_m6_394.md) · Full HIGH · Batch · 기준 9a950463d754de020ac880077a8c2f9d92257e8a

## 변경과 복구

#392 검증 결과가 local/devel에 반영된 뒤 local/task394에서 작업했다. 기존 관리자와 시험 화면은 그대로 두고 /adm/a2ui-test 및 /page/a2ui-test에서 ui=nowjs를 선택하면 기존 모달과 스크립트가 없는 문서를 제공한다. 관리자는 SPA 전체 문서로 연결하고 체크리스트는 기본 HTML 입력으로 표시한다. 기존 화면으로 돌아갈 때 전체 문서를 다시 연다.

장면은 Stage 3의 표식과 객체 좌표를 등각 투영해 그린다. NPC 모드에서 등록된 요약 API만 조회하고 안내와 응답을 텍스트로 표시한다. 어댑터 종료 시 진행 중인 요청과 화면을 정리한다. WebJar 로더 대신 @uppy/core 5.2.0, @uppy/dashboard 5.1.1, @uppy/xhr-upload 5.2.0과 CSS를 첨부 청크에 포함했다. DataTables 3.1.8의 선택적 jQuery 탐색을 Vite 변환에서 차단했다. 버전을 변경하면 전역 접근 시험을 다시 확인해야 한다.

## 수락 결과

| 항목 | 검사와 관찰 | 결과 |
| --- | --- | --- |
| AC-01 | 앱과 관리자 SPA 빌드 자산 검사 및 Chrome에서 기존 전역 접근과 기존 JS 요청 차단. 관리자 17개 화면에서 탐지 0건 | 통과 |
| AC-02 | 실 Uppy 컴포넌트에 시험 파일을 넣고 모의 HTTP 400 뒤 수동 재시도와 취소를 실행했다. 전송 2회, 취소 1회. 도움말 모달 열기와 닫기, 일반·NPC 시작과 종료, Studio 게시·복원 9건과 게시본 5건을 확인했다. | 지원 범위 통과 |
| AC-03 | 격리 H2 관리자 JAR에서 루트와 /nowjs-check 각각 기본·A2UI·선택 HR 및 두 A2UI 표본 GET·POST 200. 기존 JS 차단 상태의 직접 장면 실행과 종료, HR 재진입·공통 CSS 적용 확인. 모의 NPC의 img 문자열은 텍스트로 유지하고 해당 요소 생성 0건 | 통과 |

## 검사 근거

- Node 24.24.0과 pnpm 10.34.10에서 python -B scripts/worktree.py ui 실행. build/base.log와 build/ui3.log 모두 30파일 177건, 타입·lint·포맷·소비자·빌드 통과. 최초에는 --install로 고정 의존성을 준비했다.
- 관리자 Vite 빌드 후 node examples/verify-admin.mjs --built, node examples/verify-studio.mjs, node examples/verify-publication.mjs를 두 번 실행했다. build/built3.log, studio3.log, pub3.log와 같은 이름의 4회차 로그에서 결과가 일치했다.
- 관리자 JAR SHA-256 CC901F168A3C60A0C09F33017C46E225E7ED2494568DE508504FC33CCCD0798B. nowJsApp과 nowJsSpa를 함께 빌드하고 NOWJS_TEST_SPA와 NOWJS_RELEASE를 both, NOWJS_FRAGMENT_TEST를 isolation으로 설정했다. NowJsViteJarTest.packagedSpaUsesRegisteredGet의 build/jarctx.log, jarroot.log 및 build/jar-ctx와 jar-root의 fragment.json, spa.json을 대조했다.
- 최초 전역 차단에서 jQuery 조회를 재현했다. UI 구조 검사에서 새 p 생성이 검출되어 로컬 템플릿으로 옮겼다. 실행 JAR 검사에서 /nowjs-check 오탐, 기존 main 셸 및 style 파일명 가정을 발견했다. 현재 div#app 아래의 main과 실제 HR CSS 규칙·응답을 검사한다. 별도 SPA 단독 패키징은 이번 검증 대상에서 제외했다.
- 11개 도메인 기준선과 최종 전체 회귀 각각 1,131건, 단계 Gate 583건·모듈 경계 11건·아키텍처 3건, 최종 계약 11건·추가 표본 71건, Python 124건 통과. 실행별 중복 사례는 합산하지 않았다. 원본은 aiworks/quiality/2026-12-20/hyper-waterfall/21-28-22_all에 있다.

## 보류와 통합 유의점

- HOLD · 새 문서 안에서 장면 편집기, 기존 엔진의 애니메이션·포털 전체 동작은 제공하지 않는다. 편집기는 기존 페이지 전체 이동으로 유지한다. 운영 메뉴 등록, 운영 업로드 저장과 삭제, 운영 게시 및 배포는 검증하지 않았다. #387은 보류다.
- #393과 FLM 화면, Studio, 모달 구조 및 공급사 CSS 격리 검사가 겹친다. #394는 어댑터와 실행 경로를 변경했다. #395와 관리자 Vite 설정 및 SPA 자산 검사를 통합할 때 전역 탐색 차단과 지연 CSS를 다시 대조한다.
- 서버 API, DBML, GraphQL 스키마, 기존 WebJar 원본 변경은 없다. 복구는 선택 매개변수를 제거하고 기존 문서로 재진입한다. Graphify 갱신은 통합 시 수행한다.
- 22시 08분 기준 누적 실행 42분 이내, 보고서 포함 24파일·2커밋 예정. 한도 120분·35파일·6커밋. 작업지시자의 최종 승인과 통합은 대기 중이다.

## 검증 1회차 · FINAL

- 검증 HEAD 5e76b49088afe42a743c7bccce056fb894f6934a · 트리 90140637dac55a2e34d7d627d703b0f352dff31b
- 판정 PASS
- 구현에 참여하지 않은 /root/verify394가 2026년 12월 20일 22시 01분 28초부터 22시 07분 37초까지 Windows, Node 24.24.0, pnpm 10.34.10, Chrome에서 독립 검증했다. D:/nowworks/wt/task394/now-msa의 기준 대비 23파일과 단계·최종 트리가 일치했고 미추적·미커밋 변경과 공백 오류는 0건이었다.
- AC-01 · 관리자 앱 6개, SPA 23개 JS의 기존 경로·전역 표식 0건과 두 번들의 Uppy CSS를 확인했다.
- AC-02 · 관리자 17화면, Studio 9건, 게시본 5건을 직접 재실행했다. 390px 한국어와 1280px 영어 각각 2회 추가 실행에서 NPC 중복 클릭 조회 1회, 종료 후 늦은 응답 표시 및 캔버스 잔존 0건이었다.
- AC-03 · 두 실행 JAR 경로의 기존·신규 GET과 POST 200, 장면 종료, SPA 오류 및 입력 HTML 실행 0건을 확인했다. 전체 회귀와 UI 검사 원본에서 실패 0건을 대조했다. 모의 서버와 편집기 보류 범위는 위와 같다.

## 최종 승인과 로컬 통합

2026년 12월 20일 작업지시자가 보고서 9375dde92를 최종 승인하고 #393과의 충돌 확인 및 local/devel 반영을 요청했다. 통합 기준은 #393 c70476576이다.

- 공통 파일 3개 중 verify-studio.mjs는 자동 병합했다. admin.ts는 #393의 HTML 호스트와 #394의 장면 어댑터를 함께 사용한다. tools.ts는 기존 화면의 전체 이동 경로만 남겼다. 사용하지 않는 iframe 템플릿과 스크립트·스타일 생성 및 말풍선 HTML 대입 예외 3개를 제거했다.
- 통합 후보 7a5bd46950f3afc3607a9cdfa24651fd53c08e0e에서 Node 24.24.0, pnpm 10.34.10으로 python -B scripts/worktree.py ui --install 통과. 30파일 177건, 관리자 17화면, 업무 폼, Studio 9건, 게시본 5건을 재검사했다. 관리자 앱과 SPA를 함께 빌드한 실행 JAR의 루트와 /nowjs-check에서 일반·선택 화면, 장면 실행과 정리 및 CSS 적용을 확인했다. 근거는 원본 저장소 build/394integration 아래에 있다.
- 통합은 로컬에 한정한다. 원격 반영·이슈 종료·작업 트리 정리와 #387은 보류한다.
