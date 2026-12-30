# now-cm-security-cert-bc 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-07 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-cm/now-cm-security-cert-bc` (소스 1 클래스) + 관련 부모 클래스 1 |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없음)** |

---

## 0. 개요

### 0.1 분석 배경
- 작업지시자 요청에 따라 `now-cm-security-cert-bc` 모듈의 BouncyCastle 기반 Self-Signed X.509 인증서 발급 구현체를 정적 분석.
- 본 보고서는 **개선 제안 정리**이며, 실제 소스 수정은 포함하지 않는다.
- AGENTS.md 규칙에 따라 실제 리팩토링을 진행하려면 GitHub Issue 등록 → 작업지시자 승인 → 수행 계획서 → 구현 계획서 순서가 필요하다.

### 0.2 분석 기준
1. 코드 악취 및 가독성 (Code Smells & Readability)
2. 성능 및 비효율성 (Performance & Efficiency)
3. Modern Java & Spring Best Practices
4. 예외 처리 및 견고성 (Exception Handling & Reliability)

### 0.3 심각도 분류
- 🚨 **HIGH** : 보안 / 안정성에 직접 영향
- ⚠️ **MEDIUM** : 유지보수성 / 확장성에 영향
- 🟢 **LOW** : 코드 정리 수준

---

## 1. 분석 대상 구조

```
now-cm-security-cert-bc/
└── src/main/java/com/nowone/cm/crypto/service/impl/
    └── BcSelfSignedCertificateService.java (91 lines, BC 구현체)

now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/
└── AbstractSelfSignedCertificateService.java (35 lines, 공통 추상)

now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/
└── SelfSignedCertificateService.java (인터페이스, 47 lines)
```

핵심 구현 파일은 `BcSelfSignedCertificateService.java` 단 1개이며, 인증서 발급의 모든 책임(키 식별자 계산, 빌더 구성, ContentSigner 구성, 컨버터 호출)을 한 클래스가 담당한다.

---

## 2. 발견 항목 (요약)

| # | 심각도 | 분류 | 항목 | 대상 라인 |
|---|--------|------|------|-----------|
| 1 | 🚨 HIGH | 보안 | SHA-1 사용 (SKI/AKI 해시) | `BcSelfSignedCertificateService.java:43-44, 58-59` |
| 2 | 🚨 HIGH | 설계 | `BasicConstraints(true)` 하드코딩 → CA 강제 | `BcSelfSignedCertificateService.java:82` |
| 3 | 🚨 HIGH | 견고성 | `catch (Exception e)` 로깅/컨텍스트 누락 | `BcSelfSignedCertificateService.java:87-89` |
| 4 | ⚠️ MED | 가독성 | `createSubjectKeyId` / `createAuthorityKeyId` 중복 코드 | `BcSelfSignedCertificateService.java:41-62` |
| 5 | ⚠️ MED | 성능 | `new BouncyCastleProvider()` 매 호출 생성 | `BcSelfSignedCertificateService.java:85` |
| 6 | ⚠️ MED | 성능 | `BcDigestCalculatorProvider` 매 호출 생성 | `BcSelfSignedCertificateService.java:43-44, 58-59` |
| 7 | ⚠️ MED | 견고성 | 일련번호 충돌 위험 (epoch millis) | `BcSelfSignedCertificateService.java:75` |
| 8 | ⚠️ MED | 견고성 | 입력 파라미터 null 검증 부재 | `BcSelfSignedCertificateService.java:65` |
| 9 | ⚠️ MED | 가독성 | `SubjectPublicKeyInfo` 중복 디코딩 | `BcSelfSignedCertificateService.java:42, 57` |
| 10 | ⚠️ MED | 모던 자바 | 하드코딩 알고리즘 기본값 `"SHA256withRSA"` | `AbstractSelfSignedCertificateService.java:23` |
| 11 | 🟢 LOW | 가독성 | 주석 처리된 죽은 코드 | `AbstractSelfSignedCertificateService.java:11-15` |
| 12 | 🟢 LOW | 모던 자바 | `java.util.Date` 사용 (Instant 권장) | `BcSelfSignedCertificateService.java:12, 68-69` |
| 13 | 🟢 LOW | 가독성 | 클래스/메서드 Javadoc 누락·오기 | 다수 |
| 14 | 🟢 LOW | 견고성 | 클래스 `final` 누락 | `BcSelfSignedCertificateService.java:32` |
| 15 | 🟢 LOW | 가독성 | 파라미터 명명 불일치 (`keyPair` vs `pair`) | `BcSelfSignedCertificateService.java:65` |
| 16 | 🟢 LOW | 견고성 | 테스트 코드 부재 | `src/test/` 디렉토리 없음 |

---

## 3. 상세 분석

### 3.1 🚨 [HIGH] SHA-1 사용 (SKI/AKI 해시)

#### 📍 대상
- `BcSelfSignedCertificateService.java:43-44, 58-59`

#### ⚠️ 문제점
```java
final DigestCalculator digCalc =
        new BcDigestCalculatorProvider().get(new AlgorithmIdentifier(OIWObjectIdentifiers.idSHA1));
```
- BouncyCastle 1.80 기준 `OIWObjectIdentifiers.idSHA1` 자체는 deprecate 마킹이 없지만, NIST SP 800-131A Rev.2 / CAB Forum Baseline Requirements(v2.0+)에서 SHA-1은 **디지털 서명·해시 용도로 더 이상 허용되지 않는다**.
- X.509 SKI/AKI 확장의 해시는 사실상 디지털 지문(fingerprint) 용도이나, 동일 코드베이스를 CA 발급 경로로 재사용할 경우 동일 패턴이 그대로 사용될 위험이 있다.
- Java 21+에서 `MessageDigest.getInstance("SHA-1")`은 보안 정책에 따라 비활성화될 수 있다.

#### ✅ 개선안

**Before**
```java
private SubjectKeyIdentifier createSubjectKeyId(final PublicKey publicKey) throws OperatorCreationException {
    final SubjectPublicKeyInfo publicKeyInfo = SubjectPublicKeyInfo.getInstance(publicKey.getEncoded());
    final DigestCalculator digCalc =
            new BcDigestCalculatorProvider().get(new AlgorithmIdentifier(OIWObjectIdentifiers.idSHA1));
    return new X509ExtensionUtils(digCalc).createSubjectKeyIdentifier(publicKeyInfo);
}
```

**After**
```java
// SHA-256으로 상향 (CAB Forum 권장)
private static final AlgorithmIdentifier SKI_DIGEST_ALG =
        new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256);

private SubjectKeyIdentifier createSubjectKeyId(final SubjectPublicKeyInfo spki) throws OperatorCreationException {
    return new X509ExtensionUtils(createDigestCalculator()).createSubjectKeyIdentifier(spki);
}
```

#### 🎯 기대 효과
- 보안: SHA-1 의존성 제거. 추후 CA 발급 경로로 확장 시 별도 변경 불필요
- 정책 준수: NIST SP 800-131A, CAB Forum BR 충족

---

### 3.2 🚨 [HIGH] `BasicConstraints(true)` 하드코딩

#### 📍 대상
- `BcSelfSignedCertificateService.java:82`

#### ⚠️ 문제점
```java
.addExtension(Extension.basicConstraints, true, new BasicConstraints(true));
```
- 두 번째 인자 `true`(=critical), 세 번째 인자 `new BasicConstraints(true)`(=cA=true) 가 **하드코딩**되어, 본 구현은 항상 **CA 인증서**만 발급한다.
- 일반 End-Entity(서버/클라이언트 TLS) 인증서를 발급하려는 호출자는 별도 구현이 필요하거나 cA=true 인 부적절한 인증서를 발급받게 된다.
- 인터페이스(`SelfSignedCertificateService`)에도 `boolean isCa` 파라미터가 없어 정책 제어가 불가능하다.

#### ✅ 개선안

**Before**
```java
@Override
public X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm) {
    // ...
    .addExtension(Extension.basicConstraints, true, new BasicConstraints(true));
}
```

**After (Step 1: 인터페이스 확장, breaking change)**
```java
// SelfSignedCertificateService.java
X509Certificate generate(String dn, KeyPair pair, int days, String algorithm, boolean isCa);
```

**After (Step 2: BC 구현 반영)**
```java
private static final boolean DEFAULT_CRITICAL = true;

private X509v3CertificateBuilder appendBasicConstraints(
        X509v3CertificateBuilder builder, boolean isCa) {
    return builder.addExtension(
            Extension.basicConstraints,
            DEFAULT_CRITICAL,
            new BasicConstraints(isCa));
}

@Override
public X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm, boolean isCa) {
    // ...
    final X509v3CertificateBuilder certificateBuilder = new JcaX509v3CertificateBuilder(...)
            .addExtension(Extension.subjectKeyIdentifier, false, createSubjectKeyId(publicKeyInfo))
            .addExtension(Extension.authorityKeyIdentifier, false, createAuthorityKeyId(publicKeyInfo))
            .addExtension(Extension.basicConstraints, DEFAULT_CRITICAL, new BasicConstraints(isCa));
    // ...
}
```

#### 🎯 기대 효과
- 확장성: CA 인증서 / End-Entity 인증서 모두 동일한 경로로 발급
- 안전성: 호출자가 의도치 않게 CA 인증서를 발급하는 사고 차단
- 정책 일치: 호출 측 요구사항(`isCa`)을 명시적으로 표현

---

### 3.3 🚨 [HIGH] `catch (Exception e)` 로깅/컨텍스트 누락

#### 📍 대상
- `BcSelfSignedCertificateService.java:66-89`

#### ⚠️ 문제점
```java
@Override
public X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm) {
    try {
        // ...
        return new JcaX509CertificateConverter()
                .setProvider(new BouncyCastleProvider())
                .getCertificate(certificateBuilder.build(contentSigner));
    } catch (Exception e) {
        throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
    }
}
```
- `catch (Exception e)` 는 너무 광범위하여 `NullPointerException`, `IllegalArgumentException` 같은 **프로그래밍 오류**까지 `CRYPTO_ERROR` 로 래핑되어버린다.
- 운영 시 어떤 DN / algorithm / keyPair 로 실패했는지 컨텍스트가 없다.
- 인증서 발급은 보안·감사 추적 대상이므로 실패 입력을 로그로 남기는 것이 필수다.

#### ✅ 개선안

**Before**
```java
} catch (Exception e) {
    throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
}
```

**After**
```java
private static final Logger log = LoggerFactory.getLogger(BcSelfSignedCertificateService.class);

@Override
public X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm, boolean isCa) {
    Objects.requireNonNull(dn, "dn is required");
    Objects.requireNonNull(keyPair, "keyPair is required");
    Objects.requireNonNull(keyPair.getPrivate(), "private key is required");
    Objects.requireNonNull(keyPair.getPublic(), "public key is required");
    Objects.requireNonNull(algorithm, "algorithm is required");
    if (days <= 0) {
        throw new IllegalArgumentException("days must be positive: " + days);
    }

    try {
        // ...
        return new JcaX509CertificateConverter()
                .setProvider(BouncyCastleProviderHolder.PROVIDER)
                .getCertificate(certificateBuilder.build(contentSigner));
    } catch (OperatorCreationException | CertificateException e) {
        // 운영 진단용 컨텍스트 확보
        log.warn("Failed to generate self-signed certificate. dn={}, algorithm={}, days={}, isCa={}",
                dn, algorithm, days, isCa, e);
        throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
    }
}
```

#### 🎯 기대 효과
- 견고성: NPE/IAE 같은 프로그래밍 오류는 래핑하지 않고 전파 → 빠른 디버깅
- 추적성: 실패 시 DN/algorithm/days 가 로그에 남음 → 감사/포렌식 대응
- 보안: 인증서 발급 실패 패턴 분석으로 침해 시도를 탐지할 수 있는 시그널 제공

---

### 3.4 ⚠️ [MED] `createSubjectKeyId` / `createAuthorityKeyId` 중복 코드

#### 📍 대상
- `BcSelfSignedCertificateService.java:41-62`

#### ⚠️ 문제점
- 두 메서드는 (a) `SubjectPublicKeyInfo` 추출, (b) `BcDigestCalculatorProvider` 생성, (c) `DigestCalculator` 생성까지 거의 동일한 절차를 거친다.
- 본 클래스 내에서만 4줄 × 2회 + 동일 의도 메서드 시그니처 2개 = **코드 중복(Duplicated Code)**.

#### ✅ 개선안

**Before**
```java
private SubjectKeyIdentifier createSubjectKeyId(final PublicKey publicKey) throws OperatorCreationException {
    final SubjectPublicKeyInfo publicKeyInfo = SubjectPublicKeyInfo.getInstance(publicKey.getEncoded());
    final DigestCalculator digCalc =
            new BcDigestCalculatorProvider().get(new AlgorithmIdentifier(OIWObjectIdentifiers.idSHA1));
    return new X509ExtensionUtils(digCalc).createSubjectKeyIdentifier(publicKeyInfo);
}

private AuthorityKeyIdentifier createAuthorityKeyId(final PublicKey publicKey) throws OperatorCreationException {
    final SubjectPublicKeyInfo publicKeyInfo = SubjectPublicKeyInfo.getInstance(publicKey.getEncoded());
    final DigestCalculator digCalc =
            new BcDigestCalculatorProvider().get(new AlgorithmIdentifier(OIWObjectIdentifiers.idSHA1));
    return new X509ExtensionUtils(digCalc).createAuthorityKeyIdentifier(publicKeyInfo);
}
```

**After**
```java
private static final X509ExtensionUtils EXT_UTILS = createExtensionUtils();

private static X509ExtensionUtils createExtensionUtils() {
    try {
        DigestCalculator sha256 = new BcDigestCalculatorProvider()
                .get(new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256));
        return new X509ExtensionUtils(sha256);
    } catch (OperatorCreationException e) {
        throw new IllegalStateException("BC SHA-256 digest provider unavailable", e);
    }
}

private SubjectKeyIdentifier createSubjectKeyId(SubjectPublicKeyInfo spki) {
    return EXT_UTILS.createSubjectKeyIdentifier(spki);
}

private AuthorityKeyIdentifier createAuthorityKeyId(SubjectPublicKeyInfo spki) {
    return EXT_UTILS.createAuthorityKeyIdentifier(spki);
}
```

#### 🎯 기대 효과
- 가독성: 중복 제거, 의도가 메서드명에 명확히 드러남
- 성능: `X509ExtensionUtils` 인스턴스가 클래스 로딩 시 1회만 생성 (이후 §3.5와 시너지)
- 일관성: SKI/AKI 의 해시 알고리즘이 한 곳에서 결정됨

---

### 3.5 ⚠️ [MED] `new BouncyCastleProvider()` / `BcDigestCalculatorProvider` 매 호출 생성

#### 📍 대상
- `BcSelfSignedCertificateService.java:43-44, 58-59, 85`

#### ⚠️ 문제점
```java
return new JcaX509CertificateConverter()
        .setProvider(new BouncyCastleProvider())          // ← 매 호출 신규 인스턴스
        .getCertificate(certificateBuilder.build(contentSigner));
```
- `BouncyCastleProvider` 는 JDK Security Provider 이며, 내부에 수백 개의 알고리즘 별칭/속성 맵을 등록한다. 매 호출마다 인스턴스를 생성하는 것은 비싸다(보통 100~500ms, JCE 내부 lookup 비용 포함).
- 정적(static) 변수로 단일 인스턴스를 두면 JVM 전역에서 1회만 초기화된다.
- `BcDigestCalculatorProvider` 도 동일하게 재사용 가능하다(스레드 안전).

#### ✅ 개선안

**Before**
```java
return new JcaX509CertificateConverter()
        .setProvider(new BouncyCastleProvider())
        .getCertificate(certificateBuilder.build(contentSigner));
```

**After**
```java
package com.nowone.cm.crypto.service.impl;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

public final class BcSelfSignedCertificateService extends AbstractSelfSignedCertificateService {

    /** BouncyCastle provider 싱글톤. BC는 thread-safe 하다고 공식 문서화됨. */
    private static final BouncyCastleProvider PROVIDER = ensureProvider();

    private static BouncyCastleProvider ensureProvider() {
        if (java.security.Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            java.security.Security.addProvider(new BouncyCastleProvider());
        }
        return new BouncyCastleProvider(); // 로컬 캐시 인스턴스(스레드 안전)
    }
}
```

#### 🎯 기대 효과
- 성능: 매 호출 Provider 인스턴스 생성 비용 제거 → 발급 TPS 상승
- JVM 안정성: 동일 클래스 로더 내 중복 등록 방지 (`Security.addProvider` 는 멱등 보장)
- 테스트 용이성: 정적 인스턴스라 Mock 으로 교체하기 어려우니 인터페이스 분리를 권장(§6 후속 항목 참조)

---

### 3.6 ⚠️ [MED] 일련번호(serial) 충돌 위험 — `epoch millis`

#### 📍 대상
- `BcSelfSignedCertificateService.java:75`

#### ⚠️ 문제점
```java
BigInteger.valueOf(now.toEpochMilli()),
```
- 인증서 일련번호는 RFC 5280 §4.1.2.2 에 따라 발급자(issuer) 내에서 **유일해야 한다**.
- 동일 ms 내에서 다중 발급(예: 부트 시점 일괄 발급, 자동화 테스트) 시 동일 일련번호가 발급될 수 있다.
- 또한 `epoch millis` (≈1.7×10¹²) 는 64-bit 정수 범위지만, 일부 HSM/JDK 가 63-bit 양수만을 일련번호로 허용하는 경우가 있어 호환성 보장이 약하다.
- RFC 5280 권고는 **무작위 64-bit 이상 비협상(non-negative) 정수**다.

#### ✅ 개선안

**Before**
```java
BigInteger.valueOf(now.toEpochMilli()),
```

**After**
```java
private static final SecureRandom RNG = new SecureRandom();
private static final long MAX_SERIAL = (1L << 63) - 1;

private static BigInteger newSerialNumber() {
    // RFC 5280 §4.1.2.2: 63-bit 양의 정수 + 발급자 유일성
    long candidate;
    BigInteger serial;
    do {
        candidate = Math.abs(RNG.nextLong()) & MAX_SERIAL;
        serial = BigInteger.valueOf(candidate);
    } while (serial.signum() == 0);
    return serial;
}
```

#### 🎯 기대 효과
- 견고성: ms 충돌·테스트 동시 실행에서도 일련번호 유일성 보장
- 호환성: 63-bit 양수로 제한하여 구형 HSM/툴과의 호환성 확보
- 보안: 예측 불가(serial entropy) → 발급 패턴 추측 방지

---

### 3.7 ⚠️ [MED] 입력 파라미터 null 검증 부재

#### 📍 대상
- `BcSelfSignedCertificateService.java:65-71`
- `AbstractSelfSignedCertificateService.java:22-33`

#### ⚠️ 문제점
- `dn`, `keyPair`, `keyPair.getPrivate()`, `keyPair.getPublic()`, `algorithm` 이 모두 null 가능.
- null `keyPair` 가 들어가면 `new JcaContentSignerBuilder(algorithm).build(null)` 까지 가서 `OperatorCreationException` 같은 일반 메시지로 변환되어 디버깅이 어렵다.

#### ✅ 개선안
- §3.3 개선안 코드에 포함. `Objects.requireNonNull` 로 가드한다.

#### 🎯 기대 효과
- 실패 위치 명확화: NPE 가 가드 시점(서비스 진입)에서 즉시 발생
- 계약 강화: 인터페이스에 `@NonNull` 을 명시하거나 Javadoc `@throws NullPointerException` 명시

---

### 3.8 ⚠️ [MED] `SubjectPublicKeyInfo` 중복 디코딩

#### 📍 대상
- `BcSelfSignedCertificateService.java:42, 57`

#### ⚠️ 문제점
- `keyPair.getPublic().getEncoded()` → ASN.1 DER 디코딩 → `SubjectPublicKeyInfo` 를 SKI/AKI 두 메서드에서 각각 1회씩 = **2회 중복 디코딩**.
- 동일 입력(`keyPair.getPublic()`)이므로 한 번만 계산해 공유하는 것이 맞다.

#### ✅ 개선안
- §3.4 개선안과 결합하여 `SubjectPublicKeyInfo` 를 한 번만 추출해 두 메서드에 전달.

**Before**
```java
.addExtension(Extension.subjectKeyIdentifier, false, createSubjectKeyId(keyPair.getPublic()))
.addExtension(Extension.authorityKeyIdentifier, false, createAuthorityKeyId(keyPair.getPublic()))
```

**After**
```java
final SubjectPublicKeyInfo spki = SubjectPublicKeyInfo.getInstance(keyPair.getPublic().getEncoded());
// ...
.addExtension(Extension.subjectKeyIdentifier, false, createSubjectKeyId(spki))
.addExtension(Extension.authorityKeyIdentifier, false, createAuthorityKeyId(spki))
```

#### 🎯 기대 효과
- 성능: ASN.1 DER 디코딩 1회 절감 (RSA-4096 등 큰 키에서 수십 μs)
- 가독성: 동일 입력이 한 변수에 명확히 표현

---

### 3.9 ⚠️ [MED] 하드코딩 알고리즘 기본값 `"SHA256withRSA"`

#### 📍 대상
- `AbstractSelfSignedCertificateService.java:23`

#### ⚠️ 문제점
```java
public X509Certificate generate(String dn, KeyPair pair, int days) {
    return generate(dn, pair, days, "SHA256withRSA");
}
```
- "SHA256withRSA" 가 문자열 리터럴로 박혀 있어, 키 알고리즘이 RSA 가 아닐 때(예: EC 키 + "SHA256withECDSA") 호출자가 매번 전체 알고리즘을 전달해야 한다.
- 향후 양자 내성 알고리즘(PQC, ML-DSA 등) 도입 시에도 호출 측에서 매번 분기를 작성해야 한다.

#### ✅ 개선안

**Before**
```java
public X509Certificate generate(String dn, KeyPair pair, int days) {
    return generate(dn, pair, days, "SHA256withRSA");
}
```

**After**
```java
package com.nowone.cm.crypto.constant;

public final class CryptoConstants {
    /** RSA 키용 기본 서명 알고리즘 */
    public static final String DEFAULT_RSA_SIG_ALG = "SHA256withRSA";
    /** EC 키용 기본 서명 알고리즘 */
    public static final String DEFAULT_EC_SIG_ALG = "SHA256withECDSA";
    private CryptoConstants() {}
}
```
```java
// AbstractSelfSignedCertificateService.java
public X509Certificate generate(String dn, KeyPair pair, int days) {
    String algorithm = (pair.getPublic().getAlgorithm().equalsIgnoreCase("EC"))
            ? CryptoConstants.DEFAULT_EC_SIG_ALG
            : CryptoConstants.DEFAULT_RSA_SIG_ALG;
    return generate(dn, pair, days, algorithm);
}
```

#### 🎯 기대 효과
- 가독성: 매직 스트링 제거, 상수 집중 관리
- 호환성: RSA/EC 혼합 환경에서도 안전한 기본값 자동 선택

---

### 3.10 🟢 [LOW] 주석 처리된 죽은 코드

#### 📍 대상
- `AbstractSelfSignedCertificateService.java:11-15`

#### ⚠️ 문제점
```java
// private static final String CERTIFICATE_ALIAS = "YOUR_CERTIFICATE_NAME";
// private static final String CERTIFICATE_ALGORITHM = "RSA";
// private static final String CERTIFICATE_DN = "CN=cn, O=o, L=L, ST=il, C= c";
// private static final String CERTIFICATE_NAME = "keystore.test";
// private static final int CERTIFICATE_BITS = 1024;
```
- 주석 처리된 상수가 그대로 남아 있다. VCS 가 히스토리를 보존하므로 **삭제**가 원칙.

#### ✅ 개선안
- 해당 5줄을 통째로 삭제.

#### 🎯 기대 효과
- 가독성: 클래스 시작부 노이즈 제거

---

### 3.11 🟢 [LOW] `java.util.Date` 사용 (Instant 권장)

#### 📍 대상
- `BcSelfSignedCertificateService.java:12, 68-69`

#### ⚠️ 문제점
- `Date` 는 가변(mutable) + 레거시 클래스. Java 8+ 표준은 `Instant`.
- 다만 BouncyCastle `X509v3CertificateBuilder.setNotBefore(Date)` 가 `Date` 만 받으므로 변환이 필요하긴 하다. 이 경우 **변환 지점만 좁게** 가져가는 것이 좋다.

#### ✅ 개선안
```java
// 현재
final Date notBefore = Date.from(now);
final Date notAfter = Date.from(now.plus(Duration.ofDays(days)));

// 개선안 — 의미를 명확히
final Instant notBeforeInstant = now;
final Instant notAfterInstant = now.plus(Duration.ofDays(days));
final Date notBefore = Date.from(notBeforeInstant);
final Date notAfter = Date.from(notAfterInstant);
```

#### 🎯 기대 효과
- 가독성: `Instant` 로 의도(절대시점) 표현, `Date` 는 BC API 어댑터로만 사용

---

### 3.12 🟢 [LOW] Javadoc 누락·오기

#### 📍 대상
- `BcSelfSignedCertificateService.java` (클래스 자체 Javadoc 없음)
- `SelfSignedCertificateService.java` (모든 메서드 Javadoc 본문이 "Example" 로 시작 — 의도상 "Certificate" 의 오기로 추정)

#### ⚠️ 문제점
- 인증서 발급은 보안 핵심 API 이므로 Javadoc 으로 **DN 형식 예시, algorithm 형식, 반환값 불변 여부, 예외 발생 조건**을 명시해야 한다.
- "Example" 은 의미상 오기.

#### ✅ 개선안
- 클래스 Javadoc 추가 (책임, thread-safety 정책, 구현체 알고리즘 명시).
- 인터페이스 Javadoc 의 "Example" → "Certificate" 로 정정.

#### 🎯 기대 효과
- 가독성/사용성: 호출자가 사전에 예외 조건을 인지
- 일관성: 프로젝트 전반의 Javadoc 컨벤션 준수

---

### 3.13 🟢 [LOW] 클래스 `final` 누락

#### 📍 대상
- `BcSelfSignedCertificateService.java:32`

#### ⚠️ 문제점
- `public class BcSelfSignedCertificateService extends AbstractSelfSignedCertificateService` — 상속 가능한 클래스.
- 정적 인스턴스(`PROVIDER`)를 캐싱하는 패턴에서 하위 클래스가 무분별하게 오버라이드하면 보장이 깨질 수 있다.

#### ✅ 개선안
```java
public final class BcSelfSignedCertificateService extends AbstractSelfSignedCertificateService { ... }
```

#### 🎯 기대 효과
- 불변성/계약 강화: 의도치 않은 하위 클래스 오버라이드 차단

---

### 3.14 🟢 [LOW] 파라미터 명명 불일치 (`keyPair` vs `pair`)

#### 📍 대상
- `BcSelfSignedCertificateService.java:65` (`KeyPair keyPair`)
- `SelfSignedCertificateService.java:16, 26, 36, 46` 및 `AbstractSelfSignedCertificateService.java:22, 27, 32` (`KeyPair pair`)

#### ⚠️ 문제점
- 인터페이스/추상 = `pair`, 구현 = `keyPair`. 같은 추상화에 두 가지 명명.

#### ✅ 개선안
- 인터페이스를 `keyPair` 으로 통일(전체 프로젝트 검색 후 일괄 변경). 또는 구현만 `pair` 로 변경.

#### 🎯 기대 효과
- 일관성: 호출·구현·테스트 전반에서 동일한 변수명

---

### 3.15 🟢 [LOW] 테스트 코드 부재

#### 📍 대상
- `now-cm-security-cert-bc/src/test/` 디렉토리 부재

#### ⚠️ 문제점
- 인증서 발급은 보안 핵심 경로인데 회귀 테스트가 0개다. 리팩토링 시 회귀 위험이 매우 크다.

#### ✅ 개선안
- JUnit 5 기반 단위 테스트 추가 권장:
  - 정상 발급 → 인증서 파싱(`CertificateFactory`) 후 subject/issuer/유효기간/SerialNumber/SKI/AKI/BasicConstraints 검증
  - `days <= 0` → `IllegalArgumentException`
  - null `keyPair` → `NullPointerException`
  - 동일 ms 다중 발급 → 일련번호 유일성
  - `isCa=false` 시 `BasicConstraints CA=false` 검증

#### 🎯 기대 효과
- 안전성: 리팩토링 후 회귀 조기 탐지
- 문서화: 호출 예시 역할

---

## 4. 우선순위 권장 작업 순서

작업지시자 승인을 받아 실제 리팩토링을 진행한다면 다음 순서를 권장한다.

| 단계 | 대상 | 개선 항목 | 비고 |
|------|------|-----------|------|
| 1 | §3.7 입력 null 검증 + §3.3 예외 분리 | NPE/IAE vs CryptoError 분리 | 다른 변경의 안전망 |
| 2 | §3.15 테스트 추가 | 회귀 방지 기반 확보 | JUnit5 |
| 3 | §3.1 SHA-256 전환 | 보안 상향 | §3.4/§3.8 구조개선과 동시 적용 권장 |
| 4 | §3.4 / §3.5 / §3.8 중복 제거 + Provider/Digest 캐싱 | 가독성 + 성능 | §3.2 BasicConstraints 변경과 동시 적용 |
| 5 | §3.2 `isCa` 파라미터 추가 | 확장성 | 인터페이스 변경 — 마일스톤·릴리즈 노트 필요 |
| 6 | §3.6 일련번호 SecureRandom | 견고성 | |
| 7 | §3.9 ~ §3.14 정리 항목 | 코드 정리 | 마지막에 일괄 적용 |

> 위 1~4 단계가 묶여 하나의 마일스톤(예: m120) 의 한 이슈로 처리 가능한 규모로 판단된다.

---

## 5. 분석 범위 외 (제안만)

본 분석은 정적 분석이며, 다음은 **별도 트래킹** 권장:

1. **BouncyCastle 버전 정책** — `bouncycastleVersion = '1.80'` (root build.gradle). JDK 25 환경에서 BC 1.80 호환성 확인 필요(보안 패치 추적).
2. **Provider 등록 위치** — `now-cm-security-cert-bc` 외에 다른 모듈에서 BC Provider 를 등록/검증하는지 확인. 중복 `addProvider` 가 없는지 grep 필요.
3. **인증서 키 길이 검증** — 호출 측에서 RSA-2048 이상/EC P-256 이상을 강제하는지 검증. (본 모듈 자체에는 키 길이 정책이 없으므로 호출 책임.)
4. **PEM 변환 경로** — `AbstractSelfSignedCertificateService.convertToPem` → `PemUtil.convertToPem(Certificate)`. 본 모듈이 아닌 `PemUtil` 측 검토가 추가로 필요.

---

## 6. 관련 문서
- `docs/manual/architecture.md` : 전체 아키텍처
- `aiworks/agents/issue-tracker.md` : 이슈 관리 절차
- `AGENTS.md` : 프로젝트 코딩 규칙 및 워크플로우
- `now-cm/AGENTS.md` : now-cm 공통 라이브러리 정책
- `aiworks/tech/bds-cm-crypto-refactoring-analysis_20261004.md` : 상위 모듈 분석(2026-10-04)

---

## 7. 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|------|------|--------|-----------|
| 1.0 | 2026-10-07 | AI Agent | 초안 작성 |
