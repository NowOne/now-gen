---
provider: github
project: NowOne/now-msa
issue: 228
milestone: m100
branch: local/task228
version: 1
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
task_plan: aiworks/plans/2026_12/task_m100_228_v2.md
task_plan_version: 2
source_change_approval: APPROVED
mode: BATCH
batch:
  approved_stages: 1-3
  approval_status: APPROVED
  scope: 'aiworks/plans/2026_12/task_m100_228_v2.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #228 EC·ML-DSA JWK 구현계획서 v1

## 1. 식별·승인

GitHub NowOne/now-msa#228 / V1.0.0 / m100 / local/task228.
작업 공간: /Users/nowone/nowworks/wt/task228/now-msa.
기준: 735bb1483b7a8cfce9747a06b87c3a8723963db3.

수행계획 v1·기존 Batch 범위는 사용자 `승인`으로 승인되었다. 이어 사용자는 `포맷 정리만 추가 (Recommended)`를 선택했다. 해당 선택은 수정 계획 작성 허용이며 소스 실행 승인으로 추정하지 않는다. 이후 직전 부모 승인 요청에 대한 사용자의 `승인` 응답으로 수정 수행계획 v2·이 구현계획 v1·확대 Batch 범위·소스 변경·검증·단계 커밋이 승인되어 실행 진입 가능하다. Stage 1~3은 추가 Stage 승인 없이 연속 진행하며 최종·통합·Issue 종료는 별도다.

## 2. 범위·역할·포맷

정확한 허용 파일 원본은 task_m100_228_v2.md §5다. 공개키 JWK/JWKS만 포함한다. JWS·SignType·crypto/crypto-bc·Gradle/의존성·DB·UI는 변경하지 않는다. SPI는 두 메서드 그대로이며 새 편의 API/보조 Java 파일/리소스를 추가하지 않는다.

Stage1 소유: JwkGenerator/JwtConst/ECJwkGenerator/MLDSAJwkGenerator, ECJwkGeneratorTest/MLDSAJwkGeneratorTest. 추가로 기존 JwkGenerator/JwtConst/JwtKey/RSAJwkGenerator의 기능 변경 없는 Palantir 정리만 허용한다. 특히 RSA 생성기는 인코딩·검증·예외·메타데이터 로직 변경 금지다. Stage2는 JwtKey/JwtKeyTest, Stage3은 JwkProviderCompatibilityTest를 소유한다. 문서·WSM·단계보고·최종보고 및 staged diff 최종검사는 부모 소유다. 같은 파일을 동시에 수정하지 않는다.

기존 RSA 생성기 trailing whitespace를 정적으로 확인했다. 승인 후 허용 기존 Java 파일만 기존 Palantir 규칙으로 정리하고 전체 모듈 포맷 검사를 실행한다. 예상 실패를 확인하려고 수정 전 포맷 실패 명령을 일부러 실행하지 않는다. 기존 테스트 기준선은 기능 변경 전에 산출한다. 전체 spotlessApply·실패 무시·검사 제외는 금지다. 다른 파일 포맷 문제가 드러나면 즉시 중단한다.

Java var 금지, 인터페이스·핵심 구현·테스트 주석, PalantirJavaFormat을 적용한다. 포맷 도구 취득에 의존성 버전 변경을 요구하면 중단한다.

## 3. Stage 1 — 생성기

### EC

P-256/384/521 ↔ secp256r1/384r1/521r1, 좌표 32/48/66바이트. private 기술자/헬퍼만 사용한다. 도메인 식별은 p/a/b/생성점/차수/cofactor 전체 값 비교다. JCA 파라미터 로딩은 EC 실제 변환 시 수행하여 RSA 사용 경로의 정적 초기화 부작용을 피한다.

toJwk는 ECPublicKey/도메인/점을 검사하고 독립 맵에 kty/crv/x/y 및 non-null kid/use/alg를 출력한다. toPublicKey는 EC kty/필수값/d 부재와 고정 폭 무패딩 Base64url의 문자·바이트 길이·재인코딩 일치를 검사한다. infinity/null/음수/p 이상/곡선 밖 점을 거부하고 ECPublicKeySpec과 기본 KeyFactory(EC)로 복원한다. alg를 추론하지 않는다.

### ML-DSA

RFC9964 kty=AKP, 필수 alg=ML-DSA-44/65/87, raw pub=1312/1952/2592바이트다. private 기술자에 수행계획의 OID·22바이트 DER 접두부·raw/SPKI 길이를 보관한다. PublicKey.getEncoded/getFormat/getAlgorithm/getParams와 X509EncodedKeySpec/KeyFactory만 사용한다. 내부 API·제품 반사·BC 강제 의존은 없다.

toJwk 순서: null→null, 허용 Java 알고리즘명, X.509·encoded 검사, 전체 SPKI 길이/접두부 확인, 세트별 이름 및 제공된 NamedParameterSpec 교차검사, 지정 alg 일치 또는 null alg 정규화, 접두부를 제외한 raw의 canonical Base64url 출력. getParams=null은 검증된 SPKI이면 허용한다.

toPublicKey 순서: AKP·필수 alg/pub·priv 필드 부재, 문자열 길이/문자집합/raw 길이/재인코딩 검사, canonical SPKI 결합, KeyFactory.getInstance(alg).generatePublic, 결과 세트/SPKI 대조. NULL parameters·다른 OID·trailing bytes·잘린 입력·잘못된 BIT STRING 등을 접두부 전체와 길이로 거부한다. 마지막 N바이트만 잘라내지 않는다.

null 맵·잘못된 키·인코딩·JCA 예외는 원인을 보존한 CmException으로 처리하며 이미 CmException이면 중복 래핑하지 않는다. Error를 포괄 catch하지 않는다. null 공개키는 기존 RSA처럼 null 출력한다. 독립 출력 맵과 공개키 전용 계약을 SPI Javadoc에 명시한다. JwtConst에는 crv/x/y/pub 필드 상수만 추가한다.

테스트: EC 세 곡선·leading zero·P521·도메인/공개점 변조·d, MLDSA 세 세트·alg/OID/params/DER/길이 변조·priv·미지원 키. 독립 공개 벡터는 RFC7518 Appendix C와 RFC9964 Appendix A의 공개값만 테스트 안에 저장하고 제품 메서드로 기대값을 생성하지 않는다. private seed/priv/JWS는 복사하지 않는다. 랜덤 키 반복 검색은 금지한다.

## 4. Stage 2 — JwtKey

private 기본 생성기 맵 RSA/EC/AKP와 Java 키 분류 헬퍼를 둔다. RSAPublicKey/ECPublicKey/허용 MLDSA 알고리즘명으로 후보를 결정하고 실제 생성기로 검증한다. 기존 protected keyGenMAP의 이름·접근수준·인스턴스 필드는 유지한다. Builder는 private 기본 맵, 인스턴스 parse/출력은 keyGenMAP을 사용한다. 입력은 JWK kty, 출력은 실제 키 구조로 선택하며 미지원/누락 kty는 NPE 대신 명시적 오류다.

Builder 최종 addKey는 null 무시 → 생성기.toJwk로 검증·effectiveAlg 취득 → 검증 성공 후에만 목록/메타데이터 변경 순서다. RSA/EC null alg는 이전 메타데이터를 지우지 않는다. AKP null alg는 실제 세트명으로 내부 getAlgo까지 정규화한다. kid/use는 마지막 non-null 유지한다. PublicKey 기반 기존 Map 동등성은 바꾸지 않으며 제공자 간 같은 raw를 새 식별자로 통합하지 않는다.

keyList를 List<? extends PublicKey>로 넓힌다. JVM List descriptor/기존 addKey는 유지되지만 generic Signature·반사 정보 및 외부 subclass override 소스 호환은 달라질 수 있다. 모든 외부 소스 호환을 보증하지 않는다.

parse는 Object JSON 모양 검증과 알려진 문자열 필드 타입 검사를 유지하고 crv/x/y/pub를 추가한다. EC d/AKP priv는 raw 맵의 필드 존재를 검사해 null이어도 거부한다. 미지 필드는 기존처럼 무시한다. 성공한 키만 반영하며 Builder 다음 token 순서·중복·컬렉션 격리·최종 합집합 token 캐시를 유지한다. 기존 RSA 보조 메서드는 삭제하지 않는다.

JwtKeyTest에 혼합 JWKS·필드·AKP alg 정규화·오류 뒤 Builder 불변·순서/중복/재사용/컬렉션·새 필드 JSON 타입·List 제네릭·금지 개인키 필드를 검증한다. 정상 EC 거부 테스트는 실제 미지원 DSA 등으로 조정하고 RSA 0/음수 매개변수 검증은 유지한다.

## 5. Stage 3 — 제공자 및 최종 검증

기존 testRuntimeOnly BC1.80을 테스트 부트스트랩에서만 Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider").getConstructor().newInstance()로 Provider 객체로 취득한다. 미존재는 skip이 아니라 실패다. Security.addProvider 등 전역 등록은 하지 않는다.

MLDSA 세 세트 × SUN/BC, EC 세 곡선 × SunEC/BC 생성 키를 직접 생성기 및 JwtKey 경로로 왕복하고 다른 Provider KeyFactory로 공개값을 교차 확인한다. PublicKey.equals가 아니라 raw/SPKI 또는 전체 EC 도메인·공개점으로 비교한다. family/세트별 Java 알고리즘명, BC getParams=null, 전역 Provider 목록 불변을 검사한다. Stage3 제품 코드 수정은 예정하지 않으며 필요 시 중단한다.

## 6. 승인 후 명령·증거

모든 명령 cwd는 이 Worktree다. 현재 아래 명령은 미실행이다. 각 명령은 별도 실행하여 exit를 확인하고 다음으로 진행한다. 로그는 ignored now-cm/now-cm-token-jwt/build/reports/task228/에 저장하고 pipefail로 tee의 실패 은폐를 막는다. JUnit XML은 build/test-results/test/TEST-<FQCN>.xml, HTML은 build/reports/tests/test/index.html이다. 각 filtered 실행 직후 결과를 기록하여 덮어쓰기 전에 근거를 보존한다.

사전 확인: pwd, git branch --show-current, git rev-parse HEAD, git status --short, git diff --check, java -version, build 로그 경로 ignore 확인. 기존 미커밋 계획 문서만 예상 변경으로 취급하며 다른 사용자 변경 충돌 시 중단한다. 시간 예산은 승인 후 이 사전 확인 시작부터 계산한다.

Task graph:
```bash
./gradlew --console=plain :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest :now-cm:now-cm-token-jwt:spotlessJavaCheck --dry-run
```
GenTest·타 모듈 test·예상 밖 생성/외부 작업이 있으면 실행하지 않고 BLOCKED다. 이후 허용된 기존 파일의 제한적 포맷 정리만 수행하고 다음 검사를 실행한다.

```bash
./gradlew --console=plain :now-cm:now-cm-token-jwt:spotlessJavaCheck
./gradlew --console=plain :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest
```
순서대로 각각 format-after-limited-cleanup.log, baseline-tests.log에 기록한다. 기존 네 클래스 건수/실패/오류/skip을 기준선으로 남긴다. 이때까지 기능은 변경하지 않는다.

Stage1:
```bash
./gradlew --console=plain :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.ECJwkGeneratorTest --tests com.nowone.cm.token.jwt.MLDSAJwkGeneratorTest
```
Stage2:
```bash
./gradlew --console=plain :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.ECJwkGeneratorTest --tests com.nowone.cm.token.jwt.MLDSAJwkGeneratorTest
javap -s -classpath now-cm/now-cm-token-jwt/build/classes/java/main 'com.nowone.cm.token.jwt.dto.JwtKey$Builder'
```
Stage3:
```bash
./gradlew --console=plain :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwkProviderCompatibilityTest --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.ECJwkGeneratorTest --tests com.nowone.cm.token.jwt.MLDSAJwkGeneratorTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --tests com.nowone.cm.token.jwt.JwtValidationContractTest --tests com.nowone.cm.token.jwt.JwtSignatureContractTest
./gradlew --console=plain :now-cm:now-cm-token-jwt:spotlessJavaCheck
```
로그는 stageN-tests.log, stage2-builder-descriptor.log, stage3-format.log다. 각 Stage 소스 변경 후:
```bash
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
git diff --check
git status --short
git diff --name-only
git ls-files --others --exclude-standard
```
Graphify 로그는 stageN-graphify.log다. ignored 출력도 실행 전후 비교하며 graph.json/GRAPH_REPORT.md 외 예상하지 않은 출력·삭제·실패는 BLOCKED다. WSM/그래프는 강제 추적하지 않는다. 기존 graph.json 부재는 일반 탐색 대체 근거이며 갱신 성공으로 보고하지 않는다.

## 7. 검증 원칙·소유권

- 명령/exit/로그/클래스별 건수와 실제 실행·UP-TO-DATE/FROM-CACHE를 구분한다. test에 포함된 컴파일을 같은 상태에서 중복 실행하지 않는다.
- 각 구현 담당자는 focused 검증, 부모는 모든 writer 정리 후 정착 상태의 아티팩트·허용목록·staged diff를 검토한다. 유효한 최종 검증은 재사용한다.
- 의도적 TDD red-run은 Batch 강제 중단과 충돌하므로 계획하지 않는다. 구현과 테스트를 함께 작성한 뒤 검증하며 실제 실패를 red로 재분류해 계속하지 않는다.
- 루트 test/build·GenTest·관리자 서버·운영 키/DB는 실행하지 않는다. 임의 skip·테스트 약화·실패 무시 금지.

## 8. 커밋·보고·예산

승인 후 계획 checkpoint를 Stage1 소스·테스트·stage1 보고서와 함께 커밋한다. Stage2/3는 각 소스·테스트·해당 보고와 진행 문서를 함께 커밋한다. 최종보고/TODO는 별도 커밋하여 총 4개를 계획한다(상한6). 소스 승인 전 문서 커밋은 하지 않는다. 명시적 파일 stage 및 부모 staged diff 검사 후 커밋한다.

최대 120분/30고유 작업파일/6작업커밋. 문서/WSM 포함, graphify 2개 파일 수는 참조규칙 예외이나 보고한다. 로그/build/cache는 통상 부산물이다. 다음 작업으로 초과가 명백하면 실행 전 중단한다.

각 보고에 Issue·단계·승인·Skill·파일·명령·exit·로그/JUnit·Graphify 출력·예산·커밋·미실행·위험을 기록한다. 자동 Stage 승인 근거는 실제 사용자 승인 메시지와 승인된 수정 계획 범위를 연결한다.

## 9. 강제 중단·롤백

검증 실패/신규 실패/회귀 초과, 허용범위 초과, 기본안 없는 설계, 예산초과, 파괴적 조작, 외부 변경 필요, 사용자 변경 충돌 시 즉시 hold=BLOCKED로 멈춘다. 실패 뒤 임의 수정·재시도를 반복하지 않는다. 마지막 성공 Stage 커밋까지만 인정하고 미완료 Stage는 커밋하지 않는다. 원인/남은결정을 최종보고 상단에 적고 변경은 보존한다. 실제 revert/복원/삭제는 별도 승인하며 reset --hard/clean/force-push 금지다.

## 10. 근거·한계

수행계획의 공식 RFC9964/RFC9881/RFC7518 및 JDK25/BC1.80 근거를 따른다. Oracle 메모리 API 진단은 구현 가능성 근거이지 제품 테스트 결과가 아니다. 부모 hyper-waterfall/skill-router/verification-planning 호출과 Oracle 문서 확인은 구분한다. 구현 시 java-coding-standards를 적용한다. graph.json·now-cm/now-inter GLOSSARY 부재는 기존 계획에 기록했다. 이번 문서 작성에서 Gradle·Graphify·소스·커밋·Issue 조작은 하지 않았다.

## 11. 승인 요청 이력 및 현재 승인 상태

수정 수행계획 v2와 이 구현계획 v1, RSAJwkGenerator의 기능 변경 없는 제한적 포맷을 포함한 Stage 1~3 Batch 확대 범위, 소스 변경·검증·단계 커밋을 승인 요청했으며 직전 부모 승인 요청에 대한 사용자의 `승인` 응답으로 승인되었다. **이 작업은 Batch 모드로 진행됩니다 — Stage 1~3 자동 승인.** 예산은 120분/30파일/6커밋이다. 실행 진입 가능하며 중간 진행 여부 질문 없이 승인 범위의 Stage를 연속 실행한다. 최종·통합·Issue 종료는 별도 승인이다.
