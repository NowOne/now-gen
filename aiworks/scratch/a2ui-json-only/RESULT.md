---
mode: INTERACTIVE
---

# 관리자 메뉴의 HTML 전환 제거

관리자 홈에서 시작해 등록된 메뉴를 클릭하면 같은 문서 안에서 JSON으로 이동한다. 별도 설정과 전용 헤더가 필요 없다. 첫 접속·새로고침·새 탭에서만 관리자 진입 문서와 공통 양식을 받는다. 화면별 JS와 업무 API는 필요할 때 따로 요청한다.

[계획](PLAN.md) · [운영 및 복구](../../../docs/manual/a2ui/README.md) · [서버 응답](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/A2uiAdminView.java) · [브라우저 처리](../../../now-ui/now-js/src/a2ui/menu.js) · [실제 메뉴 검증](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs) · [오류 응답 검증](../../../now-ui/now-js/test/menu-response.test.mjs)

| 조건 | 변경 전 관찰 | 변경 후 관찰 |
|---|---|---|
| AC1 | 지정한 두 메뉴 이외의 관리자 화면이나 전용 헤더가 없는 요청에 HTML이 반환됐다. | 관리자 홈을 포함한 기본 40개와 선택 16개 화면의 POST가 JSON이었다. 예전 `ui=classic` 값으로도 전환 방식을 바꿀 수 없었다. |
| AC2 | 사용자 메뉴 등은 HTML 처리로 넘어갔다. | 첫 문서의 공통 양식과 화면 모듈을 사용한다. 관리자에서는 기존 HTML 캐시를 읽지 않는다. HTML이나 다른 경로의 응답을 거부하고 같은 경로로 다시 시도할 수 있다. |
| AC3 | 저장한 화면을 여는 링크가 문서 이동을 일으켰다. | 실제 링크와 이력 이동에서 JSON 전환을 확인했다. 복제 화면은 게시 중지 후 4번째 버전과 초안 제목을 확인했다. 재시작 후 저장 화면 복구와 권한 회수 후 접근 거부도 확인했다. |

기존 업무 컨트롤러의 접근 검사를 유지한다. 관리자 전환의 HTML 대체 경로는 없다. 별도 사이트에서 쓰는 공통 웹 API와 로그인 문서는 변경하지 않았다. 기존 서버와 새 JS를 혼용하는 조합은 검사하지 않았다. 서버와 정적 자산을 함께 배포하고 기존 탭은 새로고침한다. 복구 시에도 같은 버전으로 함께 되돌린다.

## 실행 근거

기준 `6d4874e0cf9c6e4e1d9b086678b791a0a3d42faf`, 작업 브랜치 `local/task-a2ui-json-only`, Full · HIGH, 검사 범위 all이다. Windows 오프라인 Gradle과 격리 H2 및 Chrome을 사용했다. 생성 작업과 배포는 수행하지 않았다.

```powershell
pnpm.cmd --dir now-ui/now-js typecheck
pnpm.cmd --dir now-ui/now-js test
pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership layout
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiBrowserTest' --tests '*A2uiAdminViewTest' --tests '*A2uiPageStoreTest' --rerun
Remove-Item Env:A2UI_E2E
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiAdminViewTest' --tests '*A2uiPageStoreTest' --rerun :now-mvc-server:now-admin-mvc-server:spotlessCheck
python -B scripts/worktree.py waterfall stage --base $(git rev-parse 6d4874e0c) --domain all --risk HIGH --offline
python -B scripts/worktree.py waterfall final --base $(git rev-parse 6d4874e0c) --domain all --risk HIGH --offline
python -B scripts/check-docs.py
```

최초 실패는 `build/red-server.xml`, `build/red-node.log`, `build/red-browser.log`에 기록했다. 게시 중지 후 다음 검사로 넘어가는 시점을 새 편집기 표시 후로 고친 뒤 `build/green3.log`에서 성공을 확인했다. 실행 원본은 작업 폴더의 `build`, 관리자 서버의 `build/a2ui-browser.log`와 `build/a2ui-reopened.log`, `aiworks/quiality/2026-12-25/hyper-waterfall/13-58-00_all`에 있다.

## 검증 1회차 · 구현 검토

- 검증 HEAD bc4f2fa02c8d42e876253c19de1828c5193a98e6 · 트리 a1b165f5ea8207d974636e9d074135de6d1d9d87
- 판정 BLOCKED

독립 검증에서 관리자 서버와 시험의 지역 변수 두 곳에 명시 타입이 빠진 것을 확인했다. `ObjectNode`와 `JsonNode`로 바꾼 뒤 같은 서버 시험 45건과 Spotless를 다시 실행해 통과했다. 앞서 통과한 Chrome과 H2 통합 시험 이후 동작이나 브라우저 코드를 변경하지 않았다.

별도 JAR의 이전 UI 비교용 `scripts/test/nowjs-vite.cjs`는 실행하지 않았다. 이 비교용 스크립트에는 사라진 UI 선택 동작을 전제로 한 항목이 남아 있다.

## 검증 2회차 · FINAL

- 검증 HEAD ef29143d41efba08eb4fa10f5c122551de72d444 · 트리 a89b7fb6e6316ba137bd5dd95fb5a8c8ffd0a4ee
- 판정 PASS

구현에 참여하지 않은 `/root/verify`가 2026-12-25 14:24:44~14:28:56 KST에 기준 대비 31개 파일과 실행 원본을 확인했다. 검증 전후 커밋, 트리, 인덱스와 작업 파일이 일치했고 `git diff --check`도 통과했다.

| 수락 조건 | 독립 검증 결과 |
|---|---|
| AC1 | 설정과 전용 헤더 없이 등록 메뉴와 예시·저장 화면에서 JSON만 반환한다. 인증과 권한 판정을 유지한다. |
| AC2 | 모의 전환에서 등록 메뉴 56개와 예시·저장 화면 2개를 열었다. HTML과 주소 불일치 응답은 이전 본문을 유지한 채 거부했다. |
| AC3 | H2와 Chrome 실행 원본에서 고유 JSON 전환 56건과 `BROWSER 56 []`, 이력 이동·저장·권한 회수 성공을 확인했다. |

검증자가 직접 실행한 핵심 Node 54건과 모의 전환이 통과했다. 전체 Node 279건, 타입 확인, 관리자 서버와 브라우저 46건, Java 재실행 및 포맷 검사, Vite 개발 20건과 미리보기 21건은 실행 원본을 대조했다. Vite 개발에서 제외된 전환 중 도착 시험은 미리보기에서 통과했다.

기준선 583건과 단계 검사 597건, `2026-12-25_14-28-48_final/evidence.json`에 기록된 전체 1,131건과 계약 11건 및 추가 검사 71건이 모두 통과했다.

## 최종 승인과 로컬 통합

2026-12-25 작업지시자가 보고서 커밋 `1d5aff475e5e6f65634bfd2cb501ae900055fc39`을 최종 승인하고 `local/devel` 통합을 요청했다. 검증한 구현 커밋 이후 결과 문서만 추가된 것을 확인했다. `local/devel`을 `6d4874e0c`에서 `1d5aff475`로 충돌 없이 fast-forward했다.

통합한 소스와 시험 파일은 최종 검증 대상과 일치한다. 전체 검사는 기존 결과를 사용했고 통합한 작업 폴더에서 아래 핵심 시험 45건을 다시 실행했다. 모두 통과했고 건너뛴 시험은 없다.

```powershell
node --test now-ui/now-js/test/menu-response.test.mjs now-ui/now-js/test/page-loader.test.mjs now-ui/now-js/test/page-scope.test.mjs now-ui/now-js/test/web.test.mjs
```

통합 후 Graphify 코드 그래프를 갱신했다. 원격 전송과 운영 배포, 작업 브랜치 및 Worktree 정리는 수행하지 않았다.
