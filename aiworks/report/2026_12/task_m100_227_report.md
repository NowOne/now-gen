# 최종 결과보고서 v1 — #227 JWT/JWKS 품질 개선

> **최종 대상 모듈 build 및 테스트61/61·포맷·패키징 통과.**
> **Stage 1~3 구현·검증·로컬 커밋 및 최종 결과 승인 완료.** 이 보고서와 TODO 갱신을 승인된 로컬 문서 커밋에 포함한다. 통합·Issue 종료는 미실행이다.

## 1. 작업·승인·Git 기준

- 작성일: 2026-12-09 KST.
- 공식 작업: [GitHub NowOne/now-msa #227](https://github.com/NowOne/now-msa/issues/227), OPEN, 담당 NowOne.
- 마일스톤: V1.0.0(GitHub 번호2), 저장소 식별자 m100.
- 작업공간: `D:/now_works/wt/task227/now-msa`, 브랜치 `local/task227`.
- 분기 기준: `b76c7adffe63f185342d8f72666e294dab2408ee`의 local/devel.
- 원 평가 기준: `02610cd14a31403d9f2b553656447df205721707`, 당시 잠정68/100·FAIL. **이번 작업은 원 점수의 재평가가 아니라 #227 수락 조건 구현·검증이다.**
- 수행계획 v1을 Batch 모드로 승인받고, 별도 구현계획·소스/검증/Stage 1~3 로컬 커밋 승인을 확인한 뒤 실행했다.
- 두 차례 Stage 1 실패는 즉시 중단했고 각각 사용자 재개 승인 뒤에만 수정·재실행했다(§7).
- 모드: BATCH, 위험도 HIGH / Full. 실행 시작: 2026-12-09T00:16:32+09:00.
- 현재 상태: FINAL_APPROVED / hold=NONE. Stage 3 종료 HEAD: `9f55c1ca245f29e617c6bcc7ffd3308175264488`.
- 최종 승인: 2026-12-09T01:13:43+09:00, 최종 결과 및 보고서·TODO 2파일의 로컬 커밋 승인 여부를 명시한 질문에 사용자 “승인” 확인. merge/push·Issue 종료는 승인 범위에서 제외했다.

승인 문서:

- [수행계획서 v1](../../plans/2026_12/task_m100_227.md), SHA-256 `83DF0D54E73FD7433DD8C2B4249FF005131715A6DC8EABDF09B490B16B518033`
- [구현계획서 v1](../../plans/2026_12/task_m100_227_impl.md), SHA-256 `A3C20E1C7A29C154F20E589F2CD1BC906199624895C6CF50C5FB307842039359`

계획서는 승인 당시 내용·상태 문구를 보존했다. 현재 진행 상태는 WSM과 단계/최종 보고서에서 관리한다.

## 2. 개선 결과와 수락 조건 대응

아래 코드는 저장소 루트의 `now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/` 기준이다.

| 평가 ID | 적용 내용·핵심 위치 | 확인 근거 |
|---|---|---|
| J01 | `impl/DefaultJwtTokenGenerator.java:59,81`의 UTF-8/Base64URL 객체 파싱과 공유 compact 형식 검사 | 헤더·payload의 실제 '-'/'_'와 세 바이트 정렬을 확인한 뒤 조회·검증 성공 |
| J02 | `dto/JwtKey.java:125,237`의 독립 가변 복원 후 최종 불변화 | 단일/다중/빈 keys 복원, Builder 재사용·합성·중복·metadata 유지, 반환 컬렉션 격리 |
| J03 | `JwtKey.java:187,311`의 표준 keys 봉투·unsigned RSA 정수 출력 | 표준 왕복·독립 고정 공개 바이트 벡터·실제 RSA2048 n의 선행 부호 0 제거 |
| J04 | `DefaultJwtTokenGenerator.java:230,247,330`의 payload exp/nbf 전용 검사 | 헤더 exp만 있는 토큰 거부, nbf 미래/현재/과거, exp 동시각 만료·소수·Long 범위·overflow 방지 |
| J05 | 파싱 오류/키 설정/provider 장애 경계와 `checkValidProvider:304`의 null 선단락 | 양 throwError 모드의 오류 코드·provider 원 예외 동일성·digest 미호출·서명 선행 검증 |
| J06 | 기존 회귀 보존 및 신규 JwtKeyTest/JwtValidationContractTest/JwtSignatureContractTest | 네 테스트 클래스 총61개 성공, 실제 RS/PS 6종×JDK/BC 4방향24사례 |

J01~J06은 승인된 테스트·계약 범위에서 구현·검증했다. 모든 JWT 용도·실제 운영 보안 전체를 인증하거나 원 평가를 자동으로 PASS/만점으로 재분류한 것은 아니다.

## 3. 변경 범위와 호환성

변경/추가한 Java 파일은 8개다.

| 분류 | 경로(모두 대상 모듈 내부) |
|---|---|
| 구현·공개 계약 | `src/main/java/com/nowone/cm/token/jwt/impl/DefaultJwtTokenGenerator.java` |
| 공개 설명 | `src/main/java/com/nowone/cm/token/jwt/JwtTokenGenerator.java` |
| 단위 설명 | `src/main/java/com/nowone/cm/token/jwt/constant/JwtConst.java` |
| JWKS | `src/main/java/com/nowone/cm/token/jwt/dto/JwtKey.java` |
| 기존 회귀 확장 | `src/test/java/com/nowone/cm/token/jwt/JwtTokenGeneratorTest.java` |
| 신규 JWK 계약 | `src/test/java/com/nowone/cm/token/jwt/JwtKeyTest.java` |
| 신규 시간/provider 계약 | `src/test/java/com/nowone/cm/token/jwt/JwtValidationContractTest.java` |
| 신규 JDK/BC 서명 계약 | `src/test/java/com/nowone/cm/token/jwt/JwtSignatureContractTest.java` |

계획2개·TODO #227 행·단계보고3개·이 최종보고까지 총15개 허용 경로 안이다. `.scratch/workflow/state/task_github_227.md`와 build/Graphify 산출물은 Git 무시 경로다.

호환성 주의:

1. **JWKS 문자열 출력은 배열에서 `{"keys":[...]}`로 정정됐다.** 외부 배열 소비자는 전환이 필요하며 자동 배열 폴백·데이터 이관은 없다. getJwkList 목록 API는 유지했다.
2. compact 입력은 정확한 비어 있지 않은 3세그먼트와 패딩 없는 URL-safe 문자만 허용한다. 패딩·일반 Base64 문자·잘못된 JSON을 느슨하게 받아주지 않는다.
3. validate의 exp는 payload에 필수이고 nbf가 있으면 검사한다. 허용 오차0, `now >= exp` 만료, `now == nbf` 활성이다. generate는 임의 payload 서명 기능으로 유지한다.
4. 수치 정밀도는 기존 JsonUtil의 LONG_OR_DOUBLE 복원 수준이다. 원문 JSON 임의 정밀도를 새로 보장하지 않는다.
5. public/protected 시그니처는 유지하지만 검증은 getData 병합이나 protected long 만료 wrapper에 의존하지 않고 payload/private 수치 경로를 쓴다. 외부 subclass 확장 기대는 확인이 필요하다.
6. iss/aud/iat의 업무 의미·replay·키 회전·시각 동기화는 상위 책임이다. 운영 소비자의 정책을 자동 대체하지 않는다.

다른 도메인/crypto/cmm/client 소스·Gradle·버전·DBML·UI·운영 설정·원본 평가 보고서는 수정하지 않았다. 원본 저장소의 미커밋 평가 보고서도 Worktree로 반입하지 않았다.

## 4. 빌드·테스트·산출물

모든 Gradle 명령은 Worktree 루트에서 offline으로 실행했다. 최초 dry-run으로 생성 테스트·게시·외부 상태 변경 태스크가 없음을 확인했다.

| 단계 | 실제 명령 | 종료 코드·결과 |
|---|---|---|
| 작업 그래프 | `./gradlew.bat :now-cm:now-cm-token-jwt:build --dry-run --offline --console=plain` | 0 |
| 변경 전 기준선 | `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain` | 0, 6/6 |
| Stage 1 최종 | 위 동일 지정 test 명령 및 `:now-cm:now-cm-token-jwt:spotlessCheck --offline --console=plain` | 각각0, 13/13·포맷 성공 |
| Stage 2 | `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --rerun-tasks --offline --console=plain` | 0, 24/24; 별도 spotlessCheck도0 |
| Stage 3 집중 | `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest --rerun-tasks --offline --console=plain` | 0, 37/37 |
| **정착 상태 최종 모듈 build** | `./gradlew.bat :now-cm:now-cm-token-jwt:build --rerun-tasks --offline --console=plain` | **0, 61/61, 컴파일·포맷·JAR/source JAR 성공, 15 actionable tasks 실행** |
| 패키지 내용 | `jar tf now-cm/now-cm-token-jwt/build/libs/now-cm-token-jwt-1.0.0-SNAPSHOT.jar` 및 같은 경로 sources JAR | 각각0, 운영 클래스/소스 존재·테스트 fixture 미포함 |

각 신규 테스트 조합도 dry-run 뒤 실행했다. 표의 수치는 실행별 합계로 서로 중복되며 최종 고유 JUnit 사례 수는61이다. 라인 커버리지 수치는 측정하지 않았다. 실제 키·토큰 원문·개인정보를 로그에 출력하지 않았다.

최종 XML은 `build/reports/task227/final-xml/TEST-com.nowone.cm.token.jwt.{클래스}.xml`에 보존했다.

| 클래스 | tests / 실패·오류·skip | timestamp(UTC) | SHA-256 |
|---|---|---|---|
| JwtKeyTest | 11 / 0·0·0 | 2026-12-08T16:03:11.147Z | `7B640D70073CCD8F11C35E88510DC58F83474940AA1403B837221BDADF1E3337` |
| JwtSignatureContractTest | 24 / 0·0·0 | 2026-12-08T16:03:13.849Z | `ADE1AAA034B3D2C93834490927FAEE19F64EA82946D6BB27E549CFEA949EC8C2` |
| JwtTokenGeneratorTest | 13 / 0·0·0 | 2026-12-08T16:03:16.062Z | `DF422326B8B8C89AB196E24B33449CE3DFB4D92241865ED6235DA2C7287291C7` |
| JwtValidationContractTest | 13 / 0·0·0 | 2026-12-08T16:03:17.246Z | `97678D856EE0B594DAA1FED8F5A524B2E97D2F426FE6BC0AA72BB5654E68A95D` |

JAR SHA-256: `95A9171316498A6F4CC12C99D18FA0544A49BF7C8F5FEED56500DEB5D34EF9DA`, sources JAR: `FB27017CDB8B1EB1F31191C1F1B3C1585ADB6C056694606226ED1DFD390CD6AC`.

로그·XML·JAR 목록·최종 소스 해시는 `build/reports/task227/`에 보존했다.

## 5. 독립 검토·Graphify·검증 한계

Stage 1 main/interface, Stage 2 JWKS, Stage 3 시간/provider/서명 계약에 각각 읽기 전용 독립 정적 대조를 수행했고 승인 범위의 위반은 발견되지 않았다. 리뷰 요약만 신뢰하지 않고 실제 diff·소스·테스트·실행/XML·산출물을 오케스트레이터가 대조했다. 코드 작성자는 검증/커밋을 실행하지 않았다.

`$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`를 각 Stage에 실행했고 완료 실행은 모두 종료0이었다. 최종 그래프는 44,286노드·107,000엣지·2,254커뮤니티이며 HTML은 생성하지 않았다.

Graphify에는 SQL 파서 누락17파일·부분 구문180파일·심볼 미추출236파일·커뮤니티 이름 변경 안내가 있다. 그래프 완전성이나 모든 이름의 최신성을 보장하지 않으며 추가 설치/LLM labeling은 하지 않았다. 소스/실행 결과를 주 근거로 사용한다.

미검증/범위 밖:

- 운영 발급자/수신자 신뢰 정책, 실제 서비스 E2E·클러스터 시계 오차·키 회전·외부 라이브러리 소비자 전환.
- 실제 운영/HSM/다른 provider 소유 키의 destroy·수명. 합성 JDK RSA 키를 JDK·BC 연산에 반복 사용한 결과만 확인했다. 공통 키 소유권 계약은 변경하지 않았다.
- 성능 부하·입력 크기 상한·의존성 CVE/SCA·모든 RFC 입력 코퍼스·라인 커버리지.
- 루트 전체 build/test·GenTest·DB/운영 서버·배포/게시. 명령 안전성을 위해 의도적으로 실행하지 않았다.

JDK native access/CDS·Gradle deprecation·SLF4J NOP 경고는 있었으며 최종 실행 실패와 구별했다.

## 6. 단계별 기록·커밋·자동 승인

| Stage | 결과/근거 | 로컬 커밋 |
|---|---|---|
| 1 | [완료보고서](../../working/2026_12/task_m100_227_stage1.md), 13/13·포맷/Graphify0 | `3af80bde48c258312d43f5d0a658b5faa76efea2` |
| 2 | [완료보고서](../../working/2026_12/task_m100_227_stage2.md), 24/24·포맷/Graphify0 | `5da9942518c86c184831473541c683f4366e7bf4` |
| 3 | [완료보고서](../../working/2026_12/task_m100_227_stage3.md), 집중37/37·누적61/61·포맷/패키징/Graphify0 | `9f55c1ca245f29e617c6bcc7ffd3308175264488` |

자동 완료 승인은 실제 성공 gate·허용 경로·해당 Stage 커밋을 확인한 단계에만 부여했다. 출처는 **사전 일괄 승인(수행계획서 v1 §4)**과 사용자 실행/재개 승인이다. **자동 완료 승인 Stage는1~3**, 직접 승인받은 항목은 수행계획·구현계획/실행권한 및 두 번의 재개다.

실행 예산은 초기 00:16:32부터 120분·30파일·6커밋이며 중단/재개로 초기화하지 않았다. 최종 문서 커밋은 Stage 커밋과 구별하여 별도 승인받는다. 최종 승인 전 push/merge·Issue 조작·브랜치/Worktree 삭제를 하지 않는다.

Stage 실행 종료는 2026-12-09T01:10:24+09:00으로 초기 착수부터 약54분, 허용 경로15개, Stage 커밋3개다. 실행 예산 안에서 마쳤으며 최종 승인 대기 시간은 Stage 연속 실행 시간이 아니다.

## 7. 중단·재개 이력 보존

1. **00:27 신규 Unicode fixture 실패:** 테스트12/13·종료1. U+FFFF 반복만으로 헤더/payload 모두에 '-'가 나타난다고 가정한 사전조건이 실패했다. 즉시 중단, 미완료 커밋/자동 수리 없음.
2. **00:31 사용자 재개 승인:** ASCII 접두0/1/2의 세 정렬을 사용하고 각 세그먼트의 URL-safe 문자와 두 문자 전체 관측·조회/검증 assertion을 유지했다. 재검증13/13 성공.
3. **00:33 포맷 실패:** 테스트는 성공했지만 지정 Java 3파일 CRLF/LF 혼재로 spotlessCheck 종료1. 줄바꿈 외 내용 동일을 확인하고 즉시 중단했다.
4. **00:37 사용자 재개 승인:** 지정 3파일만 줄바꿈 정규화 후 테스트13/13·포맷·Graphify 종료0. 이후 같은 문제를 방지하도록 허용 파일 한정 포맷 준비·실제 gate를 사용했다.

각 실패 때 병행 Graphify·검토를 중단했으며, 실패한 실행을 성공 증거로 재사용하지 않았다. 로그·실패 XML과 원인/승인 기록은 [Stage 1 완료보고서](../../working/2026_12/task_m100_227_stage1.md) 및 WSM에 보존했다. 불필요한 롤백·파일 삭제·원격 변경은 하지 않았다.

## 8. 최종 승인·남은 별도 작업

최종 결과와 이 보고서·TODO #227 갱신 2파일의 로컬 커밋을 사용자에게 명시적으로 승인받았다. 소스·설정은 Stage 커밋에 모두 포함됐고 이번 커밋은 문서만 포함한다. 실제 문서 커밋 식별자는 WSM과 사용자 응답에 기록한다.

**통합(merge/push)·Issue 종료·Worktree 정리는 별도 승인 대상**이며 실행하지 않았다. 승인 대기 동안 작업 브랜치와 Worktree를 유지한다.
