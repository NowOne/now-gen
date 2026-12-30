---
mode: INTERACTIVE
---

# A2UI 관리자 메뉴 정보 API 통합

사용자 메뉴를 열면 주소창은 `/adm/hr-user`이고 데이터 요청은 `POST /adm/api/a2ui/pageinfo?path=/adm/hr-user`다. A2UI 최초 진입과 메뉴 전환은 모두 [A2uiPageController](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java)에서 처리한다. [AdminTemplateController](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/AdminTemplateController.java)는 작업 전과 동일하다. 메뉴 POST에 쓰였던 인터셉터와 임시로 분리했던 AdminPages는 남아 있지 않다.

[계획](PLAN.md) · [메뉴 규칙](../../../docs/manual/a2ui/README.md) · [브라우저 요청](../../../now-ui/now-js/src/lib/web/page.js) · [권한과 초기값 준비](../../../now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultAdminTemplateHtmlHttpAction.java) · [컨트롤러 시험](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageControllerTest.java) · [브라우저 시험](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)

| 조건 | 관찰 결과 |
|---|---|
| AC1 | 두 컨트롤러를 함께 등록한 MockMvc에서 일반 메뉴와 저장 화면의 JSON을 직접 확인했다. 기존 메뉴별 POST는 HTML로 넘어가지 않도록 405로 거절한다. 별도 관리자 하위 경로는 기존 템플릿 컨트롤러가 받는다. |
| AC2 | 일반 메뉴 진입 시 실제 대상 경로로 권한을 검사한다. 잘못된 경로 400, 로그인 만료 401, 권한 거부 403, 미등록 메뉴 404를 확인했다. 사용자 정보는 응답에 넣지 않는다. 저장 화면은 공개본과 편집본을 구분하고 원본과 데이터 원본의 권한을 확인한다. |
| AC3 | H2와 Chrome에서 같은 문서로 56개 화면을 연속 전환했다. 사용자 링크와 뒤로 가기·앞으로 가기의 요청 경로와 횟수, 서버 재시작 후 저장 화면 복구와 권한 회수에 따른 접근 거부를 확인했다. |

일반 메뉴에서 사용하는 `path`는 컨텍스트 경로를 뺀 관리자 주소다. 편집 모드 등의 기존 조회 조건은 유지한다. 예시 화면은 배포된 부서 사용자 매핑을 참조한다. 서버와 now-js는 함께 배포하고 열려 있던 탭은 새로고침해야 한다. 예전 클라이언트의 메뉴별 POST는 호환되지 않는다. 문제가 발생하면 서버와 정적 자산을 함께 되돌린다.

## 구현 및 검사 근거

기준 `cd4b9331ea18776c88cc927938fe034cbb88de7a`, 브랜치 `local/task-a2ui-controller`, Full · HIGH, 검사 범위 all이다. 최초 실패에서 인터셉터가 없는 메뉴 요청의 응답은 HTML 조각 뷰 이름이었다. 주소 통합 시험을 추가하자 클라이언트는 예전 주소로 요청했고 서버도 새 주소의 응답을 반환하지 못했다. 원본은 `build/red.xml`, `build/red-pageinfo-node.log`, `build/red-pageinfo.log`다.

중간 구현 이후 사용자 지시에 따라 일반 템플릿 컨트롤러를 복원하고 메뉴 응답과 브라우저 요청을 pageinfo로 통일했다. 새 결과를 기준으로 검사했다. 저장 화면 데이터는 실제 HTTP 직렬화 후 대조했고, 일반 화면의 모의 DOM은 A2UI가 없을 때 실제처럼 해당 선택자에 null을 반환하도록 바로잡았다.

```powershell
python -B scripts/worktree.py waterfall baseline --base cd4b9331ea18776c88cc927938fe034cbb88de7a --domain all --risk HIGH --gate-baseline --offline
pnpm.cmd --dir now-ui/now-js typecheck
pnpm.cmd --dir now-ui/now-js test
pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership layout
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiBrowserTest' --tests '*A2uiPageControllerTest' --tests '*A2uiPageStoreTest' --rerun :now-mvc-server:now-admin-mvc-server:spotlessCheck :now-inter:web-admin-impl:spotlessCheck
Remove-Item Env:A2UI_E2E
python -B scripts/worktree.py waterfall stage --base $(git rev-parse cd4b9331e) --domain all --risk HIGH --offline
python -B scripts/worktree.py waterfall final --base $(git rev-parse cd4b9331e) --domain all --risk HIGH --offline
python -B scripts/check-docs.py
```

실행 원본은 작업 폴더의 `build/green-pageinfo.log`, `build/node-pageinfo.log`, `build/vite-browser.log`, 관리자 서버의 `build/a2ui-browser.log`와 `build/a2ui-reopened.log`, `aiworks/quiality/2026-12-25/hyper-waterfall/14-38-51_all`에 있다. 생성 작업과 배포는 수행하지 않았다.

## 검증 1회차 · FINAL

- 검증 HEAD d68690b637329295693376246ff38b452d684f88 · 트리 72daf1342858c3c1be2a802cd0545b447a48cd7d
- 판정 PASS

구현에 참여하지 않은 `/root/verify`가 2026-12-25 15:03:47~15:07:39 KST에 17개 변경 파일을 검토했다. 전후 커밋과 트리, 인덱스, 작업 파일이 일치했고 `git diff --check`도 통과했다. AdminTemplateController의 Git 파일 식별자는 기준과 동일하다.

- AC1에서 인터셉터 삭제와 최초 문서·메뉴 정보 API의 담당 컨트롤러를 확인했다.
- AC2에서 실제 대상 주소의 접근 검사, 400·401·403·404·405 응답 및 내부 모델 제외를 확인했다.
- AC3에서 독립 모의 전환 58건이 모두 pageinfo POST 1회로 완료됐다. 컨텍스트 경로 분리, 한글과 반복 쿼리, 편집 모드 유지도 확인했다. HTML과 다른 화면의 응답 2건은 거부했다.

검증자는 핵심 Node 57건을 직접 실행했고, 전체 Node 279건 및 타입 검사, 두 모듈의 포맷 검사, 서버·H2·Chrome 48건, Vite 개발 20건과 미리보기 21건의 원본을 대조했다. 개발 환경에서 제외된 전환 중 도착 검사는 미리보기에서 통과했다.

기준선 583건과 단계 597건, `2026-12-25_15-07-31_final/evidence.json`의 전체 검사 1,131건과 계약 11건, 추가 검사 71건이 모두 통과했다. `build/final-pageinfo.log`와 최신 검증 커밋 및 트리가 일치한다.

## 최종 승인과 로컬 통합

2026-12-25 작업지시자가 보고서 커밋 `c5c608fe776dfaacfa8ce60c44f85000d53e6113`을 최종 승인하고 `local/devel` 통합을 요청했다. 검증한 구현 이후 결과 문서만 추가됐음을 대조했다. `local/devel`을 `cd4b9331e`에서 `c5c608fe7`로 충돌 없이 fast-forward했다.

통합한 코드에서 AdminTemplateController는 기준과 동일하며 A2uiAdminView는 제거됐다. 검증 커밋과 소스 및 시험 파일이 일치해 전체 검사 근거를 재사용했다. 통합된 작업 폴더에서 메뉴와 로더를 확인하는 Node 시험 48건, 관리자 컨트롤러와 저장 화면을 확인하는 서버 시험 47건을 다시 실행했다. 실패와 건너뜀은 없었다.

```powershell
node --test now-ui/now-js/test/menu-response.test.mjs now-ui/now-js/test/page-loader.test.mjs now-ui/now-js/test/page-scope.test.mjs now-ui/now-js/test/web.test.mjs now-ui/now-js/test/a2ui.test.mjs
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiPageControllerTest' --tests '*A2uiPageStoreTest' --rerun
```

Graphify 코드 그래프를 갱신했다. 원격 전송, 배포, 작업 브랜치 및 Worktree 정리는 수행하지 않았다.
