# #330 M7 세션과 화면 전환 BATCH 진행 결과

[공식 #320](https://github.com/NowOne/now-msa/issues/320) [#330](https://github.com/NowOne/now-msa/issues/330). 최종 누적 quality PASS, 독립 FINAL BLOCKED. 로컬 구현·회귀 검사와 보완 확인을 마쳤으나 SSO 실제 배포 로그인·재인증 조건은 환경 부재로 완료 처리할 수 없다.

- 실제 저장소 D:/nowworks/now-msa, 전용 작업 Worktree D:/nowworks/wt/task330/now-msa, local/task330. 최초 기준 667f237f3, 최신 호환 의존성 기준 48948d13b, 최종 제품 후보 d72b3b5db31200d64c3e5542d2c44cf7eaf34030 / 트리 d266370fa801d90f6e869ba62ca72ac395be1a01.
- 최초 승인 #330 BATCH, 최신 의존성 갱신, 재개 승인 “이제 최신 의존성을 기준으로 #330 BATCH 모드를 계속 진행해줘.” 및 “진행”. [계획](../../plans/2026_12/task_m7_330.md).
- 최신 라이브러리 datatables.net/dt 3.1.8, i18next 27.2.15, wunderbaum 0.15.0, TypeScript 6.0.3(typescript-eslint 지원 범위의 최신 호환판). pnpm frozen lockfile/strict peer PASS.

| 범위 | 결과 |
| --- | --- |
| M7-01a | 관리자·일반 실제 인증/재인증, 정책 검사32/32 및 권한 재확인 PASS. 별도 SSO 미검증 — BLOCKED |
| M7-01b | 복제 탭·로그아웃 전파·back·지연 응답 폐기 PASS |
| M7-02a | 실제 회사 A→거부 B→허용 B, 데이터 격리, Client 허용 목록 및 기존 계정 유지 PASS |
| M7-02b | 동일 사용자·회사·Client 변경 재로그인 개인화, 다른 회사·사용자 격리 PASS |
| M7-03a | 실제 직접 URL·AJAX·신규 탭·back·Route/Draft 권한과 조회1회, 데스크톱/모바일 사이드바 초기화 횟수 확인 PASS |
| M7-03b | 자산 실패 명시 복귀 및 접근 거부 우회 차단, M6 쓰기·Studio·AI 회귀 PASS |

[의존성](../../working/2026_12/task_m7_330_stage0.md) · [인증·탭](../../working/2026_12/task_m7_330_stage1.md) · [회사·개인화](../../working/2026_12/task_m7_330_stage2.md) · [Route·복귀 및 수정](../../working/2026_12/task_m7_330_stage3.md) · [독립 FINAL 보고서](../../working/2026_12/task_m7_330_verify.md).

## 검증

- 최종 누적 quality FULL 1,128/1,128 두 차례, 계약14/14, 경계10/10, 프로브68/68, Python85/85 PASS. 근거 aiworks/quiality/2026-12-19/hyper-waterfall/01-43-58_all/2026-12-19_08-40-41_final/evidence.json.
- 독립 frontend 97/97, typecheck/lint/format/build/sample/consumer/catalog/docs PASS. 독립 실제 M7 3단계 및 기존 M6 JUnit 7/7, 브라우저 4/4. 수정 선택 root/nonroot 실제 M7, M6 및 기존 자산 PASS. 직전 단계 선택/기본/표본 4/4, 공식 HR·A2UI·tenant 각1/1 PASS. 보완 선택 JAR 8801be5f54b566da5bc8029453edc262801728c45785bc9a842570aee26c9aed.
- 실제 두 Client의 같은 사용자·회사·origin·DB에서 언어 en/테마 dark/페이지크기10 동일, 서로 다른 메뉴 marker 확인. build/330/client-evidence/{client0001,clientExtra}.json. 사이드바 1280/390 direct/ajax 동일 1개, OverlayScrollbars 초기화0, 별도 init script 요청0. build/330/sidebar-evidence/sidebar.json. 두 후속 fixture와 실행 로그도 build/330에 보존했다.
- 초기 독립 검토 지적의 브리지 403·포커스 실제 권한 복귀·저장소 clear의 컨텍스트 범위는 수정했고 반복 회귀 통과. 포커스 재마운트에서 미저장 HR 편집 폼 및 저장 진행 복합 상태 보존은 미검증 위험으로 기록했다.

## 보류 및 재개 조건

현재 저장소의 실행 가능한 관리자 서버로 일반 로그인 및 관리자 로그인은 검증했다. SSO 템플릿 렌더링 시 /webjars/node-forge/1.3.3/dist/forge.min.js 200이지만 별도 SSO 서버용 /base/js 및 /base/css/sso/signin.css는 관리자 JAR에서 404이며 실제 SSO 로그인·재인증을 검증할 별도 실행 서버, 프로필 및 테스트 계정이 확보되지 않았다. M7-01a의 필수 수락 조건 1개가 미검증이므로 독립 FINAL BLOCKED를 유지한다. 실제 SSO 실행 환경에서 검증 및 독립 판정 완료 후 최종 승인·local/devel 통합·#330 이슈 종료 및 #320 진행 갱신을 수행한다.

<a id="local-devel-integration"></a>

## 최종 승인 및 local/devel 통합 검증

- 작업지시자 승인 원문 “별도 SSO 실서버 검증은 후속 작업으로 남기고 최종 승인합니다. local/devel 통합 및 검증을 진행하고, #330 이슈 종료와 #320 진행 현황 갱신까지 완료해줘.”
- 독립 FINAL의 기존 범위 BLOCKED 판정은 보존한다. 별도 SSO 실서버 로그인·재인증을 명시적으로 후속 이관하고 승인 범위를 통합했다. 최종 후보 `f0cb802725ff570d48036b23cab3c607708a9e3f`, 기준 `667f237f3653920bc4bfe8d7846e3cae67d3525a`, squash 통합 `976511cd8617a0cb2fc695be6c5ec8c84adc30e0`, 전체 트리 `e1fe24c8b23106f06d98f50e9d9a7e8a9a55d933` 일치 및 제품 변경 없음.
- 원본 저장소는 작업 전 devel에 위치했다. local/devel로 전환했고 기존 미추적 now-flm/ 폴더는 보존했다.

| 통합 검사 | 결과 및 근거 |
| --- | --- |
| 프런트엔드·소비자 | 97/97 PASS, typecheck/codegen·lint·format·app/lib/sample·strict peer 설치·독립 JS/TS 소비자 PASS, build/330/integration-frontend.log |
| 전체 도메인 | 37개 모듈 1,128/1,128, 실패·오류·생략 0, build/330/integration-quality.log |
| 실제 M7·M6 | M7 인증·탭/회사·개인화/Route·Draft 및 비루트 4회 PASS, M6 HR 쓰기·Studio·AI PASS, build/330/integration-m7-{1,2,3,nonroot}, integration-m6 |
| Client·Sidebar | 동일 회사·사용자·origin·DB의 client0001→clientExtra에서 en/dark/10 동일 및 다른 메뉴, 1280/390 직접/AJAX sidebar wrapper1·초기화 호출0, build/330/integration-client, integration-sidebar |
| 실제 JAR 회귀/복원 | 선택 root/nonroot·기본·표본 4/4 PASS, build/330/integration-{selection-root,selection-app,base,sample}/jar.json |
| 기존 자산 | base535·JS4·소스맵4 동일, 선택 자산 앱5/기본0/표본3, build/330/integration-assets.json. 선택 JAR SHA-256 4e0e2a47302bc2c9ca019f6bd8ca6c9b7f3ba724de81a2c4e43e91146df822e1 |
| 공식 HR·A2UI·tenant | 각 1/1 PASS, build/test-evidence/{20261219-091853-17f27aef,20261219-091924-cd7ae05a,20261219-092122-37ec86ce} |
| 문서·카탈로그·Graphify | 233페이지·7,628링크·오류0, 카탈로그 PASS, Graphify 55,435노드·142,312간선 갱신(기존 파서 경고 포함) |

- #330 공식 CLOSED/COMPLETED, 승인 범위 체크 6/6, [통합 검증·종료 코멘트](https://github.com/NowOne/now-msa/issues/330#issuecomment-7857265545).
- #320 공식 OPEN, M0~M7 **10/13** 완료, [진행 갱신 코멘트](https://github.com/NowOne/now-msa/issues/320#issuecomment-7857267109). 다음 단계 #331 M8 업무별 확대.
- [#320 후속 검증](https://github.com/NowOne/now-msa/issues/320#issuecomment-7857267109)에 별도 SSO 실서버·격리 계정 확보 후 로그인·만료/재인증·JS/CSS 제공자 확인, HR 편집/저장 진행 중 포커스 복귀 복합 상태 입력 보존/결과 확인/중복 쓰기 방지를 미완료 체크로 기록했다. SSO 실서버 PASS로 집계하지 않는다.
