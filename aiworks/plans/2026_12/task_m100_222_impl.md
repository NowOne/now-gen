# 구현계획서 v1 — #222 공통 암호 API 동작과 문서 계약 정합화

- [GitHub #222](https://github.com/NowOne/now-msa/issues/222) · V1.0.0 (m100) · Full / HIGH · local/task222 · 기준 `618acb69cdf8e72d29b4334f052a28d06bc5bce3` · 2026-12-08 KST.
- 승인 근거: #222실행모드 질문에서 사용자가 `Batch 모드 승인`을 선택했다. 이는 [수행계획서 v1](task_m100_222.md)의 D1~D6·Stage 1~3 사전 일괄 승인이다. 대상 SHA-256은 `85695f4b87c839ebaff8cc6547b4ca37f3a744e54a62b02ce05ac5d81dd9c082`다.
- 현재 IMPL_PLAN_DRAFTED. 구현계획·소스 변경·검증 실행·Stage 커밋은 별도 승인 대기다. 모든 실행 명령은 NOT_RUN이다.

## §1. Stage 1 — 구분자 계약

DefaultStaticKeyCryptor 생성자의 생략·null·정확한 콜론은 기본 모드다. 그 외 구분자는 가시 ASCII 0x21..0x7e 중 영문자·숫자·+·/·=·-·_·콜론을 제외한 문장부호만으로 구성돼야 한다. 점·파이프·달러·점과 파이프의 조합은 허용하고 빈 값·공백·비 ASCII·혼합 콜론·인코딩 충돌 문자는 IllegalArgumentException으로 거부한다. 트리밍·정규화·가변 설정은 추가하지 않는다.

사용자 지정 두 문자열 오버로드는 HEX·BASE64·BASE64URL만 허용한다. NONE·BASE62·null은 사용자 지정 모드에서 난수·디코드·키/IV 접근·암호 연산 전에 IllegalArgumentException으로 거부한다. 기본 모드의 인코딩과 바이트 오버로드는 유지한다. 사용자 지정 수신에서 콜론을 포함한 레코드는 디코드·등록 IV 접근 전에 CmException(CRYPTO_ERROR)으로 거부한다.

읽기는 Pattern.quote(delim)으로 같은 리터럴을 사용하고 GCM split(...,-1)·CBC 기존 split 의미를 보존한다. 구성요소 수 강제·자동 탐지·폴백·재직렬화는 없다. GCM 등록 IV는 필드 누락에서만 사용하고 빈 필드·해석 오류·인증 실패의 기존 흐름을 유지한다. CBC 후행 빈 필드, IV 생성·인코딩 순서, StaticKey 사본 소유권·정리는 변경하지 않는다. StaticKeyCryptor 문자열 Javadoc에는 기본 구현의 선택형 구분자 제약과 콜론 자료의 기본 리더 선택을 설명한다.

신규 BC StaticKeyCryptorDelimiterContractTest의 7개 묶음: 기본 생략/null/콜론 상호 읽기; 점·파이프·달러·다문자와 JDK AES-GCM/HEX·JDK AES-CBC/BASE64·BC ARIA-GCM/BASE64URL 왕복; 잘못된 구분자 거부; 지원 밖 인코딩의 두 문자열 조기 거부와 무호출; 사용자 지정 리더의 콜론 거부·무폴백; 바이트 오버로드 불변; 사용자 지정 GCM IV 생략/빈 필드와 CBC 후행 구분자 차이. 서로 다른 읽기·쓰기 인스턴스와 합성 키 사본을 사용한다. 결정적 난수 대역을 쓰면 같은 GCM 키에 쓰기 IV를 재사용하지 않는다. BC 전역 제공자 등록 없이 실제 암복호를 검증한다. #219의 기존 회귀 클래스는 수정하지 않는다.

## §2. Stage 2 — 실제 JDK 자가검증

DefaultCryptoService.selfTest는 현재 인스턴스의 encrypt(CryptoParam)·decrypt(CryptoParam) 경로를 호출한다. 암호화 결과를 독립 고정 암호문과 비교하고, 암호화 결과가 아닌 고정 기댓값을 별도로 복호화해 원평문과 비교한다. 별도 JCA 구현으로 검사 대상을 우회하지 않는다.

| 모드 | 공개·합성 기지값 |
|---|---|
| AES_CBC_NOPAD | NIST SP 800-38A F.2.1 AES-128 첫 블록. 키 2b7e151628aed2a6abf7158809cf4f3c, IV 000102030405060708090a0b0c0d0e0f, 평문 6bc1bee22e409f96e93d7e117393172a, 암호문 7649abac8119b246cee98e9b12e9197d. 기존 DefaultAesGcmContractTest의 공개 CBC 벡터와 동일하다. |
| AES_CBC_PKCS5 | 같은 키·암호문, 평문은 위 첫 15바이트 6bc1bee22e409f96e93d7e11739317, IV 000102030405060708090a0b0c0d0e24. 마지막 패딩 01에서 01 XOR 24 = 2a XOR 0f이므로 CBC의 AES 입력이 공개 첫 블록과 같다. 복호 결과는 15바이트다. |
| AES_GCM_NOPAD | 기존 DefaultAesGcmContractTest의 공개 케이스 2. 16바이트 0 키·12바이트 0 IV·16바이트 0 평문·AAD 없음, 공개 암호문과 128비트 태그 결합값을 고정 기댓값으로 쓴다. 별도 사본의 마지막 태그 비트 하나를 바꿔 추가 거부를 확인한다. |

호출마다 새 입력·파라미터, keyLength(16), 명시 CBC IV 16바이트/GCM IV 12바이트, useIvFromKey(false)를 사용한다. 기본 키 길이 32로 공개 AES-128 키를 바꾸지 않는다. 상수는 불변 문자열만 두고 배열은 매 호출 생성한다. 변조 입력은 CmException의 오류 ID CRYPTO_ERROR와 직접 원인 AEADBadTagException일 때만 예상된 거부다. 결과 반환·불일치·그 외 RuntimeException은 false, JVM Error는 전파한다. 세 모드의 정상 비교와 정확한 인증 실패까지 모두 맞아야 true다.

배열 획득부터 finally 정리 범위를 잡아 빌더 실패에도 입력·키·IV·기댓값·변조본을 정리한다. 파라미터 clear가 참조 배열을 지우므로 비교 자료·후속 호출 입력을 공유하지 않는다. CryptoResult.isEqual로 불필요한 사본을 줄이고 결과도 finally에서 정리한다. 별도 소유 사본을 얻으면 그것도 지운다. 기본 클래스·제공자 내부 정리 구현은 바꾸지 않는다.

신규 DefaultSelfTestContractTest의 8개 묶음: 실제 JDK 반복 성공; 위임 기록 대역의 세 모드 암복호+추가 GCM 경로; 정상 경로 RuntimeException; 결과 불일치; 무연산/항등; 변조 입력 반환·무관 예외·오류 ID/원인 불일치; Error 전파; 성공·실패의 파라미터/결과 버퍼 정리. 대역은 encrypt/decrypt 경계만 바꾸며 selfTest 자체를 대체하지 않는다. CryptoService Javadoc에는 구현별 범위를, 기본 구현에는 검사한 AES 부분만 적는다. init 자동 호출·전역 제공자·난수·운영 키·BC selfTest 변경/검증은 없다. FIPS·서명·PBKDF2·인증서·전체 제공자 건강 보증은 아니다.

## §3. Stage 3 — 인증서 Javadoc과 가이드

SelfSignedCertificateService의 generate 3/4/5인자, generateToPem 3/4인자 다섯 Javadoc만 정정한다. 3인자의 없는 algorithm 태그를 제거하고 기본 구현 계열의 SHA256withRSA·RSA 키 쌍을 설명한다. 4/5인자는 전달 algorithm·호환 키 쌍·SHA256withRSA 예, 5인자는 선언된 keyPair·isCA를 설명한다. dn은 주체/발급자 DN, days는 일수, generate는 X509Certificate, generateToPem은 인증서 PEM 문자열이다. BC에서 isCA 생략은 비 CA다.

AbstractSelfSignedCertificateService와 BcSelfSignedCertificateService의 실제 위임과 정적 대조하며 구현 파일·실행 Java는 바꾸지 않는다. 알고리즘·검증·확장·키 소유권 정책이나 실제 발급 검증을 추가하지 않는다. crypto-runtime-verification.md에는 #222의 리더 선택·제한된 자가검사·인증서 설명과 실제 검증 범위를 추가하고 선행 #219~#221 내용을 보존한다.

## §4. 허용 변경과 커밋

정확한 전체 경로는 수행계획 §5의 15개를 따른다.

| Stage | 변경 파일 |
|---|---|
| 1 | 코어 DefaultStaticKeyCryptor.java, StaticKeyCryptor.java, BC StaticKeyCryptorDelimiterContractTest.java, aiworks/working/2026_12/task_m100_222_stage1.md |
| 2 | 코어 DefaultCryptoService.java, CryptoService.java, DefaultSelfTestContractTest.java, aiworks/working/2026_12/task_m100_222_stage2.md |
| 3 | 코어 SelfSignedCertificateService.java(Javadoc만), docs/manual/security/crypto-verification.md, aiworks/working/2026_12/task_m100_222_stage3.md |

부모가 실제 diff·명령·XML·종료 코드·로그·경로·보고서를 대조한 뒤 해당 단계 파일과 같은 번호의 보고서만 스테이징해 성공 커밋 1개씩 만든다. 계획·TODO·최종 보고·WSM·Graphify·빌드 출력은 Stage 커밋에서 제외한다. 이번 승인 요청은 Stage 커밋 3개, 최종 문서 커밋은 별도 승인 시 1개 예상(총 4, 상한 6)이다. #220/#221 기록은 보존한다.

## §5. 실행 순서와 증거 — 모두 NOT_RUN

승인 후 Worktree·HEAD·두 문서 해시·기존 초안 외 변경을 확인하고 Batch를 착수한다. 각 Gradle 명령마다 동일 명령의 --dry-run을 먼저 실행해 종료 0·대상 밖 테스트/GenTest/게시/서버 작업 부재를 확인한 뒤 본 실행한다. 의존 컴파일은 허용하되 작업 그래프가 범위를 벗어나면 멈춘다.

```bash
# A: 코어 기준선·Stage 1
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest
# B: BC 변경 전 기준선
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest
# C: BC 기존·신규, Stage 1~3
./gradlew --offline --console=plain :now-cm:now-cm-crypto-bc:test --rerun --tests com.nowone.cm.crypto.StaticKeyCryptorIvContractTest --tests com.nowone.cm.crypto.CryptoRuntimeSmokeTest --tests com.nowone.cm.crypto.MsgProtectionPolicyTest --tests com.nowone.cm.crypto.StaticKeyCryptorDelimiterContractTest
# D: 코어 기존·신규, Stage 2~3
./gradlew --offline --console=plain :now-cm:now-cm-crypto:test --rerun --tests com.nowone.cm.crypto.DefaultAesGcmContractTest --tests com.nowone.cm.crypto.DefaultSelfTestContractTest
# E: Stage 3 인증서 구현 컴파일
./gradlew --offline --console=plain :now-cm:now-cm-security-cert-bc:compileJava --rerun
# F: Stage 3 단일 인터페이스 doclint
"$JAVA_HOME/bin/javadoc" -Xdoclint:all,-missing -Werror -encoding UTF-8 -d now-cm/now-cm-crypto/build/task222-javadoc now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/SelfSignedCertificateService.java
```

E 모듈 등록과 코어 의존을 정적 확인했다. F 대상은 Java 표준 타입만 가져오며 구현체 이름은 code 태그로 적어 외부 클래스패스와 모듈 전체 Javadoc 실행을 피한다. F 전 로컬 JDK 25와 Git 무시 출력 경로를 확인한다.

Stage 1은 변경 전 A→B 기준선→최소 구현/테스트→파일 한정 포맷→A→C, Stage 2는 구현/테스트→파일 한정 포맷→D→C, Stage 3은 Javadoc/가이드→파일 한정 포맷 및 Javadoc 외 변경 없음 대조→D→C→E→F 순이다. 각 Stage 마지막에 Graphify 1회→부모 검토→보고서와 단계 커밋을 수행한다. 고의 RED 전용 Batch 단계는 만들지 않는다.

정적 후보 기준선 A 9건·B 29건(9+2+18), 신규 구분자 7개·자가검사 8개 묶음은 계획값이며 실제 건수는 승인 후 XML로 확정한다. 기존 건수 감소·신규 클래스 누락·실패·오류·건너뜀을 통과로 보지 않는다. 오프라인 해석 실패면 다운로드·우회하지 않는다.

포맷은 기존 Palantir로 모듈별 `./gradlew --offline --console=plain :now-cm:<모듈>:spotlessJavaApply "-PspotlessIdeHook=<해당 Stage·모듈의 Java 절대 경로 목록, 쉼표 구분>"`에 한정한다. Stage 1 코어2·BC1, Stage 2 코어3, Stage 3 인터페이스1 파일이다. 동일 dry-run·경로 대조를 선행하며 파일 한정 보장이 없으면 중단한다. java-coding-standards·var 금지·명시 타입·클래스명 기반 주입 이름·인터페이스 설명·상세 테스트 주석을 적용한다.

승인된 OpenCode 임시 경로에 실행별 명령·시작 마커·종료 시각·직접 종료 코드·전체 로그를 보관한다. 다음 실행 전 새 TEST-<FQCN>.xml을 따로 복사하고 python3 -I validate_suites.py로 클래스 집합·새 시각·실행/실패/오류/건너뜀·SHA-256을 확인한다. 수집기는 표준 모듈을 가리는 이름을 쓰지 않는다. 캐시·UP-TO-DATE·다른 Issue 증거를 새 실행으로 쓰지 않는다. 부모는 git diff --check, 미추적 경로·공백 및 스테이징 후 cached --check·name-only도 확인한다.

각 Stage의 Java 변경 뒤(주석 변경 포함) `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 이 Worktree에서 1회 실행한다. Git 무시 graphify-out 내부 결과·잠금·캐시·인덱스·메타데이터·보조 파일만 허용하고 파일 예산·커밋에서 제외한다. 종료 코드·실제 경로·Git 무시·HTML 부재를 대조한다. 초기 사전 생성·다른 Worktree 반입·HTML·밖 출력·수동 청소는 금지한다. WSM은 .scratch/workflow/state/task_github_222.md만 사용하고 정상 Gradle/Javadoc 출력도 Git 무시 경로에만 두며 커밋하지 않는다.

루트 test/build·GenTest·전체 모듈 테스트/Javadoc/포맷·localhost 포함 서버·DB·게시·외부 네트워크·운영 비밀/키/인증서는 사용하지 않는다.

## §6. 자동 전이·중단·승인 요청

사전 승인 범위·성공 Stage 커밋·검증 종료0 및 신규/기준선 초과 실패0·허용 파일 준수·중단 없음이 모두 맞아야 자동 전이한다. 출처는 사전 일괄 승인(계획서 v1 §4 승인)이다. 예산 120분·30파일·6커밋은 실행 승인을 모두 받은 후 Batch 착수부터 적용한다.

명령·도구·테스트·필수 증거 검증 실패, 범위 밖 변경 필요, 미결 설계/외부 소비자의 전환 요구, 예산 초과, 파괴적 조작 필요, 외부 연동 필요, 사용자 변경 충돌의 7조건에서 즉시 hold BLOCKED로 중단한다. 승인 없이 수정·재시도·검증 생략·대안 적용은 하지 않는다. 마지막 성공 Stage·보고서를 보존하고 미완료 Stage는 커밋하지 않는다. 사유와 재개 조건을 WSM·결과보고서 최상단에 적는다. 롤백은 별도 승인 후 역순 Stage 단위로 검토하며 신규 저장물 읽기 경로 확보 전에는 이전 리더로 되돌리지 않는다.

Hyper-Waterfall·Batch·WSM·Skill Router와 아키텍처·소스 생성 제한을 적용했다. 초기 그래프·지정 용어집 부재는 수행계획과 같다. Java Skill 설치는 확인했으나 코드 적용은 아직 없다. #222에서는 Gradle(dry-run 포함)·포맷·테스트·암호 실행·Graphify·Git/원격 변경을 하지 않았다.

**승인 요청:** 구현계획서 v1, §1~4 소스·테스트·문서 변경, §5 기준선·dry-run·파일 한정 포맷·검증·Graphify와 Stage 로컬 커밋 3건을 승인해 주세요. 승인 뒤 사전 일괄 승인된 Stage 1~3만 실행한다. 최종 결과·문서 커밋·통합·push·Issue 종료는 별도다.
