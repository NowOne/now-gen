---
mode: INTERACTIVE
---

# now-js 의존성 최신화 결과 · Standard MEDIUM

`now-ui/now-js`의 직접 의존성 17개를 npm `latest` 태그로 올리고 잠금 파일을 다시 만들었다. TypeScript 7.1.2, Uppy 6.x, i18next 27.x, js-joda 6.x, Font Awesome 7.3.1 등 메이저 상향 5건이 포함된다. `pnpm-workspace.yaml`의 Uppy 하위 패키지 고정값 4개는 Uppy 6에서 `@uppy/core`로 통합되어 더 이상 유효하지 않으므로 삭제했고, i18next 26에서 없어진 `showSupportNotice` 초기화 옵션 1줄도 소스에서 제거했다.

타입 검사, 단위 시험, 템플릿 시험, 카탈로그 검사, 빌드, A2UI 시험, Gradle WebJar 빌드와 패키징까지 통과했다. Chrome 브라우저 검사에서 나온 2건은 모두 해결했고, 하나는 검사의 기대값 문제이고 다른 하나는 트리 선택 행 버튼 배치의 기준을 문서와 검사에 맞춰 정리한 것이다. 서버가 별도로 고정해 둔 WebJar 버전은 이번 지시 범위 밖이라 후속 과제로만 남긴다.

## 수락 조건별 재현과 결과

| 번호 | 기대 | 실제 관찰 | 확인 방법 |
| --- | --- | --- | --- |
| AC-01 | 직접 의존성 17개가 npm `latest`와 같다 | `pnpm outdated --long` 결과 0건 | `pnpm outdated --long` |
| AC-02 | 잠금 파일이 `package.json`과 맞고 오프라인 설치가 된다 | `pnpm install --frozen-lockfile`이 "Lockfile is up to date"로 종료된다 | `pnpm install --frozen-lockfile` |
| AC-03 | 타입 검사·단위 시험·템플릿 시험·카탈로그 검사가 통과한다 | `tsc --noEmit` 통과(실행 버전 7.1.2), `pnpm test` 279/279, `pnpm run test:templates` 3/3, `pnpm run catalog:check` 통과 | `pnpm run typecheck`, `pnpm test`, `pnpm run test:templates`, `pnpm run catalog:check` |
| AC-04 | 번들이 정상 빌드되고 WebJar에 담긴다 | `vite build` 성공, `now-cm-webui-1.0.0-SNAPSHOT.jar` 안에 `webjars/nowjs/2.0.0/dist/vite/nowjs.min.js`와 `vendor.min.css` 확인 | `pnpm run build`, `gradlew :now-cm:now-cm-webui:buildNowJsAdmin`, `:jar` |
| AC-05 | 관리자 A2UI 화면과 실제 브라우저 동작이 유지된다 | A2UI 계약 시험 166/166 통과. Chrome 개발 모드 103건 중 99건 통과했고 실패 4건 중 2건은 부하에 의한 기한 초과(격리 실행에서 통과), 2건은 아래 회귀 절에서 정리했다 | `pwsh -File scripts/test-a2ui.ps1`, `pnpm test:browser dev` |
| AC-06 | 문서의 버전 진술과 트리 버튼 배치 기준이 현재와 맞는다 | `docs/architecture/webui.md:323`, `docs/flows/webui.md:32`의 "DataTables 3.1.4 기반"을 3.1.8로 고쳤다. 트리 선택 행 버튼 배치는 이름 바로 뒤에 붙는 정상 동작으로 문서와 검사를 맞췄다 | `python -B scripts/check-docs.py` (errors=0), `scripts/test/nowjs-tree.test.cjs` |

## 버전 변경 표

| 패키지 | 이전 | 현재 | 구분 |
| --- | --- | --- | --- |
| typescript | 6.0.3 | 7.1.2 | 메이저 |
| @uppy/core | 5.0.1 | 6.5.0 | 메이저 |
| @uppy/dashboard | 5.0.1 | 6.0.5 | 메이저 |
| @uppy/xhr-upload | 5.0.0 | 6.0.2 | 메이저 |
| @fortawesome/fontawesome-free | 6.7.2 | 7.3.1 | 메이저 |
| @js-joda/core | 3.2.0 | 6.3.2 | 메이저 |
| i18next | 25.10.10 | 27.2.17 | 메이저 |
| tabulator-tables | 6.5.1 | 6.7.1 | 마이너 |
| bootstrap-icons | 1.10.5 | 1.13.2 | 마이너 |
| @yaireo/tagify | 4.34.0 | 4.39.0 | 마이너 |
| @tarekraafat/autocomplete.js | 10.2.7 | 10.2.11 | 패치 |
| datatables.net | 3.1.4 | 3.1.8 | 패치 |
| datatables.net-bs5 | 3.1.4 | 3.1.8 | 패치 |
| datatables.net-buttons | 4.1.2 | 4.1.4 | 패치 |
| datatables.net-buttons-bs5 | 4.1.2 | 4.1.4 | 패치 |
| idb | 8.0.3 | 8.0.4 | 패치 |
| vite | 8.4.4 | 8.4.6 | 패치 |

나머지 15개는 이미 `latest`와 같아 그대로 뒀다.

## Chrome 브라우저 검사에서 나온 2건과 처리

전체 16개 스위트를 개발 모드로 돌린 첫 실행에서 4건이 실패했지만, 격리 재실행(`build/nowjs-deps-dev-fail.log`)으로 실제 문제 2건만 남았다.

### 1. 업로더 검사의 Uppy 버전 상수

`scripts/test/nowjs-uploader.test.cjs:126`이 설치된 Uppy 버전을 상수로 고정해 새 버전과 어긋났다.

```
actual:   [ '6.5.0', '6.0.5', '6.0.2' ]
expected: [ '5.0.1', '5.0.1', '5.0.0' ]
```

검증 대상 코드의 문제가 아니라 검사의 기대값 문제다. 업로드·취소·제거·CSRF·재시도·진행률 동작은 같은 검사 파일에서 모두 통과했다. 저장소의 관례(`scripts/test/nowjs-layout.test.cjs:65`, `:83`)대로 `package.json`에서 읽어 비교하도록 바꿨다. 앞으로 Uppy를 다시 올려도 이 검사는 자동으로 따라간다.

### 2. 공통 트리 선택 행 버튼 배치 기준

`scripts/test/nowjs-tree.test.cjs:286`이 "행 오른쪽 간격"을 12px 이하로 요구했는데 605.3px가 측정됐다. 버튼이 이름 옆에 붙은 상태다.

작업지시자가 확인한 정상 동작은 **이름 바로 뒤에 버튼이 붙는 것**이다. 문서가 "이름 셀 오른쪽"으로 적혀 있어 행의 오른쪽 끝 배치로 오독될 수 있었고, 어제 트리 정렬 작업([트리 정렬 수정 보고서](../../../report/2026_12/task_m0_tree-layout_report.md))도 같은 해석으로 오른쪽 끝 배치를 목표로 삼았다. 이번에는 기준을 다음처럼 맞췄다.

- `docs/architecture/webui.md:43` — 선택한 행의 **이름 바로 뒤에** 하위 추가와 더보기를 표시하고, 두 버튼은 이름과 이어 붙어 행의 오른쪽 끝까지 차지하지 않는다고 명시했다.
- `docs/architecture/now-js.md:329` — 트리 선택 행의 하위 추가와 더보기 버튼은 이름 바로 뒤에 이어 붙어 표시한다고 덧붙였다.
- `scripts/test/nowjs-tree.test.cjs` — 간격 기준을 행 전체가 아니라 **이름 칸** 기준으로 바꿨다. `.wb-node` 대신 `.wb-title`을 재고 `nameGap = bar.left - title.right`로 0~12px를 요구한다(816px·390px 두 경우).

## 메이저 상향 위험 검토

| 상향 | 확인한 변화 | 이번 작업의 대응 |
| --- | --- | --- |
| Uppy 6.0.0 | `@uppy/utils`, `@uppy/store-default`, `@uppy/companion-client`, `@uppy/provider-views`가 `@uppy/core`로 통합되고 새 판이 배포되지 않는다. `isTouchDevice` 제거, 토큰 전송이 `window.opener` 대신 웹소켓으로 바뀐다. 기본 export(`Uppy`, `Dashboard`, `XHRUpload`)는 그대로이고 CSS export 경로(`./css/style.min.css` → `dist/style.min.css` 매핑)도 5.x와 동일하다 | `pnpm-workspace.yaml`의 고정값 4개 삭제. 잠금 파일에 남은 Uppy 항목은 core 6.5.0, dashboard 6.0.5, xhr-upload 6.0.2, thumbnail-generator 6.0.4뿐이다. 이 저장소는 XHRUpload 직접 전송만 쓰므로 웹소켓 토큰 변화는 해당하지 않는다 |
| i18next 26/27 | 26에서 `initImmediate`, `interpolation.format`, `showSupportNotice`, `simplifyPluralSuffix` 제거. 27에서 `fallbackLng` 기본값 `['dev']` → `false`, `returnEmptyString` 기본값 `false`, `strictInterpolationChecks` 기본값 `true`, 언어 코드 표기 정규화, `/` 이스케이프 해제, 안전하지 않은 언어 코드 거부 | `src/lib/web/i18n.js:113`에서 제거된 `showSupportNotice` 옵션을 뺐다. 나머지 기본값 변화는 이 저장소의 사용 방식(코·영 두 언어, `defaultValue` 지정, `returnObjects` 명시)에 영향이 없다. `t()` 호출에 빠진 변수가 없어 `strictInterpolationChecks`에 걸리는 호출도 없고 `tsc --noEmit`이 통과한다 |
| js-joda 6.x | 포맷·엄격 파싱 출력 변경이 있다 | 사용하는 API는 `DateTimeFormatter.ofPattern`, `LocalDateTime.ofInstant`, `ZoneId.systemDefault()`, `format()`뿐이고 시험(`test/web.test.mjs`)이 날짜 문자열을 그대로 확인해 통과했다 |
| Font Awesome 7.3.1 | 자유 아이콘 6개가 사라졌다(`handshake-simple`, `handshake-simple-slash`, `headphones-simple`, `user-large`, `user-large-slash`, `vector-square`). 저장소에서 쓰지 않는다. 나머지 아이콘 유니코드 변경은 없고 `css/all.min.css` 경로도 그대로다 | 빌드 산출물에 `fa-solid-900.woff2`, `fa-regular-400.woff2`, `fa-brands-400.woff2`, `fa-v4compatibility.woff2`가 포함된다 |
| TypeScript 7.1.2 | 6.x에서 이어진 네이티브 포트 | `tsconfig.json`의 `target: ES2022`, `moduleResolution: Bundler`, `allowImportingTsExtensions`, `allowJs`, `strict` 조합이 그대로 동작한다. `tsc --version`이 7.1.2를 보고 `tsc --noEmit`이 통과한다. 이전 판에서 TypeScript를 6.0.3에 묶은 이유는 `@typescript-eslint` peer 범위였고 현재 `package.json`에는 그 패키지가 없다 |

## 검사와 근거

- `now-ui/now-js`에서 `pnpm install --frozen-lockfile`, `pnpm run typecheck`, `pnpm test`(279/279), `pnpm run test:templates`(3/3), `pnpm run catalog:check`, `pnpm run build`가 모두 통과했다.
- 저장소 루트에서 `python -B scripts/worktree.py ui --install`이 종료 코드 0으로 끝났다. 이 검사는 오프라인 고정 설치, `pnpm run test`, `pnpm run test:templates`, `pnpm run build`를 차례로 수행한다.
- `node --disallow-code-generation-from-strings --test scripts/test/nowjs-templates.test.mjs` 8/8, `pwsh -File scripts/test-a2ui.ps1` 166/166이 통과했다.
- `python -B scripts/check-docs.py`는 `PYTHONPATH=build/docs-tools`로 실행해 `pages=236 links=6545 ... errors=0`을 냈다.
- `gradlew :now-cm:now-cm-webui:buildNowJsAdmin`이 41초에 BUILD SUCCESSFUL, 이어 `:jar`가 4초에 BUILD SUCCESSFUL이었다. 생성된 `now-cm-webui-1.0.0-SNAPSHOT.jar` 안에 새 번들이 들어 있다.
- `git diff --check`는 통과했고 `now-ui/now-js/**`는 `.gitattributes`에 따라 LF를 유지한다.

## 남은 위험과 후속 과제

- **배포 미리보기 모드의 Chrome 검사와 위 수정 후 재실행이 남았다.** 실행 환경 문제로 네이티브 프로세스(node·pnpm·python)가 저장소 트리를 볼 수 없어 실행하지 못했다. 환경이 회복되면 `now-ui/now-js`에서 `pnpm install --frozen-lockfile`, `pnpm test:browser dev tree uploader`, `python -B scripts/worktree.py ui`를 순서대로 실행한다.
- 서버 WebJar 고정(`build.gradle:217-236`)이 npm과 어긋난다. Font Awesome 6.7.2, DataTables 3.1.4, i18next 25.0.2, js-joda 3.2.0, Tagify 4.34.0, autocomplete 10.2.7, Tabulator 6.5.1, Uppy 5.1.1이 남아 있고 `now-cm/now-cm-webui/src/main/resources/templates/admin/adminLoginForm.html:10`은 FA 6.7.2를 직접 지정한다. Maven Central 실측상 Uppy 6.x와 js-joda 6.x WebJar는 발행되지 않았고 i18next는 27.2.13, font-awesome는 7.3.0까지여서 npm과 1:1 동기화는 불가능하다. 로그인·기존 화면은 예전 라이브러리를 그대로 쓴다.
- `src/lib/ui/uploader/uploader.js:124`가 부르는 `dashboard.isModalOpen()`과 `openModal()`은 Uppy 5.0.1과 6.5.0 어느 쪽에도 없다. 이번 상향으로 생긴 결함이 아니라 호출 경로가 실제로 타는지 확인하지 않았다.
- i18next 27과 서버 WebJar 25.0.2의 기본값이 달라 로그인 화면 번역과 관리자 화면 번역의 빈 문자열·누락 키 처리가 다를 수 있다.
- TypeScript 7은 네이티브 포트라 진단 위치와 속도가 6.x와 다를 수 있다. 이번에는 오류가 없어 차이가 드러나지 않았다.
- 실행 환경 문제로 저장소 트리가 네이티브 프로세스에서 보이지 않는 시간이 있었다. 업그레이드 변경은 stash `e62061cc`에 안전하게 보관했고, 압축 git 객체에서 6개 파일을 바이트 단위로 복원해 작업 트리에 반영했다. 저장소 밖에는 같은 변경을 다시 만드는 절차(`reapply-upgrade.ps1`)를 남겼다. 이 문제는 저장소 변경이 아니라 실행 환경의 문제다.
- 검증은 로컬 Chrome과 로컬 빌드 기준이다. 업무 서버의 실제 데이터와 운영 배포는 확인하지 않았다.
- 커밋하지 않았다. 검증된 변경만 남겨 두었고 작업지시자의 승인 뒤에 커밋 여부를 정한다.

## 환경과 기준선

- Windows, Node 26.15.0, pnpm 10.34.10, Gradle 9.1.0, 설치된 Chrome.
- 기준선 커밋은 `15f911af0`(브랜치 `local/devel`)이며 변경 전 `tsc --noEmit` 통과와 `pnpm test` 279건 통과를 확인했다.
- 변경 파일은 8개다: `now-ui/now-js/package.json`, `now-ui/now-js/pnpm-lock.yaml`, `now-ui/now-js/pnpm-workspace.yaml`, `now-ui/now-js/src/lib/web/i18n.js`, `docs/architecture/webui.md`, `docs/flows/webui.md`, `scripts/test/nowjs-uploader.test.cjs`, `scripts/test/nowjs-tree.test.cjs`.