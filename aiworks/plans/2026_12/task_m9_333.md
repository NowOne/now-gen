---
issue: m9_333 (내부 작업, 공식 Issue 없음)
mode: INTERACTIVE
tier: Standard
risk: MEDIUM
base_commit: 9f570bdd8
branch: local/task-now-js-spa-cleanup
worktree: ../wt/task-now-js-spa-cleanup/now-msa
title: now-js 유령 SPA 자산 제거와 테스트 기준 현재 트리 이관
date: 2026-12-25
---

# 통합계획 · task_m9_333

## 배경

now-js는 과거 TypeScript SPA 변형(`build:spa`, `dist/spa`, `src/spa`, `inputs/`)을 이미 코드에서 제거했으나, 루트 스크립트 14종·품질 도구·Java 컨트롤러/테스트·템플릿·문서에 유령 참조가 남아 있다. 또한 관리자 A2UI 화면 검증의 상당수가 현재 트리가 아닌 과거 커밋(49c943cc)의 WebJar base를 검사한다. 본 작업은 ①유령 SPA 자산을 제거하고 ②테스트 기준을 현재 트리로 이관한다.

## 수용 조건 (AC)

- **AC-01** · 저장소 live 코드(아카이브 `aiworks/.scratch`, `aiworks/scratch`, 과거 보고서 제외)에서 `build:spa`·`dist/spa`·`nowjs-spa-`·`nowjs_inputs`·`scripts/nowjs/`·`NOWJS_TEST_SPA`·`nowJsSpa`·`/adm/spa` 유령 참조가 0건이 된다. `rg` 잔존 검색으로 확인.
- **AC-02** · 유령 SPA 스크립트·Java 컨트롤러 클러스터 삭제 후 기존 검증이 통과한다: `python -B -m unittest discover -s scripts/test -p "test_*.py"`(기준선 23 OK), `python -B scripts/check-docs.py`, `now-admin-mvc-server` 모듈 Gradle 컴파일·테스트, now-cm a2ui 스위트(기준선 163/163, S1에서는 변경 없음).
- **AC-03** · `ui-template.test.mjs`가 `pnpm test`에서 한 번만 실행된다(`test:templates` 플래그 실행 유지). `pnpm test`, `pnpm test:templates`, `python -B scripts/worktree.py ui --plan` 및 `test_worktree.py`로 확인.
- **AC-04** · now-cm `a2ui-browser.cjs`와 루트 `nowjs-browser.cjs`가 브라우저 테스트에 현재 `now-ui/now-js/src`를 공급한다. classicBase(과거 커밋 추출)는 의도적 비교 테스트(`nowjs-templates.test.mjs` 계열)에만 남는다. now-cm a2ui 스위트가 현재 소스 기준으로 기준선과 동일하게 통과한다(163/163). 이관 중 실패는 원인 분류: 과거 구조 전제는 어설션 갱신, 현재 코드 실제 결함은 FAIL로 별도 보고(단언 완화 금지).
- **AC-05** · 문서의 유령 SPA 안내(`docs/manual/webui/now-js-migration.md`, `now-js-issues.md`, `docs/prd/now-msa/STATUS.md:282`, `docs/architecture/webui.md:178`, `docs/architecture/now-js.md:423`)가 현재 실행 명령과 일치하도록 정정된다. `python -B scripts/check-docs.py` 통과.

## 단계

### S1 · 유령 SPA 자산 제거 (AC-01, AC-02, AC-05 일부)

삭제(스크립트 14):
`scripts/test/nowjs-spa-{browser,build,dev,jar}.cjs`, `nowjs-{manifest,switch,hr-baseline,hr-fragment,pages,tools}.cjs`, `nowjs-release.py`, `scripts/nowjs/{release.mjs,boot-v1.js}`, `scripts/nowjs_inputs.py`.

삭제(Java·템플릿):
- `now-mvc-server/.../controller/AdminSpaController.java` + `AdminSpaControllerTest.java` — `@ConditionalOnResource(nowjs-spa/index.html)`로 자원이 영구 부재인 죽은 컨트롤러.
- `now-mvc-server/.../controller/AdminMenuController.java` + `AdminMenuControllerTest.java` — `/adm/api/menus`는 SPA 전용이며 live 소비자가 유령 스크립트뿐임.
- `now-mvc-server/.../controller/AdminSpaPages.java` — 위 두 컨트롤러 전용(`META-INF/nowjs/spa.json` 부재, ids 항상 {hr-dept-user}).
- `A2uiPageController.java`의 `spa()` 메서드(:158-176) 제거, `A2uiPageStoreTest.java`의 nowjs-spa 단락(:104-118) 제거.
- `NowJsViteJarTest.java` — `packagedSpaUsesRegisteredGet` 메서드, `runJar(boolean spa)` 분기, `NOWJS_TEST_SPA` 게이트 제거.
- `now-cm-webui/templates/a2ui/hr-dept-user.html` — 참조자 0, 존재하지 않는 `nowjs-spa/*` 템플릿 참조.

수정(도구):
- `scripts/worktree.py` — 죽은 폴백 분기(:80-86)와 `nowjs_inputs` guard(:104-106) 제거.
- `scripts/test/test_worktree.py` — 폴백 분기 테스트 갱신.
- `scripts/quality/checks.py` — `spa` variant(:79,87,144,169-175) 제거.
- `scripts/quality/impact.py` — spa 참조 있으면 제거(실행 시 확인).

유지: `nowjs-browser.cjs`, `nowjs-classic.cjs`(S3까지), `nowjs-vite.cjs`, `nowjs-templates.test.mjs`, `nowjs-a2ui.test.cjs` 등 live 스크립트.

### S2 · ui-template 이중 실행 제거 (AC-03)

- `now-ui/now-js/test/ui-template.test.mjs` → `test/ui-template.mjs`로 개명(`node --test` 기본 탐색에서 제외, `test:templates` 명시 실행 유지).
- `package.json` `test:templates` 경로 갱신, `worktree.py:76` 계약 문자열 갱신, `test_worktree.py:78-88` 갱신.
- 문서 참조 갱신(S1 문서 정정과 동일 커밋 가능).

### S3 · 테스트 기준 현재 트리 이관 (AC-04)

- `now-cm/a2ui-browser.cjs`:
  - `base` getter → 현재 `now-ui/now-js/src` (정적 검사 테스트 기준).
  - `serveLayouts`/`loadCatalog` → Vite dev 서버 프록시(`http://a2ui.test/**` → Vite 서버). 부팅은 과거 `extlib/a2ui/a2ui.min.js`+전역 `A2UI` 대신 `import('/src/a2ui/renderer.js')`(`@a2ui/lit` 부수효과 + web_core 재수출) + `installRuntime`/`registerCatalog`.
- 루트 `scripts/test/nowjs-browser.cjs`의 `/a2ui/**` classic 라우트 제거, `nowjs-crud/uploader/grid/view.test.cjs`의 `'/a2ui/pagejs/...'`·`'/a2ui/catalog/...'` URL을 현재 Vite 경로로 교정.
- `a2ui.test.cjs` 등 전역 `A2UI`·`extlib` 사용부를 현재 부팅 계약으로 갱신.
- `a2ui-isolation.test.cjs` 등 정적 구조 검사를 현재 구조 규칙으로 갱신(예: AI 확장은 `a2ui-admin.js` 진입점의 동적 로딩만 허용).

## 기준선 (9f570bdd8, Worktree)

- `python -B -m unittest discover -s scripts/test -p "test_*.py"` — 23 OK (`build/task333/baseline-python.log`)
- now-cm a2ui 스위트 26파일 — 163/163 통과 (`build/task333/baseline-a2ui-suite2.log`, NODE_PATH=메인 `build/a2ui-tools/node_modules`, now-js node_modules 설치 후)
- `python -B scripts/worktree.py ui --plan` — `test`, `test:templates`, `build`
- check-docs — Worktree에서 docs-tools PYTHONPATH 필요(메인 `build/docs-tools`), 검증 시 `scripts/worktree.py`의 `tool_env` 준수

## 필수 검사 (MEDIUM)

- S1: unittest discover, check-docs, `gradlew :now-mvc-server:now-admin-mvc-server:test`(Java 컴파일+테스트), now-cm a2ui 스위트 무회귀, `rg` 잔존 0.
- S2: `pnpm --dir now-ui/now-js test`(ui-template 1회 실행 확인), `pnpm --dir now-ui/now-js run test:templates`, `python -B -m unittest scripts.test.test_worktree`… (실행 시 정확한 runner 확인), `python -B scripts/worktree.py ui --plan`.
- S3: now-cm a2ui 스위트 전체(현재 소스 기준), `pnpm --dir now-ui/now-js run test:browser` 대상 스위트(crud, uploader, grid, view), `./scripts/test-a2ui.ps1` 후보.
- 공통: `git diff --check`, 단계별 커밋, 최종 독립 검증(verify) 1회.

## 위험과 대응

- `/adm/api/menus` 제거 — live 소비자 없음 확인(유령 스크립트·죽은 테스트뿐). 외부 클라이언트가 있다면 서버 500→404 변화만 발생(미등록 경로는 이미 500). 발견 시 보고 후 보류.
- Java 클러스터 제거 — 빈 주입 변화로 다른 빈이 깨질 수 있음 → 모듈 단위 Gradle 테스트로 방어.
- S3 이관 중 과거-현재 동작 차이 — 원인 분류 후 어설션 갱신은 현재 설계 문서(`docs/manual/a2ui/architecture.md`)에 근거해서만 수행, 실제 결함은 별도 이슈화.
- 아카이브(`aiworks/.scratch`, `aiworks/scratch`, 과거 보고서)는 역사 기록이므로 수정하지 않는다.

<a id="contract-map"></a>

## 부록 · 과거 WebJar → 현재 소스 계약 맵 (S3 이관 결과)

브라우저 시험 헬퍼(`a2ui-browser.cjs`)는 과거 WebJar URL 공간을 Vite 프록시로 현재 소스에 연결한다. 새 시험이나 추가 이관은 아래 표를 조회해 작성한다.

URL 재작성 규칙(헬퍼 `translate`): `/a2ui/X`→`/src/a2ui/X`, `/a2ui-ai/X`→`/src/a2ui-ai/X`, `/ui/cm/X.js`→`/src/lib/X.js`(과거 하위 폴더는 현재 lib 루트가 플랫), `/ui/X`→`/src/lib/X`, 나머지(쿼리 포함)는 Vite에 그대로.

| 과거 패턴 (49c943cc base) | 현재 계약 | 이관 예(템플릿) |
|---|---|---|
| `extlib/a2ui/a2ui.min.js` + IIFE `a2ui/runtime.js` 주입 | `loadRuntime(page)` — `renderer.js`(Lit 등록+basicCatalog) + `installRuntime` | `a2ui.test.cjs` |
| IIFE `a2ui/bind.js` 주입 | `loadBindings(page)` — `registerBindings(window.nowJS)` | `action`·`binding`·`hardening`·`integrity` |
| `pagejs/*.js` 자기 등록 → `adapters.get(name)(ctx)` | `import('/a2ui/adapters/name.js')`의 default → `connect({...ctx, now})` | `taxon`·`structure`·`integrity`·`lifecycle` |
| Node에서 IIFE 소스 `vm` 평가 | ESM `import` 후 직접 호출 (import 전에 `window` 주입 금지 — `vendor.js`가 bootstrap을 Node에서 실행함) | `stage`·`lifecycle` |
| fs 읽기 옛 경로(`ui/cm/X.js`, `pagejs/admin.js`) | 현재 경로(`src/lib/cm.X.js` 플랫, `src/a2ui/a2ui-admin.js`) | `pages`·`validator` |
| 페이지 안 전역 `A2UI.basicCatalog` | `await import('/a2ui/renderer.js')` | `a2ui.test.cjs` |
| 페이지 안 `addScriptTag({url})` ESM 주입 | `page.evaluate(() => import(url))` — 프록시가 경로를 연결 | `validator`·루트 `nowjs-*` |
| jQuery 가짜 주입 후 모듈 로드 | 부트스트랩 로드 **후** 주입 (jQuery 플러그인 브리지 충돌 방지) | `validator` |
| 세션/저장소 패치 | 공용 싱글턴(`now.web.lib.js` default) 패치 + `t.after` 복원, 로딩은 토큰 Map으로 실제 `loading.js`와 동일하게 | `lifecycle` |
| 옛 관리자 진입(`pagejs/admin.js`) 동작 | `studio()`(해제 가드 :22-31)·`connectEditor()`(버튼 바인딩 signal 연결) 직접 시험 | `recovery` |

## 중단 시점 상태 (2026-12-25, 작업지시자 지시로 S3 이관 완료 직전 중단)

- 26개 시험 파일 전부 현재 소스 기준으로 이관 완료. 제품 소스(`now-ui/now-js/src/**`) 변경 없음.
- 최종 전체 실행 증거(이관 중간): 163건 중 151 통과. 이후 실패 12건 중 11건을 파일별 수정으로 해결하고 개별 실행(adapter·json-page·a2ui 17건 중 16 통과)으로 확인.
- **남은 사항(재개 시):**
  1. `a2ui-taxon.test.cjs` 1건 — 브라우저 재작성본이 어댑터의 모달 흐름에서 첫 조회를 발생시키지 못함(시험 환경 문제, 제품 아님). Node 원본 시험은 어댑터가 DOM 위임으로 바뀌어 재사용 불가.
  2. 루트 시험 3건 재확인 — `nowjs-crud:409`(ctx.on 추가 완료·미실행), `nowjs-tree:139`(jstree 조건부 import 완료·미실행), `nowjs-uploader:131`(원인 미상, 재실행 필요).
  3. 최종 전체 실행 1회(`--test-isolation=none --test-force-exit`, 계약 맵 참조) → 커밋 정리 → 독립 검증.
- 실행·정지 원칙은 [빠른 실행 안내](../../../docs/manual/a2ui/testing.md#fast-runs)에, 과거→현재 계약 대응표는 [부록](#contract-map)에 있다.

## 재개 및 추가 요청 (2026-12-26)

- `now-ui/now-js/test/js`로 53개 파일을 옮겼다. 분류 연결 버튼은 복합 그리드의 선택자를 사용하므로 시험도 `createCompound`가 받은 `grid.selector`로 실제 DOM에 연결한다. 새 조회, 실패 후 차단, 지연 응답 무시와 현재 콘텐츠 연결을 검사한다.
- AC-04: 브라우저의 실행 대상은 현재 Vite 소스다. `scripts/test/nowjs-browser.cjs`의 `base`는 원본과 이식본을 비교하는 테스트가 명시적으로 불러오는 과거 파일 전용이다. 예를 들어 `nowjs-tree.test.cjs`는 원본 `CmTree`와 현재 구현의 메서드·이벤트를 비교한다. 이 파일을 현재 구현으로 바꾸면 같은 구현끼리 비교하게 된다.
- AC-01·05: `status: historical`인 이전 설계 기록은 과거 명령을 보존하며 상단에서 폐기 사실과 현재 검사 방법을 안내한다.
- 추가 요청으로 jsTree, split.js, split-grid의 배포 의존성과 전용 자산을 제거한다. 이전 설정을 거부하는 검사와 Wunderbaum 동작 검사는 유지한다. 이는 시험 이관 이후 별도로 요청받은 제품 변경이다.
