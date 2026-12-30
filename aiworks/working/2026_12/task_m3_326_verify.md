# #326 독립 검증 보고서

## 검증 1회차 · FINAL

- 검증자 `/root/verify_326_final`, 이번 이슈 구현 미참여, 시각 14:33~14:40 KST. 원본 #320/#325/#326 이슈 및 계획, 기준 f22bc8e87, 16파일 변경 범위와 후보 일치, `git diff --check` 정상.
- 고정 HEAD 90575ac70c43c6da715d3086236814793a58af21 및 트리 e30bfa858e5d018cd513748133ed2b804a953f7c. 전후 인덱스·작업 파일 일치.
- 패키지 8개 명령 종료 0, 단위 21/21, 독립 Playground 실제 CDP IME·필수·읽기 전용·6→1·빈 목록 PASS. 문서 232페이지·7606링크 오류 0. 기존 자산 및 최종 JAR SHA 대조 일치.
- M3ViewTest 1/1 PASS (`build/326/run-14163403479149718168/{app,root}.json` 및 PNG), M2AuthorizationTest 1/1 PASS (`build/325/run-9803304618237390435/{app,csrf}.json`), NowJsViteJarTest 앱 Context 1/1 PASS, HR E2E 1/1 PASS (`build/test-evidence/20261218-143919-c1d42170/summary.json`). 정상 권한·CSRF·응답 역순, 실제 한글 IME·필수/읽기 전용·취소와 이전 데이터 미반영, 두 화면 크기·Dialog·글꼴·기존/A2UI 입력 및 날짜 선택 검증 통과. 기존 비루트 favicon 404만 존재.
- 표준 관리자 모듈 Java Spotless 2태스크 PASS. 새 `M3ViewTest.java` 격리 동일 사본은 Palantir Java Format의 ternary 할당식 줄바꿈 1곳에서 FAIL. 제품 기능/회귀 실패, 필수 실행 누락, 건너뜀 0. 로그 `build/326/independent/runner-spotless.log` 및 `build/326/independent/`.
- 품질 FINAL full1/full2 1115×2, contracts 14, boundaries 10, probes 68 모두 PASS. 포맷 결함을 수정한 후 단계 및 FINAL 품질, 독립 2회차를 수행한다.

- 검증 HEAD 90575ac70c43c6da715d3086236814793a58af21 · 트리 e30bfa858e5d018cd513748133ed2b804a953f7c
- 판정 FAIL

## 검증 2회차 · FINAL

- 1회차 결함 수정 후 같은 구현·JAR, HEAD 58aab2bed7f96a77a4108747113fc20bc799423e, 트리 7250a4fa5c6ca2e085af4d4a577bd976039c5a1c. 독립 검증자 동일, 추적 파일 clean, 제품 코드·JAR 해시 불변 확인.
- 패키지 8개 명령/21단위, standalone CDP IME, doc 검사 PASS. M3ViewTest 1/1 PASS (`build/326/run-3392678307303571144/{app,root}.json`), M2AuthorizationTest 1/1 PASS (`build/325/run-401154631941748612/{app,csrf}.json`), NowJsViteJarTest 1/1 및 HR E2E 1/1 PASS, 기존 관리자 Spotless PASS. `build/326/independent-2/`의 XML·로그 및 실제 비교 화면. 동일 기준 전체 FINAL 1115×2, contracts 14, boundaries 10, probes 68 PASS.
- 격리 Runner 동일 사본 포맷에서 `browser.environment().put(ADMIN_LOGIN,...)` 줄바꿈 1곳 추가 위반이 발견되어 FAIL. 동일 무시된 사본에 전체 SpotlessJavaApply 적용 및 SpotlessJavaCheck 재실행 PASS를 확인한 뒤 정규화 사본 전체만 작업 주관자에게 전달했다. `independent-2/runner-spotless-complete.diff`, `runner-spotless-apply-check.log`.

- 검증 HEAD 58aab2bed7f96a77a4108747113fc20bc799423e · 트리 7250a4fa5c6ca2e085af4d4a577bd976039c5a1c
- 판정 FAIL

## 검증 3회차 · FINAL

### 1. 대상 및 독립성

- 독립 검증자 `/root/verify_326_final`, 구현 미참여. #320·#325·#326 본문과 댓글, 수행·구현계획 및 최초 승인 범위 확인. 기준 `f22bc8e87e5fd3c004db7b4e8a25fd587f69338f`, 후보 `local/task326`, 검증 시작/종료 HEAD와 트리 일치, 인덱스 및 작업 파일 clean, `git diff --check` 통과. 2회차 대비 Runner 줄바꿈 및 단계 기록만 변경했고 실제 앱 JAR 동일.

### 2. 수락 조건

| ID | 독립 실측 및 대조 | 판정 |
| --- | --- | --- |
| M3-01 | 신규 루트 너비/스크롤 390px에서 350/350, 1280px에서 832/832, 기존 셸 computed 동일. 외부 Dialog body 배치·Escape 초점 복원·재연결. 실제 Context Path Bootstrap 아이콘 첫 경로 200, 캐시 transferSize 0, 기존 대체 경로 404, 키릴 non-custom 시스템 글꼴·두 파일 요청 0 | PASS |
| M3-02 | 필수/읽기 전용, IME 중 제출 0, 명시적 요청 3, 취소 stale row 0, 오류 재입력·빈 결과·busy 해제. 실제 일반/관리자 로그인 native required invalid 각 2, 기존 HR/A2UI jQuery `.valid()` false·mutation 0, flatpickr DOM/CSS 실제 적용 및 기존 날짜 CSS 미적용 | PASS |

### 3. 필수 실행 및 증거

| 직접 실행 검사 | 결과 |
| --- | --- |
| 고정 Node/pnpm 8개 package 명령 및 독립 소비 | 종료 0, 단위 21/21 |
| jQuery 없는 standalone 실제 CDP IME | PASS, 조합 중 6행 유지 및 확정 1행, 빈 목록 |
| 문서 검사 | 232페이지·7606링크 오류 0 |
| M3ViewTest 실제 JAR 390/1280, Context Path 및 일반 경로 | 1/1 PASS |
| M2AuthorizationTest | 1/1 PASS, 정상·빈·권한·세션·CSRF·언어·역순/취소 |
| NowJsViteJarTest 신규 앱 Context Path | 1/1 PASS, 2회 방문 및 직접 GET 해시 일치, 기존 favicon404만 동일 |
| 공식 HR E2E | 1/1 PASS, 실패·누락·건너뜀 0 |
| 관리자 모듈 Java Spotless 및 격리 Runner 사본 | 각각 2태스크 PASS, 포맷 위반 0 |
| 품질 FINAL 근거 대조 | 동일 HEAD/tree, 전체 full1/full2 1115/1115씩, contracts14, boundaries10, probes68, Python85 모두 PASS |

- 전체 독립 실행 로그 `build/326/independent-3/`. 실제 M3 브라우저 `build/326/run-11489866298925491237/{app,root}.json`, 390/1280 legacy/app/dialog PNG 비교. M2 `build/325/run-16455041082059776291/{app,csrf}.json`. 기존 Context 브라우저 `build/326/independent-3/browser-app/jar.json`, 공식 HR `build/test-evidence/20261218-145857-de8e445d/summary.json`.
- 최종 실제 JAR SHA256 `4b24cbfd802909689f559f78aef01acf33f29add4156f4b46056ce0760a859c9`. 독립 빌드·실제 GET 앱 JS/CSS 2개 해시 일치. 기준 JAR 대비 기존 base 535개, 기존 JS 4개, 설정·HR 템플릿/페이지 JS 동일.
- 품질 FINAL `aiworks/quiality/2026-12-18/hyper-waterfall/14-09-13_all/2026-12-18_14-55-05_final/evidence.json`.

### 4. 결함과 재검증

1·2회차의 격리 Runner 포맷 위반을 전체 formatter 완료 사본과 byte-for-byte 동일하게 반영했다. 3회차에서 독립 전체 검사와 사본 Spotless 재실행으로 해소 확인. 미해결 결함과 필수 검사 누락 0건. 기존 대체 글꼴 URL 404와 비루트 로그인 favicon 404는 기존 관찰 상태이며 정상 첫 자산 경로·실제 조회 기능 통과. 추적 파일·Git 이력·원격 Issue 변경 없이 독립 검증 종료.

- 검증 HEAD 5edd533b09c8905dd3861c47fbf9ff460ee4fd6d · 트리 3d89b97fa35a040d1100383d9321f8e547ed9b8a
- 판정 PASS

## 검증 4회차 · FINAL

2026-12-18 #320·#326 M0~M3 재검증 개선에 대한 새 작업지시자 BATCH 승인 이후 검증이다. 검증자가 구현에 참여하지 않았으며 이전 1~3회차는 최초 #326 작업에 대한 기록이다. `local/task326-remediation`, 기준 `a614cf8c936145b6ad95c72a96144e0aa87f0f2e`, 후보 `c95a19ab9d9cee442a0a45212c2a02919985b9c9`.

- `independent_design_326`이 배열 하위 클래스 및 상속 toJSON 배열 저장 성공, i18next 미등록 원문에 포함된 `$t(...)`의 번역문 변환을 독립 재현했다. V326-04, V326-02 내 경계가 미충족되어 FAIL. 나머지 설계·거부·접근성·매핑·문서·이슈 초안은 적합했다. 이전 후보 A2UI/#322/#323과 패키지 일부 검사는 통과했으나 전체 런타임은 보정 후보 고정 후 재실행한다.
- 주관자는 같은 승인 범위의 추가 RED 3건을 `build/remediate326/independent-edge-red.log`에 기록하고 비표준 배열 프로토타입 거부 및 미등록 키/코드 원문 보존으로 보정했다. 동일 단언 GREEN 26/26, 전체 42/42 및 실제 M2/M3 1/1씩 통과. 단계 및 누적 FINAL을 새 후보에서 재실행했다.
- 검증 HEAD c95a19ab9d9cee442a0a45212c2a02919985b9c9 · 트리 5850d9c5950b6bade35e917929c335b6d8055f23
- 판정 FAIL

## 검증 5회차 · FINAL

### 1. 대상과 독립성

- [#320](https://github.com/NowOne/now-msa/issues/320) M0~M3 및 #321~#326 전체, #327 보류. 원본 승인과 계획 [개선 수행계획](../../plans/2026_12/task_m3_326_remediation.md), [구현계획](../../plans/2026_12/task_m3_326_remediation_impl.md), 사전 공식 Issue 스냅샷 `/tmp/remediate326-{320..327}.json`. Full HIGH BATCH, 2026-12-18 16:45~16:57 KST 새 후보 최종 검증. 이전 회차 보정은 원문과 배열 두 경계이다.
- 독립 검증자 `independent_design_326`(설계/코드·격리 단위), `independent_m0_326`(M0·공식 A2UI), `independent_runtime_326`(M1~M3 실제 JAR·브라우저) 세 명, 구현 미참여. 독립 작업 트리 `/Users/nowone/.codex/worktrees/task326-remediation-verify/now-msa` 및 `/Users/nowone/.codex/worktrees/task326-remediation-a2ui/now-msa`의 실행 전후 HEAD·트리 일치 및 인덱스·작업파일 clean. 기준 `a614cf8c936145b6ad95c72a96144e0aa87f0f2e`. macOS, JDK 25, Node24.24.0/pnpm10.34.10, Chrome, 루프백·격리 H2. 기존 업무 소스/테스트를 검증자가 수정하지 않았다.

### 2. 수락 조건과 재현

| 발견 | 재검증 결과 | 판정 |
| --- | --- | --- |
| V326-01 | 실제 관리자 light/OS dark 제목·초점 1.6464→6.7384, light/light 6.7384, dark/light 및 dark/dark 7.6733. Dialog 텍스트/초점 최저 11.8467/7.1031. 독립 OS light/dark 7.1031/10.7943. 실제 390/1280px·초점·Dialog 및 기존 입력 회귀 유지. | PASS |
| V326-02 | i18next 25.0.2 독립 인스턴스, 공통·오류·HR JSON 이름공간 및 업무 등록 책임, 기존 키 호환·ko/en·치환·누락·독립 언어 상태. 미등록 `$t(...)` 코드/키 및 보간 원문 재현 통과. | PASS |
| V326-03 | 실제 관리자 JAR ko/en 루트 접근성 이름·제목·검색·표 번역, 선택/필터/원문 유지, 새 단독 실행 문서 lang en 및 접근성 이름 PASS. | PASS |
| V326-04 | 공개 캐시 일반 JSON 보존, 함수·심볼·NaN·Infinity·음의 0·undefined·구멍 배열·비표준 배열 프로토타입·Date·toJSON·getter·순환·BigInt 등 거부 후 기존값 유지. 기존 소유자/TTL/격리 및 독립 소비·타입 검사 PASS. M4 비동기 소유자 고정 조건 문서화. | PASS |
| V326-05 | 공식 `project-test e2e a2ui` 기본/선택 40+21·양방향 레지스트리·중복 단언 및 기존 검증 유지. 61 []/AI 요청 0·재시작 JSON 복원·권한 회수 확인. | PASS |
| V326-06 | 공식 원문 체크 초안 #321 4/4, #322 5/5, #323 4/4, #324 3/3 대조·내용 보존. #320 M0-03 체크·#327 보류 초안 및 관련 코멘트 초안. #323 독립 실제 복원 PASS. | 준비 PASS, 최종 승인 후 공식 이슈 적용 |
| V326-07 | M0 535개 및 트리 일치, M3 후속 5개 실측 링크·원본 상태 보존, 문서 검사 PASS. | PASS |

### 3. 실제 검사 및 회귀 근거

- 독립 패키지 8개 검사·Vitest 42/42, TypeScript/ESLint/format/Vite build 및 독립 JS·TS 소비 PASS. 별도 설계 검증 임시 사본도 동일한 42/42 및 strict typecheck. 양 언어 고의 TS2345, 미공개 경로 거부, HMR 57ms/브라우저 오류 0. 이전 신규 i18next 의존성 추가 외 기존 버전 변경 없음. 독립 런타임 `build/remediate326-runtime-v2/`의 `standalone.json`, `typecheck-negative.log`, `hmr/dev.json`.
- 실제 순차 JAR 5개 배포·복원 및 브라우저 7/7, 각 XML 실패·오류·건너뜀 0. 최초/최종 기본 SHA256 `0ef8c0faa146624b510b772f43cdbdeb849facc47a7ed9569c716a30e44d1bf2` 일치, 앱 `6c94169fed3ad970d5f4c51f531602c27dd149a6dadf783c9f919d6de9cc85dc`, 표본 `de8e11ddd6fea39bfdc754b14bd84f52fe09f61958befa4fa30ccfaa19c84bdb`, 동시 `4c849aca0ef9bc7d0947c4772419ada97913d05d86a34c2294bda0ec344cf0fe`. 기존 base 535 및 dist/js 4·설정·HR 템플릿/페이지 JS 해시 일치. 새 앱/표본 각 2개 및 동시 선택 2+2와 기본 0, 실제 GET 자산 해시 일치, 양 플래그 앱 우선 단일 루트. 근거 `build/remediate326-runtime-v2/jar-assets.json`, `browser-*/{jar.json,junit.xml}`.
- M2AuthorizationTest 1/1, 실제 정상6·빈0, ACCESS_DENIED·NOT_LOGIN·CSRF 헤더 누락403·역순 stale0·raw/필터/선택/언어 유지. M3ViewTest 1/1, 실제 theme·language·Dialog·IME 및 기존 일반/관리자 로그인·HR/A2UI 날짜/입력 회귀. `build/325/run-13771450471269882751/{app,csrf}.json`, `build/326/run-12741320499706394358/{app,root}.json`, 독립 `m2.xml`, `m3.xml`. 공식 HR E2E 1/1 `build/test-evidence/20261218-165656-5f088db5/summary.json`.
- M0/A2UI 전용 검증 트리 `build/verify326-773/`: 카탈로그 --check, 공식 A2UI `build/test-evidence/20261218-164544-646dc0e8/summary.json` 1/1 오류·누락·미연결 0, `a2ui-browser.log` BROWSER 61 [] 및 AI 요청 0, `a2ui-reopened.log` 비로그인 제한·서버 복원·권한 회수 PASS. #321 기준/최신 535·트리 `0a16a292591d80e8d0c882c7f43a9ac239778f55` 동일. #322 HrBaselineTest exact 1/1 `322.xml`, 실제 최신 sample/default 실행 `build/322/run-13299354477447826260/{vite,default}.json`에서 소속 ID/6→1/빈0 및 거부. #323 정확한 RollbackTest 1/1 `323.xml`, 보관 JAR 이전 `357f0da0991ab0354199462e6887250c3cc9af5c4a43e361839af1d7d49d7849`/당시 현재 `ea5329a6bbd709b499a314271e89fff5e0765c9e49a5cd0c698e533accdc45e8` identity PASS, `build/323/run-10208729035427730706/restore.json` 세 단계 복원·동일 소속6→1→0/거부500·요청0·JS4 HTTP200·게시2/이력1/원문 유지 및 default.json 동일. 이전 보고서의 XML 복사 한계는 이번 정확한 클래스명 실행과 보존으로 해소했다.
- 주관자 최종 후보 품질 `aiworks/quiality/2026-12-18/hyper-waterfall/16-08-10_all/2026-12-18_16-44-47_final/evidence.json` PASS, full1/full2 각 1115/1115, contracts14/14, boundaries10/10, probes68/68, Python 85/85. 단계 stage `2026-12-18_16-41-50_stage/evidence.json` 및 이전 세 단계 PASS. Graphify 53105노드·132676엣지. 승인 범위 33파일, 제품·테스트 후보 diff --check 성공.

### 4. 판정 및 남은 범위

독립 설계/코드, 실제 M0/A2UI 및 M1~M3 런타임 세 검증자 모두 PASS이고 구현자 자체 FINAL도 PASS다. 기존 수락 조건의 새 회귀와 이전 독립 확인 결함은 없으며 추가 경계도 해결했다. 신규 앱 JS 57.29KB(압축 17.92KB)는 i18next 의존성 도입에 따라 증가했고 기존 자산·설정은 동일하다. M4 실제 비동기 조회의 소유자 연결과 메뉴 AJAX 통합은 #327 보류 범위에서 후속 검증한다. 공식 이슈 적용과 local/devel 통합은 별도 최종 승인에 연결한다. 최종 후보에 비검증 코드 변경이 생기면 다시 검증한다.

- 검증 HEAD 77311be80b689e4896f23d8d260638ca333f1eba · 트리 0251e03e887f60a0decd6893358fa16a73da6512
- 판정 PASS

## 최종 승인 후 최신 #278 포함 통합 독립 회귀

- 2026-12-18 작업지시자는 개선 최종 승인 후 최신 local/devel 병합, 변경 영향 포함 통합 검증, #321~#326 공식 본문/코멘트 정합화 및 #323 종료, #320 진행·#327 보류 갱신을 명시적으로 승인했다.
- 최신 기준 `04b9b494fddb635453a7e1c3e7a8ecf0659b0be6`는 기존 검증 기준 `a614cf8c9` 이후 #278 로그인 세션/회사의 기기별 접속 한도 및 유휴·최대 만료 정책을 통합한 상태다. 통합 HEAD `e83453b25f7e8af018108f776cb90dceb949ba2e`, 트리 `160adae0e126ddc426ea97c94a7313630398cafc`. 두 승인 제품의 변경을 대조하여 now-js·WebUI 개선 소스는 승인 후보와, 세션·인증 Java 소스 및 테스트는 최신 #278 기준과 모두 일치. TODO 충돌은 두 완료 이력을 보존하여 해결했다.
- 구현 미참여 검증자 `independent_runtime_326`은 실제 M1~M3/HR JAR 재검증, `independent_m0_326`은 M0/A2UI/복원, `independent_design_326`은 #278 변경 영향 직접·관리자 전수·실제 HTTP를 검증했다. 각각 실행 전후 통합 HEAD·트리 일치 및 독립 작업 트리 clean 확인. 통합 주관자는 최신 통합 작업 트리에서 전체 도메인·패키지·문서·tenant E2E를 재실행했다.
- 통합 품질 1115/1115, 실패·오류·생략 0, 근거 `aiworks/quiality/2026-12-18/gate/17-17-20_all_qualityFull/summary.json`; qualityArchitecture, Graphify 53177노드·132755엣지 및 문서 232페이지·7613링크 오류 0. now-js 패키지 8개 검사 및 Vitest 42/42, 고의 JS/TS 오류 검출, 독립 소비·HMR·단독 테마 PASS.
- 독립 실제 JAR 5개 빌드 및 브라우저 7/7, M2/M3 각 1/1, HR E2E 1/1. `task326-remediation-verify/now-msa/build/remediate326-integration-runtime/{jar-assets.json,m2.xml,m3.xml,browser-*/}`; M2 `build/325/run-1730358944408978218/`, M3 `build/326/run-11525676671234600657/`, HR `20261218-173011-b042ee90`. 실제 로그인·GraphQL 6/0·ACCESS_DENIED·NOT_LOGIN·CSRF403·역순 stale0·언어/필터/선택 원본 유지, 테마 대비 light/OS dark 6.7384 및 기존/A2UI 입력 회귀 모두 동일. 통합 기본 최초/복귀 JAR SHA256 `e9b5e43c96a01204623566f69cb800a2b61aa80c3c81e2d0a55d4b9a6fb9ab81` 일치, 기존 535/4·설정·HR 및 승인 신규 앱/표본 자산 해시 일치.
- 독립 M0/A2UI `task326-remediation-a2ui/now-msa/build/verify326-integration/`: 원본 535 및 트리 일치, #322 HrBaselineTest exact 1/1 `build/322/run-15833497060239118083/`, #323 RollbackTest exact 1/1 `build/323/run-14693503231949741624/restore.json` 및 `323.xml`, 보관 JAR identity·두 탭·현재→이전→현재로의 조회/거부/정적 자산/저장 문서 이력 복원 PASS. 공식 A2UI 1/1 `20261218-171727-6eaf611f`, BROWSER 61 []와 AI 확장 요청0, 계정·권한·재시작 회귀 PASS.
- #278 현재 통합 영향 `task326-remediation-integration-278/now-msa/build/remediate326-integration-278/`: 직접 CompanyLoginTest 10/10, SecurityConfigAuthorizationTest 11/11, SnsCallbackSecurityTest 10/10. 전체 관리자 225/229 PASS, 실패·오류0, 환경 선택 테스트 4건 생략은 기존 #278 기준과 같으며 별도 실제 A2UI·HR·JAR 브라우저 및 tenant에서 모두 실행·통과. 최소/관리자 JAR 및 실제 HTTP 2/2, 기본·독립 계정, HR, 10종 접근 거부, 현재/전체 로그아웃, 퇴직 접근 차단 PASS. 추가 통합 tenant E2E 1/1 (`build/test-evidence/20261218-172500-cd901b56/summary.json`)로 두 회사·두 앱의 실제 로그인 및 데이터 격리를 확인했다.
- 통합 판정 PASS. 기존 독립 5회차의 V326-01~07 보완 및 최신 #278 제품 변경의 신규 회귀 없음. 검증한 통합 커밋으로 local/devel을 전진시킨 뒤 공식 이슈 상태를 확인했다. #327은 OPEN/보류, 실행 재개 승인 대기.
