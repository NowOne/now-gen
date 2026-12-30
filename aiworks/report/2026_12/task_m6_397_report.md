# [#397](https://github.com/NowOne/now-msa/issues/397) 사용자 화면 전환과 부서 두 파일 검증

**부서 화면을 추가하는 데 HTML과 TypeScript 두 파일만 필요했다.** 기존 업무 API·메뉴·권한이 준비된 상태에서 `/adm/spa/hr-user`를 먼저 적용하고 `/adm/spa/hr-dept`를 추가했다. SPA를 포함하려면 관리자 JAR 빌드에 `-PnowJsSpa=true`를 지정한다. 새 업무에 필요한 서버 API나 권한을 만드는 작업은 이 범위에 포함되지 않는다.

[계획](../../plans/2026_12/task_m6_397.md)과 [화면 작성 안내](../../../docs/manual/webui/now-js-playground.md)를 따랐다. [공통 로더](../../../now-ui/now-js/src/application/page-loader.ts)가 같은 이름의 HTML과 TS를 필요할 때 읽는다. 헤더와 메뉴, 공통 라이브러리를 유지하고 `#app-content`의 자식만 교체한다. 서버는 Vite가 생성한 manifest에서 페이지를 찾고 원본 `/adm/{pageId}`의 업무 권한을 확인한다. 게시 A2UI는 기존 검증과 실행기를 사용하며 지원 원본은 계속 `hr-dept-user`다.

## 두 파일 검증

```sh
A=22d795e98fe74cbb8a3b0ef0a3f9081e83de990e
B=6c882f01cff01b7502120deec4758ac2a4f50a77
git diff --name-status "$A" "$B"
```

```text
A	now-ui/now-js/src/pages/hr/hr-dept.html
A	now-ui/now-js/src/pages/hr/hr-dept.ts
```

A와 B 사이에 기존 파일 수정·삭제가 없었다. Java, 라우터, 메뉴, 빌드 설정, 번역, CSS, DB 및 권한 시드에 추가 작업이 필요하지 않았다. A·B에서 단계 검사 직전 인덱스 트리와 커밋 트리는 각각 일치했다. B의 작업 트리가 깨끗한 상태에서 SPA와 JAR을 다시 빌드했다.

## 수락 결과

[브라우저 검사](../../../scripts/test/nowjs-pages.cjs)는 Chrome과 격리한 H2에서 관리자 메뉴·세션·GraphQL을 사용한다. 시점과 권한을 제어하는 추가 시험은 별도로 표시했다.

| 조건 | 확인한 결과 |
|---|---|
| AC-01 | A에서 사용자 직접 진입·새로고침·메뉴 이동 성공. 첫 페이지 20건 요청으로 8명 표시. `member4` 일치 1건, `missing-397` 0건. 상세·연구소 소속 확인 후 `e2eMember4`의 메모를 저장·재조회하고 복원했다. 부서 메뉴는 없고 부서 URL은 Vite와 JAR에서 404였다. |
| AC-02 | 위 필터 없는 두 줄이 전체 차이다. 첫 사용자 전용 JAR에 부서까지 요구한 대조 시험은 부서 메뉴가 없어 예상대로 실패했다. B에서 부서 URL이 200으로 바뀌었다. 재빌드 후에도 같은 결과를 확인했다. |
| AC-03 | 부서 화면은 선택 전 상세 요청 0건, 수정·이동 비활성. DEPT 4개, 가상그룹 0개. 제품개발팀(`deptoid0003`)을 개명하고 연구소(`deptoid0002`)에서 서비스개발팀(`deptoid0004`) 아래로 이동했다. 변경 응답 뒤 목록을 다시 읽고 부모와 이름을 복원해 4개 객체 모두 원본과 대조했다. |
| AC-04 | 사용자 → 부서 → 사용자, 뒤로·앞으로, 미저장 이탈 취소를 확인했다. 헤더 노드 동일, 활성 화면 1개, 메뉴 전환 중 문서 추가 요청 0건, 중복 저장과 두 HR 화면의 콘솔 오류 0건. 실제 사용자 상세 응답을 지연시킨 뒤 전환하자 이전 요청이 취소되고 새 본문이 유지됐다. |
| AC-05 | SPA 포함 JAR의 미등록 화면과 누락 자산은 404. MockMvc에서 업무 단독 허용 200과 미허가 403을 확인했다. 추가 브라우저 시험에서 메뉴 응답을 사용자만 남도록 제한한 뒤 빈 메뉴와 세션 세대 변경을 각각 모의했다. 두 경우 모두 보호된 본문이 제거됐다. |
| AC-06 | MVC·`?ui=a2ui`·`?ui=nowjs` GET/POST 200, 조각 전환 인원 6→0→6→1. 기존 부서 사용자 SPA와 게시 A2UI 리비전 1을 열고 사용자로 전환한 뒤 게시 본문 제거 확인. 누락된 짝과 중복 ID는 빌드와 공유하는 검사에서 거부했다. |

<!-- waterfall:checks 132f742c44bd7555e9b3e5db903261af2f574fdec569287a988da9f10e8e4e42 -->
## 검사 요약

자체 검사 **PASS** · FULL / HIGH

| 단계 | 검사 | 출처 | 종료 | 통과 | 실패 | 건너뜀 |
|---|---|---|---:|---:|---:|---:|
| baseline | baseline | 실행 | 0 | 57 | 0 | 0 |
| stage | boundaries | 실행 | 0 | 1 | 0 | 0 |
| stage | gate | 실행 | 0 | 57 | 0 | 0 |
| final | full1 | 실행 | 0 | 57 | 0 | 0 |
| final | probes | 실행 | 0 | 5 | 0 | 0 |

<details>
<summary>실행 환경과 원본</summary>

- 대상 aiworks/report/2026_12/task_m6_397_report.md
- 도메인 now-mvc-server
- Mac-OS-X-27.3-aarch64 · JDK 25.0.2-Homebrew-25.0.2 · Gradle 9.1.0
- 기준 `1050ad72f693c12977ef3276bf606812794fc8b0`
- 후보 `6c882f01cff01b7502120deec4758ac2a4f50a77`
- 트리 `ed9d8f7cc457e024452032fbdab1e27ba879e4d5`
- baseline 원본 `2026-12-21_10-37-21_baseline/evidence.json`
- stage 원본 `2026-12-21_11-02-55_stage/evidence.json`
- final 원본 `2026-12-21_11-04-12_final/evidence.json`

</details>

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 180 | 1756 |
| browser | 실행 | 5 | 2854 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797818575622393000-vitest/run.json`
- browser `1797818577597016000-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 재현과 근거

- Node 24.24.0과 pnpm 10.34.10에서 `now-ui/now-js`의 `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, `pnpm test`, `pnpm build`, `pnpm build:spa`를 실행했다. 타입 검사에 생성물 대조가 포함된다. UI는 기준 177건에서 180건으로 늘었다. `examples/verify-{products,workspace,session,admin,publication}.mjs`도 각각 통과했다. 별도 관리자 표본의 업로드 시험에서 Uppy 네트워크 경고가 출력됐다.
- `./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*AdminMenuControllerTest' --tests '*AdminSpaControllerTest' --tests '*AdminSessionControllerTest' :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck --rerun`은 메뉴 4건, SPA 5건, 세션 3건과 포맷 검사에 통과했다. 기준 10건에서 2건 추가됐다.
- 격리 JAR 검사는 아래와 같이 재현한다. [JAR 연동 안내](../../../docs/manual/webui/now-js-playground.md)의 Chrome 및 Playwright 준비 후 저장소 루트에서 실행한다. A는 `NOWJS_PAGE_TEST=user`, B는 `both`를 사용한다.

```sh
./gradlew --offline --no-daemon --console=plain :now-cm:now-cm-webui:buildNowJsSpa --rerun :now-mvc-server:now-admin-mvc-server:bootJar --rerun :now-mvc-server:now-admin-mvc-server:spotlessCheck -PnowJsSpa=true
export NOWJS_TEST_EVIDENCE="$(mktemp -d)"
cp now-mvc-server/now-admin-mvc-server/build/libs/now-admin-mvc-server-1.0.0-SNAPSHOT.jar "$NOWJS_TEST_EVIDENCE/admin.jar"
export NOWJS_TEST_JAR="$NOWJS_TEST_EVIDENCE/admin.jar"
export NOWJS_TEST_CONTEXT_PATH=/nowjs-check NOWJS_TEST_SPA=spa NOWJS_PAGE_TEST=both
./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*NowJsViteJarTest.packagedSpaUsesRegisteredGet'
```

- `META-INF/nowjs/spa.json`의 SHA-256은 A에서 `08b78a05416aeff342f23486526b4f8d38e4d7a6c8b0948d86301e7b8df1f613`, B와 깨끗한 B의 재빌드에서 모두 `7fcd5ca81647a0bdd548d8db715ebd71ce137df915582655a2134d22cfe8ea94`였다.
- 자동 검사 세션은 `aiworks/quiality/2026-12-21/hyper-waterfall/10-37-06_now-mvc-server`다. UI 원본은 `aiworks/.scratch/task_m6_397/external`, 로컬 대조 자료는 같은 상위 폴더의 `evidence`에 있다. 이 폴더들은 Git에 포함하지 않는다. 임시 실행 원본 경로는 `/private/tmp/now397.v4ZNOylH`다.
- 초기 실패는 `red-files.log`, `red-ui.log`, `red-java.log`에서 확인했다. 교정 뒤 같은 파일 짝·중복, 주소, 권한 검사를 통과했다. 첫 누적 실행에서 임시 경로 심볼릭 링크로 도구 자체 시험 5건이 실패했다. `TMPDIR=/private/tmp`로 재실행해 도구 시험 124건이 통과했다. JAR 빌드에는 Node 경로를 상속하는 독립 Gradle 프로세스를 사용했다. 문서 234개 검사 오류는 0건이었다.

## 제약과 복구

기본 JAR은 SPA를 포함하지 않는다. 변경 전후 모두 미등록 SPA 주소가 500을 반환했다. 미등록 API 표본도 500을 반환했고 SPA HTML로 대체되지 않았다. 이번 404 조건은 SPA를 포함한 JAR의 화면 주소에서 확인했다. 기존 MVC 또는 이전 JAR로 복귀할 수 있으며 DB 이관은 없다.

## 검증 1회차 · FINAL

- 검증 HEAD 149fbd2e51a89b4ed834ee74cf74a3e78379b800 · 트리 bcd496080c597c1ac420bf6d44a0adbab995f292
- 판정 FAIL
- 구현에 참여하지 않은 `/root/verify397`이 2026-12-21 10시 56분 31초부터 10시 57분 53초까지 KST 기준으로 [계획](../../plans/2026_12/task_m6_397.md)과 #397 전체를 대조했다. 작업 트리는 `local/task397`, 기준은 위 검사 요약과 같다. 검증 전후 HEAD·트리 일치, 작업 파일 차이 없음.
- 직접 실행한 `pnpm test` 180건 통과. 초기 A `b46cc2283`와 B `de41411cb` 사이에서도 두 파일과 패키지 등록을 확인했다. AC-01~04, 06은 통과했고 AC-05의 403 세부 결과 XML은 후속 실행으로 교체돼 추가 근거를 요청했다.
- DEF-01 계획의 실행 모드 누락과 DEF-02 컨트롤러의 주입명 불일치를 확인했다. 계획에 `mode: INTERACTIVE`를 추가하고 두 컨트롤러의 주입명을 `adminSpaPages`로 통일했다. MVC XML 3개를 별도 보관하고 사용자 기준점부터 재검사했다. 단독 메뉴 검사 중 페이지 이동 버튼까지 계산한 시험은 `data-menu`가 있는 버튼으로 범위를 바로잡았다.

## 검증 2회차 · FINAL

- 검증 HEAD 6c882f01cff01b7502120deec4758ac2a4f50a77 · 트리 ed9d8f7cc457e024452032fbdab1e27ba879e4d5
- 판정 PASS

[NowOne/now-msa #397](https://github.com/NowOne/now-msa/issues/397)의 사용자 우선 적용과 부서 두 파일 검증을 Full HIGH INTERACTIVE로 진행했다. 구현에 참여하지 않은 `/root/verify397`이 2026-12-21 11시 04분 29초부터 11시 04분 55초까지 KST 기준으로 작업 트리 `/Users/nowone/nowworks/wt/task397/now-msa`의 `local/task397`을 검사했다. 기준 `1050ad72f693c12977ef3276bf606812794fc8b0`부터 누적 26개 파일과 1회차 이후 교정 내역을 확인했다. 시작·종료 시 HEAD, 트리와 누적 차이가 일치했고 미추적 파일이나 커밋하지 않은 변경은 없었다.

| 조건 | 독립 검증자가 대조한 근거 | 결과 |
|---|---|---|
| AC-01 | A 사용자 200, 부서 404. 최초 8명, 검색 1건·0건, 상세·소속·메모 복원 | PASS |
| AC-02 | 위 A·B의 전체 diff 두 건과 JAR manifest, 청크 확인. B와 깨끗한 B의 SPA 자산 23개 해시 일치 | PASS |
| AC-03 | B 부서 200. DEPT 4개, 선택 전 상세 0건, 수정·이동 후 원본 4건 복원 | PASS |
| AC-04 | 헤더 보존, 메뉴·이력·이탈 취소, 지연 응답 취소. 활성 본문 1개, HR 시험의 브라우저 오류 0건 | PASS |
| AC-05 | 미등록 404, MockMvc 403. 메뉴·세션 응답 제어 시 단독 진입 성공 및 회수 후 데이터 제거 | PASS |
| AC-06 | MVC, 선택 조각, 기존 SPA, 게시 화면과 누락·중복 검사 | PASS |

검증자가 직접 실행한 `pnpm test`는 31개 파일 180건 통과, 실패·건너뜀 0건이다. `git diff --check`, `node --check scripts/test/nowjs-pages.cjs`와 세 JAR 내부 자산 확인도 통과했다. 위 임시 경로의 `mvc3/*.xml`, `A3-correct/pages.json`, `B3-browser/pages.json`, `clean3-browser/pages.json`, `docs3.log`, `final3.log`와 최종 누적 실행 원본을 후보에 대조했다. 변경 영향이 없는 1회차 회귀 결과를 재사용했다. DEF-01과 DEF-02 교정을 모두 확인했으며 추가 차단 결함은 발견하지 못했다.

## 최종 승인과 로컬 통합

2026-12-21 작업지시자가 대화에서 #397 최종 승인과 `local/devel` 통합을 지시했다. 승인한 보고서 커밋 `be0ec86e8dbe62a2f71a1b74a1872a1de7c247f9`까지 fast-forward로 반영했다. 통합 직후 트리 `317b6c53bd37cac8391b45ca5029dfdd11cc3fb3`는 승인본과 일치했다.

- 첫 UI 검사에서 원본 저장소의 의존성 설치가 끝나기 전에 시작한 두 테스트 파일이 로드되지 않았다. 잠금 파일에 맞춰 설치를 확인한 뒤 다시 실행해 31개 파일 180건이 모두 통과했다.
- 통합한 소스로 다시 빌드한 관리자 JAR의 SPA manifest와 정적 자산 23개가 승인본과 일치했다. H2와 Chrome에서 사용자 8명, 부서 4개, 수정·이동 후 복원, 게시 화면, 지연 응답 취소와 권한·세션 변경 시 본문 제거를 확인했다. 브라우저 오류는 0건이었다.
- 원본 저장소의 `build/397/integration-ui/1797819452707271000-vitest/run.json`과 `build/397/integration/1797819414228818000-jar/pages.json`에 실행 근거를 남겼다.

## 이슈 종료와 정리

2026-12-21 작업지시자의 승인에 따라 [#397](https://github.com/NowOne/now-msa/issues/397)을 완료로 종료했다. GitHub에서 한국 시각 11시 20분 22초에 종료된 것을 확인했다. 승인 기록과 검증 자료를 원본 저장소에 보존한 뒤 `local/task397` 브랜치와 전용 Worktree를 삭제했다. 원격 저장소로 커밋을 푸시하지 않았다.
