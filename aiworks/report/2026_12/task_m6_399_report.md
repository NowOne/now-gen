# [#399](https://github.com/NowOne/now-msa/issues/399) WebUI 설정을 사용하는 사용자와 부서 관리

사용자 관리에서 사용자를 등록·수정하고, 선택한 사용자별로 메타를 등록·수정·삭제할 수 있다. 부서 관리에서는 이름과 메모를 고치고 새 상위를 목록에서 선택하거나 선택한 노드를 새 상위 위로 끌어 옮길 수 있다. 사용자 삭제는 서버 정책에 따라 제공하지 않는다. 부서 생성·삭제, 형제 순서의 서버 저장, 다른 표·트리 공급자와 팝업·일괄 기능의 전면 이전은 이번 범위에서 제외했다.

[계획 및 이전 기능 대조](../../plans/2026_12/task_m6_399.md) · [now-js 구조](../../../docs/architecture/now-js.md) · [기존 WebUI](../../../docs/architecture/webui.md)

## AC-01 기존 설정과 공통 책임

[빌드 변환](../../../now-ui/now-js/legacy.config.mjs)은 저장소의 등록문과 팩토리를 읽어 [준비된 입력](../../../now-ui/now-js/src/generated/webui.json)을 만든다. 저장소에서는 `pnpm codegen:membership`으로 갱신하고 `pnpm codegen:check`로 원본 및 관리자 SDL과 대조한다. 독립 패키지는 준비된 입력을 사용한다. 브라우저에서 기존 WebUI 번들을 실행하지 않는다. 공통 API는 동작 허용 목록을 검사하며 A2UI 등록 범위와 서버 권한은 유지한다.

| 원본 | 실제 소비와 검증 |
|---|---|
| `innerJS.info` | DataTableInfo, WubtreeInfo와 세 Grid의 설정을 결합한다. 검색 옵션을 끄면 사용자 검색 폼이 숨겨진다. |
| `itemsInfo` | 열·검색 연산자·코드 선택·읽기 전용·숨김·길이·트리 키를 [폼과 열](../../../now-ui/now-js/src/ui/form/entity.ts)에 적용한다. 이메일 열의 메시지 키를 바꾸면 메모 제목으로 바뀐다. |
| `Validate` | [Zod 변환](../../../now-ui/now-js/src/validation/entity.ts)이 등록·수정 필드별 필수값, 이메일, 숫자, 길이, IP와 메시지 키를 검사한다. 이름 최소 길이를 5로 바꾸면 두 글자 이름으로 등록할 수 없다. |
| `gqlFactory`와 `setQuery` | [필드 투영](../../../now-ui/now-js/hr.config.mjs)과 Codegen이 목록·상세·변경 및 상위 이동 문서를 만든다. 기존 SPA 응답 키와 활성 소속을 유지한다. 시험 원본의 handPhone 지시자가 실제 요청에 나타났다. |

네 변경은 [임시 원본 검사](../../../now-ui/now-js/examples/verify-webui.mjs)에서 재현한다. 기존 WebUI와 서버의 업무 코드·DB·SDL·메뉴·권한에는 변경이 없다.

| 이전 계층 | now-js 구현 |
|---|---|
| CmBaseUI → CmRemoteUI → CmRead → CmCrud | PageContext와 recordEditor의 선택·저장 잠금·요청 취소를 유지했다. [공통 CRUD](../../../now-ui/now-js/src/core/crud.ts)가 조회와 변경 허용 범위·재조회를, [폼](../../../now-ui/now-js/src/ui/form/crud-form.ts)이 등록·저장·삭제 확인을 처리한다. |
| CmGrid → CmDataTable | [Grid](../../../now-ui/now-js/src/ui/grid/entity-grid.ts)와 listQuery가 검색·초기화·새로고침·정렬·쪽 크기·건수와 미저장 선택 보호를 처리한다. |
| CmTree → CmWubTree | [계층 모델](../../../now-ui/now-js/src/data/tree.ts)은 키·경로·형제·깊이·순환을, [Tree](../../../now-ui/now-js/src/ui/tree/entity-tree.ts)는 검색·전체 펼침과 접기·새로고침·상위 이동을 처리한다. 저장 직전에 최신 계층과 유형을 다시 확인한다. |

## AC-02~06 동작과 재현

| 조건 | 검사 결과 |
|---|---|
| AC-02 | H2에서 첫 요청은 조건 없이 0쪽·크기 20, 결과 8건이었다. `member4` 정확 일치 1건에서 `e2eMember4`와 활성 소속을 조회하고 메모를 복원했다. 모의 표본 21건의 두 쪽과 0건 초기화를 확인했다. 사용자 등록 후 이름 수정 시 서버가 가린 이메일은 다시 보내지 않았다. `e2eMember4`와 `e2eMember3`의 메타를 각각 등록·조회·수정·삭제했다. 다른 부모의 응답과 사용자 삭제 요청은 차단했다. |
| AC-03 | [Chrome 입력 검사](../../../now-ui/now-js/examples/verify-entities.mjs)에서 ID·이름·이메일 누락과 형식 오류, 메타 필수값과 1,001자 입력, [부서 검증](../../../now-ui/now-js/examples/verify-locales.mjs)에서 공백 이름의 변경 요청은 0건이었다. 정상 등록은 한 번만 실행됐다. 사용자 ID와 숨김 부모 키를 변조해도 원래 키로 요청했다. 서버 실패와 언어 전환 뒤 입력이 남았다. |
| AC-04 | 첫 기준 `c8fb36aab`에서는 전체 접기 후 하위 노드가 열린 상태로 남아 두 파일만으로 검사를 통과하지 못했다. 공통 어댑터에서 하위 로딩을 기다리고 모든 깊이를 접도록 수정했다. 독립 검증에서 발견한 네 결함을 교정한 후 부서 쌍을 제외한 A부터 다시 검증했다. A에서 부서 메뉴가 없고 직접 요청은 404였다. 아래 최종 A와 B는 각각 별도 임시 폴더에 now-js만 복사해 새 설치·타입·테스트·빌드에 성공했다. 두 커밋 직후 미추적 파일 0건이었다. |
| AC-05 | H2에서 `groupType EQUAL DEPT`로 부서 4건, 가상그룹 0건, 초기 상세 조회 0건을 확인했다. `deptoid0003` 이름·메모와 상위 `deptoid0002 → deptoid0004 → deptoid0002`를 변경하고 재조회·복원했다. Chrome에서 D003을 D004 아래로 이동한 후 반대로 끌었을 때 순환 요청 0건, D002 위로 끌었을 때 상위 복원 1건이었다. |
| AC-06 | 공통 본문 1개, 사용자·부서·사용자와 뒤로·앞으로, 한국어·영어, U002 지연 뒤 U003 유지, 권한 회수와 세션 종료, 선택기·게시·AM 단독 및 혼합·위젯을 대조했다. 중복 변경·늦은 응답 덮어쓰기·대상 화면 콘솔 오류 0건이었다. |

```sh
git diff --name-status 0987ef66d4d2acbce7be588639540c49b5c9b651 24a77ad631fd8156ee29f814246b938bb78fef5b
```

```text
A	now-ui/now-js/src/pages/hr/hr-dept.html
A	now-ui/now-js/src/pages/hr/hr-dept.ts
```

**코드량**은 분기점 `c796d96ec`과 B 사이에 바뀐 파일의 전체 줄 수로 집계했다. 사용자 HTML·TS는 153 → 188줄, 부서는 150 → 174줄이다. 공통 UI·검증·데이터·API는 780 → 1,953줄, HR 공유 모듈은 459 → 771줄, 변환 설정은 173 → 482줄, 생성 JSON·GraphQL 타입은 305 → 1,488줄이다. 테스트·번역·스타일은 이 집계에서 제외했다.

**호환성**은 서버의 구분 코드와 마스킹을 따른다. 기존 화면의 STAFF 등은 신규 등록 시 현재 서버의 EMPLOYEE·CONTRACTOR·EXTERNAL·SYSTEM으로 제공한다. 수정할 때 구분은 읽기 전용이다. 연락처는 서버에서 확인할 수 있는 마스킹 결과까지만 비교한다. 삭제한 메타는 논리 삭제 상태 DISABLED로 내려오므로 재조회 시 제외한다. 격리 H2는 시험 종료 후 폐기한다. 운영 데이터는 사용하지 않았다.

**재현**은 macOS의 Node.js 25.6.1, pnpm 11.25.0과 Chrome 159에서 진행했다. Windows는 실행하지 않았다. 앱 빌드에서 큰 청크와 정적·동적 중복 import 경고가 남는다. 복구 시 이전 앱과 매니페스트를 함께 배포한다.

- 저장소 루트에서 `python -B scripts/worktree.py ui`, `node scripts/test/nowjs-spa-dev.cjs`와 `node scripts/test/nowjs-spa-build.cjs`를 실행했다. 독립 폴더에서 `pnpm install --offline --frozen-lockfile --ignore-scripts` 후 `pnpm typecheck`, `pnpm test`, `pnpm build`, `pnpm build:spa`를 실행했다. UI 기준 187건, 변경 후 196건이 통과했다.
- [브라우저 준비 절차](../../../docs/manual/webui/now-js-playground.md)에 따라 Playwright가 있는 경로를 NODE_PATH와 EVIDENCE에 지정한다. now-js에서 `node examples/verify-webui.mjs`, `node examples/verify-entities.mjs`, `node examples/verify-editing.mjs`, `node examples/verify-locales.mjs`를 실행한다.
- [관리자 JAR 검사](../../../scripts/test/nowjs-pages.cjs)와 [사용자·메타·부서 검사](../../../now-ui/now-js/examples/check-entities-jar.mjs)는 `-PnowJsSpa=true`로 빌드한 :now-mvc-server:now-admin-mvc-server:bootJar의 임시 복사본을 사용한다. NOWJS_TEST_JAR과 NOWJS_TEST_EVIDENCE에 복사본과 증거 디렉터리, NOWJS_TEST_SPA에 spa, NOWJS_TEST_CONTEXT_PATH에 /nowjs-check를 설정한다. NOWJS_PAGE_TEST를 A는 user, B는 both, 추가 검사는 entities로 설정하고 `python -B scripts/worktree.py gradle --offline --no-daemon :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*NowJsViteJarTest.packagedSpaUsesRegisteredGet'`을 실행한다.

원본은 작업 트리의 `aiworks/.scratch/399`에 보관했다. 사용자 기준 검사는 uiA10.log·cleanA5.log·jarA10·browserA10, 부서 적용 검사는 uiB4.log·cleanB4.log·browserB4.log·defB4.log·jarB4·realB4에 있다. assets4.log에서 별도 설치와 관리자 JAR의 SPA 자산이 각각 A 25개, B 28개 모두 일치했다. 최초 전체 실행에서 macOS 임시 경로의 /var와 /private/var 차이로 품질 도구 자체 검사 오류 5건이 발생했다. `TMPDIR=/private/tmp`로 통일한 동일 후보의 재실행에서 Python 124건과 아래 검사가 통과했다.

<!-- waterfall:checks 6555576ba17e9b0f887503a19f0f00185ea6f2edbc5e0f5632ce1331cef41dce -->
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

- 대상 aiworks/report/2026_12/task_m6_399_report.md
- 도메인 now-am, now-hr, now-corp, now-ct, now-login, now-inter, now-share, now-cms, now-cm, now-flm, now-mvc-server
- Mac-OS-X-27.3-aarch64 · JDK 25.0.2-Homebrew-25.0.2 · Gradle 9.1.0
- 기준 `c796d96ecc8079e502cb67851e8323d0c23ce1be`
- 후보 `24a77ad631fd8156ee29f814246b938bb78fef5b`
- 트리 `5eccf1735c05871611ddd6b7c271c05f0f6b1065`
- baseline 원본 `2026-12-21_18-38-59_baseline/evidence.json`
- stage 원본 `2026-12-21_19-34-06_stage/evidence.json`
- final 원본 `2026-12-21_19-35-48_final/evidence.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- 검증 HEAD f5f16df1b80eb1bfda0c0c99fa32156a736cc8b0 · 트리 46e646ac30431fcbd07fc68cf7a179b2412c1fe2
- 판정 FAIL

구현에 참여하지 않은 `/root/verify399`가 2026-12-21 19시 16분 31초부터 19시 19분까지 KST 기준으로 [#399](https://github.com/NowOne/now-msa/issues/399)와 계획 blob `91c304bfb7f6541acfd883cbcc2d798211c8fc7b` 및 분기점 `c796d96ecc8079e502cb67851e8323d0c23ce1be`의 규칙을 대조했다. Full HIGH INTERACTIVE, local/task399. 시작과 종료 시 커밋·트리·인덱스가 일치했고 미추적 파일은 0건이었다.

| 조건 | 직접 대조와 추가 검사 |
|---|---|
| AC-01·04·06 통과 | 원본 4종 변경, 당시 A `75aefb56b5aba00623215df88413fc2ec10ecbc8` 이후 두 파일 추가, 단독 빌드와 화면 이동·미저장 보호를 확인했다. |
| AC-02 실패 · DEF-01 | U004 이름 저장 뒤 상세는 member4였지만 선택 행은 0건이었다. |
| AC-03 실패 · DEF-02 | 한영 전환 뒤 STAFF와 ENABLED가 그대로 표시됐다. |
| AC-05 실패 · DEF-03 | 부서명 변경 요청에 기존 메모의 양 끝 공백을 제거한 값이 함께 전송됐다. |

검증자는 19-16-08_final 원본과 기준선의 1,131개 ID·결과, uiA8.log·uiB.log·browserB2.log·jarA8·jarB2·realB2를 대조했다. verify-locales, verify-entities, verify-webui는 직접 실행해 종료 0을 확인했다. 별도 모의 Chrome 검사에서 위 세 결함을 확인했고 메모 응답을 고정한 경우 저장 후 대기 시간이 초과됐다. 서버·SDL과 기존 배포 번들 변경 및 기존 단언 약화는 없었다.

[추가한 회귀 검사](../../../now-ui/now-js/examples/verify-editing.mjs)에서 세 문제를 재현했다. 사용자 저장 후에는 다시 조회한 목록에서 키로 선택하고 목록에서 빠졌으면 상세를 비운다. 코드 원본과 표시명을 구분하고 검증한 값 중 수정하지 않은 필드는 원래 문자열을 유지한다. 공통 변경으로 두 파일 기준을 다시 확정했다.

## 검증 2회차 · FINAL

- 검증 HEAD 356b92b74c5f5d7d49a23053339d126693ff22d3 · 트리 4786e593d174daa1552d43e459559bc72ce90f8d
- 판정 FAIL

동일한 검증자가 2026-12-21 19시 27분 39초부터 19시 28분 31초까지 KST 기준으로 같은 환경과 승인 범위를 대조했다. 전후 커밋·트리·인덱스가 일치했고 미추적 파일은 0건이었다. 당시 A `62da406c62c0179d26a02ce0f401efb66f31a3b4`와의 차이는 부서 두 파일이었다. 19-25-36_stage와 19-27-21_final의 원본, uiA9.log·uiB3.log·browserB3.log·jarA9·jarB3·realB3와 독립 설치 결과를 대조했다. 1회차와 동일한 전체 검사 결과를 확인하고 verify-editing, verify-locales, verify-entities, verify-webui를 재실행해 종료 0을 확인했다.

AC-01·03·04·05 통과. U004 선택 복원, 직원·활성 코드명의 영어 전환과 미변경 메모 원문 유지로 DEF-01~03을 해결했다. 추가 Chrome 검사에서 이름으로 검색한 뒤 U004의 메타 초안을 작성하고 사용자 이름을 바꾸면 목록에서 빠지면서 초안도 사라졌다. 확인창 0건으로 AC-02·06에 해당하는 DEF-04가 남았다.

사용자 저장 전에 연결된 메타의 미저장·저장 중 상태를 확인하고 사용자 변경 처리 중에는 메타 입력을 잠그도록 보완했다. def4-red에서 재현한 후 def4-green에서 취소 시 사용자·메타 입력 보존과 변경 0건, 승인 시 사용자 변경 1건과 빈 화면, 메타 저장 중 사용자 변경 0건을 확인했다. 부서를 제외한 사용자 단독 기준과 부서 추가 검사를 다시 수행했다.

## 검증 3회차 · FINAL

- 검증 HEAD 24a77ad631fd8156ee29f814246b938bb78fef5b · 트리 5eccf1735c05871611ddd6b7c271c05f0f6b1065
- 판정 PASS

구현에 참여하지 않은 `/root/verify399`가 2026-12-21 19시 36분 05초부터 19시 36분 27초까지 KST 기준으로 같은 초기 승인 범위·계획·규칙에 따라 local/task399의 전체 변경을 검증했다. 직전 B와의 차이는 hr-user.ts와 verify-editing.mjs였고, 시작·종료 시 HEAD와 트리, 인덱스, 작업 파일이 일치했다. 미추적 파일과 diff 검사 오류는 0건이었다.

| 조건 | 검증자가 확인한 결과 | 판정 |
|---|---|---|
| AC-01 | 원본 4종 변경이 화면과 검증·요청에 반영됨 | PASS |
| AC-02 | H2 8명, member4 1명, 두 사용자 메타 격리·CRUD와 U004 저장 후 선택 1건 | PASS |
| AC-03 | 숨긴 부모 키·경계 입력·서버 오류 보존, 직원과 활성의 영어 표시 갱신 | PASS |
| AC-04 | A에서 부서 미탐색·404, B까지 부서 HTML·TS 신규 2건, 양쪽 독립 빌드 | PASS |
| AC-05 | 부서 4건·가상그룹 0건, 변경과 복원, 이름만 변경한 요청에서 메모 제외 | PASS |
| AC-06 | 이탈 취소·저장 중 사용자 변경 0건, 승인 시 1건, 이력과 지연 응답, 자산 일치 | PASS |

검증자는 19-34-06_stage와 19-35-48_final 원본 및 위 UI·H2 결과를 대조했다. Full의 사례 ID와 결과가 변경 전과 일치했고 누락이 없었다. verify-editing, verify-locales, verify-entities, verify-webui를 직접 재실행해 각각 종료 0을 확인했다. DEF-01~04는 모두 해결됐으며 필수 검사에서 새 실패나 단언 완화가 없었다. 실제 서버는 격리 H2 관리자 JAR 결과를 대조했다. Windows에서 직접 실행하지 않았다.
