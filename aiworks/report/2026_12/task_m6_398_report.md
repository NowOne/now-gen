# [#398](https://github.com/NowOne/now-msa/issues/398) SPA 구조 단순화와 한국어·영어 전환

**역할과 권한 화면을 HR 없이 실행할 수 있다.** API·메뉴·권한과 번역이 준비된 상태에서 권한 화면을 추가한 커밋은 HTML과 TS 두 파일만 포함한다. `member4`의 메모를 편집하면서 언어를 바꿔도 같은 입력과 선택이 유지된다. macOS에서 확인했으며 Windows 실행과 신규 위젯의 서버 카탈로그 등록은 이번 검증에 포함하지 않았다.

[계획](../../plans/2026_12/task_m6_398.md) · [개발 가이드](../../../docs/manual/webui/now-js-playground.md) · [배치 기준](../../../docs/architecture/now-js.md#implementation)

## 두 파일과 업무 경계

```sh
git diff --name-status 1dc46b82ca6d54d8dbe297354082c6a488350cf0 7fbecaac992743650c0c0270ef5cb52078da6c1e
```

```text
A	now-ui/now-js/src/pages/am/am-perm.html
A	now-ui/now-js/src/pages/am/am-perm.ts
```

A에서 `am-role`은 열리고 `am-perm`은 404였다. B에서 두 화면 모두 직접 진입과 메뉴 이동이 가능했다. 이후 번들 검사에서 기존 역할 대상 편집 함수가 쓰지 않는 HR 쿼리까지 포함한 것을 확인했다. [목록용 데이터 소스](../../../now-ui/now-js/src/pages/am/shared/am-admin.ts)를 따로 사용하도록 바꿔 단독 제품의 쿼리를 제거했다. 역할 대상 편집은 기존 관리자 앱에 유지한다. [빌드 검사](../../../scripts/test/nowjs-spa-build.cjs)가 제품별 진입점과 AM 번들의 HR 쿼리를 대조한다.

[페이지 로더](../../../now-ui/now-js/src/core/page-loader.ts)는 파일 쌍을 찾고 세션과 권한을 확인한 뒤 `mount` 직전에 번역을 적용한다. 이후 언어 변경 이벤트는 현재 DOM과 위젯의 문구만 바꾼다. 조회 취소와 언어 구독 해제는 화면 수명에 연결한다. 새 메뉴 이동과 브라우저 이력 이동은 [이동 처리](../../../now-ui/now-js/src/core/navigation.ts)에서 구분한다.

## 수락 조건과 관찰 결과

| 조건 | 검사와 결과 |
|---|---|
| AC-01 | [AM 검사](../../../now-ui/now-js/examples/verify-am.mjs)에서 단독·혼합의 직접 진입, 새로고침, 메뉴 전환과 미허가 메뉴 차단을 확인했다. 공통 실행부의 HR 구현 직접 참조와 AM 단독 HR 요청은 각각 0건이었다. 혼합 JAR의 AM 검사에서 조회 8건은 목록 6건과 상세 2건이었다. |
| AC-02 | 헤더를 유지하고 본문 한 개만 교체했다. 공유 폴더 제외, 짝 누락·중복·예약 ID 거부와 HMR 후 연구소 선택 및 여섯 행 유지를 확인했다. |
| AC-03 | [HR Mock](../../../now-ui/now-js/examples/verify-locales.mjs)에서 `member4` 1건, `U004` 메모 재조회, `D003`을 `D004` 아래로 이동한 결과와 순환 금지를 확인했다. H2에서 `e2eMember4`의 메모와 부서 4건을 변경 전 원본으로 복원했다. |
| AC-04 | 검색·행·노드·메뉴 전환 취소 후 선택과 입력을 대조했다. U002의 늦은 응답이 U003을 덮어쓰지 않았다. 저장을 두 번 눌러도 변경 1건, 불확실한 저장의 재시도 0건이었다. |
| AC-05 | [독립 선택기](../../../now-ui/now-js/examples/verify-picker.mjs)에서 페이징·확정·취소·초기화·권한 거부·비활성·종료 후 응답을 검사했다. [H2 소속 화면](../../../scripts/test/nowjs-pages.cjs)에서 연구소의 `groupOid` 정확 일치, 활성 `member4` 검색, 상세 `e2eMember4` 1회, 취소 후 기존 값과 포커스 복귀를 확인했다. |
| AC-06 | H2에서 기존 게시본과 세 위젯의 소속 문서를 게시해 열었다. [모의 게시 검사](../../../now-ui/now-js/examples/verify-publication.mjs)는 리비전과 접근 거부, 부서 선택 및 초기화, 상세·편집 동작의 노출 범위를 대조했다. 로컬에서 게시판 목록과 동일 UserPicker를 렌더링하고 미등록 원본·컴포넌트·동작과 버전 불일치를 거부했다. |
| AC-07 | A와 B의 전체 차이는 위 명령으로 확인했다. 최초 404와 두 화면의 실제 권한은 [JAR 검사](../../../now-ui/now-js/examples/check-am-jar.mjs)와 AM 검사로 대조했다. |
| AC-08 | 타입, 린트, 포맷, 앱·라이브러리·SPA 빌드와 독립 소비자가 통과했다. 대상 화면 콘솔 오류 0건. 세션 만료·회사 변경·권한 철회 시 보호 본문이 제거됐다. |
| AC-09 | 개발 가이드와 아키텍처에서 파일 쌍, 공유 기준, Picker 계약, A2UI 연결과 키 추가 방법을 대조했다. 문서 234개에서 링크 등 검사 오류 0건이었다. |
| AC-10 | `U004`의 미저장 메모를 두고 한국어 → 영어 → 한국어 전환 시 메뉴·제목·버튼·문서 언어가 바뀌었다. 입력 노드, 수정 표시, 검색값, 선택, URL과 이력 길이는 그대로였다. 재생성·확인창·업무 요청은 각 0건이었다. |
| AC-11 | 펼친 부서 트리와 D003, AM 두 번째 페이지의 R20, 열린 선택기, 게시 화면에서 반복 전환했다. 선택 이벤트와 조회가 중복되지 않았다. Renderer에서 생성한 위젯 13개를 모두 해제했다. |
| AC-12 | [리소스 검사](../../../now-ui/now-js/test/i18n/messages.test.ts)로 언어별 5개 파일, 189개 키와 치환 변수 집합의 차이 0건을 확인했다. 건수·기본 언어·미등록 코드 원문과 기존 문서 제목을 대조했다. |

## 재현과 제한

저장소 루트의 `python -B scripts/worktree.py ui`와 `now-ui/now-js`의 `pnpm build`, `pnpm build:spa`를 사용했다. `node scripts/test/nowjs-spa-build.cjs`와 `node scripts/test/nowjs-spa-dev.cjs`는 루트에서 실행한다. Node.js 25.6.1, pnpm 11.25.0, Chrome 159에서 `examples/verify-*.mjs` 중 locales, picker, am, am --mixed, session, workspace, publication, admin, renderer를 각 3회 통과했다. 별도 관리자 앱의 업로드 실패 모의 검사에서 예상한 Uppy 네트워크 오류 로그가 남았다. Vite의 큰 청크와 중복 동적 import 경고는 남아 있다.

[브라우저 검사 준비](../../../docs/manual/webui/now-js-playground.md)를 마친 뒤 새로 만든 임시 폴더를 사용한다. `NOWJS_TEST_JAR`에 복사할 원본은 관리자 서버 `build/libs/now-admin-mvc-server-1.0.0-SNAPSHOT.jar`다. `NOWJS_TEST_SPA=spa`, `NOWJS_TEST_CONTEXT_PATH=/nowjs-check`와 `NOWJS_PAGE_TEST=am` 또는 `both`를 지정하고 실행별로 `NOWJS_TEST_EVIDENCE`를 구분한다.

```sh
python -B scripts/worktree.py gradle --offline --no-daemon :now-cm:now-cm-webui:buildNowJsSpa --rerun :now-mvc-server:now-admin-mvc-server:bootJar --rerun -PnowJsSpa=true
# 빌드한 JAR을 복사하고 위 환경 변수를 지정한 다음 두 조합을 각각 검사한다.
python -B scripts/worktree.py gradle --offline --no-daemon :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*NowJsViteJarTest.packagedSpaUsesRegisteredGet' --tests '*AdminSpaControllerTest'
```

H2에서 로그인과 메뉴·세션·GraphQL, 메모·부서 저장 후 재조회, 게시와 선택기 요청을 확인했다. 회수와 세대 변경은 실제 응답에 조건을 주입했다. JAR 안의 SPA 자산 28개는 최종 커밋으로 다시 빌드한 파일과 바이트 단위로 일치했다. 소속 신규 등록 매핑과 응답 유실은 단위 검사 범위다. 서버 게시 카탈로그에 비HR 원본이나 독립 UserPicker를 추가하지 않았다. 운영 URL·서버 업무 로직·스키마·DB 변경은 없다. 복구 시 기존 앱과 매니페스트를 함께 사용한다.

<!-- waterfall:checks a1f3192f6b75863084d10092c9e6920a41d9d139bb1e0dc62a85529ad5fee53d -->
## 검사 요약

자체 검사 **PASS** · FULL / HIGH

| 단계 | 검사 | 출처 | 종료 | 통과 | 실패 | 건너뜀 |
|---|---|---|---:|---:|---:|---:|
| baseline | baseline | 실행 | 0 | 1131 | 0 | 0 |
| stage | architecture | 실행 | 0 | 3 | 0 | 0 |
| stage | boundaries | 실행 | 0 | 11 | 0 | 0 |
| stage | gate | 실행 | 0 | 583 | 0 | 0 |
| final | contracts | 실행 | 0 | 11 | 0 | 0 |
| final | full1 | 실행 | 0 | 1131 | 0 | 0 |
| final | probes | 실행 | 0 | 71 | 0 | 0 |

<details>
<summary>실행 환경과 원본</summary>

- 대상 aiworks/report/2026_12/task_m6_398_report.md
- 도메인 now-am, now-hr, now-corp, now-ct, now-login, now-inter, now-share, now-cms, now-cm, now-flm, now-mvc-server
- Mac-OS-X-27.3-aarch64 · JDK 25.0.2-Homebrew-25.0.2 · Gradle 9.1.0
- 기준 `638153ba53bcaf03a2948214ba4b18d38983cd8b`
- 후보 `1a0e058ea9ba51bba9282fcaa42203c7ed752263`
- 트리 `20a50cc7d7c3ef9e8219fd27d09bb1f49f4a984f`
- baseline 원본 `2026-12-21_17-23-09_baseline/evidence.json`
- stage 원본 `2026-12-21_17-56-00_stage/evidence.json`
- final 원본 `2026-12-21_17-57-57_final/evidence.json`

</details>

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 187 | 2199 |
| browser | 실행 | 13 | 1919 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797843382290932000-vitest/run.json`
- browser `1797843384702274000-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- 검증 HEAD 3232078c0f835d32521a97b4de5f46c099bd259a · 트리 5ae71a08ac4fa00fc24670b547bc8311b556438d
- 판정 FAIL

구현에 참여하지 않은 `/root/verify398`이 2026-12-21 17시 49분 23초부터 17시 52분 23초까지 KST 기준으로 `local/task398`의 최초 기준부터 전체 변경 153개 파일을 확인했다. 위 계획과 원문, 인터랙티브 Full HIGH의 다섯 단계가 대상이다. 전후 HEAD와 트리가 같고 인덱스와 작업 파일에 차이가 없었다. 직접 AM 단독·혼합, HR 다국어, 선택기와 게시본 검사, 린트와 타입 검사를 실행했다. 기준선과 전체 회귀의 ID·상태, UI 원본과 H2·JAR 증거를 대조했다. 기존 검사는 모두 통과했으나 AC-04 추가 검사에서 다음 두 결함이 각각 두 번 재현됐다. 그 밖의 수락 조건은 통과했다.

| 결함 | 관찰과 교정 |
|---|---|
| DEF-01 · 높음 | 사용자 21명 중 첫 페이지의 U004 메모를 수정하고 다음 페이지를 눌렀을 때 확인 없이 입력과 선택이 지워졌다. [Grid](../../../now-ui/now-js/src/ui/grid/adapters/datatables.ts)에서 요청 전 페이지 이동을 중단하고 표시 위치를 복구한다. 키보드 행 선택에도 같은 보호를 적용했다. |
| DEF-02 · 높음 | 부서에서 사용자로 이동해 새로고침하고 편집한 뒤 뒤로 이동을 취소하면 URL만 부서에 남았다. 현재 권한으로 결정한 메뉴가 일치할 때 유효한 이력 위치를 복원한다. |

[재현 검사](../../../now-ui/now-js/examples/verify-locales.mjs)를 추가했다. 교정 전 `paging-red`에서 이탈 확인 누락, `history-red`에서 URL 복귀 실패를 확인했다. 교정 후 취소하면 선택, 메모, 수정 표시, 페이지와 URL이 남았다. 이동을 승인하면 U021이 있는 두 번째 페이지를 열었다. 뒤로 이동을 승인한 뒤 앞으로 이동해 이전 편집값이 비워진 것을 확인했다.

## 검증 2회차 · FINAL

- 검증 HEAD 1a0e058ea9ba51bba9282fcaa42203c7ed752263 · 트리 20a50cc7d7c3ef9e8219fd27d09bb1f49f4a984f
- 판정 PASS

구현에 참여하지 않은 `/root/verify398`이 2026-12-21 17시 58분 23초부터 17시 59분 12초까지 KST 기준으로 [#398 원문](https://github.com/NowOne/now-msa/issues/398)과 최초 승인 범위, 계획 `44547e6be12f33c9089fb044e823bf51d4b14e71`, `AGENTS.md`와 독립 검증 절차에 따라 다섯 단계 전체를 재검사했다. 작업 위치는 `local/task398` 전용 Worktree다. 시작과 종료 시 위 HEAD·트리와 계획이 일치했다. 최초 기준부터 153개 파일의 변경을 대조했다. 인덱스와 작업 파일에 차이가 없고 `git diff --check`는 통과했다.

| 조건 | 독립 검증에서 확인한 근거 | 판정 |
|---|---|---|
| AC-01·02·07 | 혼합 메뉴·권한 철회와 본문 폐기, AM 진입 중 HR 요청 0건, 파일 등록 및 A·B 차이 2건 | PASS |
| AC-03·04 | U004 저장과 재조회, D003 이동, 늦은 응답·중복 저장 보호, 아래 추가 검사 | PASS |
| AC-05·06 | 독립 Picker와 로컬 확장, 기존 게시 문서 5건, H2 선택기와 종료·거부 | PASS |
| AC-08·09 | 서버 계약·빌드·소비자와 변경 없는 매뉴얼·문서 원본 대조 | PASS |
| AC-10~12 | 한영 전환 후 선택·미저장 값·이력 유지, 추가 업무 요청 0건, Grid·Tree·Picker·게시 화면 및 번역 검사 | PASS |

직접 `node examples/verify-locales.mjs`, `node examples/verify-am.mjs --mixed`, `node examples/verify-picker.mjs`와 두 결함의 별도 Chrome 검사를 실행해 모두 종료 코드 0을 확인했다. 21명 목록에서 페이지 취소 시 확인 1회와 U004 메모·수정 표시 유지, 승인 시 선택과 편집값 초기화를 확인했다. Space 취소와 Enter 승인도 각각 한 번만 물었다. 새로고침 전후 이력 위치 1이 유지됐다. 뒤로 이동을 취소하자 사용자 화면 URL·활성 메뉴·선택·메모가 일치했고, 승인 시 부서로 이동한 뒤 앞으로 복귀했다. DEF-01과 DEF-02가 모두 해소됐다.

검사 요약의 원본은 `aiworks/quiality/2026-12-21/hyper-waterfall/17-21-18_all`과 `aiworks/.scratch/task_m6_398/external`에 있다. 기준선과 최종 전체 회귀의 테스트 ID·결과가 일치했다. 추가로 `aiworks/.scratch/398`의 `*-r21`~`*-r23`, `hr-single2`, `check2-*`, `boundary-r2`, `hmr2`, `jar5-*`, `gradle5-*`, `compare-jar5`를 대조했다. 서버 시험 6건 통과, 대상 브라우저 콘솔 오류 0건이었다. 위에 명시한 Windows와 서버 확장 범위를 제외하고 새 회귀나 누락이 없었다.

## 최종 승인과 통합

2026-12-21 작업지시자가 대화에서 최종 승인과 로컬 통합, 이슈 종료, 작업 브랜치와 Worktree 정리를 지시했다. `local/devel`에 승인한 보고서 커밋 `898132c541633515d8d050206a947e5e65ea752e`까지 fast-forward로 통합했다. 통합 직후 트리 `e406b9cb015be62b2b4e62613760bd46c11bb949`는 승인본과 일치했다. `report_pilot.py check`로 최종 승인과 독립 검증 2회차의 연결을 확인했다.

- 원본 저장소에서 단위 검사 187건, 타입 검사와 SPA 빌드, Chrome의 HR 편집·선택기·AM 단독 및 혼합·게시 화면 검사가 통과했다. 21명 목록의 편집 보호와 새로고침 후 이력 이동을 다시 확인했다.
- 관리자 JAR을 다시 빌드했다. 승인본과 SPA 자산 28개 및 템플릿 2개가 일치했다. 격리된 H2에서 AM 목록 6회와 상세 2회를 확인했다. HR 메모와 부서 4건의 복원, 소속 선택기, 권한·세션 변경 시 본문 제거를 확인했다. 두 서버 검사에서 콘솔 오류는 0건이었다.
- 통합 검사 원본은 `build/398/integration/`에 보관했다. Graphify 갱신은 성공했으며 일부 Gradle 파일 등 154개에 부분 추출 가능성 경고가 남았다.

## 이슈 종료와 정리

GitHub에서 [#398](https://github.com/NowOne/now-msa/issues/398)이 2026-12-21 한국 시각 18시 09분 07초에 완료로 종료된 것을 확인했다. 승인 기록과 검증 자료를 원본 저장소에 보존하고 전용 Worktree와 `local/task398` 브랜치를 삭제했다. 원격 저장소에 커밋을 푸시하지 않았다.
