# 구현계획서 v1 — #224 Spring Boot 설정값 인증 암호화

- [GitHub NowOne/now-msa #224](https://github.com/NowOne/now-msa/issues/224) · `V1.0.0 (m100)` · `local/task224` · Full / HIGH · 2026-12-08(KST).
- Worktree: `D:/now_works/wt/task224/now-msa`, 기준 HEAD `02610cd14a31403d9f2b553656447df205721707`.
- 승인된 [수행계획 v2](task_m100_224_v2.md)의 SHA-256은 `8ef2df556139263a1f51efb622465ea3c525cf4bd90e02d7e643738df50b4150`이다. 승인 후 해당 본문을 변경하지 않는다.
- 승인 근거: “수행계획서 v2를 Batch 모드로 승인하시겠습니까? Stage 1~4 사전 일괄 승인 대상이며, 별도 구현계획 승인 후 실행합니다.”라는 질문에 사용자가 **“승인”**했다. 승인 확인 시각은 `2026-12-08T22:25:03+09:00`이다.
- 현재 구현계획 초안이다. **소스·검증 실행·Stage 커밋은 별도 승인 전 금지**다. 사용자 확인은 Boot 4.0·Starter 5.0 계열 사용, 개발·테스트에서만 현재 사용, 향후 운영 도입, 기존 암호문 유지 불필요다.

## §1. 구현할 interface와 책임

### 1.1 별도 안전 어댑터

기존 `JaspytStringEncryptor`의 생성자·encrypt/decrypt 동작은 유지한다. 새 `AuthenticatedJaspytStringEncryptor`를 같은 공개 패키지에 추가해 `StringEncryptor`, `AutoCloseable`을 구현한다.

생성자는 `(CryptoService cryptoService, StaticKey staticKey)` 하나다. 서비스와 키의 변수명은 축약하지 않는다. 기존 공개 클래스에는 안전 경로와 제한 사항을 설명하는 Javadoc만 추가한다. 새 클래스는 별도 모드 열거형·레거시 옵션·자동 설정·Spring 의존성을 갖지 않는다.

새 어댑터가 책임지는 것은 GCM 전용 설정, 안정된 키 소유권, UTF-8/HEX 입출력, 엄격한 레코드 검사, 오류 비노출이다. 암호 연산·난수·인증 태그·코어 포맷 생성은 `DefaultStaticKeyCryptor`에 위임한다. #221 메시지 봉투/MAC은 추가하지 않는다.

### 1.2 키 스냅샷과 수명 — 승인 대상 정책

- 생성 시 `staticKey.getAlgo()`와 `getValue()`를 각각 한 번 취득한다. 구성 중 원본 키 객체를 동시에 변경하지 않는 것은 호출자 책임이다.
- 알고리즘은 `CryptoEnum.BLOCK_AES_GCM_NOPAD`, `BLOCK_ARIA_GCM_NOPAD`만 허용한다. 실제 제공자가 해당 모드를 지원하지 않으면 실패하며 다른 제공자·알고리즘으로 바꾸지 않는다.
- 신규 안전 프로필은 **정확히 32바이트 raw key**를 사용하는 안으로 제한한다. 이는 지원·검증 범위를 AES-256-GCM / 지원 서비스의 ARIA-256-GCM으로 단순화하는 정책이며 16/24바이트 키가 코어에서 잘못 처리된다는 뜻은 아니다. 해시·KDF·패딩·자르기를 하지 않는다. 코어가 긴 키를 자동 절단하는 경로에 의존하지 않으며 기존 클래스·코어의 다른 키 길이 지원은 변경하지 않는다.
- 길이 검사는 키의 엔트로피·안전한 공급을 증명하지 않는다. 운영 가이드는 별도 공급한 암호학적 32바이트 키를 요구하며 비밀번호 단순 자르기·소스 상수·테스트용 DefaultStaticKey()를 운영 키 예제로 권장하지 않는다.
- private nested `SnapshotStaticKey`에 알고리즘과 소유 키 사본을 둔다. 코어에는 이 객체만 넘긴다. `getValue()`는 호출마다 사본, `getAlgo()`는 고정값을 반환한다. 등록 IV는 사용하지 않으므로 `getIValue()`는 호출되면 거부한다.
- 원본 StaticKey는 가이드의 지원 범위대로 키 사본을 반환해야 한다. 생성자가 취득한 사본과 실패 시 임시 사본은 finally에서 정리한다. 원본 객체의 `clear()`는 호출하지 않는다.
- `encrypt`, `decrypt`, `close`를 synchronized로 직렬화한다. `close()`는 종료 표시 후 코어 clear를 통해 private snapshot만 지우며 반복 호출해도 안전하다. 공유 CryptoService·원본 StaticKey를 정리하지 않는다.
- close 이후 모든 암복호화는 null 입력도 거부한다. Spring Bean은 `destroyMethod="close"`를 명시하고, 수동 생성자는 사용 종료 시 닫는다. 키 공급·회전·KMS·운영 권한 설정은 구현 범위가 아니다.

### 1.3 입출력과 오류

| 입력/상태 | 신규 어댑터 계약 |
|---|---|
| 열린 인스턴스 encrypt(null)/decrypt(null) | null 반환, 코어·키·난수 호출 없음. 인증 성공을 의미하지 않음 |
| 빈 평문 | 허용. GCM 태그를 포함한 유효 레코드로 암호화 |
| 정상 문자열 | UTF-8로 변환, 코어 문자열 쓰기에 HEX를 지정 |
| 잘못된 생성자 구성 | 비밀 없는 고정 메시지의 IllegalArgumentException, 원인 연결 없음 |
| 잘못된 암호문·인증 실패·서비스 RuntimeException·종료 후 호출 | 새 CmException(CmErrorCode.CRYPTO_ERROR, "설정 암복호화 작업에 실패했습니다.")로 정규화, 원인 연결 없음 |
| JVM Error | 삼키거나 Jasypt 예외로 변환하지 않음 |

정상 출력은 코어의 기존 `ciphertext:IV` 형식이다. ciphertext에는 GCM 16바이트 태그가 포함된다. 새로운 Jasypt 버전 접두사·새 봉투·자동 알고리즘 탐지는 만들지 않는다. 코어가 반환한 암호문도 아래 형식 검사를 통과해야 하며 null/필드 누락/태그 길이 미달을 성공 반환하지 않는다. null 입력의 정상 반환과 달리 코어가 반환한 복호 결과 배열이 null이면 작업 실패로 정규화하며, 길이 0인 배열만 정상 빈 평문으로 인정한다.

decrypt는 코어 호출 전에 다음을 모두 검사한다.

1. null이 아닌 빈 값·blank·앞뒤 공백을 거부하며 trim하지 않는다.
2. 콜론으로 정확히 두 필드만 허용하고 빈 필드를 보존해 검사한다. extra 필드·raw HEX·IV 누락·알 수 없는 버전 접두사는 거부한다.
3. 두 필드는 ASCII 대소문자 HEX만 허용한다. ciphertext는 짝수 길이이며 최소 32 HEX 문자(16바이트 태그)여야 한다.
4. IV는 정확히 24 HEX 문자(12바이트)다. 신규 안전 프로필의 제한이며 코어의 BC 레거시 16바이트 읽기는 변경하지 않는다.
5. 모든 검사가 끝난 뒤 기본 콜론 구분자의 코어 읽기를 정확히 한 번 호출한다. 실패하면 등록 IV·다른 키·CBC·기존 JaspytStringEncryptor로 폴백하지 않는다.

평문·복호 결과를 바이트로 소유하는 구간은 finally로 정리한다. RuntimeException만 정규화하며 기존 CmException도 복사·재전파하지 않고 새로 만든다. 원인 메시지·cause·suppressed·dataMap·msgArgs·입력 문자열을 새 예외나 로그에 싣지 않는다. CmException의 문자열 생성자만 사용하며 Throwable·복사 생성자는 사용하지 않는다. 결과 String, 원본 String, Starter 캐시 및 제공자 내부의 모든 배열까지 소거한다고 주장하지 않는다.

### 1.4 소거 검증의 한계

읽기 검토에서 BC GCM의 지역 out 버퍼 및 공통 서비스의 일부 파라미터 getter 사본은 어댑터가 접근·소거할 수 없음을 확인했다. 이번 범위에서는 코어·BC 소스를 변경하지 않는다. 따라서 보장 범위는 **새 어댑터의 소유 입력/결과/스냅샷과 접근 가능한 코어 파라미터의 정리 경로**이며, 전체 JVM 메모리의 완전 소거가 아니다.

## §2. 검증 seam과 증거

이 절의 seam을 구현계획 승인 대상으로 제시한다. 테스트·운영 코드는 아직 작성하지 않았다.

| seam | 검증할 주장 | 검증하지 않는 것 |
|---|---|---|
| 기존 StringEncryptor | 합성 왕복·독립 CBC 벡터·기존 동작·오류/소거 | 실제 기존 암호문 보유·운영 키 호환성 |
| 신규 StringEncryptor/close | GCM-only·새 IV·정확성·엄격 형식·인증 실패·폴백 부재·키 수명 | 외부 키 공급 시스템·전체 제공자 메모리 소거 |
| Gradle 소비 compile classpath | 모듈만 의존하는 StringEncryptor 타입 소비 | Starter 의존성이 가려준 성공 |
| Starter가 처리하는 Boot 설정 로딩/바인딩 | 실제 ENC 해제·Bean 선택·설정 바인딩·오류 | 임의의 외부 소비자·운영 설정 전체 |

독립 JCA는 AES/GCM/NoPadding, GCMParameterSpec(128, IV), 동일한 합성 32바이트 키를 사용한다. 새 어댑터의 실제 문자열을 분리·인증 복호하고 독립 생성 레코드를 새 읽기 인스턴스로 읽는다. ARIA는 BC 인스턴스를 직접 지정해 확인하며 전역 Security provider 등록은 하지 않는다.

nonce 검증은 반복 호출마다 12바이트인지 확인하고, 동일 평문·키로 생성한 레코드들이 각각 정상 복호되며 IV가 다른지 검사한다. 난수원 대역을 쓰는 호출 경로 검사와 실제 DRBG 왕복을 구분한다. 테스트를 위해 같은 키에 고정 GCM nonce를 반복 사용하지 않는다.

### 2.1 테스트 묶음

- 기존 테스트: 원문 출력 제거, 합성 Unicode/빈 평문/오류 및 정확한 복호 결과 assertion.
- 독립 레거시: 현재 fixture의 도입/변경 이력을 값 노출 없이 조사한다. 검증 가능한 합성 CBC 벡터를 별도 테스트로 둔다. 출처를 입증하지 못한 기존 벡터는 제외 근거와 대체 검증을 보고하고 단순 기대값 교체로 숨기지 않는다.
- 안전 경로: AES-GCM 및 BC ARIA-GCM 정상/교차 복호, 새 IV, null 무호출, 빈 평문, 형식 행렬, ciphertext/IV/tag 비트 변조, 잘못된 키, GCM 외 알고리즘 및 잘못된 키 길이 거부.
- 호출 감시: malformed 입력의 무호출, 인증 실패 후 단일 복호화 시도, 원본 키 변경이 스냅샷에 영향 없음, 등록 IV 미조회.
- 수명·예외: 반복 close, close 후 null 포함 거부, 원본 키/공유 서비스 비소거, 취득 사본·평문/복호 버퍼 정리, 서비스의 비정상 null 복호 결과 거부와 정상 빈 배열 구분, 비밀 표식을 포함하는 하위 RuntimeException의 메시지/cause/suppressed 비노출, Error 전파.
- assertion 대조군: 의도적으로 잘못된 기대값/복호 결과를 주는 assertion이 AssertionFailedError를 발생시키는지 정상 JUnit의 assertThrows로 확인한다. 통과하기만 하는 무검사 테스트를 성공 증거로 삼지 않는다.

소거 테스트는 서비스 seam에서 전달받은 공개 CryptoParam/CryptoResult와 호출자가 소유한 사본처럼 관찰 가능한 대상만 검사한다. private 스냅샷 키를 reflection으로 노출하는 테스트용 API는 만들지 않는다. 그 내부 키의 실제 clear 경로는 코드 대조로 확인하고 close의 직렬화·재호출·종료 후 거부를 공개 interface에서 테스트한다. 정적 근거와 런타임 근거를 보고서에 구분한다.

TDD Skill의 public seam·독립 기대값·작은 검증 단위 원칙을 사용한다. Batch에서 정상 검증의 신규 실패는 즉시 중단 대상이므로, 고의로 실패하는 RED 전용 Stage나 정상 테스트 실패를 무시하는 자동 루프는 만들지 않는다.

## §3. Stage별 변경·완료 조건

| Stage | 변경 파일(수행계획 §5 안) | 검증과 완료 조건 |
|---|---|---|
| 1 | JaspytStringEncryptorTest.java, JaspytLegacyCompatibilityTest.java, stage1 보고 | fixture 이력·변경 전 기준선·합성 기대값 근거 기록. 기존 클래스 런타임 불변, 두 지정 테스트 성공 |
| 2 | AuthenticatedJaspytStringEncryptor.java, AuthenticatedJaspytStringEncryptorTest.java, stage2 보고 | §1 계약·§2 정상/오류/독립 JCA/소거 검증, 지정 누적 테스트 성공 |
| 3 | 대상 build.gradle, JaspytBootPropertyLoadingTest.java, stage3 보고 | api 의존성·최소 소비 compile·로컬 발행 메타데이터·실제 Starter 설정 로딩 검증 성공 |
| 4 | 기존 JaspytStringEncryptor.java(Javadoc만), crypto-jasypt-guide.md, stage4 보고 | Bean/외부 키 책임/재암호화/포맷/예외/소거 한계/배포·롤백 설명, 문서 예시·관련 누적 증거·설계/코드 리뷰 |

매 Stage는 파일 한정 Palantir → 필요한 타깃 검증 → Graphify → Orchestrator의 settled diff/범위/종료 코드/XML/로그/보고 대조 → 해당 Stage 소스·테스트·보고서의 로컬 커밋 1개 순서다. Java에는 명시 타입(var 금지), 클래스명 기반 주입 이름, 상세 메서드/테스트 주석을 적용한다.

Stage 커밋은 4개, 최종 문서 커밋은 최종 승인 때 별도 허가를 요청한다(총 예상 5개, 상한 6). 기존 v1/v2·구현계획·TODO·최종 보고는 Stage 커밋에서 제외한다. WSM·Graphify·빌드·격리 fixture 산출물은 커밋하지 않는다.

## §4. 격리 Boot/소비 검증

생산 의존성 버전·루트 BOM은 변경하지 않는다. 모듈 build.gradle은 Jasypt를 api로 변경하고, 단 하나의 Boot 통합 테스트 소스를 일반 test sourceSet에서 제외한다. 해당 소스는 아래 독립 fixture가 실제 소비자 버전 조합으로 컴파일·실행한다. 기본 모듈 test만 통과했다고 Boot 검증 성공을 주장하지 않는다.

승인 후 `build/task224/` 아래에만 다음 보조 파일을 만든다.

| 경로 | 용도 |
|---|---|
| `build/task224/verify.init.gradle` | 대상 테스트 출력 보호, 세 모듈 전용 file Maven 저장소 Task224 등록 |
| `build/task224/repo/` | cmm·crypto·jasypt의 로컬 발행 메타데이터/JAR |
| `build/task224/fixture/settings.gradle` | 독립 compile/boot 하위 프로젝트, 원본 멀티모듈 include 없음 |
| `build/task224/fixture/build.gradle` | 소비 검증·Boot 버전 고정·대상 FQCN만 실행, 외부 발행 없음 |
| `build/task224/fixture/compile/src/main/java/TypeConsumer.java` | 대상 라이브러리만 의존해 StringEncryptor 타입 생성/호출 코드 컴파일 |
| `build/task224/evidence/` | 명령·종료 코드·로그·새 XML·메타데이터·해시·검증 결과 |

compile 하위 프로젝트에는 Starter/Jasypt 직접 의존성을 넣지 않는다. boot 하위 프로젝트는 같은 라이브러리 산출물과 승인된 Boot 4.0·Starter 5.0 조합을 사용하며, 추적된 `JaspytBootPropertyLoadingTest.java`만 외부 sourceDir로 읽는다. fixture 루트 기준 저장소는 `rootProject.file('../repo')`, 테스트 sourceDir는 `rootProject.file('../../../now-cm/now-cm-crypto-jasypt/src/test/java')`로 고정해 하위 프로젝트 상대경로 혼동을 막는다. 루트의 Boot 4.1 계열 BOM으로 실행한 결과를 사용자 Boot 4.0 호환성 증거로 대체하지 않는다.

fixture의 두 하위 프로젝트에는 file Maven 저장소와 `mavenCentral()`을 명시한다. com.nowone 그룹은 exclusiveContent로 file 저장소에서만 읽게 하며, 외부 의존성은 Maven Central의 기존 캐시에서 offline으로 해석한다. `mavenLocal()`, Nexus, 원본 저장소 classpath는 사용하지 않는다. 로컬 발행이 누락된 경우 다른 저장소의 오래된 com.nowone 산출물이 성공을 가리지 못하게 한다.

검증 패치 버전은 공식 아티팩트가 확인된 **Boot 4.0.0 / Starter 5.0.0**으로 제안한다. 실제 소비자 패치까지 같다고 주장하지 않는다. 새 검증 의존성은 **격리 fixture 안의 추가**로만 명시적으로 승인 요청하며 루트 버전 변수 변경·운영 Starter 설치를 허용하지 않는다.

실제 Boot 검증은 Starter의 property-source 처리와 명명된 custom StringEncryptor를 사용한다. 새 서비스나 자체 ENC 파서를 만들어 Starter 검증을 대체하지 않는다. 합성 ENC 설정을 @ConfigurationProperties에 바인딩하고 실제 원문과 비교한다. 변조/잘못된 키/legacy 형식에서 컨텍스트 또는 명시적 바인딩이 실패하고 ciphertext/기본값으로 조용히 통과하지 않는지 확인한다.

### 4.1 실제 Starter 로딩과 정확한 버전

- boot 프로젝트에 `testImplementation enforcedPlatform('org.springframework.boot:spring-boot-dependencies:4.0.0')`, `testImplementation 'com.github.ulisesbocchio:jasypt-spring-boot-starter:5.0.0'`, BOM 관리 `testImplementation 'org.springframework.boot:spring-boot-starter-test'`와 `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'`를 둔다. testRuntimeClasspath에 4.0.0 제약이 상속되도록 하며 전용 외부 의존성 preflight 구성에도 같은 enforcedPlatform을 적용한다. Starter 5.0.0 parent의 Boot 4.2.0 import가 4.0.0 검증을 바꾸지 않도록 resolved Spring/Boot 버전을 증거로 남긴다. 버전 충돌/제공자 불일치는 자동 보정하지 않는다.
- 테스트용 라이브러리는 `com.nowone:now-cm-crypto-jasypt:1.0.0-SNAPSHOT`이다. Boot 검증은 코어 `DefaultCryptoService`의 AES-256-GCM을 사용하므로 BC 모듈의 별도 로컬 발행은 필요 없다. ARIA-256-GCM은 Stage 2의 기존 BC 테스트 의존성 안에서 검증한다.
- 공식 imports의 진입점은 `com.ulisesbocchio.jasyptspringbootstarter.JasyptSpringBootAutoConfiguration`이다. 테스트는 `SpringApplicationBuilder`와 최소 `@SpringBootConfiguration`, `@EnableAutoConfiguration`, `@EnableConfigurationProperties`를 사용해 imports 자동 발견 자체를 거친다. 이를 직접 import하거나 자체 ENC 파서를 끼워 발견 실패를 가리지 않는다.
- `WebApplicationType.NONE`으로 시작하며 component scan·DB·네트워크 서버를 추가하지 않는다. 별도 고우선순위 MapPropertySource에 합성 ENC 설정을 refresh 전에 등록한다. 외부 환경값의 테스트 입력 덮어쓰기를 막고 실제 Starter의 property-source 변환을 거치게 한다.
- `@DynamicPropertySource`는 사용하지 않는다. 5.0.0은 DynamicValuesPropertySource를 변환 대상에서 제외하므로 이 경로로 성공을 주장하면 안 된다.
- 커스텀 빈 이름 선택의 기본값은 `jasyptStringEncryptor`이며 `jasypt.encryptor.bean`으로 지정할 수 있다. Starter 내부 lazy 빈 `lazyJasyptStringEncryptor`와 구별한다. 테스트는 명시된 이름으로 새 안전 Bean을 등록하고 destroyMethod close를 사용한다. 키 Bean은 암호화된 설정 조회에 의존하지 않도록 구성해 최초 복호화의 순환 의존성을 피한다.
- 테스트는 Environment.getProperty 결과와 @ConfigurationProperties 객체의 값을 각각 원문과 비교하고, 이름으로 조회한 Bean이 새 안전 어댑터인지 확인한다. 누락된 custom Bean 지정, 잘못된 키, tag/IV/ciphertext 변조, raw HEX 수락 금지도 검증한다.
- 컨텍스트는 매 테스트 닫는다. 서비스·키·어댑터는 테스트마다 새로 만들며 실제 환경·운영 키·기존 설정파일은 읽지 않는다. 전체 application config 자동 탐색 대신 합성 테스트 설정만 사용한다.
- 새 소비자 연결은 `@Bean(name="jasyptStringEncryptor", destroyMethod="close")`를 권장 계약으로 제안한다. 현재 소비자의 기존 Bean 등록을 확인했다고 주장하지 않는다. 이 구현계획 승인은 새 안전 경로의 이 등록 방식을 채택하는 승인이고, 실제 외부 소비자 설정 변경은 범위 밖이다.

### 4.2 외부 예외와 로그 한계

Starter 5.0.0의 `DefaultPropertyResolver`는 EncryptionOperationNotPossibleException을 잡으면 원래 `ENC(...)` 값과 placeholder 해석값을 새 DecryptionException 메시지에 넣는다. “우리 예외의 메시지를 지웠으니 전체 Boot 오류도 비밀을 드러내지 않는다”는 보장은 성립하지 않는다.

신규 어댑터는 §1.3의 무원인 CmException으로 오류를 정규화해 Starter의 이 특정 catch/re-wrap 경로를 피한다. 이는 기존 라이브러리 오류 유형을 사용하면서 외부 메시지·원인의 비밀 노출을 줄이기 위한 계약이며 Starter를 수정하지 않는다. Boot 테스트는 정상/실패 로그와 전체 cause/suppressed 그래프에 합성 키·평문 표식이 없는지 확인하고, ciphertext가 상위 진단에 포함되는지 별도로 기록한다. 테스트 진단은 값 원문을 공개 보고서에 복사하지 않는다.

로그 누출 주장은 Boot 테스트 안에서 캡처한 메모리 출력으로 검사한다. fixture의 Test 태스크에도 showStandardStreams=false, JUnit XML includeSystemOutLog/includeSystemErrLog=false, HTML 보고 비활성화를 별도 적용한다. 보고서에서 출력을 껐다는 사실을 런타임 로그에 비밀이 없다는 증거로 대신하지 않는다. 실패 assertion에는 캡처 문자열/키/평문 자체를 출력하지 않고 고정 설명과 판정만 남긴다.

운영 소비자의 전체 로깅·Actuator 환경 노출·placeholder 구성까지 라이브러리만으로 통제하지 못한다. 키를 평문 설정과 같은 파일에 두지 않는 공급 방식·오류 진단 접근권한·불필요한 원인 출력 금지는 운영 도입 점검 항목으로 명시한다.

### 4.3 읽기 조사 근거

- [Starter 5.0.0 parent POM](https://repo1.maven.org/maven2/com/github/ulisesbocchio/jasypt-spring-boot-parent/5.0.0/jasypt-spring-boot-parent-5.0.0.pom): 실제 버전·Jasypt 1.9.3·Boot 4.2.0 import 확인.
- [5.0.0 imports](https://github.com/ulisesbocchio/jasypt-spring-boot/blob/jasypt-spring-boot-parent-5.0.0/jasypt-spring-boot-starter/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports): Starter 자동 구성 진입점.
- [5.0.0 DefaultPropertyResolver](https://github.com/ulisesbocchio/jasypt-spring-boot/blob/jasypt-spring-boot-parent-5.0.0/jasypt-spring-boot/src/main/java/com/ulisesbocchio/jasyptspringboot/resolver/DefaultPropertyResolver.java): 예외 변환과 placeholder 해석.
- [5.0.0 README](https://github.com/ulisesbocchio/jasypt-spring-boot/blob/jasypt-spring-boot-parent-5.0.0/README.md): Boot 4.0 계열 지원 선언과 DynamicPropertySource 제약. 문서의 지원 선언을 실제 fixture 실행 성공으로 간주하지 않는다.
- Gradle 공식 [JUnitXmlReport](https://docs.gradle.org/current/javadoc/org/gradle/api/tasks/testing/JUnitXmlReport.html)의 includeSystemOutLog/includeSystemErrLog는 8.8부터 존재한다. 현재 Wrapper 9.1.0에서 해당 출력 보호 구성을 제안하며 실행 성공은 아직 미입증이다.
- [Spotless 8.10.3 IDE hook 문서](https://github.com/diffplug/spotless/blob/gradle/8.10.3/plugin-gradle/IDE_HOOK.md)는 `-PspotlessIdeHook`의 절대경로 및 쉼표 구분 다중 파일 제한을 명시한다. 해당 버전의 공식 문서를 확인했으며 실제 호출 전에도 대상 파일 목록과 호출 후 diff 경계를 대조한다. dry-run만으로 포맷 대상 파일 제한을 입증했다고 주장하지 않는다.

## §5. 실행 명령과 증거 — 모두 NOT_RUN

아래는 이 구현계획 승인에 포함할 실행 범위다. 최초 실행 전 git status·HEAD·승인 v2 해시·범위와 예산을 재확인한다. 승인된 조사/격리 산출물 외 변경이 있으면 멈춘다.

Wrapper의 --offline은 Wrapper 자체의 배포본 다운로드까지 막지 않는다. 따라서 gradle-wrapper.properties와 실제 GRADLE_USER_HOME의 해당 배포본/실행 파일을 읽기로 먼저 확인하고, 캐시가 없으면 Wrapper를 실행하지 않는다. 로컬 JDK 25가 준비돼 있는지도 확인한다. 검증 태스크의 JDK 자동 공급·Wrapper/의존성 설치를 오프라인 검증에 포함하지 않는다.

fixture에는 로컬 미발행 라이브러리를 제외한 Boot/Starter/테스트 의존성만 담은 전용 resolvable configuration과 `:boot:resolveExternalVerification` 태스크를 둔다. 아래 명령의 dry-run 및 offline 해석을 **소스 수정·자동 Stage 진입 전** 수행해 검증 의존성 부족을 먼저 판정한다. 실제 dependency 해석·출력된 선택 버전이 증거이며, 캐시 디렉터리 존재만으로 준비 완료라 하지 않는다.

```powershell
./gradlew.bat --offline --console=plain -p build/task224/fixture :boot:resolveExternalVerification --dry-run
./gradlew.bat --offline --console=plain -p build/task224/fixture :boot:resolveExternalVerification
```

선택 버전이 4.0.0/5.0.0과 다르거나 의존성이 없으면 임의 다운로드·대체 없이 중단한다. 이는 소스 변경을 허용하는 우회 태스크가 아니며 프로젝트 컴파일·테스트·게시를 의존하지 않는다.

### 5.1 변경 전 기준선

기존 테스트는 println으로 결과를 출력한다. 원본 값을 콘솔·XML·HTML 보고서에 노출하지 않도록 init에서 showStandardStreams=false, JUnit XML includeSystemOutLog/includeSystemErrLog=false, HTML 보고 비활성화를 적용한다. 전체 로그를 공개 보고서로 복사하지 않는다. Gradle 내부 binary 테스트 출력까지 완전 비기록을 보장한다고 주장하지 않으며 해당 산출물은 Git 무시 경로에만 둔다. 운영 자료를 넣지 않는다.

```powershell
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --dry-run
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --rerun-tasks
```

기준선은 자동 Stage 시작 전에 별도 확보한다. 평가에서 알려진 2건 중 복호 fixture 1건 실패만 기존 실패 후보로 분류하며, 실제 새 Windows XML로 확정한다. 실제 종료 코드 1을 그대로 기록하며 exit 0으로 바꿔 보고하지 않는다. 평가와 다른 환경/실패면 자동 수정하지 않고 보고한다. Batch 실행 중의 정상 검증에는 모든 타깃 exit 0을 요구한다. 원본 키·기존 암호문·평문은 보고서에 게시하지 않는다.

### 5.2 Stage 1 이후 타깃 테스트

```powershell
# Stage 1: 원문 출력 제거 후 두 클래스
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --tests "com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest" --rerun-tasks
# Stage 2~4: 위 두 클래스 + 신규 안전 계약
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-crypto-jasypt:test --tests "com.nowone.cm.crypto.jaspyt.JaspytStringEncryptorTest" --tests "com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest" --tests "com.nowone.cm.crypto.jaspyt.AuthenticatedJaspytStringEncryptorTest" --rerun-tasks
```

각 명령은 같은 인자의 --dry-run을 먼저 확인한다. 대상 외 test/GenTest·자동 포맷·Nexus/외부 게시·서버·DB 태스크가 없는지 검사한다. 의존 모듈의 컴파일/JAR만 허용하며 루트 전체 build/test는 실행하지 않는다.

### 5.3 Stage 3 로컬 발행 및 소비 검증

init은 cmm·crypto·jasypt 세 모듈에만 이름 Task224, URL `root/build/task224/repo`의 file Maven 저장소를 추가한다. 기존 nowoneNexus 저장소는 호출하지 않는다. `publish`, `publishToMavenLocal` 등 포괄 태스크는 금지한다.

```powershell
./gradlew.bat --offline --console=plain -I build/task224/verify.init.gradle :now-cm:now-cm-cmm:publishMavenJavaPublicationToTask224Repository :now-cm:now-cm-crypto:publishMavenJavaPublicationToTask224Repository :now-cm:now-cm-crypto-jasypt:publishMavenJavaPublicationToTask224Repository
./gradlew.bat --offline --console=plain -p build/task224/fixture :compile:compileJava --rerun-tasks
./gradlew.bat --offline --console=plain -p build/task224/fixture :boot:test --tests "com.nowone.cm.crypto.jaspyt.JaspytBootPropertyLoadingTest" --rerun-tasks
```

같은 명령의 dry-run을 먼저 대조하고 실제 Task224 게시 URL이 Worktree 안 file 경로인지 확인한다. POM의 Jasypt compile scope와 module metadata apiElements/runtimeElements, 소비 resolved dependency를 대조한다. metadata 검증이 소비 compile 성공을 대체하지 않으며, Starter가 없는 compile 프로젝트의 성공을 별도 증거로 남긴다.

모든 실행은 offline이다. 캐시·Wrapper·검증 의존성이 없으면 다운로드·버전 변경·우회 없이 중단하고 필요한 최소 준비를 별도 승인 요청한다. 네트워크 의존성 설치는 이 구현계획의 자동 실행 범위가 아니다.

### 5.4 포맷·Graphify·결과 수집

- 대상 모듈의 Java 파일만 `:now-cm:now-cm-crypto-jasypt:spotlessJavaApply "-PspotlessIdeHook=<해당 Stage Java 절대 경로, 쉼표 구분>"`로 한정한다. 동일 dry-run·허용 파일 경계를 확인하며 범위 밖 포맷은 금지한다.
- Java 변경 Stage마다 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`를 Worktree에서 1회 실행한다. HTML 생성 금지, 외부 Worktree 그래프 반입 금지. 갱신 실패는 숨기지 않으며 Batch 중단 조건으로 다룬다.
- 매 실행의 시작/종료 시각·정확한 명령·직접 종료 코드·새 XML의 클래스 집합·건수/실패/오류/건너뜀·SHA-256·메타데이터 경로를 `build/task224/evidence/`에 보존한다. 캐시·UP-TO-DATE·옛 보고서를 새 테스트 성공 증거로 쓰지 않는다.
- Stage 4에서는 변경이 문서/Javadoc뿐인 주장을 정적 diff로 확인하고, 유효한 Stage 2/3 증거는 재사용한다. 컴파일에 영향이 있으면 해당 타깃만 재검증한다. 전체 suite는 실행하지 않는다.

## §6. 승인 경계·자동 진행·롤백

현재 Stage 1~4 Batch 사전 승인은 유효하지만 이 구현계획과 소스 수정·기준선/검증·파일 한정 포맷·Graphify·Stage 커밋 4건은 미승인이다. 승인 뒤에도 자동 전이는 사전 승인 범위, 성공 Stage 커밋, 정상 검증 exit 0과 신규/기준선 초과 실패 0, 허용 경로, 중단 사유 없음이 모두 맞을 때만 한다.

검증 실패·범위 밖 변경·미결 설계·120분/30파일/6커밋 초과·파괴적 조작·외부 연동 필요·사용자 변경 충돌의 7조건 중 하나면 즉시 hold BLOCKED로 중단한다. 대안을 임의 적용하지 않으며 미완료 Stage는 커밋하지 않는다. 소스 실패를 테스트 비활성화나 로그 누락으로 덮지 않는다.

이번 작업은 운영 설정을 바꾸거나 실제 기존 암호문을 재암호화하지 않는다. 사용자는 새 안전 Bean으로 전환할 때 개발·테스트 설정값을 새 방식으로 준비해야 한다. 운영 도입 전 외부 키 공급·권한·회전·예외 로그·소비자 버전을 별도 점검한다. 코드 롤백으로 새 ciphertext:IV를 구형 raw-HEX 리더가 읽을 수 있다고 안내하지 않는다.

가이드는 새 어댑터의 encrypt 반환값을 `ENC(...)`로 감싸는 조립 예시와 같은 Bean을 사용하는 읽기를 설명한다. Jasypt 기본 PBE 암호문이나 Maven 플러그인의 기본 암호화 결과를 새 코어 형식과 호환된다고 안내하지 않는다. Starter 기본 encryptor의 알고리즘 속성이 custom Bean의 StaticKey 설정을 자동 변경한다고도 설명하지 않는다.

**현재 승인 요청:** 구현계획서 v1의 interface/키32바이트/수명·오류·검증 seam, §3의 소스·테스트·문서, §4의 격리 Boot 검증 의존성 및 §5의 기준선·dry-run·타깃 검증·로컬 file 게시·파일 한정 포맷·Graphify·Stage 커밋 4건을 승인해 주세요. 최종 결과·최종 문서 커밋·merge·push·Issue 종료는 별도 승인 대상이다.
