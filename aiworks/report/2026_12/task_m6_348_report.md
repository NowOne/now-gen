# #348 Application·Workspace·Router와 화면 수명

탭마다 하나의 본문에서 부서 사용자 문서와 메모를 교체한다. Chrome과 패키지 회귀에서 이력·취소·입력 복원을 확인했다. 요청할 결정은 이 구현 결과의 최종 승인이다. 통합·원격 반영·이슈 변경은 대기한다.

[시작 문서](../../plans/2026_12/task_m6_348.md) · [이슈](https://github.com/NowOne/now-msa/issues/348) · [브라우저 검사](../../../now-ui/now-js/examples/verify-workspace.mjs)

제품 조합 → 고정 세션·회사 → 허용 메뉴 → 언어·테마 → Workspace → 등록 경로 준비 → 최신 Screen 채택 → 이전 Screen 정리

| 조건 | 기대와 관찰 |
| --- | --- |
| S3-01 | 중복 시작 시 open 1회. 두 탭 모두 헤더·사이드바·본문 각 1개. 첫 탭 연구소·joboid01 선택 후 window.open 복제 탭의 두 값은 비어 있었고 첫 탭은 유지됐다. 거부 시 업무 모듈·GraphQL 요청 0건 |
| 표시 | 390·1280px × ko·en × light·dark 8조합에서 가로 넘침·메뉴 겹침 0건. 키보드 Enter로 메모 선택 후 MAIN 포커스. 예시 캡처 390-en-dark.png, 1280-ko-light.png |
| S3-02 | A→B→A 지연 응답은 무시, 실패 시 A의 URL·선택·입력 유지. 중복 B는 모듈 요청 1회, 이력 길이 2→3. 저장 이벤트 1회. 새로고침 전 DOM 본문 추가·제거 HR 5/5, 메모 2/1. 단위 검사에서 이전 signal 중단과 dispose 1회 확인 |
| 이력 | 이탈 거절 후 메모 URL·선택·draft 유지. 저장 후 뒤로 가기에서 부서·직무 복원. 앞으로 가기와 직접 URL 새로고침에서 메모 표시. /adm/hr-dept-user 고정 HTML 전체 문서 왕복 시 이력 3→4, 메모로 복귀. 콘솔·페이지 오류 0건 |

## 검사와 회귀

Windows, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 전용 작업 트리 aiworks/.scratch에 원본을 보관한다.

- pnpm test 기준 141/141 → 최종 143/143, 누락·실패·건너뜀 0. red1·red2는 bootstrap·router 부재, red3는 헤더 0개, red4는 초기 전환 URL 불일치. green1·green2, browser.log와 extra.log에서 통과. EVIDENCE를 Playwright 설치 및 캡처 폴더로 설정 후 node examples/verify-workspace.mjs 실행.
- pnpm typecheck, lint, format:check, build:app, build:sample, build:spa, test:consumer, node examples/verify-products.mjs 모두 종료 0. 기존 생성물의 CRLF 차이는 Git LF 원본으로 대조했다. 생성 파일 변경 0. suite.log 이후 최초 URL 수정에 영향받는 타입·정적 검사·테스트·SPA·제품·브라우저만 재실행했다(recheck.log). 선택 앱·표본·라이브러리는 입력 동일.
- python -B scripts/quality/waterfall.py baseline·stage·final --base fa78920e1 --risk HIGH 결과 Gradle 도메인 해당 없음. python -B scripts/check-docs.py 오류 0. graphify update . 갱신, 기존 Gradle 등 153개 구문 추출 경고로 변경 TS 원본과 테스트를 직접 대조했다.

### 자산 SHA-256

선택 앱 JS 6개는 기준과 같다. SPA 진입 JS 기준 spa-D2FjsUZP.js 해시는 5F3530CFF0B3EEF3715B1B09F750C366AA94459E3E63E06A808BA65C2FD3174B이다. 아래는 최종 선택 앱 7개와 SPA 5개 순서다.

~~~text
ai-DdBFC21d.js 78C06A189A69D423A111ED47371FC8C981189E634080845923445C30B3468EF8
app-B47m2iMK.css 76DF2A6FD8E66F0999CF58F017DDF2E8849B5D6AC69F74E6379358E3F6A81EF5
app-B5QzpYZk.js 01A02A7B225D63C427636F8724F28856F1285AC9D8FC833C9BBC22AD3EC8B7CD
attachment-page-B4LAzosu.js 9AD32E7F326B28BD14BF34D06B7B9BEE8EC95C251394F10D98E34783B8585385
cms-editor-DMahUK1m.js 0EFBC40A4FAFE7125B3A9929734F0B3FA10DDB62FF6FC2223FC653CB30C23291
file-manager-DoQ8xOs2.js 11EBD2FF8B65EB65564EF0D1342C6E024439E4190CA6B1441CA563543C6758E0
scene-adapter-287CBpZU.js F458E949CA0C335DCF39443B429E7EB84506A99D907664AE5B198FB82FBA76E1
department-users-B47m2iMK.css 76DF2A6FD8E66F0999CF58F017DDF2E8849B5D6AC69F74E6379358E3F6A81EF5
department-users-BiOpi0od.js 331C56A539620A2B5E665C05831B90A9DAE40A0552DB83F5FD9B98BD6BE362C7
notes-BZMqjcjl.js AFFA2CD629FFB06425ACCF268D4EF36924582A5597D19AE31CC207CE1346095C
spa-BD7PNKvB.css E5DD0D56E27DFD8C427D5090FD2D57FA34FB5B537C6E7C568D869F5A20596E79
spa-nVrYiNcR.js 95083D77F730C57C77DC5195F1407224FE8957ECDC8C3F48366DE863CEE3F5C1
~~~

## 독립 검증

## 검증 1회차 · FINAL

구현 미참여 /root/independent가 64539b4에서 application 10/10 통과와 원본을 확인했다. 첫 HR 응답 전에 메모를 열면 URL에 메뉴가 빠져 새로고침 시 HR로 돌아갔다. 판정 FAIL. 최초 replaceState에서도 URL을 정규화하고 회귀 검사를 추가했다.

## 검증 2회차 · FINAL

- 기준 fa78920e11c0df73492210fcbb71e231727746fe
- 검증 HEAD 187ca5d5e93c010b08ffa1f9128064d7d17af454 · 트리 e0220fa65573946716a288ea4bbe63611c50cf56
- 검증자 /root/independent, 2026-12-20 08:12:10~08:12:22 KST. 실행 전후 동일. Chrome에서 HR 지연 중 메모 선택 후 새로고침 전후 ?menu=memo, 활성 메뉴, 이력 ID와 인덱스 일치. 직접 검사 종료 0. red4·browser.log·extra.log·recheck.log 및 hashes2 대조, 소비자와 기준선은 1회차 재사용. 추가 차단 결함 없음.
- 판정 PASS

## 범위와 복구

메모 저장과 입력 복원은 탭의 메모리 범위다. 새로고침 시 메뉴는 URL로 연다. 고정 응답으로 확인했으며 실제 로그인·회사 전환·MVC 서버 연동은 S4에서 별도로 확인해야 한다. 기존 서버 진입과 선택 앱은 유지했다. 서버·DBML·GraphQL 스키마 변경 0건. 문제 발생 시 기존 MVC 진입 정책으로 복원하고 승인 후 단계 커밋을 역순으로 되돌린다.

Batch 기본 120분·35파일·6커밋 중 보고서 작성 시 748초, 보고서 포함 13파일·5커밋. 검증자 재검사 포함. 최종 승인·통합·원격 반영·이슈 댓글과 종료는 대기한다.

## 최종 승인과 local/devel 통합 검증

2026-12-20 KST 작업지시자가 #348 결과를 최종 승인하고 로컬 통합 및 검증을 지시했다. local/devel을 fa78920e1에서 c2353145b로 fast-forward했다. 검증 HEAD 187ca5d5e 이후 통합 시점까지 변경은 이 보고서 한 건이다.

- Node 24.24.0 및 pnpm 10.34.10에서 pnpm exec vitest run src/application --no-cache 10/10, src/department-users.test.js 1/1 통과. 승인 후보 전체 회귀 143건은 재사용했다.
- pnpm build:app, build:spa, build:lib 및 node examples/verify-products.mjs 종료 0. node examples/verify-workspace.mjs로 초기 지연 전환·두 탭·8개 표시 조합·이탈 취소·고정 MVC 왕복을 다시 확인했다. 콘솔과 페이지 오류 0건.
- CSS 3개와 JS 2개는 SHA-256 동일. 작업 트리의 department-users.html은 CRLF, 통합본은 LF였다. 두 번들에 포함된 HTML 줄바꿈 각각 62곳과 빌드 파일명 참조만 맞춰 비교하니 JS 9개 모두 일치했다. 통합 검증 로그와 캡처는 원본 저장소 aiworks/.scratch/348-integration에 있다.
- 통합 검증 PASS. 보고서 갱신 포함 변경 13파일, 총 6커밋. 원격 반영·이슈 변경·작업 트리 정리는 수행하지 않았다.

### 통합본 자산 SHA-256

~~~text
ai-CmbY9EeQ.js 720EBFB73A9479FF55946ED349F26D2EB64740D3E9F8DE7835FCC4425246211C
app-B47m2iMK.css 76DF2A6FD8E66F0999CF58F017DDF2E8849B5D6AC69F74E6379358E3F6A81EF5
app-DFlf59-P.js 0170D718B7DC5A243B6695CC00ADB41A6A5835F2954CA4E0A8F51536220EFEF8
attachment-page-BJg6qRQz.js 85345F5A742623CFAB7B3A7366A7D2A9B47ACFC5460983777DA04F8869BDC414
cms-editor-CyUIzFio.js E7B483F6ABC75540ED43160171A10CB72F9AFA2E41186CA210AB4EB2A03A427F
file-manager-hH8yR3_q.js CAB6A562002F992F68DC27D1863BA45563C8DD412A64FF5EFF9B643D4007AAA6
scene-adapter-287CBpZU.js F458E949CA0C335DCF39443B429E7EB84506A99D907664AE5B198FB82FBA76E1
department-users-B47m2iMK.css 76DF2A6FD8E66F0999CF58F017DDF2E8849B5D6AC69F74E6379358E3F6A81EF5
department-users-WY3rP3hu.js AB6B7CC74143F0E8F6DB24FBD45DDAA637F72C6000E89867182E7A215F7DF3D2
notes-BZMqjcjl.js AFFA2CD629FFB06425ACCF268D4EF36924582A5597D19AE31CC207CE1346095C
spa-BD7PNKvB.css E5DD0D56E27DFD8C427D5090FD2D57FA34FB5B537C6E7C568D869F5A20596E79
spa-t68XMpCP.js 37862219EB9DD6BC907ADA93C79BB0E1DCF31292D8775FAD41BEBE3D7002878F
~~~

## 이슈 종료와 작업 공간 정리

통합 검증 이후 별도 승인에 따라 [작업 및 통합 검증 결과 댓글](https://github.com/NowOne/now-msa/issues/348#issuecomment-7876559653)을 게시했다. 2026-12-20 08:20:14 KST에 GitHub 이슈가 CLOSED·COMPLETED로 종료된 것을 확인했다. 검증 로그와 캡처는 원본 저장소 aiworks/.scratch/348-integration/candidate에 보존하고 local/task348 브랜치와 전용 Worktree를 삭제했다. 원격 브랜치에는 푸시하지 않았다.
