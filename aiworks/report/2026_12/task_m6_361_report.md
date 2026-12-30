# #361 게시 문서 조회와 동적 진입

[GitHub #361](https://github.com/NowOne/now-msa/issues/361) · [승인 범위와 복구 계획](../../plans/2026_12/task_m6_361.md) · Full HIGH · Batch · 최종 승인 및 통합 완료

일반 관리자는 회사와 원본·문서 권한에 맞는 게시본을 읽는다. 부서 사용자 SPA는 등록 메뉴와 직접 주소 모두에서 진입할 때마다 게시본을 다시 읽는다. 메뉴 연결을 해제해도 게시가 유지되면 권한이 있는 사용자가 직접 주소로 들어갈 수 있다.

## S7-01 · 공개와 편집의 경계

[컨트롤러](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java)에서 회사별 저장소의 published()를 먼저 선택한다. GET /adm/api/a2ui/pages/{slug}/published 응답은 source·revision·spec 세 필드로 제한하고 캐시를 금지한다. 목록에는 선택적 source 필터를 추가했다. DBML·GraphQL·저장 형식은 유지했다.

[파일 저장소와 MockMvc 검사](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java)에서 team 주소를 함께 사용했다.

| 회사·역할 | 입력 | 기대값과 관찰값 |
| --- | --- | --- |
| a 일반 관리자 | 초안 1 → 게시 2 | 404 → 공개 가능 |
| a 편집자 1 | 2를 기준으로 next 초안 저장 | 200, 편집본 3 |
| a 편집자 2 | 같은 2를 기준으로 게시 시도 | 409, next 보존 |
| a 일반 관리자 | 충돌 후 공개 조회 | 200, first 2, 이력 없음 |
| a 일반 관리자 | 취소 4 → 2 복원 | 404 → 새 게시 버전 5 |
| b 일반 관리자 | 같은 team에 next 게시 | b의 next만 반환 |
| c 일반 관리자 | 독립 문서의 조회 권한 부족 | 403 |
| a 일반 관리자 | 원본 권한 회수 또는 관리자 역할 없음 | 403 |

기존 GET은 a2ui/admin, POST는 같은 뷰의 frag-content를 반환했다. 임시 클래스 경로에 SPA 템플릿이 있을 때 SPA GET 처리기가 nowjs-spa/index를 선택했다.

## S7-02 · 같은 빌드에서 다시 열기

[메뉴와 세션](../../../now-ui/now-js/src/session/access.ts)이 사용자에게 보이는 메뉴 경로와 허용 게시 목록을 대조한다. [실행기](../../../now-ui/now-js/src/spa/published.ts)는 검증·변환된 문서를 기존 부서 사용자 조회에 연결한다. [Chrome 검사](../../../now-ui/now-js/examples/verify-publication.mjs)는 실제 빌드에 HTTP 대역을 연결했다. 위의 서버 시험과 별개로 버전별 열과 부서 선택 결과를 비교했다.

| 진입 | 기대 버전 | 실제 버전과 선택 결과 |
| --- | --- | --- |
| /site/adm/spa/a2ui/team?menu=team | 2 | 2, 이름·직무 |
| /site/adm/spa/a2ui/team 직접 및 새로고침 | 2 | 모두 2, 이름·직무 |
| 재게시 후 같은 메뉴 선택 | 4 | 4, 이름 |
| 이전 구성 복원 후 메뉴 연결 해제·직접 진입 | 5 | 5, 이름·직무, 메뉴 숨김 |
| 권한 회수 후 새로고침 | 차단 | 접근 거부, 게시 화면 0개 |

다섯 진입 모두 Research 선택 후 Lee를 표시했다. 진입 전후 spa-CPfUgjWE.js의 SHA-256은 `ec616081db62493a514c9a6deb2d12de62ba0258f67fd977197780fa3459c9f8`로 같았다.

## 자체 검사

Windows, JDK 25.0.1, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 초기 UI 기준선과 실패 재현에는 Node 26.15.0을 사용했다. 원본은 전용 작업 트리 aiworks/.scratch와 aiworks/quiality/2026-12-20/hyper-waterfall/11-25-44_now-mvc-server에 있다.

- 변경 전 새 서버 테스트만 실패했다. 게시본은 200 대신 404, 메뉴는 1건 대신 0건이었다. UI는 /adm/adm/api/session으로 잘못 요청했다. 수정 후 같은 검사를 통과했다. 추가 시험 중 문서 종류를 바꾸면 SOURCE_CHANGED가 발생해 독립 문서는 별도 회사에서 검증했다.
- `gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "*A2uiPageStoreTest" --tests "*AdminMenuControllerTest" --tests "*AdminSpaControllerTest" -x :now-cm:now-cm-webui:minifyJS :now-mvc-server:now-admin-mvc-server:spotlessCheck`로 47건과 포맷 검사를 통과했다. red.log와 java.log에 기록했다.
- `python -B scripts/quality/waterfall.py`에 --base 919f5cec9 --domain now-mvc-server --risk HIGH를 지정했다. baseline 57, stage --repeat 57과 경계 1, final 전체 57씩 두 번과 표본 5가 통과했다. 기준선 대비 새 실패나 생략이 없다.
- `python -B scripts/quality/checks.py`의 vitest, build, browser로 pnpm test 165→166건, pnpm build:spa, node examples/verify-publication.mjs 5장면 두 차례 통과. ext 아래 실행 원본을 보관했다. pnpm exec tsc -p tsconfig.json, pnpm lint, 변경 UI 파일 Prettier 검사 및 python -B scripts/check-docs.py 통과. ui.log와 docs.log를 참조한다.

## 검증 1회차 · FINAL

구현에 참여하지 않은 /root/verify361이 2026-12-20 11:39:53~11:40:28 KST에 D:/nowworks/wt/task361/now-msa의 local/task361을 검증했다. 기준 919f5cec9dab3d2995c8d58b7d7412063bdfe775에서 승인한 1단계 변경 11개와 검사 원본을 대조했다. 시작과 종료 시 HEAD·트리·인덱스·작업 파일이 일치했고 기존 단언 약화나 범위 이탈이 없었다.

| 조건 | 확인 방법과 관찰 결과 | 판정 |
| --- | --- | --- |
| S7-01 | 관리자 테스트 XML 47건, 실패·생략 0건. 회사·인가·공개 필드와 MVC/SPA 분리 확인 | PASS |
| S7-02 | 편집 충돌과 게시 보존 확인. Node 24.24.0에서 pnpm exec vitest run src/session/publication.test.ts 1건과 node examples/verify-publication.mjs 5건 독립 재실행, 종료 코드 0. 두 열→한 열→두 열과 선택 연결 확인 | PASS |
| 공통 | 서버 Full 두 회 기준선 대비 ID 차이·누락 0건. UI 166건과 위 자체 검사 원본 대조 | PASS |

- 검증 HEAD a6a7f4f591c4f98dd1d83e623264af01d39be358 · 트리 be1553cb176e80d578a0c0ab37405d7d21bcc5e9
- 판정 PASS

차단 결함은 없다. 서버와 브라우저를 분리해 검사했으며 배포 JAR에서 세 계정으로 접속하는 통합 시나리오는 실행하지 않았다. SPA 지원은 현재 등록된 부서 사용자 실행기에 한정한다. 복구 시 메뉴 연결을 해제하고 이전 게시 버전을 복원한다.

## 예산과 승인

기본 예산 120분·35파일·6커밋 중 보고서 포함 12파일·2커밋을 사용한다. 11:24 착수부터 11:41 보고까지 약 17분을 사용했다. 최초 요청은 #361 전체 Batch다. 승인 후 처리 결과는 아래에 기록한다.

## 최종 승인과 통합

2026-12-20 작업지시자가 #361을 최종 승인했다. local/devel을 919f5cec9에서 646f79e3b까지 fast-forward로 통합했다. 독립 검증을 받은 a6a7f4f59 이후에는 이 보고서만 변경했다.

- 통합본에서 관리자 테스트 47건과 Spotless, UI 테스트 166건, SPA 빌드 및 Chrome 게시본 진입 5건이 통과했다. 재게시와 복원 전후 진입 JS의 SHA-256은 2143afb7380dc2b1e18f41fe9a829518e57fe8613b8d61c346ac0124b18002fa로 같았다.
- 승인본과 통합본의 SPA 자산 9개 중 4개는 바이트 단위로 일치했다. department-users.html 줄바꿈 62곳과 연관 청크 파일명 참조를 정규화하면 9개 모두 일치한다. 검사 원본은 aiworks/.scratch/361-integration에 보존했다.
- Graphify 증분 갱신 1회로 노드 55,665개, 연결 142,359개, 커뮤니티 2,092개를 확인했다. 추출기는 scripts/quality/jar-check.gradle 10행을 해석하지 못했고 publication.test.ts와 main.js에서 심볼을 찾지 못했다.
- [GitHub #361](https://github.com/NowOne/now-msa/issues/361)은 2026-12-20 11:49:51 KST에 CLOSED · COMPLETED로 확인했다. 전용 작업 트리, 잔여 폴더와 local/task361을 정리했다. 원격 브랜치에는 push하지 않았다.
