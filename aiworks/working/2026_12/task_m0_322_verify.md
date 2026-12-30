# GitHub #322 독립 검증 보고서

[원본 #322](https://github.com/NowOne/now-msa/issues/322) · [상위 #320](https://github.com/NowOne/now-msa/issues/320) · [통합계획 v1](../../plans/2026_12/task_m0_322.md) · [재현 명령과 JAR 기준](../../../docs/reference/now-js-hr-baseline.md)

두 회차 모두 원래 구현에 참여하지 않은 `/root/verify_322`가 보관한 GitHub 원문·댓글 0건과 최초 승인, AGENTS.md 및 검증 규칙을 확인했다. Standard MEDIUM, BATCH, 전체 2단계다. 작업 트리는 `C:/Users/nowon/.codex/worktrees/task322/now-msa`, 브랜치는 `local/task322`, 기준 커밋은 `512b8f4fb1c60c458a1f4558d36254aac7f1531e`다. Windows, Python 3.11.6, Temurin 25.0.1, Gradle 9.1.0, Node 26.15.0, Chrome 159.0.8154.108에서 순차 실행했다.

## 검증 1회차 · FINAL

### 1. 대상과 독립성

2026-12-18 07:18:58~07:26:44 KST. 시작과 종료 시 HEAD와 트리, 기준부터의 diff 10개 파일, 574행 추가·1행 삭제가 일치했다. 인덱스와 작업 트리 차이·미추적 파일·공백 오류가 없었다. 제품과 기존 테스트에 변경은 없었다.

### 2. 수락 조건과 설계 검토

| 조건 | 직접 확인한 결과 | 판정 |
|---|---|---|
| JAR 식별 및 환경 | 동일 회사·관리 계정·한국어와 별도 제한 계정, 새 H2, 두 JAR의 SHA256 및 base 535개와 번들 4개 일치 | PASS |
| 메뉴·GET·재진입 | 메뉴 POST 200, 세 GET 200, 초기 요청 기존 1·A2UI 0·표본 0 및 동시 기존 루트 1, 재선택 각 1회 | PASS |
| 소속 키·총건수 | 세 구현이 같은 6명에서 joboid05 적용 후 b18df99c8a86 한 건을 표시했다. 부서·소속·사용자·직무 키를 구분했다. | PASS |
| 빈 결과·해제·거부 | 정상 200·0행, 복구 6행, 해제 시 두 트리 6행·표본 0행. 제한 계정은 500과 거부 표시, 소속 요청과 데이터 UI 0건 | PASS |
| 복원·마스킹 | 기본 JAR의 두 구현과 표본 부재, JSON 2개와 가린 PNG 10개가 자체 검사와 일치했다. | PASS |
| Java 규칙 | 새 시험 메서드의 설명과 Palantir 포맷 보완 필요 | FAIL |

### 3. 검사와 회귀 비교

| 구분 | 실행 및 결과 | 증거 |
|---|---|---|
| HR | project-test e2e hr 1/1 통과, 누락 0 | 20261218-071941-3c21f2ce |
| 원래 A2UI 비교 | project-test e2e a2ui 종료 1, 실패 1·누락 1 | 20261218-072029-606dab8c. 기준 20261218-024304-4f1c2231과 같은 A2uiBrowserTest/2a3d502e2a81ad78, Java 67행 및 a2ui-e2e.cjs 436행에서 40개만 집계 |
| 분리 A2UI | 동일 검사에 기본 40개와 선택 21개를 제공해 1/1 통과 | BROWSER 61 [], 재기동·권한 회수 통과, 105.822초 |
| 실제 JAR | HrBaselineTest 1/1 통과, 89.626초 | run-10332044569569649551 |
| 문서와 품질 | 문서 231개·링크 7,591개 오류 0, stage 및 final은 NOT_APPLICABLE | 문서의 표 2개 및 명령 블록 2개 확인 |

### 4. 결함과 재검증

- DEF-01 · 낮음, 규칙상 차단. HrBaselineTest.java 22행의 @Test 바로 위에 업무 조건·입력 이유·기대 결과를 설명하는 메서드 Javadoc 누락.
- DEF-02 · 낮음, 규칙상 차단. 같은 파일에 Palantir 2.100.0 `--palantir --dry-run --set-exit-if-changed` 실행 시 종료 1. 32·35·47~52·60~61·83·87행 줄바꿈과 들여쓰기 차이 확인.

### 5. 추가 확인과 미검증 항목

중첩 WebUI 자산, 두 매핑, 응답과 표시, ID 및 캡처 일치를 대조했다. 500 변환 위치, 직접 API 인가, 다중 페이지와 운영 전환은 이 조회 기준의 범위 밖이다.

### 6. 회차 판정

- 검증 HEAD 675eef47e2a34fe4d7f1818122fe0f0db28e431e · 트리 c348c56ac445082fc273639a5e8ac794be5414cc
- 판정 FAIL

조회 동작은 재현했다. 두 Java 규칙 위반을 해소한 뒤 전체 변경을 다시 검증한다.

## 검증 2회차 · FINAL

### 1. 대상과 독립성

2026-12-18 07:31:04~07:38:20 KST. 동일 검증자가 최초 승인과 02:34 KST에 보관한 두 이슈 원문을 다시 확인하고 위 환경에서 전체 변경을 재검증했다. 1회차 이후 [HrBaselineTest.java](task_m0_322/HrBaselineTest.java)와 [2단계 보완 기록](task_m0_322_stage2.md)만 바뀌었다. 시작과 종료 시 커밋·트리·전체 차이 10파일, 599행 추가·1행 삭제가 같았다. `git diff --cached --quiet <트리>`, `git diff --quiet`, `git diff --check <기준> <트리>`는 모두 종료 0이고 미추적 파일은 없다. 기존 검사와 단언, 제품은 그대로다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항과 위치 | 독립 확인 결과 | 판정 |
|---|---|---|---|
| REQ-01 | 동일 조건과 자산, HrBaselineTest.java | 새 H2에서 동일 회사·관리 계정·ko-KR로 비교하고 거부는 별도 계정으로 확인했다. 두 JAR 해시가 문서와 일치하고 각각 base 535개와 JS 4개의 경로·내용 차이는 0개다. 선택 JAR에만 표본 리소스가 있었다. | PASS |
| REQ-02 | 메뉴와 재진입, [read.cjs](task_m0_322/read.cjs) | 메뉴 POST 200과 기존 트리 1개, 세 GET 200을 확인했다. 최초 소속 요청은 기존 1건, A2UI 0건, 표본 자체 0건과 함께 열린 기존 루트 1건이다. 재진입 후 부서 선택은 각각 1건이었다. | PASS |
| REQ-03 | 식별자·총건수, read.cjs 및 JSON | 연구소 deptoid0002의 소속 해시 02bd04507fe8, 04a6f035ea77, 0caad0d63cb0, 42b85c2886dc, 6f6b6999ed53, b18df99c8a86에서 joboid05 적용 후 마지막 1개가 남았다. 기존·A2UI의 서버 총건수, 표본 전체 목록 길이와 표시 행 수가 같았다. 부서·소속·사용자·직무의 키 구분도 문서와 일치했다. | PASS |
| REQ-04 | 빈 결과·해제·거부, read.cjs | HTTP 200·0행에서 검색 복구 후 6행이다. 두 트리 재클릭은 1건, 해제 시도는 0건·6행 유지다. 표본 해제는 0건·0행이다. 제한 계정은 세 경로 모두 HTTP 500과 거부 표시, 리디렉션·로그인 양식·그리드·표본·소속 요청 0건이다. | PASS |
| REQ-05 | 복귀·마스킹·문서 | 기본 JAR에서 표본 없이 기존·A2UI가 재현됐다. JSON 2개와 마스킹 PNG 10개를 대조했다. 문서의 표 2개·명령 블록 2개와 상호 링크를 확인했다. | PASS |

### 3. 검사와 회귀 비교

Gradle 명령은 `$check='aiworks/working/2026_12/task_m0_322'`, `$env:A2UI_E2E='true'`에서 실행했다.

| 구분 | 명령 | 종료 | 통과·실패·건너뜀·누락 | 근거 |
|---|---|---:|---|---|
| 필수 HR | `python -B project-test e2e hr --offline` | 0 | 1·0·0·0 | 20261218-073115-be02d971, NowBrowserTest/709f1176ea14b56c. 기준 20261218-024221-23ca15ba와 동일 |
| 비교용 원본 A2UI | `python -B project-test e2e a2ui --offline` | 1 | 0·1·0·1 | 20261218-073211-496eabaa, A2uiBrowserTest/2a3d502e2a81ad78. 기준 20261218-024304-4f1c2231과 동일 |
| 필수 격리 A2UI | `.\gradlew.bat --offline -I scripts/a2ui-domains.gradle -I "$check/routes.gradle" :now-mvc-server:now-admin-mvc-server:test --tests '*A2uiBrowserTest' --rerun` | 0 | 1·0·0·0 | exercisesAdminPagesInIsolatedBrowser(Path), 111.062초. BROWSER 61 [], 재기동·권한 회수 통과 |
| 필수 실제 JAR | `.\gradlew.bat --offline -I "$check/fixture.gradle" :now-mvc-server:now-admin-mvc-server:test --tests '*HrBaselineTest' --rerun` | 0 | 1·0·0·0 | compareReadPaths(Path), 100.102초. build/322/run-11077420493737144234 |
| 문서 | `python -B scripts/check-docs.py` | 0 | 231쪽·오류 0 | 링크 7,591개 |
| 도메인 | `python -B scripts/quality/waterfall.py` stage 및 final 각각 `--base 512b8f4fb1c60c458a1f4558d36254aac7f1531e --offline` | 0 | 대상 없음 | 모두 NOT_APPLICABLE |
| Java 규칙 | Palantir 2.100.0 `--palantir --dry-run --set-exit-if-changed` | 0 | 변경 없음 | HrBaselineTest.java |

HR과 원본 A2UI의 `build/test-evidence/<실행 ID>/summary.json`에서 기준과 달라진 내용은 커밋과 시간뿐이다. 원본 A2UI의 server.log는 바이트 단위로 동일했다. A2uiBrowserTest.java 67행의 AssertionFailedError와 화면 목록 누락도 같았다. 관리자 서버의 build/a2ui-browser.log에서 HR 조회와 메뉴 전환 후 a2ui-e2e.cjs 436행의 `routes.length >= 61` 실패를 확인했다. 기본 XML은 40건, 선택 XML은 21건이다. 격리 경로 build/322/all/now-mvc-server/now-admin-mvc-server/build/의 a2ui-browser.log와 a2ui-reopened.log로 61개와 재시작을 확인했다. 각 Gradle 실행 직후 관리자 서버의 build/test-results/test/TEST-*.xml에서 메서드와 오류·건너뜀을 확인했다.

### 4. 결함과 재검증

| 결함 | 결과 | 판정 |
|---|---|---|
| DEF-01 | HrBaselineTest.java 22~27행의 메서드 Javadoc에 업무 조건과 연구소 선택 이유, 기대 결과를 확인했다. | 해소 |
| DEF-02 | Palantir 종료 0, 변경 대상 없음. 1회차와 주석·공백을 제외한 Java 토큰 839개가 같았다. | 해소 |

### 5. 추가 검사와 잔여 위험

최신 결과 12개를 run-10332044569569649551 및 run-13092531360696536608과 각각 대조해 모두 바이트 단위로 일치했다. 원본 A2UI의 매핑 불일치와 두 트리의 행 잔존, 제한 계정의 HTTP 500은 기존 현상이다. 직접 API 인가, 500 변환 지점, 다중 페이지 및 운영 전환은 이번 조회 비교 범위에서 제외했다.

### 6. 회차 판정

- 검증 HEAD 7c88460a29f4622c3056c8707bfaccee7670a474 · 트리 5ad9e0c4738a7a299346a409f56db3e4d32e6dc3
- 판정 PASS

1회차의 두 결함을 해소했고 필수 검사가 통과했다. 비교용 회귀는 기준선과 동일해 새 회귀가 없다. 작업 주관자가 보고 기록 외 변경이 없는지 대조한 뒤 최종 승인을 요청한다.
