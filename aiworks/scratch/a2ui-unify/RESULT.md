---
mode: INTERACTIVE
---

# 관리자 업무 화면 56개를 A2UI로 통일

관리자 메뉴를 직접 열거나 다른 메뉴에서 이동하면 같은 A2UI 정의를 한 번 실행한다. 예를 들어 `/adm/hr-user`는 최초 GET에서 공통 셸을 열고, 메뉴 전환에서는 `POST /adm/api/a2ui/pageinfo?path=/adm/hr-user`로 정보를 받는다. 이전 화면별 HTML·JS로 돌아가는 경로를 제거했다. 로그인과 비밀번호 변경 등 인증 화면 및 독립 UI25D 화면은 유지한다.

[계획](PLAN.md) · [화면 등록부](../../../now-ui/now-js/src/a2ui/pages.js) · [로더](../../../now-ui/now-js/src/lib/web/page-loader.js) · [화면 작성 규칙](../../../now-ui/now-js/AGENTS.md) · [a2ui-page](../../../.agents/skills/a2ui-page/SKILL.md)

| 조건 | 변경과 확인 결과 |
|---|---|
| AC1 | `now-js/src/pagejs` 파일 65개와 Vite의 고정 파일명 복구본을 제거했다. [번들 검사](../../../now-ui/now-js/test/pagejs-inventory.test.mjs)에서 이전 스크립트가 없고 각 화면 정의가 들어 있는지 확인했다. 지연 응답, 번들 실패 후 재진입, 중복 시작을 검사했다. |
| AC2 | 기본 40개와 선택 16개 뷰 ID를 보존하고 개별 관리자 업무 템플릿과 JS 매핑을 제거했다. 빈 화면은 공통 조각으로 옮겼다. [서버 연동 검사](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)에서 전체 화면을 전환하고 로그인 제한, 저장 화면 복원, 원본 권한 회수를 확인했다. |
| AC3 | 소비자가 사라진 CtClientUri, CtClientUser, FlmFileAsset의 Grid·Validate 항목 6개를 제거했다. 공용 설정 100개와 GraphQL 작업 380개를 한국어·영어·한국어 순서로 대조했다. 비교 기준은 통일 직전 소스이며 과거 WebJar의 동작 검사는 별도로 유지한다. |
| AC4 | 관리자 메뉴는 XML 뷰 ID, 화면 등록부, Express 배치와 업무 어댑터로 작성하도록 안내했다. 로컬 UI 검사 도구는 현재 패키지의 단위·템플릿·카탈로그·타입 검사와 빌드를 실행한다. 라이브러리 구성의 검사 경로도 유지했다. |
| AC5 | [스킬 매뉴얼](../../../docs/manual/skills-manual.md)에 스킬과 사용 예시를 등록했다. 스킬 형식과 문서 236개, 링크 6,553개를 점검했다. 문서 검사 오류는 0건이다. |

## 재현과 원본 근거

Windows에서 [기준 커밋](https://github.com/NowOne/now-msa/commit/0d65d52bc11c254228e5cf4108a094699248c1c0)을 분기한 `local/task-a2ui-unify`의 번호 없는 내부 작업이다. 모드는 대화형이고 범위는 Full · HIGH · all이다. 최초 사용자가 승인한 범위는 기존 관리자 페이지 제거와 A2UI 통일, 공용 정보 구분, 화면 작성 규칙과 스킬 및 검증이다.

```powershell
$base = '0d65d52bc11c254228e5cf4108a094699248c1c0'
python -B scripts/worktree.py ui
pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs membership page-scope layout ui25d info
pnpm.cmd --dir now-ui/now-js test:browser all page-bundle pagejs membership
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiPageControllerTest' --tests '*A2uiPageStoreTest' --tests '*CmsTemplateRenderingTest' --tests '*A2uiBrowserTest' --rerun :now-cm:now-cm-webmvc:spotlessCheck :now-mvc-server:now-admin-mvc-server:spotlessCheck
Remove-Item Env:A2UI_E2E
python -B scripts/check_workflow.py --base $base
```

- `build/red-js.log`, `red-xml.log`, `red-server.log`에서 이전 스크립트 및 매핑, 대체 템플릿 의존성을 확인했다. 실제 어댑터를 실행하자 트리 초기화와 사용자 구분별 상태 처리가 실패했다. 트리 엔진을 준비한 뒤 바인딩하고 신규 사용자 상태 및 기존 사용자 구분을 복원했다.
- `build/ui-confirm.log`에서 단위 279건, 템플릿 3건과 빌드가 통과했다. `build/cms-node.log` 27건, `build/cms2.log` 13건이 통과했다. `build/browser-final.log`의 개발 21건, 미리보기 22건이 통과했다. 지연 번들 검사는 미리보기에서 실행한다. `build/browser-repeat.log`에서도 개발 6건과 미리보기 7건이 통과했다.
- `build/a2ui-evidence`의 서버·H2·Chrome 검사 49건은 실패·오류·생략이 없다. `build/e2e.log`의 합산 명령에서는 CMS 테스트의 줄바꿈 규칙만 실패해 수정했고 두 모듈의 포맷 검사를 다시 통과했다. 원본은 `build/spotless.log`다.
- `build/workflow.log`에서 기존 UI 도구가 다른 패키지의 빌드 명령을 요구하고 모듈 지침 파일이 없어서 실패했다. `build/ui-runner-red.log`에서 재현하고 지침과 검사 경로를 바로잡았다. `build/workflow2.log`에 도구 검사 238건과 문서 검사 통과 결과를 남겼다.

품질 검사 원본은 `aiworks/quiality/2026-12-25/hyper-waterfall/18-08-29_all`의 각 실행 폴더에 있는 `evidence.json`이다. `python -B scripts/quality/waterfall.py`의 `baseline`에는 `--gate-baseline`을 주고 `baseline`, `stage`, `final`에 동일한 `--base $base --domain all --risk HIGH`를 사용했다. 최초 단계 시도에서 기준선과 다른 오프라인 옵션을 제거한 뒤 같은 조건으로 다시 실행했다.

| 실행 시각 | 구분 | 결과 |
|---|---|---|
| 18시 13분 33초 | 기준선 | 583건 통과 |
| 18시 55분 59초 | 최종 단계 | Gate 583건, 경계 11건, 아키텍처 3건 통과 |
| 19시 00분 07초 | 누적 회귀 | 전체 1,131건, 계약 11건, 추가 검사 71건 통과 |

## 배포 시 유의 사항

이전 관리자 스크립트에 의존하는 탭은 새로고침이 필요하다. 서버와 WebJar를 함께 배포하며 문제가 생기면 두 빌드를 함께 되돌린다. DB와 생성기는 변경하지 않았다. 카탈로그를 활용해 LLM이 따라야 할 작성 절차를 명시했으며 모델별 작업 정확도는 측정하지 않았다. 운영 배포와 실제 사용자 데이터 검증은 수행하지 않았다.

## 검증 1회차 · FINAL

- 검증 HEAD 8271ab510b8802eee1092fd1dcbab83b57ac306c · 트리 af733dabd7c6871da559328a1dff9fe22fb4ad96
- 판정 FAIL

구현에 참여하지 않은 `/root/verify`가 2026-12-25 18시 48분 19초부터 18시 51분 41초까지 한국 시간 기준 Windows PowerShell, Node 26.15.0에서 검증했다. 검증 전후 HEAD와 트리, 인덱스, 작업 파일이 일치했고 미추적 파일과 공백 오류가 없었다.

| 조건 | 검증자의 관찰 결과 | 판정 |
|---|---|---|
| AC1 | 실제 메모리 빌드, 로더 중복·지연·오류, 이전 경로 차단 통과 | PASS |
| AC2 | XML의 뷰 매핑 차이 0건. 화면 56개와 저장·권한·재시작 정상. 아래 업무 동작 단언 누락 | FAIL |
| AC3 | 미사용 항목 6개 제거와 공용 설정 및 GraphQL 작업 대조 확인 | PASS |
| AC4 | 지침, 예제, 로컬 실행기 수정과 재검사 결과 확인 | PASS |
| AC5 | 스킬과 매뉴얼의 등록 및 문서 검사 결과 확인 | PASS |

검증자는 핵심 Node 20건과 CMS 매핑 1건, 카탈로그, 문서 검사를 직접 실행하고 기준선과 18시 44분 08초의 단계 및 18시 47분 56초의 누적 회귀 원본, 브라우저·서버 로그를 확인했다.

**DEF-01 · 차단** — 기준 커밋의 `browser/ported.cjs`에서 확인하던 CMS 삭제 요청, 권한별 버튼, 첨부 성공 시 ID 분리와 이력 복원 사유·중복 호출 검사가 전환 과정에서 빠졌다. 검증자는 [A2UI 업무 검사](../../../now-ui/now-js/browser/ported.cjs)를 통해 해당 동작을 재검증하도록 요청했다.

첫 재현에서 권한 대상 화면에 필요한 선택 트리가 브라우저 시험용 화면에 없었다. 실제 서버의 목록, 선택 트리, 그리드 모달 구조를 시험용 화면에 보완하고 `ported`에 업무 검사를 연결했다. 이 교정은 브라우저 테스트 파일 3개에만 적용했다. 제품 코드와 서버 계약, 도구와 문서에 변경이 없어 관련 원본을 재사용했다.

검사 명령은 `pnpm.cmd --dir now-ui/now-js test:browser all ported`와 `pnpm.cmd --dir now-ui/now-js test:browser all actions`다. 원본 `build/actions1.log`에서 선택 트리 누락을 재현한 뒤 `build/actions2.log`의 개발 서버 3건을 통과했다. `build/actions3.log`에서 개발 9건, 미리보기 10건이 통과했고 미리보기 전용 1건은 개발에서 제외했다. `build/actions4.log`의 반복 검사에서는 두 환경 모두 3건이 통과했다.

## 검증 2회차 · FINAL

- 검증 HEAD a738708d3a300335247c6517e517924c12a62199 · 트리 9772cbda89ee9ec14fb0c7e1e386035f1aa34e6c
- 판정 PASS

구현에 참여하지 않은 `/root/verify`가 2026-12-25 19시 00분 26초부터 19시 00분 56초까지 한국 시간 기준 Windows PowerShell과 Chrome에서 다시 검증했다. 기준 커밋부터 변경한 178개 파일을 대조했고 전후 HEAD, 트리, 인덱스와 작업 파일이 일치했다. 미추적 파일과 공백 오류가 없었다.

**DEF-01 해소** — 검증자가 `pnpm.cmd --dir now-ui/now-js test:browser dev actions`를 직접 실행해 실패와 건너뜀 없이 3건을 통과했다. 로그인 필터, 설정값 검증, CMS 게시글 등록·수정·삭제 입력, GROUP·ATTR와 USER의 조건 버튼 표시 차이, 첨부 메타 분리, 이력 화면 재진입 후 이전 버튼 무효화와 사유 공백 제거 및 단일 호출을 확인했다. 이 검사는 GraphQL 응답을 모의한다. 실제 서버 연동은 변경하지 않은 1회차 E2E 원본으로 확인했다.

`build/stage4.log`, `build/final3.log`와 위 품질 원본의 대상 트리 및 전후 지문을 대조했다. 이전 회차와 테스트 ID 및 결과가 일치한다. AC1 로더·번들, AC2 화면·권한·저장·업무 동작, AC3 공용 설정 및 API, AC4 작성 규칙, AC5 스킬·문서가 모두 통과했다. 남은 차단 결함은 없다.

공식 Issue 번호가 없는 내부 작업이다. 번호가 있는 보고서에 한정된 대시보드 등록은 생략했다. 품질 실행기의 검증 문서 판정 함수와 단계·누적 검사 원본을 대조해 최종 판정과 검증 대상이 일치함을 확인했다.

## 최종 승인과 로컬 통합

2026-12-25 작업지시자가 최종 승인하고 `local/devel` 통합을 요청했다. 검증한 구현 `a738708d3` 이후 결과 보고서만 추가됐음을 확인하고 `local/devel`을 `0d65d52bc`에서 `3b1011317008167a8cb49e6505999b68332aa46e`로 충돌 없이 fast-forward했다.

통합본에서 아래 명령으로 Node 56건, Chrome 업무 동작 3건, 서버 48건을 다시 실행했다. 총 107건 모두 실패·오류·건너뜀 없이 통과했다. 원본은 `build/a2ui-unify-Node.log`, `build/a2ui-unify-Chrome.log`, `build/a2ui-unify-Java.log`와 관리자 서버 테스트 XML이다.

```powershell
node --test now-ui/now-js/test/menu-response.test.mjs now-ui/now-js/test/page-loader.test.mjs now-ui/now-js/test/page-scope.test.mjs now-ui/now-js/test/web.test.mjs now-ui/now-js/test/a2ui.test.mjs now-ui/now-js/test/pagejs-inventory.test.mjs now-ui/now-js/test/info.test.mjs
pnpm.cmd --dir now-ui/now-js test:browser dev actions
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiPageControllerTest' --tests '*A2uiPageStoreTest' --tests '*CmsTemplateRenderingTest' --rerun
```

Graphify 코드 그래프를 갱신했다. 지원하지 않는 `.a2ui.expr` 등의 파일은 그래프 추출 대상에서 제외됐으며 화면 배치는 별도 번들·브라우저 검사에서 검증했다. 원격 전송과 배포는 하지 않았고 작업 브랜치와 Worktree는 유지했다.
