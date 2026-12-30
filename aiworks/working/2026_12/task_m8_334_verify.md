# #334 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#334](https://github.com/NowOne/now-msa/issues/334). BATCH 진입 전 보관한 `build/334/issue.md`와 [수행계획](../../plans/2026_12/task_m8_334.md)·[구현계획](../../plans/2026_12/task_m8_334_impl.md) v1, 운영 규칙 V1.1.0 및 검증 당시 저장소 기준. Full HIGH BATCH, 1~3단계 누적 FINAL.
- 최초 지시 “#320을 참고해서 #334 BATCH 모드로 진행해줘.” 및 추가 승인 “서버 조회 경로와 테스트까지 승인하고 BATCH 계속”. R1~R5·인증 소유자 및 CSRF GET·해당 테스트. DB·Schema·배포 변경 제외.
- 검증자 `/root/verify334`는 구현에 참여하지 않았다. 2026-12-19 10:45~10:50 KST. Windows 11, JDK 25.0.1, Gradle 9.1.0, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 로컬 격리 및 오프라인 실행.
- `local/task334`, `D:\nowworks\wt\task334\now-msa`. 기준 2493aa3dad5da038b04a6ae286d849fb28c6fb7b. 검증 해시는 §6에 기록했다. 시작·종료 시 `git rev-parse HEAD 'HEAD^{tree}'`, `git status --short --untracked-files=all`, 기준~후보 `git diff --name-only`로 동일 21파일과 깨끗한 작업 트리 확인. `git diff --cached --quiet <트리>`, `git diff --quiet`, `git diff --check <기준> <트리>` 모두 종료 0. 이 기록은 검사 후 별도로 작성했다.

### 2. 수락 조건과 설계 검토

프런트 경로는 `now-ui/now-js/src` 기준이다. 지정된 업무 코드·테스트·기록 21파일이 계획에 포함된다. 공개 패키지와 DB·Schema 변경은 없다. 기존 세션 테스트는 새 GET 경로 및 generation을 검증하도록 갱신했다. 원본 M6 테스트는 보존됐다. 격리 사본은 실행 경로 조정과 AI 표 전체의 6행 단언을 표 2개·Tree 0개·두 번째 표 6행으로 구체화했다.

| ID | 원본 요구사항·설계 | 코드·테스트 위치 | 확인 방법과 실제 결과 | 판정 |
| --- | --- | --- | --- | --- |
| R1 | 복귀 시 편집·쓰기 보호 | app.ts, main.js, domains/hr/department-users.ts, probe.cjs | 실제 탭 전환 및 모의 지연 저장에서 편집·결과 유지, 미확정 재전송 0회. 403·만료 후 잔류 행 0개. 실 JAR 쓰기 단계까지 진행했으나 전체 회귀 미완료 | 부분 확인 |
| R2 | 이전 확정 폐기·적용 조건 분리 | domains/hr/user-picker.ts, department-users.ts | B 지연 중 A 변경 후 명시 확정, 행 C 상세와 초점 복귀. 저장 직후 입력 J2·조회 J1, 다음 제출 J2 | 해당 재현 통과 |
| R3 | HR HTML 독립·업무 권한 유지 | session/session.ts, app.ts, AdminSessionController 및 테스트 | 같은 서버·컨텍스트의 no-store GET, ADMIN·메뉴 검사, SID 원문 미반환, 재로그인 구분. MockMvc HR 403·am-menu 200. 모의 조회 59ms 및 복귀 164ms 모두 세션 2회·HR HTML 0회, GraphQL 각각 1·3회. 기존 before.log 62·168ms, HTML 2·7회. 복귀 고정 대기 포함 | 실 JAR 권한 회귀 미완료 |
| R4 | 카탈로그 거부·선언과 미리보기 일치 | a2ui/document.ts, document.test.ts, domains/hr/membership-preview.ts | 원문 ⑥·⑦에 INVALID_CATALOG, ⑧ 표 2개·Tree 0개, groupName 및 userName·jobName 열, 선택 후 groupOid=G 1회. 추가 검사 및 M6 실패 | FAIL |
| R5 | Draft 단일 저장·공통 검사 | a2ui/studio-panel.ts, domains/hr/membership.ts, ui/tree/adapters/wunderbaum.ts | 입력당 1회, 본문과 Revision 0 일치. 저장 오류 시 편집 유지. 부서 트리 한영 이름 전환 및 페이지별 조건 보존 | 해당 재현 통과 |

### 3. 검사와 회귀 비교

재실행 명령·환경의 기본값은 `build/334/verification-commands.json`에 있다. 아래 독립 로그는 `build/334/` 기준이다. 테스트 ID는 브라우저 로그의 PASS 행과 아래 명시한 클래스·메서드, 품질 검사별 `runs.*.cases`를 기준으로 대조했다.

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거·판정 |
| --- | --- | --- | --- | --- | --- | --- |
| 필수 | pnpm run codegen:check, typecheck, lint, format:check, test, build, build:sample, test:consumer | 각 0 | 8종, Vitest 16파일 103건 | 0 | 0 | ind-*.log, 기준 97건. 개별 Vitest ID는 기본 요약에 없음 |
| 필수 | NOWJS_TEST_THROUGH=R5 node aiworks/working/2026_12/task_m8_334/probe.cjs | 0 | 26 | 0 | 0 | ind-browser.log. before.log 및 red45.log의 원문 실패 9건과 대조 |
| 필수 | node scripts/export-a2ui-catalog.mjs --check 및 python -B scripts/check-docs.py | 각 0 | 2종 | 0 | 0 | 233페이지·7,629링크, 오류 0 |
| 필수 | Gradle --offline --console=plain --max-workers=4 관리자 모듈 compileJava·compileTestJava·spotlessCheck·test 각각 --rerun, --continue --tests '*AdminSessionControllerTest' -x :now-cm:now-cm-webui:minifyJS | 0 | 3 | 0 | 포맷 실실행 미확인 | ind-java.log 및 JUnit XML의 separatesRepeatedLogin, enforcesPageAccessWithinContext, rejectsIncompleteAuthentication. spotlessJavaCheck UP-TO-DATE |
| 필수 | assets.py의 출력만 ind-assets.json으로 분리해 실행 | 0 | JAR 3개 | 0 | 0 | #330 대비 base 535·dist/js 4·HR 템플릿 일치. 소스맵 4개 경로만 정규화. app/sample 각각 0/0, 0/3, 5/0 |
| 필수 | Gradle --offline -I build/334/test/task_m6_329/fixture.gradle 관리자 test --tests '*NowJsM6JarTest' --rerun -x :now-cm:now-cm-webui:minifyJS | 1 | 0 | 1 | 후속 AI 미도달 | ind-m56.log 및 ind-m56/jar-browser.log, packagedSurfacePreservesHrBindingAndStudioContracts(Path) 실패 |
| 추가 | Vite SSR로 validateA2uiDocument 직접 호출 | 0, 관찰값 판정 | 정상 2·거부 1 | 5 | 0 | ind-extra.log 및 §4. 실행기가 예외를 잡아 결과를 출력함 |
| 비교용 회귀 | 전 도메인 기존 evidence.json 대조 | 각 0 | 1,128건 × 2 | 0 | 0 | 기준과 full1·full2 ID 및 상태 동일. 독립 실행 수에 미산입 |

`aiworks/quiality/2026-12-19/hyper-waterfall/10-01-15_all/`에서 10-03-11 baseline, 10-07-13·10-20-31·10-37-26 stage, 10-44-19 final의 실행 전후 지문 일치 및 환경·종료 코드·상태를 확인했다. 단계별 quick 333, gate 580, boundaries 10, architecture 3. 단계 후보와 커밋 사이에는 각각 할 일과 해당 단계 기록만 추가·변경됐다. final HEAD·트리 일치, contracts 14·boundaries 10·probes 68 통과. Graphify 53,788노드에서 AdminSessionController 조회 후 원본과 직접 대조했다.

### 4. 결함과 재검증

| 결함 ID | 심각도·차단 여부 | 위치와 재현 방법 | 기대값·실제값 | 이전 회차 대비 결과 |
| --- | --- | --- | --- | --- |
| DEF-01 | 높음·차단 | a2ui/document.ts hasSchema·usableCatalog. 공식 a2ui-admin.catalog.json 복제본의 pageSchema.properties.widgets.items.properties.columns를 빈 객체로 바꾸고 independent.page.json 각 위젯의 columns에 42 지정 | INVALID_CATALOG 기대. valid=true로 통과. columns.items만 삭제하고 정상 문서를 전달해도 valid=true | 최초 |
| DEF-02 | 높음·차단 | 공식 카탈로그의 pages['hr-dept-user'].widgets 삭제 후 hr-dept-user.page.json 전달. 별도 복제본의 entities[dataSources.departments.entity].fields.groupName=null 설정 후 independent.page.json 전달 | INVALID_CATALOG 기대. 각각 registeredTemplate에서 length, validatePage에서 display 접근 TypeError. 별도 templateSchema.$defs={}에도 INVALID_VALUE 반환 | 최초 |
| DEF-03 | 필수 검사 실패·차단 | 선택 JAR /case, 임시 H2, M5_STAGE=3, M6_STUDIO=true, M6_AI=true. build/334/test/task_m6_329/probe.cjs 204~205행 | Revision 4 복원·거부 확인 이후 별도 브라우저 페이지에서 /adm/a2ui/{slug}의 M6 Revision One 표시 기대. 30초 초과. 구현자 성공 로그에도 CSRF_TOKEN_MISSING이 있어 원인은 미확정 | 최초 |

### 5. 추가 테스트와 미검증 항목

독립 검사에서 공식 카탈로그와 예제를 메모리로 복제해 정의 누락의 영향을 확인했다. §4 외에 component 정의를 비우고 모든 component를 BOGUS로 바꾼 경우 INVALID_RELATION으로 문서가 거부됐다. 실제 저장소의 예제는 수정하지 않았다.

차단 결함 확정 후 주관자의 지시에 따라 실행 중인 묶음을 마쳤다. M7 1~3, 권한 대조, 기본·표본·선택 JAR 브라우저, hr·a2ui·tenant E2E는 이번 독립 실행에서 시작하지 않았다. 포맷 태스크 실실행과 M6 후속 AI·기존 화면 확인도 남았다. 이전 단계 성공을 이번 결과로 대체하지 않는다. 실서버 SSO는 #320 별도 범위다. 복원 계획은 선택 기능 해제 및 기존 JAR·설정 복귀, 미확정 쓰기 관계·감사 확인 후 수동 판단, 호환 Revision 복원이다. 운영 복원 및 자동 재전송을 수행하지 않았다.

### 6. 회차 판정

- 검증 HEAD ee7f876eb3c9bd8cfb3ae650f1d24f625f5e2c19 · 트리 27c214ae42719265ff85b367f4aa06b7a38e3f98
- 판정 FAIL

R4 불완전 카탈로그 처리 위반 및 M6 필수 검사 실패로 최종 승인 요청·통합과 #331 착수를 보류한다. 구현자는 결함을 수정하고 M6 원인을 확인한 뒤 해당 단계와 누적 검사를 다시 수행한다. 새 후보에서 §4 재현 사례와 미실행 항목을 포함한 전체 필수 검사를 재검증한다.


## 검증 2회차 · FINAL

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#334](https://github.com/NowOne/now-msa/issues/334), 진입 전 보관한 `build/334/issue.md` 기준. [수행계획](../../plans/2026_12/task_m8_334.md)·[구현계획](../../plans/2026_12/task_m8_334_impl.md) v2, 운영 규칙 V1.1.0 및 후보 저장소의 검증 지침. Full HIGH BATCH 누적 FINAL.
- 1회차 최초 승인 및 서버 조회 경로·테스트 추가 승인에 이어 “템플릿 경로 수정과 회귀 시험까지 승인하고 BATCH 계속 진행해줘.”가 추가됐다. 1회차 대비 카탈로그 내부 검사·회귀 시험, A2UI 게시 화면 템플릿의 컨텍스트 상대 URL과 M6 검사 보완 및 기록 변경이다. DB·Schema·배포·통합 제외.
- 검증자 `/root/verify334`는 1·2회차 모두 구현 미참여. 2026-12-19 11:27~11:41 KST. Windows 11, JDK 25.0.1, Gradle 9.1.0, Python 3.11, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. 로컬 임시 H2·브라우저, 오프라인 의존성.
- `D:\nowworks\wt\task334\now-msa`의 `local/task334`, 기준 2493aa3dad5da038b04a6ae286d849fb28c6fb7b부터 §6 후보까지 누적 24파일. 검사 시작·종료 시 `git rev-parse HEAD 'HEAD^{tree}'`, `git diff --name-only <기준> <트리>`, `git status --short --untracked-files=all`로 동일 범위 및 변경 없음 확인. `git diff --check <기준> <트리>`, `git diff --cached --quiet <트리>`, `git diff --quiet` 모두 종료 0. 검사 후 기존 1회차를 보존해 본 회차만 추가했다.

### 2. 수락 조건과 설계 검토

코드 경로는 `now-ui/now-js/src`, 로그는 `build/334/` 기준이다. 공통 세션 모듈은 현재 서버와 컨텍스트를 확인한다. 페이지 경로 선택은 앱이 담당하고 실제 업무 권한은 GraphQL·Studio에서 추가로 검사한다. 주입·세션 소유권·CSRF 제공·무효화 경로와 승인 범위를 대조했다. 서버는 기존 로그인과 메뉴 판정기를 사용하며 DB나 테넌트 스키마에 접근하는 코드를 추가하지 않았다. 기존 공개 패키지의 JS·TS 소비, 기존 화면의 선택 및 복원 계약을 확인했다. 테스트 변경은 기존 세션 URL을 승인된 GET으로 바꾸고 M6의 6행 단언을 소속 표에 한정해 두 표와 Tree 부재를 추가로 검사한다.

| ID | 원본 요구사항·설계 | 코드·테스트 위치 | 확인 방법과 실제 결과 | 판정 |
| --- | --- | --- | --- | --- |
| R1 | 복귀 중 편집·저장 결과 보호 | app.ts, main.js, domains/hr/department-users.ts, membership-write.ts | 모의 ① 실제 탭 전환·포커스 후 입력 유지 ② 지연 저장 1회 결과 확인 ③ 미확정 후 관계 조회 1회·잠금 유지·자동 재전송 0회. 만료·거부 시 잔류 행 0건. 격리 JAR에서 추가·수정·해제, 중복 거부·감사 처리자·대표 변경 이력 증가 0·다른 소속과 계정 보존 및 시험 관계 복구 | PASS |
| R2 | 선택 확정과 검색 제출 분리 | domains/hr/user-picker.ts, department-users.ts | 모의 ④ B 지연 후 A 명시 확정, C 행 상세와 초점 일치 ⑤ 저장 직후 입력 J2·적용 J1, 다음 제출 J2. grid.reload가 적용 조건 및 페이지를 유지. 실 JAR 선택·취소·재진입 회귀 | PASS |
| R3 | 세션 확인의 HR 의존 제거 | session/session.ts, AdminSessionController, network/transport.ts, a2ui/studio-transport.ts | 모의 목록 120ms·복귀 172ms, 각각 세션 2회·HR HTML 0회·GraphQL 1회와 3회. 기준 before.log는 62·168ms 및 HTML 2·7회. 복귀 고정 대기 포함 단일 관찰로 성능 판단 제외. 실 JAR 비루트 메뉴 대조 및 M7 회사 변경·로그아웃·지연 응답 폐기 | PASS |
| R4 | 불완전 카탈로그 거부 및 선언별 미리보기 | a2ui/document.ts, document.test.ts, domains/hr/membership-preview.ts, templates/a2ui/admin.html | ⑥·⑦ 오류 코드 일치. 정상 규격의 잘못된 format 거부 및 정상 변환 유지. ⑧ 표 2개·Tree 0개, groupName 및 userName·jobName 열. DEPT·ENABLED, 선택 전 조회 0회·선택 후 groupOid=G 1회. 미지원 문서 미리보기·게시 차단과 업무 쓰기 0회. §4의 결함 3건 재검사 | PASS |
| R5 | 중복 쓰기 및 공통 처리 | a2ui/studio-panel.ts, domains/hr/membership.ts, ui/tree/adapters/wunderbaum.ts | ⑨ input당 Draft 1회·동일 본문과 Revision 0, 저장소 오류 후 계속 편집. 페이지 공통 검증과 업무별 필터·오류 구분 유지. 부서 트리 접근성 이름 ko/en 전환 | PASS |

### 3. 검사와 회귀 비교

`verify-v2.json`의 environment와 envJar를 분리하고 Gradle을 순차 실행했다. 공통 옵션은 `--offline --console=plain --max-workers=4`다. 관리자 모듈은 `:now-mvc-server:now-admin-mvc-server`, 개별 테스트는 `test --tests '*클래스명' --rerun -x :now-cm:now-cm-webui:minifyJS`로 실행했다. 브라우저 시험은 이미 패키징된 실제 JAR을 지정했다. 실행별 최신 XML에서 메서드·시각·실패·오류·건너뜀 수를 추출한 `v2-ind-junit.log`와 각 콘솔 로그로 실제 실행을 확인했다.

| 구분 | 실제 명령·방법 | 종료 코드 | 통과 | 실패 | 건너뜀·누락 | 근거·판정 |
| --- | --- | --- | --- | --- | --- | --- |
| 필수 | pnpm run codegen:check, typecheck, lint, format:check, test, build, build:sample, test:consumer | 각 0 | 8종, Vitest 16파일 109건 | 0 | 0 | v2-ind-*.log 및 별도 pnpm exec vitest run --reporter=json으로 재확인한 v2-ind-vitest.json. 최초 97건, 1회차 103건 |
| 필수 | NOWJS_TEST_THROUGH=R5 node aiworks/working/2026_12/task_m8_334/probe.cjs | 0 | 26 | 0 | 0 | v2-ind-browser.log의 PASS 항목, before.log·red45.log의 실패 9건과 대조 |
| 필수 | node scripts/export-a2ui-catalog.mjs --check 및 python -B scripts/check-docs.py | 각 0 | 2종 | 0 | 0 | 카탈로그 일치, 233페이지·7,629링크 오류 0 |
| 필수 | 관리자 compileJava, compileTestJava, spotlessJava, spotlessJavaCheck 각각 --rerun 및 spotlessCheck, AdminSessionControllerTest | 0 | 3 | 0 | 0 | v2-ind-java.log. separatesRepeatedLogin, enforcesPageAccessWithinContext, rejectsIncompleteAuthentication. 실제 포맷 태스크 실행 |
| 필수 | python -B project-test e2e hr, a2ui, tenant 각각 --offline | 각 0 | 3 | 0 | 0 | NowBrowserTest, A2uiBrowserTest, CompanyBrowserTest. build/test-evidence/20261219-112824-147cc7ea, 20261219-112911-ae3acd18, 20261219-113111-1f6aca02의 summary.json |
| 필수 | -I aiworks/working/2026_12/task_m6_329/fixture.gradle, NowJsM6JarTest. M5_STAGE=3, M6_STUDIO=true, M6_AI=true | 각 0 | 2 | 0 | 0 | v2-ind-path-case 및 v2-ind-path-root의 m6.json. 임시 H2·Chrome 실 JAR에서 #329 저장소 시험 직접 사용 |
| 필수 | -I build/334/test/permissions/fixture.gradle, NowJsM7JarTest /proof | 0 | 2 | 0 | 0 | v2-ind-permission/jar-browser.log. 공통·am-menu 200과 HR 403 모두 no-store. 거부 본문 없음, 로그아웃 후 302 |
| 필수 | -I aiworks/working/2026_12/task_m7_330/fixture.gradle, NowJsM7JarTest 세 단계 | 각 0 | 6 | 0 | 0 | v2-ind-m71~73/jar-browser.log. 루트, /sample, 루트 순서로 세션·회사·복원 회귀. 각 단계 2건 |
| 필수 | NowJsViteJarTest 기본 루트·표본과 선택 /sample | 각 0 | 3 | 0 | 0 | v2-ind-smoke-base, v2-ind-smoke-sample-nonroot, v2-ind-smoke-selection-nonroot. packagedViteSampleUsesExistingDepartmentQueries |
| 필수 | assets-v2.py의 출력만 v2-ind-assets.json으로 변경해 실행 및 ZIP 내용 대조 | 0 | 3종 | 0 | 0 | #330 통합본 대비 base 535·dist/js 4·HR 템플릿 동일, 소스맵 4개는 경로 정규화 후 일치. app/sample 파일 수는 각각 0/0, 0/3, 5/0 |
| 추가 | Vite SSR로 validateA2uiDocument 직접 호출 | 0 | 8 | 0 | 0 | v2-ind-extra.log. 정상 2건·손상 6건 |
| 비교용 회귀 | 전 도메인 기존 evidence.json 독립 대조 | 각 0 | 1,128건 × 2 | 0 | 0 | baseline과 full1·full2의 모든 테스트 ID 및 상태 일치. 직접 실행 수와 구분 |

`aiworks/quiality/2026-12-19/hyper-waterfall/10-01-15_all/`의 10-03-11 기준선부터 각 단계, 11-20-23 보완 단계, 11-26-54 누적 final의 환경·실행 전후 지문·종료 코드·테스트 상태와 연결을 대조했다. 각 단계 quick 333, gate 580, boundaries 10, architecture 3 통과. 보완 후보 ef1b3fd83f5f800a006eced7e834306ec63193d0과 HEAD의 차이는 3단계 보완 결과 23줄뿐이다. final은 §6의 HEAD·트리에 대응하며 contracts 14·boundaries 10·probes 68도 통과했다.

### 4. 결함과 재검증

| 결함 ID | 심각도·차단 여부 | 위치와 재현 방법 | 기대값·실제값 | 이전 회차 대비 결과 |
| --- | --- | --- | --- | --- |
| DEF-01 | 높음·해소 | 공식 카탈로그의 columns 규칙을 비우고 열에 숫자 42 입력. 별도로 columns.items 삭제 또는 component 열거형 누락 | 세 입력 모두 INVALID_CATALOG, 정상 대조 통과 | 잘못된 문서 허용 해소 |
| DEF-02 | 높음·해소 | 등록 HR widgets 삭제, templateSchema.$defs 비움, groupName 필드 메타데이터 null | 각각 INVALID_CATALOG, 예외 0건 | TypeError와 오분류 해소 |
| DEF-03 | 필수 검사 실패·해소 | 기존 path-red/jar-browser.log에서 GET·POST 모두 /case 누락 확인. 실제 보완 JAR에서 같은 M6 시나리오 재실행 | HTTP 200. GET의 src와 AJAX POST의 data-pagejs 각각 1개. 루트는 /webjars/nowjs/2.0.0/base/a2ui/pagejs/admin.js, 비루트는 같은 경로에 /case 접두사. Revision 4 복원·기존 화면 소속 6명 | 양쪽 모두 시간 초과 없이 통과 |

### 5. 추가 테스트와 미검증 항목

공식 예제 복제본의 DEF-01·02를 1회차와 동일한 입력으로 확인했다. nested-red.log의 6건 및 path-red의 경로 단언 실패를 현재 테스트와 대조했다. 세 JAR의 AdminSessionController.class는 재컴파일한 클래스와 같고, A2UI 템플릿은 소스와 바이트가 일치한다. 선택·표본 에셋은 다시 빌드한 Vite 결과와 대조했다. Gradle 생성 브리지·조각도 일치하며 표본 manifest 제외는 nowjs-vite.gradle 설정과 같다.

기존 HR HTML의 비활성 메뉴는 #330의 previous/jar-browser.log 및 이번 /proof 검사 모두 HTTP 500·화면 마운트 0건이다. 기존 오류 매핑은 승인 범위 밖이며 새 증명 경로는 403을 반환했다. M7에서 자산 장애 시 명시적 기존 화면 복귀·권한 거부 시 복귀 금지를 구분했다. 미확정 쓰기는 관계·감사 대조 전 재전송하지 않는다. AI는 대역으로 읽기 전용 6명·업무 쓰기 및 게시 0건을 확인했다. 실모델·실서버 SSO·운영 복원·성능 측정은 이번 판정에 포함하지 않았다.

표본·선택 JAR의 /sample 로그인 중 기존 /favicon.ico 404가 관찰됐다. WebUI 표본 매뉴얼과 #329 회귀 기준에 명시된 조건이며 업무 자산 실패는 세 변형 모두 0건이다.

### 6. 회차 판정

- 검증 HEAD d08af4e74b13c2316c38c29eff9df3c746cff024 · 트리 a8666145b41fb7aaf4bdf0dd05ba0323eea78a9f
- 판정 PASS

1회차 결함 3건 해소, 직접 실행 JUnit 19건 전부 통과, 필수 검사·계약·복원 및 누적 비교에서 새 회귀·누락·건너뜀 없음. 주관자는 검증 후 차이가 승인된 결과 기록에 한정되는지 대조하고 품질 보고 후 최종 승인을 요청한다. 코드·테스트·설정·판정 기준이 달라지면 전체 검증이 다시 필요하다. 통합·종료 및 #331 착수는 이 판정으로 승인되지 않는다.
