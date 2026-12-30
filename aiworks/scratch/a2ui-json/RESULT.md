---
mode: INTERACTIVE
---

# 관리자 두 메뉴의 기본 JSON 전환 및 JS 주소 제거

공통 코드와 부서 사용자 중 하나를 직접 열고 다른 메뉴를 누르면 별도 설정 없이 JSON 한 건으로 본문을 바꾼다. 최초 문서에서 받은 공통 양식을 재사용한다. 화면별 JS의 첫 로딩과 업무 API는 별도 요청이다. 기존 서버 설정 `now.a2ui.menu-pages`는 더 이상 사용하지 않는다.

[계획](PLAN.md) · [동작과 복구](../../../docs/manual/a2ui/README.md) · [브라우저 시험](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs) · [서버 시험](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/A2uiAdminViewTest.java) · [로더](../../../now-ui/now-js/src/lib/web/page-loader.js)

| 조건 | 변경 전 | 변경 후 |
|---|---|---|
| AC1 | 강제 설정을 빼면 지원 헤더가 있는 POST도 HTML 뷰 이름을 반환했다. | 별도 설정 없이 허용한 두 메뉴의 POST에 JSON을 반환했다. 헤더 없는 요청과 비대상 화면은 기존 HTML을 유지했다. 401 및 403 응답에는 JSON 화면을 적용하지 않았다. |
| AC2 | 화면 초기값과 JS 주소를 임시 요소에 넣어 HTML 문자열로 변환했다. | DOM과 데이터 객체를 직접 넘겼다. HTML 모양의 텍스트도 초기 데이터로 유지했다. 빈 초기값, 모달 재진입과 잘못된 응답에 대한 시험도 통과했다. |
| AC3 | 실제 JS 파일을 받지 않아도 Vite 모듈을 찾기 위해 WebJar 주소가 필요했다. 표식을 지우자 초기화 횟수가 0회였다. | 관리자 본문을 인식해 한 번만 초기화했다. 최초 진입 및 이력 이동에서 가상 주소 요청은 0건이었다. |

[admin.html](../../../now-cm/now-cm-webui/src/main/resources/templates/a2ui/admin.html) 끝의 script와 경로 요소, [adminlayout.html](../../../now-cm/now-cm-webui/src/main/resources/templates/fragments/adminlayout.html)의 경로 속성, 시험 화면의 XML 매핑을 제거했다. Vite 내부 등록 키 `./a2ui/pagejs/admin.js`는 기존 문서도 처리하도록 유지한다. JSON 전환에서는 이동 성공 콜백에 HTML 대신 빈 문자열이 전달된다. 화면 초기 데이터는 `nowJS.pageData`에 있다.

## 실행과 검증

기준 `2f09c045fbf185bd0130b37c894dd6adeacbc317`, 작업 브랜치 `local/task-a2ui-json`, Full · HIGH, 검사 범위 all이다. 최초 실패 원본은 `build/red-node.log`, `build/red-server.log`, `build/red-server.xml`이다. Windows의 오프라인 Gradle, 격리 H2와 Chrome으로 검증했다. 소스 생성이나 외부 배포를 실행하지 않았다.

```powershell
pnpm.cmd --dir now-ui/now-js typecheck
pnpm.cmd --dir now-ui/now-js test
pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership layout
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiBrowserTest' --tests '*A2uiAdminViewTest' --rerun
Remove-Item Env:A2UI_E2E
python -B scripts/worktree.py waterfall stage --base $(git rev-parse 2f09c045f) --domain all --risk HIGH --offline
python -B scripts/worktree.py waterfall final --base $(git rev-parse 2f09c045f) --domain all --risk HIGH --offline
python -B scripts/check-docs.py
```

시험용 Playwright 모듈을 `NODE_PATH`, Chrome을 `CHROME_PATH`로 지정했다. 관리자 서버 시험 8건과 H2·Chrome 시나리오 1건을 통과했다. 브라우저 검사는 56개 관리자 화면과 서버 재시작 뒤 권한 회수까지 포함한다. 타입 검사와 Node 279건이 통과했다. Vite 개발 모드에서 20건, 배포 미리보기에서 21건이 통과했다. 배포 청크의 지연·실패 시험은 미리보기 전용이다. 원본은 `build/green.log`, `now-mvc-server/now-admin-mvc-server/build/a2ui-browser.log`, `build/node.log`, `build/vite-browser.log`에 있다. 전체 도메인 실행 원본은 `aiworks/quiality/2026-12-25/hyper-waterfall/13-32-13_all`의 각 evidence.json이다.

공통 양식이 없는 화면에서 처음 접속하면 HTML 조각 방식이 유지된다. 나머지 관리자 화면을 JSON으로 확대하거나 처리 속도를 측정하지 않았다. 서버와 화면 파일은 같은 빌드로 함께 배포한다. 배포 전에 열었던 탭은 새로고침한다. 기존 로더는 새 HTML 조각에 없는 경로 표식을 찾으므로 서로 다른 버전을 섞어 사용하는 경우의 동작을 보장하지 않는다. 이전 방식으로 복구할 때는 서버와 WebJar를 함께 이전 빌드로 되돌린다. 통합 후 Graphify로 코드 그래프를 갱신했다.

## 검증 1회차 · FINAL

- 검증 HEAD 763f1c77ae222775accfbfafbf7c1fa519b05f38 · 트리 882ad9da10da97a52e54c0742fbce915ecd92ba8
- 판정 PASS

2026-12-25 13:45:11~13:51:29 KST에 구현에 참여하지 않은 검증자가 19개 파일과 검증 전후의 커밋 및 트리를 확인했다. Node 핵심 검사 54건을 직접 실행했다. 모의 DOM과 응답으로 실제 메뉴 호출부터 로더까지 연결해 두 메뉴의 요청 헤더, 방문별 초기화 1회, HTML 변환과 초기값 표식 조회 0회, 값이 있는 초기 데이터와 다음 메뉴의 빈 객체를 확인했다.

독립 검증에서는 관리자 서버와 Vite 브라우저를 중복 실행하지 않고 새 실행의 원본과 판정을 대조했다. 격리 기준선 583건, 단계 검사 597건, 최종 전체 1,131건·계약 11건·추가 검사 71건이 통과했다. 최종 도메인별 집계는 통과 1,150건, 실패 0건, 건너뜀 0건이다. 단계와 최종의 검사 트리가 일치한다.

## 최종 승인과 로컬 통합

2026-12-25 작업지시자가 보고서 커밋 `125f4a36187c49e25d1459d8d82712b61aa3230b`의 변경을 최종 승인하고 `local/devel` 통합을 요청했다. 독립 검증한 구현 이후에는 결과 문서만 추가됐다. `local/devel`을 `2f09c045f`에서 `125f4a361`로 충돌 없이 fast-forward했다.

검증한 구현과 통합된 소스 및 시험 파일이 일치해 전체 검사 결과를 재사용했다. 통합된 작업 폴더에서 아래 핵심 시험 45건을 다시 실행해 모두 통과했다. 실패와 건너뜀은 없었다.

```powershell
node --test now-ui/now-js/test/menu-response.test.mjs now-ui/now-js/test/page-loader.test.mjs now-ui/now-js/test/page-scope.test.mjs now-ui/now-js/test/web.test.mjs
```

로컬 통합 범위만 반영했다. 원격 전송과 운영 배포, 작업 브랜치 및 Worktree 정리는 수행하지 않았다.
