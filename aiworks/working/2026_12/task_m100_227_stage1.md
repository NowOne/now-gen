# Stage 1 완료보고서 — #227 JWT Base64URL·파싱 오류 경계

> **완료 검증: 테스트13/13·포맷 검사·Graphify 모두 종료 0.** 이전 중단과 재개 승인 근거를 보존한다. 이 보고서는 Stage 1 소스·테스트와 같은 로컬 커밋에 포함한다.

- 실제 실행일: 2026-12-09 KST.
- Issue: [GitHub NowOne/now-msa #227](https://github.com/NowOne/now-msa/issues/227), V1.0.0 / m100.
- 브랜치: `local/task227`, Worktree `D:/now_works/wt/task227/now-msa`.
- 시작 HEAD: `b76c7adffe63f185342d8f72666e294dab2408ee`.
- 상태: STAGE_REVIEW_PENDING / stage=1 / hold=NONE. 검증·정적 대조·허용 경로 확인을 마쳤다. 로컬 Stage 커밋 생성 후 사전 Batch 승인 조건을 대조해 Stage 2로 전이한다.
- 승인 근거: 사용자 “수행계획서 v1을 batch 모드로 승인” 및 구현계획·소스/검증/커밋 승인 요청에 대한 “승인”.
- Batch 착수: 2026-12-09T00:16:32+09:00, 예산 120분/30파일/6커밋.

## 1. 목표와 수정 범위

J01과 J05의 compact 파싱 부분을 다룬다. JWT 모듈의 `DefaultJwtTokenGenerator`, `JwtTokenGenerator`, 기존 `JwtTokenGeneratorTest`만 편집 대상으로 위임했다. JWKS·exp/nbf/provider 클레임 의미는 이 단계 대상이 아니며 후속 Stage 책임이다.

Java 코딩 표준(명시 타입·생성자 이름·인터페이스 설명·테스트 주석·Palantir)을 적용한다. 문서·승인·검증·커밋은 오케스트레이터 소유다.

## 2. 변경 전 기준선

| 실행 명령 | 종료 코드 | 결과·근거 |
|---|---:|---|
| `./gradlew.bat :now-cm:now-cm-token-jwt:build --dry-run --offline --console=plain` | 0 | 작업 그래프에 JWT 테스트 외 생성/게시/운영 태스크 없음. `build/reports/task227/build-dryrun.log` |
| `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --dry-run --offline --console=plain` | 0 | 안전한 대상 태스크 확인. `build/reports/task227/baseline-test-dryrun.log` |
| `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain` | 0 | **6/6 통과**, 실패/오류/skip 0. `build/reports/task227/baseline-test.log` |

기준선 XML:

- 보존 사본: `build/reports/task227/baseline-xml/TEST-com.nowone.cm.token.jwt.JwtTokenGeneratorTest.xml`
- timestamp: `2026-12-08T15:19:10.139Z`(2026-12-09 KST)
- SHA-256: `CBF82FC195991425C8FDF08740B911C3C31AAA20988C434E4E57E44659D34313`

Gradle deprecation/native access, CDS, SLF4J NOP 경고는 있었지만 기준선 실패는 없었다. 운영 키·DB·외부 서비스·소스 생성 테스트는 사용하지 않았다.

## 3. 구현 후 검증·검토

첫 편집 결과에서 정확한 compact 형식·세 위치의 Base64URL 문자 검사, 조회 API 오류 코드, RSA 키 설정/서명 길이 검사, provider 원 예외 전파 및 기존 여섯 회귀 보존을 diff로 확인했다.

정적 대조 중 JSON 객체 모양 확인을 위한 Object.class 파싱만으로는 기존 Map 파서의 중복 키 거부를 유지하지 못할 수 있음을 발견했다. 검증 명령 실행 전에 같은 편집 담당에게 최종 Map 복원 경로와 중복 키 fixture 보완을 요청했다. 새 설계나 검증 실패 후 자동 수리가 아니라 승인된 D2 계약의 누락 보완이다.

| 실행 명령/검토 | 종료 코드·상태 | 근거 |
|---|---|---|
| `./gradlew.bat :now-cm:now-cm-token-jwt:spotlessJava --offline --console=plain` | 0 | 소스 비변경 포맷 준비. `build/reports/task227/stage1-format-preparation.log`; build/spotless-clean 출력과 지정 3파일 차이 없음. spotlessApply는 미실행 |
| `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain` | **1, FAIL** | **13개 중 12개 통과·1개 실패**, 오류/skip 0. `build/reports/task227/stage1-test.log` |
| Stage 1 `spotlessCheck` | NOT_RUN | 위 테스트 실패 시 명령 순서를 즉시 중단하여 검사 로그도 생성하지 않음 |
| 독립 코드 대조 | CANCELLED | 읽기 전용 검토 세션을 검증 실패 직후 중단. 완료 리뷰 증거로 사용하지 않음 |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | **1, CANCELLED** | 병행 중이던 AST 갱신을 테스트 실패 후 중단. 3,719파일 AST 진행 로그와 SQL 파서 누락/부분 추출 경고 있음. 성공한 그래프 갱신으로 보지 않음. `build/reports/task227/stage1-graphify.log` |

실패 XML은 `build/reports/task227/stage1-failed-xml/TEST-com.nowone.cm.token.jwt.JwtTokenGeneratorTest.xml`로 보존했다. timestamp `2026-12-08T15:26:38.224Z`, SHA-256 `70D96135B87EBC1428CAD8E4A85C2C25761DD7B2F62DE149F832BF5B944DAD2B`.

### 실패 원인·판단 범위

`JwtTokenGeneratorTest.readsUrlSafeUnicodeHeaderAndPayload`의 141행에서 “헤더와 payload에 실제 '-'가 필요하다” assertion이 실패했다. 새 fixture는 U+FFFF를 세 번 반복하면 헤더·payload 양쪽에 '-'와 '_'가 모두 나타난다고 가정했다. Base64URL 출력 문자는 JSON 내 UTF-8 바이트 위치에 따라 달라지므로 반복만으로 두 문자 동시 존재가 보장되지 않는다.

확정된 사실은 **fixture의 '-' 존재 사전조건 실패**다. getter/validate 결과를 검사하기 전 실패했으므로 이 사례의 제품 파싱 성공/실패를 판정할 수 없다. 기존 여섯 회귀와 다른 신규 여섯 테스트는 통과했지만 Stage 1 전체 성공을 뜻하지 않는다.

재개 시 최소 수정 후보는 각 세그먼트에 '-' 또는 '_'가 실제로 있다는 조건을 검사하거나, 바이트 정렬을 명시적으로 제어한 별도 fixture로 두 문자를 각각 검증하는 것이다. URL-safe 전용 문자가 전혀 없는 ASCII fixture로 약화하지 않는다. **아직 수정·추가 실행하지 않았다.**

## 4. 첫 중단 당시 미해결·다음 단계(이력)

- Stage 1 미완료, 신규 커밋 0개. 소스·문서의 미커밋 변경을 유지하며 자동 삭제·되돌리기하지 않았다. 성공 Stage가 아직 없으므로 보존할 성공 Stage 커밋은 없고 시작 HEAD를 유지한다.
- 재개에 필요한 승인: 지정 Java 3파일 CRLF 정규화, 관련 테스트/포맷·Graphify 재검증 및 기존 범위 내 Stage 1~3 Batch 재개. 실패 이후 실행 권한을 추정하지 않는다.
- Stage 2·3과 최종 build는 미실행이다.
- 최종 승인·통합·Issue 종료는 별도다.

## 5. 첫 재개 실행과 두 번째 중단

00:31 사용자의 “승인”으로 fixture 보완·재검증·Batch 재개를 허용받았다. ASCII 접두 길이 0/1/2의 세 정렬을 사용하고, 각 세그먼트의 URL-safe 문자 존재 및 전체 fixture에서 '-'/'_' 각각의 실제 관측을 유지했다. 조회·payload 우선·validate assertion은 삭제하지 않았다.

| 항목 | 결과 |
|---|---|
| Stage 1 기존 지정 test 명령 재실행 | 종료 0, **13/13 통과**, 실패/오류/skip 0. `build/reports/task227/stage1-resume-test.log` |
| `./gradlew.bat :now-cm:now-cm-token-jwt:spotlessCheck --offline --console=plain` | **종료 1**, `spotlessJavaCheck FAILED`. `build/reports/task227/stage1-resume-spotless.log` |
| 독립 main/interface 정적 대조 | 승인된 Stage 1 계약 위반 없음. 테스트 코드는 부모가 검증 |
| 병행 Graphify update | 포맷 실패 후 중단, 종료 1. 성공 증거 아님 |

XML은 `build/reports/task227/stage1-resume-xml/TEST-com.nowone.cm.token.jwt.JwtTokenGeneratorTest.xml`에 보존했다. timestamp `2026-12-08T15:33:01.979Z`, SHA-256 `32BD4ABD6136DC422139C944ABF89A9093D3D041F287B9B267D8F722B1E19546`.

### 포맷 실패 진단(소스 비변경)

| 지정 파일 | 원문 CRLF / LF 단독 | 포맷 결과 CRLF / LF 단독 | 줄바꿈을 제외한 내용 |
|---|---:|---:|---|
| JwtTokenGenerator.java | 30 / 23 | 53 / 0 | 동일 |
| DefaultJwtTokenGenerator.java | 273 / 74 | 347 / 0 | 동일 |
| JwtTokenGeneratorTest.java | 136 / 194 | 330 / 0 | 동일 |

원인은 편집 후 CRLF/LF 혼재이며 포맷 출력은 CRLF를 요구했다. 앞선 `git diff --no-index`의 “차이 없음”은 Git의 줄바꿈 정규화가 작용하여 바이트 동일성을 입증하지 못했다. 이번에는 파일 원문을 읽어 줄바꿈 수와 정규화 후 문자열의 완전 일치를 별도로 확인했다.

줄바꿈 수정·검증 재시도는 하지 않았다. 재개 시 코드·주석·설정 의미 변경 없이 지정 3파일만 정규화하는 최소 수정이 필요하다.

## 6. 두 번째 재개 실행

00:37 사용자의 “승인”으로 지정 3파일 줄바꿈 정규화·재검증·기존 Batch 재개를 허용받았다. 포맷 출력과 줄바꿈 외 내용의 완전 일치를 먼저 검사한 뒤 해당 출력만 지정 3파일에 반영했다. 설정이나 범위 밖 소스는 수정하지 않았다.

| 항목 | 결과 |
|---|---|
| 동일 지정 test 명령 재실행 | 종료 0, **13/13 통과**, 실패/오류/skip 0. `build/reports/task227/stage1-crlf-test.log` |
| 동일 spotlessCheck 명령 | **종료 0**, `build/reports/task227/stage1-crlf-spotless.log` |
| main/interface 독립 정적 대조 | 이전 재개 검토에서 계약 위반 없음. 이후 변경은 줄바꿈뿐이므로 해당 근거 유지 |
| Graphify update | **종료 0**, graph.json/GRAPH_REPORT.md 갱신. `build/reports/task227/stage1-crlf-graphify.log` |

최종 Stage 1 XML: `build/reports/task227/stage1-crlf-xml/TEST-com.nowone.cm.token.jwt.JwtTokenGeneratorTest.xml`, timestamp `2026-12-08T15:38:49.966Z`, SHA-256 `DAF65ED1408CC12EE4594A13BD847FAEB309DC76C02D734700B13F748F4A377A`.

## 7. 완료 판정·다음 단계

변경 전 6개와 신규 7개가 모두 통과했고 포맷·diff 검사도 통과했다. 독립 main/interface 정적 검토에서 Stage 1 계약 위반은 발견되지 않았다. 미검증 입력의 성공을 추정하지 않고 현재 회귀 범위를 근거로 Stage 1을 마감한다.

Graphify는 44,215노드·106,595엣지·2,243커뮤니티를 기록했고 HTML은 생성하지 않았다. SQL 파서 미설치 17파일, 구문 부분 추출 180파일, 심볼 미추출 236파일 경고가 있어 그래프 완전성을 보장하지 않는다. 의존성 설치·범위 밖 소스 수정은 하지 않았다.

승인된 수행/구현계획·TODO #227 행, 지정 Java 3파일 및 이 보고서만 Stage 1 커밋에 포함한다. 최종 결과보고서는 이번 커밋에 포함하지 않는다. 커밋 식별자는 WSM과 후속 보고서에 기록한다.

자동 전이 근거는 수행계획 v1 §4의 명시적 Batch 승인과 두 차례 실패에 대한 사용자 재개 승인이다. Stage 2는 JWK 복원·표준 봉투·unsigned 표현만 다루며 Stage 3 클레임 의미는 아직 미완료다. 최종 결과·통합·Issue 종료 승인은 별도다.
