# #351 관리자 세션과 메뉴

[GitHub #351](https://github.com/NowOne/now-msa/issues/351) · [시작 문서](../../plans/2026_12/task_m6_351.md) · Full HIGH BATCH

부서 사용자 SPA는 세션 소유자·세대와 메뉴 경로를 확인하고 GraphQL에서 조회를 허용할 때 화면을 연다. 기존 MVC와 선택 빌드를 유지했다. 최종 승인을 받아 local/devel에 통합했다. 원격 브랜치에 푸시하지 않았다.

## 수락 결과

| 조건 | 기대값과 관찰값 |
| --- | --- |
| 서버 실행 | URL의 account로 허용하지 않는다. 동일 출처 세션의 CSRF로 조회하고 응답을 표시하기 전에 다시 증명한다. |
| 회사 전환·재로그인 | Chrome 두 탭에서 소유자 또는 세대 변경을 한 탭이 확인하면 두 화면의 본문·입력·현재 복원 키가 사라졌다. 다시 열 때 검색 초안은 비었다. |
| 미인증·권한 거부 | 401·로그인 리다이렉트는 재로그인 안내, 403·GraphQL ACCESS_DENIED는 접근 거부. 다른 탭에는 사유와 일회성 난수만 전달한다. |
| 응답 유실 | 소속 저장 테스트에서 쓰기 1회 후 응답 유실과 세대 변경을 주입했다. 미확정 상태에서 새 세션으로 같은 OID를 1회 조회해 반영·미반영을 구별했다. 자동 재전송 0회. SPA의 부서 조회 화면에는 쓰기를 추가하지 않았다. |
| 메뉴·직접 접근 | 동일 pageId의 경로 2개를 따로 표시했다. 미등록 메뉴·원본 URL 변형·순환·누락 부모를 제외하고 원본 권한 회수 후 API는 403을 반환했다. |
| #335 | 기존 일반 자원 허용·GraphQL 거부 조합은 AmAuthorizationWiringTest와 Chrome 응답 대역에서 재현했다. 메뉴·세션 200이어도 업무 거부 시 본문을 지우며 재진입도 차단한다. 실제 역할 변경 후 정책 일치가 확인될 때까지 해당 경로 전환을 보류한다. |
| #336 | DefaultClientCheckInterService.checkClient의 IP·URI 분기에 실제 검사가 없다. 서버 계약 구현 후 허용·거부 조합을 확인한다. |

## 검사와 복구

- 전용 작업 트리 aiworks/.scratch에 검사 로그를 보관한다. Windows JDK 25, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 최초 UI 기준은 Node 26.15.0에서 143건, 최종 145건 모두 통과했다.
- node examples/verify-session.mjs는 EVIDENCE에 Playwright 설치 경로를 지정했다. 변경 전 전환 실패, 단일 고정 메뉴를 확인하고 변경 후 두 탭 모의 서버에서 조회 20회, 쓰기 0회였다. verify-workspace.mjs의 표본·복제·이력·키보드·반응형 회귀도 통과했다.
- pnpm typecheck는 CRLF 비교 차이를 제거한 Git 인덱스 LF 사본에서 통과했다. 생성물 변경은 없다. 직접 tsc, lint, format:check, build:app, build:sample, build:spa, verify-products.mjs 통과. test:consumer는 D 드라이브 저장소와 같은 위치로 임시 경로를 맞춰 통과했다.
- 관리자 모듈 test의 AdminMenuControllerTest와 AdminSessionControllerTest에서 신규 메뉴 2건 404 실패 후 전체 5건 통과. spotlessJavaCheck 통과. python -B scripts/check-docs.py 234페이지 7,751링크 오류 0.
- 관리자 bootJar -PnowJsSpa=true와 격리 H2를 사용했다. 기존 NowJsViteJarTest의 브라우저 스크립트는 #348의 div#app을 main#app으로 기대해 실패했다. 원본 검사를 유지하고 별도 S4 검사로 실제 JAR을 확인했다. 기본 검사 전체가 통과했다는 의미는 아니다. 재현은 aiworks/.scratch/probe.gradle로 해당 테스트의 작업 디렉터리를 격리하고 probe/scripts/test/nowjs-spa-browser.cjs를 사용한다. 최초 로그인 URL의 ?continue 처리 후 probe/jar-browser.log에서 익명 302, 허용 메뉴 1개, MVC 200, 두 탭 모두 6명→1명, 쿠키 제거 후 401과 보호 화면 0개, 재로그인 후 빈 초안과 숨김 메뉴 차단을 확인했다. 업무 조회는 총 10회였다.
- scripts/quality/waterfall.py의 now-mvc-server HIGH 검사에서 최초 측정 도중 미추적 파일이 생겨 기준선을 다시 확보했다. baseline 57건, stage 57건과 경계 1건, final Python 98건과 서버 57건 및 측정 표본 5건 모두 통과했다. 서버 회귀 실패·생략 0건. 원본은 aiworks/quiality/2026-12-20/hyper-waterfall/08-29-03_now-mvc-server에 있다.
- 세션 변화는 탭 복귀·조회·저장소 알림 시 감지한다. 외부 변경을 서버에서 실시간으로 보내는 기능은 없다. 별도 검증 환경에서 회사·권한 전환과 응답 유실을 모의했고 실제 회사 데이터 변경이나 운영 DB 작업은 하지 않았다. 검증 대상에서 제외한 기존 JAR 검사기의 마크업 갱신은 후속 과제다.
- 복구 시 SPA 선택을 끄고 검증된 MVC 로그인으로 돌아간다. 승인 후 S4-02, S4-01 순으로 커밋을 되돌린다.
- 기본 예산 120분·35파일·6커밋 중 보고서 포함 약 22분·11파일·3커밋. 단계 커밋 ef3618cc5, ba36deb90.

## 검증 1회차 · FINAL

- 판정 PASS
- 검증 HEAD ba36deb9055d0495343872c56a4c98c29e9fa888 · 트리 fc575a596dfcd4e5eeb6b22fd9da05d0fe364b2a
- 기준 b5a4b93c96eed4cc8a461728f375eda2d87c9c83 · local/task351 · D:/nowworks/wt/task351/now-msa · 최초 계획 ef3618cc5.
- 구현 미참여 검증자 /root/independent, 2026-12-20 08:44:51~08:45:25 KST. 전체 변경 10파일을 대조했다. 전후 HEAD와 트리가 같았고 미커밋 변경이 없었다.
- Chrome 두 탭에서 회사·세대 변경과 401·403, 로그아웃, 경로 2개, 숨김·회수·GraphQL 거부를 재실행해 조회 20회와 쓰기 0회를 확인했다. 세션 Vitest 11건 통과, 응답 유실 후 재인증에서 반영·미반영 모두 재전송 0회였다.
- 기준선·단계·최종 원본과 별도 H2 JAR 증거를 대조했다. 기존 JAR 검사기 실패는 별도 기록하고 #335·#336 보류 조건을 유지한다. 신규 차단 회귀는 발견하지 못했다.

## 최종 승인과 로컬 통합

2026-12-20 KST 작업지시자 요청 “최종 승인하고 local/devel 통합 진행해줘.”에 따라 fc07963f9를 local/devel의 252a80025에 병합했다. 병합 커밋은 5be945058e924d79bfffa8f3cd6d9556e3deb7e5다. 분기 후 변경된 운영 문서·검사 도구를 보존했으며 승인본과 통합본의 now-ui, now-mvc-server 차이는 없다.

- 통합본 pnpm test 145건, Chrome 두 탭 조회 20회·쓰기 0회, build:spa 통과. HTML 줄바꿈 62곳과 빌드 파일명 참조를 정규화해 JS 4개와 CSS 2개가 동일함을 확인했다.
- 관리자 메뉴·세션·권한 연결 테스트 8건과 scripts/test_hyper_waterfall.py 11건 통과. 통합 근거는 원본 저장소 aiworks/.scratch/351-integration에 있다.
- Graphify 갱신 성공. 노드 55,425개와 연결 141,809개. 일부 Gradle 파일 등에서 부분 추출 경고 153건과 심볼 없음 294건이 발생했다.
- 기존 JAR 검사기의 마크업 단언과 #335·#336 보류 조건은 유지한다. 통합 검증 당시에는 작업 브랜치와 Worktree를 유지했다.

## 이슈 종료와 작업 공간 정리

작업지시자의 별도 승인에 따라 [작업 결과 댓글](https://github.com/NowOne/now-msa/issues/351#issuecomment-7877115522)을 게시한 뒤 2026-12-20 09:02:07 KST에 GitHub #351이 CLOSED·COMPLETED로 종료된 것을 확인했다.

- local/task351의 마지막 커밋 fc07963f9가 local/devel에 포함되고 미커밋 변경이 없음을 확인했다. 전용 Worktree와 잔여 폴더를 정리한 뒤 병합된 작업 브랜치를 삭제했다.
- 원본 저장소 aiworks/.scratch/351-integration/candidate에 검증 자료 70개를 보존하고 SHA-256을 대조했다. 최초 기준선 측정용 임시 stash bf66d53e4는 유지했다.
