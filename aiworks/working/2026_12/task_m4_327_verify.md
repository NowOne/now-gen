# #327 M4 독립 검증

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- 검증자 `/root/independent_327_final`, 구현 및 단계 커밋에 참여하지 않았다. AGENTS.md, verify 스킬, BATCH/verification 규칙, 현재 now-js 설계·이슈별 기준·마이그레이션·#320/#327 공식 원문과 코멘트 보관본을 직접 대조했다. [#327](https://github.com/NowOne/now-msa/issues/327) · [#320](https://github.com/NowOne/now-msa/issues/320). 작업지시자 2026-12-18 명시 재개 승인과 Full HIGH BATCH 범위, 공식 보류 해제 근거를 확인했다.
- 작업 트리 `/Users/nowone/.codex/worktrees/task327/now-msa`, 브랜치 `local/task327`, 기준 `3ff6a3640428112121d9b14e25cf7c5194951f58`. 검증 HEAD `f47ec1cbe94a203cfff2c0af9568a2ec91c326c5`, 트리 `0f8626ad042730b7da1a95fbfabad51787663de0`. 네 단계 커밋 4개와 변경 파일 33개, 시작 시 상태·인덱스 깨끗하고 `git diff --check` 통과. 허용 경로 내 제품·단위 테스트·격리 검증기·계획/단계 기록만 변경됐다. 기존 Java 테스트 및 기존 A2UI 카탈로그의 코드/단언 변경, 서버 소스·DB·Schema·base·dist/js 원본 변경은 없다.
- 검증 시작 2026-12-18 18:43 KST, macOS, Node 24/pnpm 10.34.10, Gradle 9.1.0, Chrome/Playwright 격리 로컬 실행, `TMPDIR=/private/tmp/now-js-327`, 운영 환경 사용 없음. 주관자의 canonical FINAL 종료 신호 뒤 Gradle 검증을 순차 실행했다.

### 2. 수락 조건과 설계 검토

- M4-01 `membership.graphql` / `codegen.config.js` / `membership.ts`는 관리자 graphqlall/graphqlcstm 실제 SDL query 검증·선택 타입 생성과 check로 재현성 보장. DEPT/ENABLED·parent 고정, 소속 ID와 부서·사용자·직무 ID 분리 확인. 0 기반 page와 안정 oid tie breaker, 응답 페이지 크기·총건수·중복 ID·그룹 경계 검증 확인. 기존 검증된 `postGraphql` transport의 same-origin/CSRF/오류/Abort 재사용.
- M4-02 업무별 필드 매핑과 공통 `createTree`의 Wunderbaum 0.14.1 연결, 동일 노드 중복 억제·지연 조회 취소·clear/dispose 및 부서 보조 선택을 검토했다. 제목 텍스트의 DOM 처리와 Grid `render.text()`로 HTML 해석을 피한다. jsTree 신규 의존성 및 등록이 없고 기존 호환 A2UI 카탈로그는 보존한다.
- M4-03 DataTables 3.1.4와 Select 4.1.1의 고정 버전 및 단일 의존성, `draw`·`start/length`→0기반 페이지, 정렬 허용 필드·외부 필터 총건수, 이전 draw 취소와 selection event/clear/dispose 검토. 실제 Chrome fixture 재실행으로 첫 4·마지막 2행, 첫 페이지 복귀 및 역순 응답 폐기, Select 이벤트 1회 선택/해제 확인.
- M4-04 `department-users.ts`는 왼쪽 Tree/보조 부서, 오른쪽 직무 코드·읽기 전용 Grid를 결합한다. `app.ts` 인증 소유자·엔드포인트·CSRF 및 화면 연결 상태를 응답 적용 전 재확인하고 `Scope`/observer/lifecycle에서 데이터와 구독을 정리한다. 캐시 저장을 추가하지 않았다. `nowjs-vite.gradle`은 선택 앱 Manifest 기반 GET entry 및 동적 POST bridge, `main.js`는 root별 startPage 생명주기를 제공한다. 기존 표본 동작과 기존 화면 경로를 유지하면서 선택 앱의 쓰기 UI는 포함하지 않는다. 기존 M2/M3 모의 `list` fixture의 단언은 변경하지 않았으며 현재 `listWithPage` 계약의 동등한 동작을 실제 M4 fixture에서 검증한다.

### 3. 검사와 회귀 비교

| 구분 | 명령 및 방법 | 실제 결과 | 근거 |
|---|---|---|---|
| 패키지 | `pnpm typecheck`, `lint`, `format:check`, `test`, `build`, `build:sample`, `test:consumer` | 각각 종료0, Vitest 7파일/49건 통과, 실패·누락0. 실제 SDL 생성 check, 앱·lib·표본 빌드 및 독립 JS/TS 소비 완료 | 독립 실행 18:43–44 |
| Tree/Grid | 별도 Vite 49128, 실제 Chrome·Playwright `probe.cjs ... tree/grid` | 두 검사 종료0, Tree 호출 root/child 중복·취소·재선택 및 지연 폐기, Grid [0,1,0,0,0] 요청·[6,6,1] 결과·Select r0/빈 목록, stale=false·disposed=true | `/private/tmp/task327-independent-browser/{tree,grid}.json` |
| 정적·문서 | `node scripts/export-a2ui-catalog.mjs --check`, `PYTHONPATH=build/docs-tools python -B scripts/check-docs.py` | 각각 종료0, 오류0, 페이지232·링크7613·61화면 | 직접 재실행 |
| 품질 근거 | 주관자 canonical TMPDIR waterfall FINAL evidence를 파일 직접 열어 후보와 대조 | commit/tree 정확히 동일, Python85/85, full1/full2/contracts/boundaries/probes PASS, 도메인 합계 1134 PASS/0 FAIL/0 SKIP. 최초 실행의 macOS 임시 경로 심볼릭 링크 제한에 따른 도구 오류는 BLOCKED로 보존하고 canonical 절대 경로 재실행 PASS | `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/2026-12-18_18-45-53_final/evidence.json` |
| 실제 JAR 앱 | Gradle bootJar `-PnowJsApp=true -PnowJsVite=true` 재조립, M4 fixture `M4_STAGE=app` | 합성 H2 root 및 `/nowjs-check` 두 결과 동일, Gradle1/1 종료0. 초기 소속 요청0, 실제 #322 ID 6개와 4+2 페이지 및 totalCount=6, joboid05 한 ID, 빈0, ASC/DESC, 동일 조작1, owner/cancel/races/reentry/BFCache/뒤로/앞으로/테마/좁은화면/초점/ko-en/오류회복, API ACCESS_DENIED 및 제한 계정 비노출 재현 | `build/327/independent-app-{dry,build}.log`, `independent-m4-{dry,app}.log`, `run-7946907094119659109/{root,app}.json` |
| 실제 JAR 기존 Tree/Select | M4 fixture `M4_STAGE=tree` | 종료0 1/1, 연구소 6개 소속, Wunderbaum CSS 2개, 기존 jsTree/이미지 요청0, Select 4.1.1·실제 `dataTables.select.min.js`만 요청, 래퍼 0. `a67cee9a6` 최초 이미지/LESS/CSS 도입, `7a0c49d0f` 경로 이전 직접 대조. 원본 `style.less`의 상위 import 3개는 이력에 없음, 배포 CSS 32px/40px/throbber 참조 및 30px 비참조 확인 | `build/327/independent-m4-tree.log`, `run-12275043178953431663/root.json` |
| M1 소비자 | combined JAR `NOWJS_TEST_VARIANT=app NOWJS_TEST_BOTH=true` `NowJsViteJarTest` | 종료0 1/1. actual manifest·browser asset hash 대조 성공. combined JAR 앱 Manifest JS/CSS 및 POST bridge 3개, 표본2개, 신규 앱 자산 jsTree 없음 | `build/327/independent-m1.log`, `independent-m1-app/jar.json` |
| M3 격리 스타일 | `M3ViewTest` 실제 app JAR | 종료0 1/1. 390 영역 350/350, 1280 영역 990/990, 기존 셸 계산 스타일 일치, Dialog 범위·초점·재연결. 기존 미사용 fallback 404는 기준과 동일 | `build/327/independent-m3.log`, `build/326/run-8771123433175945613/app.json` |
| 실제 JAR 원복/비교 | sample-only 및 default bootJar 재빌드, `HrBaselineTest` | 종료0 1/1. 기존 초기1·A2UI0·표본 자체0(동시 기존1). 실제 해시 6→1·빈0·재진입6; 기존/A2UI 재클릭·해제 후 6/활성 유지 및 표본 해제0. 신규 M4 명시 해제0 별도로 확인. 제한 사용자 기존 GET500/접근거부 문구·grid/sample0 및 memberRequests0, 기준과 동일. 메뉴 POST200 | `build/327/independent-{vite,default}-build.log`, `independent-baseline.log`, `build/322/run-11513096313969087514/{vite,default}.json` |
| 자산 원복/격리 | `compare_jars.py`의 inspect_jar 및 zip 검증 | 세 선택 방식 JAR의 base535·dist/js4·config·기존 HR pageScript·현재 template 해시 같음. e83453b #278 통합 실제 admin.jar와도 base/dist/js/config/기존 HR pageScript 일치. 선택앱만 bridge/Manifest, sample만 vite 자산, 기본은 둘 없음. 실제 M1 응답 SHA=Manifest 자산 SHA, 신규 번들 jsTree 없음 | `/private/tmp/task327-independent-browser/assets.json` |
| 공식 HR E2E | `python -B project-test e2e hr --offline` | 1/1 PASS, 실패·미실행0, 정확한 후보 커밋 | `build/test-evidence/20261218-185213-12bd7882/summary.json` |
| 공식 A2UI E2E | `python -B project-test e2e a2ui --offline` | 1/1 PASS, 실패·미실행0, 정확한 후보 커밋; `a2ui/trace.json`의 61개 화면 직접 확인. #322 기본 40개 당시 실패와 격리 61개 성공 이력을 보존했고 #323 보완 이후 정식 입력의 61개 통과 재검증. 기존 호환 등록을 변경하지 않았다. | `build/test-evidence/20261218-185230-960d8583/summary.json`, `a2ui/trace.json` |
| Graphify | `graphify query 'mountMembership createMembershipSource createTree createGrid department-users 화면 조회 및 소유자 경계 관계'` 및 마지막 그래프 갱신 로그 확인 | 53,316개 노드 그래프에서 신규 함수·DTO·공통 어댑터 연결과 owner 경계 확인, 최신 갱신 로그 성공 | `graphify-out/graph.json`, `build/327/m4-04-graphify-verified.log` |
| 독립 전체 FINAL | `TMPDIR=/private/tmp/now-js-327 python -B scripts/quality/waterfall.py final --base 3ff6a3640428112121d9b14e25cf7c5194951f58 --domain all --offline` | 종료0, Python 85/85, full1/full2/contracts/boundaries/probes 전부 PASS. 합계 1134 PASS/0 FAIL/0 SKIP, before=after 및 정확한 HEAD/tree, parent의 canonical 재실행 결과와 동일. | `build/327/independent-final-quality.log`, `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/2026-12-18_18-56-29_final/evidence.json` |

### 4. 결함과 재검증

- 신규 차단 결함, 단언 약화, 미실행 또는 새로운 실패·건너뜀 없음. 변경 전 패키지 기준 42/42에서 신규 membership 검증을 포함해 49/49로 증가했다. 현재 실제 선택 앱의 읽기 동작과 과거 M0 조회 기준/복원 결과 일치. 기존 제한 계정 GET 오류 응답 500은 M0 기록과 동일하고 접근 거부 문구·업무 데이터/DOM/조회 요청 0, 직접 GraphQL ACCESS_DENIED 확인. 기존 스타일 fallback 404도 M3 기준 유지.
- 주관자의 첫 FINAL 품질 도구 임시경로 심볼릭 링크 오류(2건)는 후보 코드 실패가 아니며 기존 BLOCKED 근거가 남아 있다. canonical 경로 재실행에서 주관자와 독립검증자 모두 Python 85/85 및 전체 1134/1134를 확인했다.

### 5. 추가 테스트와 미검증 항목

- 소유자 불일치·Abort 및 응답 무효화, 권한 실패, 메뉴 재진입/BFCache, IME/오류 복구, 정렬/마지막 일부 행, 좁은 화면/초점/ko-en 등 최신 실제 JAR fixture를 직접 재현했다. 기존 역사적 M2/M3 `list` mock fixture는 원형 보존하며 M4 신규 페이지의 `listWithPage` 실제 동등 조건을 검증했다. A2UI 재시작 테스트까지 공식 E2E가 통과했다. 작업 착수 시 고정 기준 이후 추가된 #279 최신 local/devel 호환성은 주관자의 별도 detached 검증 근거로 구분하며, 이 독립 FINAL은 고정 후보에만 효력이 있다. 운영 반영 및 최종 승인 후 통합 자체는 이 단계에 포함되지 않는다.
- 시작/종료 HEAD와 tree 일치, `git diff --cached --quiet <후보 트리>` 및 `git diff --quiet`·`git diff --check <기준> HEAD` 모두 종료0. `git status --short --untracked-files=all` 출력 없음, 33개 파일과 4단계 커밋 유지. 구현자 또는 검증자가 소스·테스트·Git 이력을 변경하지 않았다.

### 6. 회차 판정

- 검증 HEAD f47ec1cbe94a203cfff2c0af9568a2ec91c326c5 · 트리 0f8626ad042730b7da1a95fbfabad51787663de0
- 판정 PASS

전체 수락 조건의 독립 재실행을 통과했고 차단 결함과 새 회귀가 없다. 이 보고서 및 결과 기록을 주관자에게 반환한다. 작업지시자의 최종 승인과 승인 후 통합 검증 절차를 거쳐 공식 종료 여부를 결정한다. 검증 종료 2026-12-18 18:56 KST.
