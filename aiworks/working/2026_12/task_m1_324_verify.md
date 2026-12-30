# #324 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- GitHub [#324](https://github.com/NowOne/now-msa/issues/324), Full HIGH, BATCH.
- 최초 승인, #320·#323·#324 공식 원문 및 댓글 각 0건, 수행계획 v1·구현계획 v1 확인.
- 검증자 `/root/verify_324_final`, 구현 미참여. 2026-12-18 10:56:35~11:09:24 KST.
- 기준 `5d786c1a0c131ba90246ca6821da3757d3476f5c`, 검증 브랜치 local/task324. 시작·종료 시 HEAD, 트리, 인덱스와 작업 파일 일치.
- 전체 변경 30파일(943줄 추가, 73줄 삭제), 승인 범위 및 git diff --check 이상 없음.

### 2. 수락 조건

| ID | 독립 실측 결과 | 판정 |
|---|---|---|
| M1-01 | JS·TS 검사 및 단위 2/2. 기존 표본 단언 보존. 격리 사본에 오류를 주입하여 TS2345 및 ESLint 실패 확인 후 복구 성공. | PASS |
| M1-02 | 새 소비자 tarball 설치, 공개 JS·TS import와 조회 6→1→0, TS 내부 경로 및 JS ERR_PACKAGE_PATH_NOT_EXPORTED 확인. Playground HMR 92ms, 오류 0. | PASS |
| M1-03 | 기본→기존 표본→신규 앱→동시 선택→기본 연속 JAR 빌드, 기존 번들 해시·자산·Manifest 격리 및 실제 브라우저 조회·복원 성공. | PASS |

기존 JS 테스트의 AbortSignal 전달 변경은 단언을 완화하지 않았다. 기존 브라우저의 관리자 메뉴 POST와 A2UI 검증은 기본 복귀에서 실행했다. 승인 범위 이탈 및 Java 개발 규칙 위반은 확인되지 않았다.

### 3. 직접 실행 검사

| 검사 | 실측 결과 |
|---|---|
| pnpm install --frozen-lockfile --offline | 종료 0 |
| pnpm typecheck, lint, format:check | 각 종료 0 |
| pnpm test | 2통과, 0실패, 0건너뜀 |
| pnpm build, build:sample, test:consumer | 각 종료 0 |
| python -B scripts/check-docs.py | 232페이지·7605링크, 오류 0 |
| Gradle spotlessJavaCheck --rerun-tasks | 실제 2태스크 실행, 종료 0 |
| Gradle bootJar 5개 구성 | 5/5 성공 |
| Gradle NowJsViteJarTest --rerun 여섯 시나리오 | 6통과, 0실패, 0건너뜀 |
| python3 -B project-test e2e hr --offline | 1통과, 0실패, 0건너뜀, 0누락 |
| 전체 품질 FINAL 재실행 | PASS. Python 85/85, full1·full2 각 1115/1115, 계약 14/14, 경계 10/10, 표본 68/68 |

canonical TMPDIR에서 전체 독립 품질 FINAL을 재실행했다. 신규 실패와 반복 결과 불일치 0건이다. 최신 품질 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_11-09-14_final/evidence.json`. 기존 근거 파일도 보존했다.

### 4. 실제 JAR 및 브라우저 검사

| 구성 | JAR SHA256 앞 12자리 | WebUI 파일 |
|---|---|---:|
| 기본 시작 | d0dd246d15af | 663 |
| 기존 표본 | f9eca215417a | 667 |
| 신규 앱 | ba57848dd389 | 667 |
| 동시 선택 | 1990754dcea8 | 671 |
| 기본 복귀 | d0dd246d15af | 663 |

부모의 JAR 해시와 모두 일치한다. #323 현재·이전 JAR의 기존 네 JS와 설정 해시도 동일하다. #323 현재 JAR 대비 공통 WebUI 파일 변경은 승인된 HR 템플릿 1개이며 기존 base 535개는 모두 동일하다.

- 신규 앱의 /nowjs-check에서 CSS·JS HTTP 200 및 직접 GET 해시 일치. 기존 네 JS와 HR 페이지 스크립트 직접 GET 해시도 JAR과 일치했다.
- 두 번 방문 모두 연구소 6→직무 1, 부서 GraphQL 요청 2회, 사용자 요청 4회, 표본 루트 1개.
- 비루트 로그인 favicon 404는 기본 및 신규 선택 JAR에서 동일하고 앱 진입 이후 추가 오류 0.
- 기본 복귀 관리자와 A2UI 6→1, 관리자 메뉴 POST 200.

증거 `build/324/verify-jar-identities.json`, `build/324/verify-browser-*/jar.json`, 각 브라우저 디렉터리 `junit.xml`, `build/test-evidence/20261218-110526-6fc8edd6/summary.json`. 고정 HEAD·트리와 JAR, 전체 WebUI 파일, Manifest, 설정, 자산의 SHA256 및 각 브라우저 실행 시각·테스트 ID를 연결했다.

### 5. 결함 및 잔여 범위

차단 결함 0건, 필수 검사 누락 0건.

비루트 기존 A2UI 전체 동작은 초기 기본·선택 JAR에서 동일한 404 및 Grid 타임아웃을 보인 비교용 회귀였다. 이번 신규 앱 Context Path의 수락 조건은 통과했다. 전체 A2UI 비루트 동작은 별도 검토 범위다.

현재 local/devel의 #278 통합 영향과 병합 후보 검증은 후속 통합 단계에서 재확인해야 한다.

### 6. 회차 판정

- 검증 HEAD 7b4846120fea2296f8f37917a60619a5c798783f · 트리 6dc44f939b7387812db181dce0ab9c5dd8dff3e2
- 판정 PASS

모든 필수 수락 조건과 독립 재현 검사를 통과했다. 최종 승인 및 통합은 작업 주관자의 후속 절차에 따른다.

## 최신 local/devel 통합 영향 독립 검증

- 검증자 `/root/integration_278_impact`, 구현·병합 후보 변경 미참여. 최초 통합 기준 `a1d2980dd` 후보 및 최종 기준 `4edf4f4548241a9b0514165f91cc058932081077` 후보를 독립 검증했다.
- 최종 통합 후보 커밋 `89b60d8aa87fcb4f69b31b58a5154b493f0c2454`, 트리 `c605dea89de70d806940a5b0d356ca6acfafbcab`. 시작·종료 시 작업 트리 clean, 승인 경로 32개 중 29개 바이트 일치. 세 경로 차이는 todo·STATUS 충돌 보존 및 실제 Git 원본 검증 비교 도구 보강이다.
- #278 최신 인터페이스 계약 11개 메서드, 3개 반환 record, 9개 트랜잭션 선언 유지 및 #324 변경과 추가 #278 경로 직접 교집합 0건을 확인했다.

| 독립 검사 | 결과 |
|---|---|
| 기본 관리자 JAR HTTP·Chrome | 2/2 PASS |
| 신규 앱 관리자 JAR HTTP·ERROR·Chrome | 3/3 PASS |
| 최소 JAR HTTP·ERROR·Chrome | 3/3 PASS |
| JS·TS 잠금 설치·타입·린트·포맷·단위·두 종류 빌드·독립 소비 | 8명령 PASS, 2/2 단위 |
| 실제 관리자 JAR 5종 | 5/5 PASS |

#278 기기별 동시 접속 한도, USER·ADMIN 합산, 원격 종료, 명시적 연장, CSRF, ERROR 초과 접속 거부 및 기존 접속 유지, HR 보호 조회가 정상이다. base 536개 및 dist/js 4개가 동일하며 이전 통합 후보 대비 WebUI 묶음 전체 해시도 동일하다. 기본·복귀 JAR SHA256 `95692905329b26eb8ffef2e6cc8762a3b5b3aae17d47ffbe7c04e43e7c62228f` 동일, 신규 앱 `32d066fe69d57fc49bb3c0202a2faf34a2b541f23ec722e018d094c849bf11b5`, 최소 JAR `29031a3cce5c65ccf726ddedc25e79b4fab7bf7f25250c10fde29f13d0d27cf9`.

통합 작업 트리의 `build/324/verify-278-{default,app,minimal}-{http,browser,error}.log`, `verify-278-324-{package,jars}.log`에 실측 명령 결과를 보존했다. 이전 후보 증거는 `build/324-a1d2980dd/`에 있다.

**독립 통합 영향 검증 PASS.** 신규 회귀 및 차단 사항 0건. 소스·Git·원격 이슈 변경은 하지 않았다.
