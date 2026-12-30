---
provider: github
project: NowOne/now-msa
issue: 232
milestone: m2
version: 2
risk: HIGH
status: TASK_PLAN_APPROVED
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_232_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #232 수행계획 v2 — Kakao OIDC 직접 생성·지연 초기화 회귀 검증

## 1. 작업 식별·현재 승인
- 공식 Issue: https://github.com/NowOne/now-msa/issues/232 (OPEN).
- 마일스톤: number 2 / V1.0.0 → `m2`. 브랜치: `local/task232`.
- 작업공간: `/Users/nowone/nowworks/wt/task232/now-msa`.
- 기준 커밋: `a6bcb90223efb84ba2aaa62778d2e7d761e1a175` (`local/devel`과 일치).
- 현재 단계: `STAGE_IMPLEMENTING`, Stage 1 완료, Stage 2 미완료·미커밋. 작업 유형: TEST / SECURITY / DOCUMENTATION, 위험도 HIGH.
- 수행계획 v1 및 Stage 1~3 Batch 사전일괄 승인과 구현계획 v1·소스 수정·검증·Stage별 로컬 커밋 승인은 기존 근거로 보존한다.
- 이번 최종 사용자 승인으로 Graphify 범위 확대·계획 v2 반영·남은 Stage 2~3 재개 승인을 확인했다. 분리 구현계획 v2도 같은 승인 범위에 반영한다.
- 승인 근거: 직전 `graphify-out/**` 범위 확대(HTML 제외), 계획 v2 반영 및 Stage 2~3 재개 요청에 대한 사용자 최종 명시 승인이다. 앞 타이포는 제외한다. 예산은 원래 시작 `2026-12-10T11:29:58+0900`, 만료 `2026-12-10T13:29:58+0900`을 유지하며 초기화·연장·대기시간 제외를 하지 않는다.

## 2. 공식 잔여 범위·조사 근거
- OWNER 확인: https://github.com/NowOne/now-msa/issues/232#issuecomment-7554986884
- Microsoft tenant·생성자 결함은 #237에서 해결됐다. #232의 잔여 작업은 실제 Kakao OIDC 직접 생성·지연 초기화 회귀 테스트 추가·실행과 근거 연결이다.
- `now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/impl/KakaoOIDCSnsAuthService.java:13-65`: 공개 생성자 4개가 최종 생성자로 위임하고 `super` 이후 `kakaoClientSend`를 설정한다. `:72-84`는 basic/post 인증을 선택한다.
- `now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java:117-143`: 생성자는 설정만 저장한다. `:171-205`, `:339-371`, `:435-496`에서 요청 시 discovery·검증기를 준비한다.
- 기존 `OidcTokenValidationTest:212-218`은 추상 기반 테스트 subclass의 초기화 순서를 검증하지만 실제 Kakao 클래스를 생성하지 않는다.
- 기존 `JwkCacheRotationTest:272-310`은 Google·Apple 실제 클래스를 포함한다. Kakao OAuth 프로필 테스트는 Kakao OIDC 회귀 증거를 대체하지 않는다.
- `MicrosoftOidcInitializationTest` 및 SNS 모듈·루트 Gradle 설정을 읽었다. SNS 테스트 모듈은 생성기 모듈에 의존하지 않으며 실제 실행 task graph는 Stage 1에서 재확인한다.

## 3. 최소 설계·수락 기준
1. production 변경 없이 신규 테스트 파일 1개만 추가한다. production·공유 fixture·빌드 설정 변경이 필요하면 `hold: BLOCKED`로 중단하고 재승인을 요청한다.
2. 실제 `new KakaoOIDCSnsAuthService(...)`를 사용한다. 서비스 subclass, 생성자 대역, private reflection으로 실제 생성 경로를 대체하지 않는다.
3. issuer를 직접 지정하는 8인자 생성자를 사용하고 basic/post를 각각 검증한다. 4인자 기본 issuer 생성자는 회귀 발생 시 실제 Kakao에 접속할 위험이 있어 실행 대상에서 제외한다. 6·7인자 생성자의 전수 조합 확대는 기본 범위에 넣지 않는다.
4. 생성 직후 discovery 요청 0건, 최초 `getAuthUrl` 이후 1건, 캐시 유효기간 내 후속 요청에서도 1건임을 확인한다. site·callback·client·scope·state·nonce의 설정 유지도 확인한다.
5. 별도 사례에서 `getAuthUrl` 없이 첫 `snsUserInfo`를 호출한다. 로컬 RSA 서명 토큰/JWKS로 실제 Nimbus 검증을 통과하고 두 번의 callback 결과 및 토큰 요청의 basic/post 전송 방식을 확인한다. discovery는 1회로 유지한다.
6. 잘못된 로컬 discovery 응답 사례에서 생성은 성공하고 최초 요청이 `CmException`으로 실패함을 확인한다. 실패 시점을 eager로 바꾸거나 실패를 성공으로 대체하지 않는다.
7. 요청 수·헤더·폼 본문을 관찰하는 작은 HTTP fixture는 신규 테스트 파일 내부에만 둔다. `127.0.0.1` 동적 포트, 유한 제한 시간, 자원 정리를 사용한다. 실제 SNS·DB·실제 비밀·전역 네트워크 설정 변경·sleep 기반 검증은 금지한다.
8. 기존 SNS 테스트의 실패·누락·skip 증가가 없고 신규 사례는 모두 실행·통과해야 한다. 예상 메서드 수가 아닌 JUnit XML의 실제 실행 건수와 사례 ID로 증명한다.

## 4. 제안 Stage·검증·커밋
| Stage | 수행 범위 | 완료 기준 |
|---|---|---|
| 1 | 승인·작업공간·task graph 재확인, 변경 전 모듈 테스트·포맷 기준선 산출 | V1/V2/V5 성공, XML의 클래스별 tests/failures/errors/skipped·사례 ID와 명령/종료 코드 기록, stage1 보고·커밋 |
| 2 | 신규 Kakao 회귀 테스트 추가, 실제 생성·최초/후속 요청·basic/post·지연 실패 검증 | V3/V4/V5 성공, 소스 변경 후 V6 수행 및 허용 경로 확인, 테스트와 stage2 보고 커밋 |
| 3 | SNS 모듈 전체 재실행·기준선 비교·독립 리뷰 | V2/V5 성공, 신규 실패·기존 사례 누락 0, stage3 보고·커밋 후 승인 처리, 최종 보고 초안·todo 갱신 커밋 |

- Stage 1은 완료했다. Stage 2는 미완료·미커밋이며 이번 최종 사용자 승인으로 Graphify 범위 확대·v2 반영·남은 Stage 2~3 재개를 확인했다.
- Stage 1 기준선은 7클래스 138건, failures/errors/skipped 0이다. #237의 과거 통과 건수를 이번 기준선으로 복사하지 않았다.
- Stage 1 기준선이 실패하면 우회·수정하지 않고 중단한다. 이후에도 각 필수 명령 종료 코드 0, 신규 실패 0, 회귀 증가 0을 요구한다.
- 성공 Stage 커밋·검증·범위·예산 조건을 모두 충족해야 다음 Stage로 진행한다. Stage 커밋 3개와 최종 문서 커밋 1개를 기본으로 하되 상한 6개를 넘지 않는다.

## 5. 허용 파일 목록
기존 승인 범위에 v2 계획 2개와 HTML을 제외한 Graphify 출력 범위를 반영한다. 나머지 소스·테스트 범위는 동일하다.
- `aiworks/plans/2026_12/task_m2_232.md`
- `aiworks/plans/2026_12/task_m2_232_v2.md`
- `aiworks/plans/2026_12/task_m2_232_impl_v2.md`
- `aiworks/todos/2026_12/todo_20261210.md`
- `.scratch/workflow/state/task_github_232.md`
- `aiworks/plans/2026_12/task_m2_232_impl.md`
- `aiworks/working/2026_12/task_m2_232_stage1.md`
- `aiworks/working/2026_12/task_m2_232_stage2.md`
- `aiworks/working/2026_12/task_m2_232_stage3.md`
- `aiworks/report/2026_12/task_m2_232_report.md`
- `now-cm/now-cm-sns/src/test/java/com/nowone/cm/sns/service/impl/KakaoOidcInitializationTest.java`
- `graphify-out/**`

HTML 생성·갱신 금지. 비HTML Graphify 산출물 생성·갱신 및 실행 중 생성한 cache/lock 정리 허용; Git ignore와 커밋 제외 유지.

Gradle의 `.gradle/`·대상 `build/`는 검증 부산물이며 소스 변경·커밋 대상이 아니다. 상태·Graphify 경로는 현재 Git ignore 대상이므로 강제 추가하지 않는다. 예상 밖 파일 출력·변경이 필요하면 중단한다.

## 6. 승인 후 실행할 정확한 검증 명령
아래 명령을 유지한다. Stage 1 V1/V2/V5와 Stage 2 V3/V4/V5는 실행 완료했으며 V6와 Stage 3은 재개 범위다. cwd는 위 작업공간이다.
- V1: `./gradlew --offline :now-cm:now-cm-sns:test --dry-run`
- V2: `./gradlew --offline :now-cm:now-cm-sns:test --rerun-tasks`
- V3: `./gradlew --offline :now-cm:now-cm-sns:compileTestJava`
- V4: `./gradlew --offline :now-cm:now-cm-sns:test --tests 'com.nowone.cm.sns.service.impl.KakaoOidcInitializationTest' --rerun-tasks`
- V5: `./gradlew --offline :now-cm:now-cm-sns:spotlessCheck`
- V6: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`
- 각 Stage에서 `git diff --check`, `git diff --cached --check`, `git status --short --untracked-files=all`로 확인하고 §5와 대조한다.
- XML 근거: `now-cm/now-cm-sns/build/test-results/test/TEST-*.xml`. 다음 실행으로 덮어쓰기 전에 기준선 요약을 stage1 보고서에 남긴다.
- Gradle 배포본·의존성·JDK가 로컬에 없으면 다운로드하지 않고 중단한다. V1에 GenTest나 승인 밖 부작용 task가 있으면 실행하지 않는다.
- Graphify 실패·사용 불가는 원인과 미수행 범위를 명시하고 AGENTS의 직접 탐색 대체 규칙을 따른다. 추가 네트워크·§5 밖 출력 경로가 필요하면 재승인 전 실행하지 않는다.

## 7. 필수 문서·Skill·현재 조사 결과
- 읽음: 루트/now-cm AGENTS, architecture의 관련 계층·계약, source-generation-workflow, GLOSSARY-MAP, 거시 구조 요약, Hyper-Waterfall 및 batch/state/WSM, Skill Router 및 routing/risk/mapping 문서.
- Hyper-Waterfall·Skill Router는 실제 파일을 읽어 승인 게이트·HIGH 분류에 적용했다. java-coding-standards도 읽었으며 후속 테스트에 명시 타입·상세 한국어 설명·기존 Palantir 포맷을 적용할 계획이다.
- tdd·diagnosing-bugs·code-review는 실행 환경에 노출된 설치 Skill이지만 이번 문서 조사에서는 실행하지 않았다. 후속 구현·최종 검토 단계에서 필요 시 적용한다. 기존 동작의 회귀 증명 작업으로 production을 일부러 깨뜨리는 RED 단계는 두지 않는다.
- 누락: `now-cm/GLOSSARY.md`, `now-cm/now-cm-sns/GLOSSARY.md` 및 지도에 지정된 관련 루트 glossary. 명확한 기존 소스 계약으로 조사했으며 이번 작업에서 glossary를 신설하지 않는다.
- 엔티티·DBML·UI 변경 없음. GenTest·루트 test/build·서버 테스트·spotlessApply는 실행하지 않는다.
- 조사 당시 `graphify-out/graph.json` 없음: query 미실행, 직접 소스 탐색으로 대체. Graphify 실행 파일은 존재하지만 갱신은 미실행이다.
- 조사 시 `git diff --check`·`git diff --cached --check` 종료 코드 0, 작업 트리는 깨끗했다. 이는 아직 저장하지 않은 문서의 검증 결과가 아니다.

## 8. 중단·롤백·승인 요청
- Stage 1 진입부터 사용자 지정 예산 120분/30파일/6커밋을 적용한다. Graphify 파일 수 제외 규약은 batch 문서를 따른다.
- 검증 실패, 범위 초과, 미결 설계, 예산 초과, 파괴적 조작, 외부 연동 필요, 사용자 변경 충돌 시 즉시 `hold: BLOCKED`. 미완료 Stage는 커밋하지 않고 마지막 성공 커밋과 중단 사유를 남긴다.
- 롤백 단위는 Stage 커밋이다. 필요 시 별도 승인 후 해당 작업의 커밋만 역순 revert한다. 자동 reset/clean·파일 삭제·브랜치 삭제는 하지 않는다.
- 원본 저장소·다른 worktree 변경, Issue 조작, push/merge, 운영 접근, 의존성 변경 및 승인 밖 자동 포맷은 금지한다.
- 근거 연결은 로컬 Stage/최종 보고서에서 공식 Issue·OWNER comment·실행 명령·실제 테스트 수·커밋을 연결하는 것으로 한정한다. Issue 코멘트는 작성하지 않는다.
- **이 작업은 Batch 모드로 진행된다 — Stage 1~3 사전일괄 승인을 유지하며 이번 최종 사용자 승인으로 Graphify 범위 확대·계획 v2 반영·남은 Stage 2~3 재개를 확인했다.**
- 구현계획·소스 수정 승인은 기존 근거 및 이번 v2 승인 범위로 유지한다. 최종 승인·통합·Issue 종료는 별도다.
