# #325 독립 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- GitHub [#320](https://github.com/NowOne/now-msa/issues/320) 및 [#325](https://github.com/NowOne/now-msa/issues/325) 본문·댓글 원본과 #324 통합 근거, 최초 승인 및 수행·구현계획 v1 확인. Full HIGH BATCH.
- 검증자 `verify_324_final` 별도 세션, 이번 #325 구현 미참여. 검증 시각 2026-12-18 12:49:42~12:59:12 KST. 고정 `local/task325`, 기준 d06594bb53881549d914a913d179e8c696056e2d, 검증 전후 HEAD 및 트리 일치, 추적 파일 clean. 기준 대비 27파일, 변경 범위 및 `git diff --check` 정상.

### 2. 수락 조건과 설계 검토

| ID | 독립 확인 결과 | 판정 |
| --- | --- | --- |
| M2-01 | 최초 기준 소스에서 신규 공통 모듈 부재 RED, 후보 0·빈 값·누락 및 중복 종료 후 한 번의 이벤트와 잔존 0 GREEN. 독립 JS/TS 소비 예제 통과 | PASS |
| M2-02 | 기준 transport 12/12 의도 실패, 후보 전체 21/21 GREEN. 실제 정상 200/6행·빈 200/0행, 제한 GET 500·표본 0, 직접 두 GQL 200/ACCESS_DENIED/목록 없음, 세션 제거 NOT_LOGIN. 비test 보안 CSRF 헤더 있음 200/6, 없음 403/데이터 없음, 역순 및 로딩 유지 | PASS |
| M2-03 | 캐시 모듈 부재 RED, 소유자별 키·만료·오염·저장 차단·개별/업무 범위 삭제 및 기존 인증·테마·언어 키 유지, 독립 패키지 소비 GREEN | PASS |
| M2-04 | 메시지 모듈 부재 RED, 실제 ko/en 전환에서 공통 HR 키 대응과 필터·선택·원문 유지, 누락 키·count 값·코드 처리 GREEN | PASS |

### 3. 실제 검사 및 회귀

| 검사 | 종료 및 결과 |
| --- | --- |
| pnpm install --frozen-lockfile --offline, typecheck, lint, format:check, test, build, build:sample, test:consumer | 전부 0, 단위 21/21, 실패·누락·건너뜀 0 |
| 문서 검사 | 0, 232페이지·7613링크 오류 0 |
| 관리자 모듈 Java Spotless 및 격리 Runner 동일 복사본 | 각각 2태스크 실행, PASS |
| 실제 M2AuthorizationTest (fixture init, test 및 비test 격리 H2) | 0, 1/1 PASS |
| NowJsViteJarTest (app root, /nowjs-check, sample, base) | 각각 0, 4/4 PASS |
| 신규 sample 및 기본 JAR | 2/2 빌드 PASS |
| 공식 HR E2E | 0, 1/1 PASS |
| 전체 품질 FINAL 근거 검토 | 1115×2, contracts 14, boundaries 10, probes 68 PASS, Python 85/85 종료 0, HEAD/tree 일치 |

- 실제 독립 `build/325/run-11618829286501716138/{app,csrf}.json`, `build/325/verify-auth.xml`.
- 브라우저 증거 `build/325/verify-browser-{app,context,sample,base}/jar.json`. 신규 앱 기본/Context Path 각 CSS/JS 200과 해시 일치, 연구소 6→1 두 번, GraphQL 2+4, 표본 루트 1. 기존 비루트 로그인 favicon 404 외 신규 오류 없음. 기본 legacy와 A2UI 6→1, 메뉴 POST 200.
- HR E2E `build/test-evidence/20261218-125723-5574ddf0/summary.json`. 패키지·문서·RED 로그 `build/325/verify-*.log`.
- 실제 app JAR SHA256 `17564971472d2be3655ba80681c72d0d4153ceb366bd117097afaf1306245661`, sample `5c0f093ff46ec964bf4ff992854c5d42646521460a9a6602b35715fa169c06e0`, base `aaefa962283ee2104fa1f93931115207ccb1aa703905f1000fae746a1a3774fa`. app JAR과 독립 빌드 dist/app JS/CSS 및 Manifest 해시 일치. #324 JAR 대비 기존 base 536개, JS 4개 및 HR 템플릿/페이지 JS 동일. js.map 4개는 file/sources 작업 트리 접두만 달라 정규화 후 JSON 전체 일치. `build/325/verify-jar-identities.json` 참조.

### 4. 결함과 재검증

최초 fixture init script를 Spotless와 함께 실행할 때 외부 aiworks 파일이 프로젝트 경계를 벗어나 시작 실패했다. 정상 관리자 모듈 검사와 프로젝트 내 무시된 동일 격리 사본의 포맷 검사로 각각 PASS를 확인했다.

독립 검사에서 기존 GET ACCESS_DENIED의 HTTP 500이 일반 500과 별도로 처리되며 직접 GraphQL 인가에서 권한 외 데이터가 없음이 확인되었다. test 프로필에서만 CSRF 면제가 있고 별도 비test 격리 프로필로 정상/누락 CSRF를 검증했다.

### 5. 추가 검사 및 범위

외부 운영 환경에서 실제 회사 컨텍스트 전환, 암호화 전송 이전은 후속 M7 범위이다. M2에서는 같은 #322 계정 및 회사, 모의 소유자 교체와 실제 전송·화면 전환을 검사했다.

차단 결함 0건, 필수 검사 누락 0건. 검증자의 승인 범위 위반 및 테스트 단언 약화 발견 없음.

### 6. 회차 판정

- 검증 HEAD 7531b84ad56a8765a4136c4e0b528cbaacd0d8da · 트리 7fcaaef452a64a57cd5ec0eaf998e2faf4f25480
- 판정 PASS
