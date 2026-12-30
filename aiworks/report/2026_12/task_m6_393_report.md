# [#393](https://github.com/NowOne/now-msa/issues/393) 업무 화면과 Studio의 HTML 분리

AM 조건과 역할, 관리 URI와 CMS 미리보기 폼에서 값을 입력하고 같은 상세 화면의 언어를 전환하면 입력과 초점이 유지된다. 고정 구조를 로컬 HTML로 분리하고 기존 조회·저장 경로를 유지했다. 화면 이동 뒤 미저장 값을 복원하는 기능은 추가하지 않았다. 운영 환경과 실제 외부 장면 서버는 검사하지 않았다.

## 변경과 복원

[계획](../../plans/2026_12/task_m6_393.md) 범위에서 HR 관리, AM, 관리 상세, 파일·첨부와 CMS 편집기, Studio와 SPA 보조 화면을 변경했다. [공통 레코드 보기](../../../now-ui/now-js/src/domains/record-view.ts)는 필드와 표의 반복 구조를 복제하고 값은 textContent로 채운다. 번역 갱신 때만 같은 위치와 이름의 입력을 복원한다. 폼 순서가 언어별로 달라질 때는 이 대응 방식을 재검토해야 한다. 새 필터와 자동 선택을 도입하지 않았다. 서버·라우팅·DBML·GraphQL 계약 변경은 없다. 복원하려면 해당 화면 모듈과 동명 HTML을 함께 되돌리고 마지막 사용처를 제거한 뒤 공통 보기와 검사 기준을 복원한다.

## AC-01 · 구조 검사

[구조 검사](../../../now-ui/now-js/test/helpers/structure.mjs)의 허용 목록을 먼저 줄여 고정 HTML 대입 8건과 직접 생성 133건에서 실패를 확인했다. 기준 cd47cfa5b의 대입 13건은 #391에서 5건, 이번에 HR 2건·AM 4건·관리 2건을 제거해 0건이다. UI25D의 scene-adapter.ts에서 CmA2ui가 생성한 동적 말풍선 HTML을 넣는 기존 예외는 별도다.

| 직접 생성 156곳의 분류 | 수 | 소유 모듈과 검사 근거 |
| --- | ---: | --- |
| #391 분리 | 23 | 부서·소속·사용자 선택, 진입점과 SPA 게시 화면. 부서 표본과 실행 JAR |
| 이번 분리 | 106 | HR 1, AM 18, 관리 22, 첨부 10, 파일 15, CMS 편집 11, Studio 패널 15·시각 편집 8, SPA 메모 3·관리자 1·도구 2. 폼·Studio·관리자와 JAR |
| 동적 A2UI | 15 | src/a2ui의 renderer.ts 8, surface.ts 3, widgets.ts 4. 문서와 데이터가 구조·반복을 결정한다. 단위 검사와 게시본 |
| 외부 편집기 연결 | 7 | src/a2ui/ai.ts의 기존 외부 컨트롤. 독립 소비자는 Vite 없이 설치한다. Studio는 ai.html을 주입한다. JS·TS 소비자와 중복 설치·해제 검사 |
| 외부 자산과 공급사 연결 | 5 | src/spa/tools.ts 2는 장면 자산 지연 로딩, src/ui/grid/adapters/datatables.ts 1과 src/ui/tree/adapters/wunderbaum.ts 2는 공급사 CSS 범위와 컨테이너 관리. 관리자·표·트리 검사 |

고정 폼을 직접 생성하는 대체 코드는 추가하지 않았다. 남은 27곳은 [경로별 허용 목록](../../../now-ui/now-js/test/fixtures/structure.json)으로 관리한다. 외부 AI 진입점에서 HTML을 직접 가져오면 독립 소비자가 ai.html?raw를 해석하지 못했다. Studio가 템플릿을 전달하도록 분리해 공개 설치 호출을 유지했다.

## AC-02 · 입력과 업무 동작

[폼 검사](../../../now-ui/now-js/examples/verify-page-forms.mjs)에서 기존 화면의 언어 변경 시 조건과 초점이 사라지는 실패를 재현했다. 기준 소스에서 전환 없이 제출한 값과 후보에서 한영 전환 뒤 제출한 값을 밝은 테마와 어두운 테마에서 비교했다. 6종 × 2개 테마의 직렬화 결과가 일치했다. 재진입 후 제출당 쓰기 1회였다.

| 입력 | 전후 공통 결과 |
| --- | --- |
| AM 조건 | condType JOB, condOid joboid05 |
| AM 역할 대상과 권한 | subjectType GROUP, subjectOid group1과 시작·종료 시각 유지, permOid permission1 |
| 관리 연결 | 0번 /app은 REDIRECT, 1번 account는 빈 uriType |
| CMS 미리보기 | preview, 빈 feedback, en, /test |

격리 JAR에서 HR 부서와 소속, 유형 구분, 이동, 보호 필드, AM 조건 추가·제거·복원, 권한 회수 시 두 탭 정리와 읽기·쓰기 거부, 재부여 후 복구를 확인했다. 회사·공유 관리의 목록과 변경, CMS 검토자 접근·이전판 복원·게시·미리보기 회수도 비교했다. 파일 검사는 첨부 재시도와 취소·이탈 복구, 소유권 회수 후 403, CMS 충돌 및 HTML·MARKDOWN·JSON·TEXT 왕복 등 19개 단계다.

전후 am-before와 am-after는 GraphQL 247건씩, cms-reference와 cms-after는 224건씩 연산별 횟수가 같았다. 두 묶음에서 새 브라우저 오류는 없었다. 이전 CT 개별 경로의 GET 500·POST 403은 양쪽에 있던 진단 결과이며 이번 범위에서 수정하지 않았다.

첫 cms-before는 223건이었다. jar-server.log에서 shareIpFilter 원복 요청 직후의 상세 조회만 빠졌다. 기존 scripts/test/nowjs-vite.cjs가 연속 저장에서 같은 완료 문구를 기다리므로 앞선 문구가 남으면 후속 확인이 끝나기 전에 이동할 수 있다. 같은 기준 JAR을 다시 실행해 상세 조회 6회와 후보의 6회를 대조했다. 첫 실행의 원복 완료는 그 문구만으로 확정할 수 없다.

## AC-03 · 화면 및 번들

390px에서 입력·초점·가로 넘침, 한영 전환과 키보드 조작을 확인했다. 표본은 6→1→0건과 초점·초기화·오류를 확인했다. Studio 9건과 게시본 5건, 관리자와 작업 공간, 세션 검사도 통과했다. Studio 트리의 16rem은 style.css의 미리보기 범위로 옮기고 계산된 높이와 공급사 트리·표의 @scope를 검사했다. 신규 실측 인라인 스타일은 없다. 관리자 장면은 모의 자산으로 연결과 해제를 확인했다. 독립 소비자와 최소·관리자 번들은 통과했다. 세션 검사에서 읽기 20회, 쓰기 0회였다.

## 재현과 한계

- 기준 9a950463d754de020ac880077a8c2f9d92257e8a. Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 전후 `python -B scripts/worktree.py ui` 30개 파일 177건 통과. now-ui/now-js에서 `node examples/verify-page-forms.mjs`, `node examples/verify-studio.mjs` 실행. 작업 공간과 세션 예제는 실행 입력에서만 playwright를 설치된 playwright-core로 대체했다.
- app·spa·vite를 켠 병행 JAR과 H2를 사용했다. NOWJS_TEST_VARIANT=app, NOWJS_TEST_BOTH=true, NOWJS_TEST_JAR와 NOWJS_TEST_EVIDENCE에 각 절대 경로를 지정하고 `python -B scripts/worktree.py gradle --offline :now-mvc-server:now-admin-mvc-server:test --tests '*NowJsViteJarTest.packagedViteSampleUsesExistingDepartmentQueries' --rerun` 실행. NOWJS_M8_GROUPS·COMPANY·SHARE에 AM 또는 CMS를 각각 켰다. 파일 묶음은 NOWJS_M8_CMS와 NOWJS_M9_FLM·FILE_MANAGER·CANCEL_RECOVERY·CMS_EDITOR를 켰다.
- 첫 기준 실행에서 AM과 CMS를 동시에 켜면 제한 계정에 검토 권한이 추가됐다. 별도 계정 조건으로 나눴다. 파일 검사에서 CMS 시드가 빠져 본문을 찾지 못한 경우 CMS 플래그를 복원했다. 비교 원본은 작업 트리의 build/393 아래에만 있다. 생성 자산의 해시와 이름은 동일성 비교에서 제외했다.
- 기준 JAR SHA-256 08FCBBF855A000E40E21E632ADF6A881036163EF3789EC73B9A21F86C4E1CA93, 후보 CE6723FFB90A56F7FA5AA069EB9B6AF50A8031CE038DBB86E4341A8235BFA650.
- 자바 도메인 품질 검사 범위는 NOT_APPLICABLE이다. 통합 시 Graphify를 한 번 갱신한다. #387 보류, #393 최종 승인과 통합 대기.

## 검증 1회차 · FINAL

- 검증 HEAD 4b41e4044ad656c5c1795710a8d0e76ce05b7692 · 트리 312efcbf549edb6c10cc4e32214f3b778d857720
- 판정 PASS
- 구현에 참여하지 않은 /root/verify391이 2026-12-20 21시 53분 07초부터 21시 54분 05초까지 KST 기준으로 확인했다. 후보와 커밋 트리가 일치했고 시작과 종료 시 인덱스가 같았다. 미커밋 변경, 미추적 파일, diff --check 오류가 없었다.
- 직접 실행한 node test/helpers/structure.mjs, node examples/verify-page-forms.mjs 및 python -B build/393/compare.py에서 구조, 테마별 전송값·입력·초점과 단건 처리, 전후 JAR 비교가 통과했다. 비교기는 GraphQL 요청 순서와 자산 바이트의 동일성까지 보장하지 않는다.
- 원본 로그로 UI·독립 소비자·최소 및 관리자 번들, Studio와 게시본, 문서 검사 결과를 대조했다. 승인 차단 결함은 발견하지 못했다.
