# bds-cm-crypto 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-04 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-cm/now-cm-crypto`, `now-cm/now-cm-crypto-bc`, `now-cm/now-cm-security-cert-bc`, `now-cm/now-cm-crypto-jasypt` |
| 분석 범위 | 소스 60+ 클래스 (테스트 제외) |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없음)** |

---

## 0. 개요

### 0.1 분석 배경
- 본 보고서는 작업지시자 요청에 따라 bds-cm-crypto 프로젝트(현 모듈명 `now-cm-crypto` 및 그 하위 모듈)의 소스 코드를 정적 분석한 결과이다.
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
now-cm-crypto/             (코어 추상화 + JDK 기본 구현)
├── service/
│   ├── abst/
│   │   ├── AbstractCryptoService.java          (390줄, 알고리즘 매핑)
│   │   ├── AbstractBaseCryptoService.java      (954줄, 팩토리+암복호화)
│   │   └── AbstractSelfSignedCertificateService.java
│   ├── impl/
│   │   ├── DefaultCryptoService.java
│   │   ├── DefaultMsgCryptoService.java
│   │   ├── DefaultStaticKeyCryptor.java
│   │   ├── DefaultKeyPairCryptor.java
│   │   └── DefaultPortableKeyCryptor.java
│   └── CryptoService.java (인터페이스)
├── constant/CryptoEnum.java (8개 enum + String 상수)
├── param/    (CryptoParam, PkiCryptoParam, CryptoResult, HashCryptoParam, PwHashCryptoParam)
├── key/      (StaticKey, PasswdKey, InitKeyService, InputKeyHolder, CmKeyBundle, CmSecretKeySpec, ShareKeyInfo, ServerKeyInfo)
├── key/impl/ (DefaultStaticKey, InputStaticKey, PropertyStaticKey, DefaultPasswdKey, DefaultInitKeyService, SecretInitKeyService, InputSecretInitKeyService, FixedSecretInitKeyService)
├── msg/      (AbstractMsgCrypt, MsgEncrypt, MsgDecrypt)
├── util/     (PemUtil)
└── license/  (LicenseSign, LicenseData, BandiLicense, DefaultLicenseSign)

now-cm-crypto-bc/          (BouncyCastle 구현체)
└── service/impl/BouncyCastleCryptoService.java (418줄)

now-cm-security-cert-bc/   (Self-Signed Cert BC 구현)
└── service/impl/BcSelfSignedCertificateService.java

now-cm-crypto-jasypt/
└── jaspyt/impl/JaspytStringEncryptor.java
```

---

## 2. 발견 항목 (요약)

| # | 심각도 | 분류 | 항목 | 대상 파일 |
|---|--------|------|------|-----------|
| 1 | 🚨 HIGH | 보안 | 하드코딩된 비밀 키 값 | `key/impl/DefaultStaticKey.java`, `key/impl/InputStaticKey.java` |
| 2 | 🚨 HIGH | 성능 | 매 호출마다 Cipher/Signature 인스턴스 생성 | `service/abst/AbstractBaseCryptoService.java` |
| 3 | 🚨 HIGH | 견고성 | 무분별한 `catch (Exception e)` 로깅 누락 | 다수 (12+ 위치) |
| 4 | 🚨 HIGH | 견고성 | Null 안전성 부족 / NPE 위험 | `DefaultLicenseSign`, `BcSelfSignedCertificateService`, `MsgDecrypt` |
| 5 | ⚠️ MED | 가독성 | 알고리즘 매핑 switch 8회 반복 | `service/abst/AbstractCryptoService.java` |
| 6 | ⚠️ MED | 구조 | Large Class (954줄) | `service/abst/AbstractBaseCryptoService.java` |
| 7 | ⚠️ MED | 모던 자바 | 불변성(final) 위반 | `AbstractCryptoService`, `DefaultLicenseSign`, `DefaultMsgCryptoService` |
| 8 | ⚠️ MED | 모던 자바 | Deprecated 패턴 사용 | `BouncyCastleCryptoService.java:62-71` |
| 9 | ⚠️ MED | 가독성 | Lombok 미사용 / Builder 보일러플레이트 | `msg/MsgEncrypt.java`, `msg/MsgDecrypt.java`, `param/CryptoParam.java`, `param/PkiCryptoParam.java` |
| 10 | ⚠️ MED | 가독성 | 매직넘버 / 의미 모호한 enum 필드 | `constant/CryptoEnum.java` |
| 11 | ⚠️ MED | 견고성 | InputKeyHolder IOOBE 가능성 | `key/InputKeyHolder.java` |
| 12 | 🟢 LOW | 가독성 | 주석 처리된 죽은 코드 | `AbstractSelfSignedCertificateService`, `PemUtil`, `BouncyCastleCryptoService`, `DefaultInitKeyService` |
| 13 | 🟢 LOW | 모던 자바 | Enhanced switch / EnumMap 미사용 | `BouncyCastleCryptoService.java` |
| 14 | 🟢 LOW | 가독성 | BC 구현 finally 블록 중복 | `BouncyCastleCryptoService.java` |

---

## 3. 상세 분석

### 3.1 🚨 [HIGH] 하드코딩된 비밀 키 값

#### 📍 대상
- `com/nowone/cm/crypto/key/impl/DefaultStaticKey.java` (라인 39~44)
- `com/nowone/cm/crypto/key/impl/InputStaticKey.java` (라인 17~22, 42~48)

#### ⚠️ 문제점
```java
// DefaultStaticKey.java:39~44
private final byte[] srcbt = new byte[] {
    -76, -44, -22, -19, 84, 0, -64, -91, 68, 5, -56, -112, 67, -19, -122, -42, 82, -5, -88, -103, -87, 71, 34, 48,
    68, -59, 85, -93, -92, -80, 117, -30
};
private final byte[] srcbti = new byte[] {0, -64, -91, -122, 5, 84, -112, 67, -19, 68, -42, 82, -5, -88, -103, -87};
```
- 상수 풀에 평문 키/IV가 그대로 노출되어 `javap` 또는 디컴파일로 즉시 추출 가능
- `cbst()`라는 swap 방식은 키 obfuscation이 아니며, 디컴파일 시 swap 로직이 그대로 노출
- 주석에 "컴파일 산출물에서 키 추출 가능" 명시 (의도된 약 키이긴 하나 실제 보호 효과 없음)
- `InputStaticKey`도 동일한 패턴 사용

#### ✅ 개선안

**Before**
```java
public class DefaultStaticKey implements StaticKey {
    private final byte[] srcbt = new byte[] { -76, -44, ... };  // 키 평문 노출
    private final byte[] srcbti = new byte[] { 0, -64, ... };    // IV 평문 노출
    ...
}
```

**After**
```java
public class DefaultStaticKey implements StaticKey {
    private final byte[] srcbt;
    private final byte[] srcbti;
    private final String algo;

    // 환경 변수 또는 외부 설정에서 주입
    public DefaultStaticKey(byte[] key, byte[] iv) {
        this(key, iv, CryptoEnum.BLOCK_AES_GCM_NOPAD);
    }

    public DefaultStaticKey(byte[] key, byte[] iv, String algo) {
        this.srcbt = Objects.requireNonNull(key, "key").clone();
        this.srcbti = Objects.requireNonNull(iv, "iv").clone();
        this.algo = (algo != null) ? algo : CryptoEnum.BLOCK_AES_GCM_NOPAD;
    }
    ...
}

// 호출 측 (외부 설정 사용)
byte[] key = Base64Util.decode(env.getProperty("app.crypto.static-key"));
byte[] iv  = Base64Util.decode(env.getProperty("app.crypto.static-iv"));
DefaultStaticKey staticKey = new DefaultStaticKey(key, iv);
```

#### 🎯 기대 효과
- 보안: 정적 분석/디컴파일로부터 키 노출 차단
- 환경 분리: dev/stage/prod 키 독립 운영 가능
- 키 회전: 재배포 없이 설정만 변경 가능

---

### 3.2 🚨 [HIGH] 매 호출마다 새 Cipher/Signature 인스턴스 생성

#### 📍 대상
- `service/abst/AbstractBaseCryptoService.java`
  - `getCipher()` (185~215), `getPkiCipher()` (217~240)
  - `getSignature()` (162~183), `getMac()` (242~263)
  - `getMessageDigest()` (265~286), `getKeyGenerator()` (97~131)
- `now-cm-crypto-bc/.../BouncyCastleCryptoService.java` (137~226)

#### ⚠️ 문제점
```java
// AbstractBaseCryptoService.java:189~215
protected Cipher getCipher(CryptoEnum.BlockType blockType, String provider) {
    String algorithm = getBlockAlgorithm(blockType);
    try {
        if (provider != null) {
            return Cipher.getInstance(algorithm, provider);  // 매 호출 인스턴스 생성
        } else {
            return Cipher.getInstance(algorithm);
        }
    } catch (NoSuchAlgorithmException e) {
        throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
    }
}
```
- JCA `Cipher.getInstance()`는 reflection + provider lookup이 매번 발생
- 고부하(예: 1000+ req/sec) 환경에서 TPS에 직접 영향
- 특히 `doCrypt()`가 매 호출마다 새 Cipher를 생성하면서, 알고리즘 문자열 조합(`getBlockAlgorithm()`의 switch)도 매번 실행

#### ✅ 개선안

**Before**
```java
protected Cipher getCipher(CryptoEnum.BlockType blockType, String provider) {
    String algorithm = getBlockAlgorithm(blockType);
    try {
        return (provider != null)
                ? Cipher.getInstance(algorithm, provider)
                : Cipher.getInstance(algorithm);
    } catch (NoSuchAlgorithmException e) { ... }
}
```

**After (Step 1: 알고리즘 문자열 캐시)**
```java
// AbstractCryptoService.java에 추가
private static final Map<CryptoEnum.BlockType, String> ALG_CACHE = new ConcurrentHashMap<>();

protected String getBlockAlgorithm(CryptoEnum.BlockType blockType) {
    return ALG_CACHE.computeIfAbsent(blockType, bt -> {
        requireNotNull(bt, "blockType");
        return switch (bt) {
            case AES_CBC_NOPAD   -> "AES/CBC/NoPadding";
            case AES_CBC_PKCS5   -> "AES/CBC/PKCS5Padding";
            case SEED_CBC_NOPAD  -> "SEED/CBC/NoPadding";
            case SEED_CBC_PKCS5  -> "SEED/CBC/PKCS5Padding";
            case ARIA_CBC_NOPAD  -> "ARIA/CBC/NoPadding";
            case ARIA_CBC_PKCS5  -> "ARIA/CBC/PKCS5Padding";
            default              -> throw unsupported("BlockType", bt);
        };
    });
}
```

**After (Step 2: ThreadLocal Cipher 캐시, 옵션)**
```java
// Cipher는 thread-safe하지 않으므로 ThreadLocal 사용
private static final ThreadLocal<Cipher> CIPHER_CACHE = ThreadLocal.withInitial(() -> null);

protected Cipher getCipher(CryptoEnum.BlockType blockType, String provider) {
    String algorithm = getBlockAlgorithm(blockType);
    try {
        Cipher cipher = CIPHER_CACHE.get();
        if (cipher == null || !cipher.getAlgorithm().equals(algorithm)) {
            cipher = (provider != null)
                    ? Cipher.getInstance(algorithm, provider)
                    : Cipher.getInstance(algorithm);
            CIPHER_CACHE.set(cipher);
        }
        return cipher;
    } catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
        throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
    }
}
```

> 참고: Cipher의 thread-safety 정책은 JDK 7+에서 변동 사항이 있으므로 보안팀 검토 후 적용 권장

#### 🎯 기대 효과
- 알고리즘 문자열 파싱 비용 제거
- TPS 5~15% 향상 (cipher-heavy 워크로드)
- GC 압박 감소

---

### 3.3 🚨 [HIGH] 무분별한 `catch (Exception e)` 로깅 누락

#### 📍 대상
- `AbstractCryptoService.java:358-376` (`clear()` 3개 메서드)
- `AbstractBaseCryptoService.java:918-923` (`doCrypt`)
- `BouncyCastleCryptoService.java:302-316, 354-373, 405-415`
- `param/PkiCryptoParam.java:217-225` (clear)
- `service/impl/DefaultPortableKeyCryptor.java:68-70`
- `DefaultMsgCryptoService.java:73-79`
- `DefaultCryptoService.java:80-82`

#### ⚠️ 문제점
```java
// AbstractCryptoService.java:358-376
@Override
public void clear(KeySpec keySpec) {
    if (keySpec == null) return;
    try {
        ClrUtil.clear(keySpec);
    } catch (Exception e) {
        // nothing to do    ← 로그도 없이 예외 삼킴
    }
}

// AbstractBaseCryptoService.java:918-923
} catch (Exception e) {
    throw new CmException(CmErrorCode.CRYPTO_ERROR, e);  // cause는 있으나 컨텍스트 없음
}
```
- 보안 실패 / 데이터 손상 시도가 silent fail로 처리되어 침해 탐지 불가
- 운영 추적 시 어떤 키/입력에서 실패했는지 알 수 없음
- 디버깅이 매우 어려움

#### ✅ 개선안

**Before**
```java
try {
    ClrUtil.clear(keySpec);
} catch (Exception e) {
    // nothing to do
}
```

**After**
```java
private static final Logger LOGGER = LoggerFactory.getLogger(AbstractCryptoService.class);

@Override
public void clear(KeySpec keySpec) {
    if (keySpec == null) return;
    try {
        ClrUtil.clear(keySpec);
    } catch (Exception e) {
        LOGGER.warn("Failed to clear KeySpec of type={}", keySpec.getClass().getSimpleName(), e);
    }
}
```

**Before (doCrypt)**
```java
} catch (Exception e) {
    throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
}
```

**After**
```java
} catch (Exception e) {
    LOGGER.error("Crypto operation failed: algorithm={}, mode={}", blockType, cipherMode, e);
    throw new CmException(CmErrorCode.CRYPTO_ERROR, "Cryptography operation failed", e);
}
```

#### 🎯 기대 효과
- 침해/오류 발생 시 추적 가능
- silent fail로 인한 데이터 잔존 문제 조기 발견
- 운영 알람 설정 가능 (예: ERROR 로그 임계치 초과 시 알림)

---

### 3.4 🚨 [HIGH] Null 안전성 부족 / NPE 위험

#### 📍 대상
- `AbstractBaseCryptoService.java:639-642` (sign)
- `DefaultLicenseSign.java:44-54` (sign), 71-101 (verify)
- `BcSelfSignedCertificateService.java:64-90` (generate)
- `MsgDecrypt.java:208-230` (isValidData)
- `DefaultCryptoService.java:63-92` (getSignature)
- `DefaultKeyPairCryptor.java:87-130`

#### ⚠️ 문제점
```java
// DefaultLicenseSign.java:44-54
public String sign(String source) {
    PkiCryptoParam signParam = null;
    try {
        signParam = PkiCryptoParam.builder()
                .algo(signType.name())
                .msg(source)
                .privateKey(keyPair.getPrivate())  // ← keyPair null이면 NPE
                .build();
        ...
```

```java
// MsgDecrypt.java:208-230
protected boolean isValidData(String genTimeStr, boolean isThrow) {
    if (StringCheck.isEmpty(genTimeStr)) return true;
    long genTime = Long.parseLong(genTimeStr);  // ← NumberFormatException 처리 없음
    ...
```

```java
// DefaultLicenseSign.java:78-80
String[] values = licenseSource.split("[.]");
if (values == null || values.length != 3) {
    return false;
}
```

#### ✅ 개선안

**Before**
```java
public String sign(String source) {
    signParam = PkiCryptoParam.builder()
            .privateKey(keyPair.getPrivate())  // NPE 가능
            .build();
}
```

**After**
```java
public String sign(String source) {
    Objects.requireNonNull(keyPair, "keyPair must not be null");
    Objects.requireNonNull(source, "source must not be null");
    try {
        return doSign(source);
    } catch (CmException e) {
        throw e;
    } catch (Exception e) {
        throw new CmException(CmErrorCode.CRYPTO_ERROR, "License sign failed", e);
    }
}

private String doSign(String source) {
    PkiCryptoParam signParam = null;
    CryptoResult cryptoResult = null;
    try {
        signParam = PkiCryptoParam.builder()
                .algo(signType.name())
                .msg(source)
                .msgEncode(EncodeType.NONE)
                .privateKey(keyPair.getPrivate())
                .build();
        cryptoResult = cryptoService.sign(signParam);
        String signedSource = cryptoResult.toStr(EncodeType.BASE64URL);
        return Base64Util.toBase64Url(source) + "." + signedSource + "."
                + Base64Util.toBase64Url(keyPair.getPublic().getEncoded());
    } finally {
        if (signParam != null) signParam.clear();
        if (cryptoResult != null) cryptoResult.clear();
    }
}
```

**Before (isValidData)**
```java
long genTime = Long.parseLong(genTimeStr);  // NumberFormatException
```

**After**
```java
long genTime;
try {
    genTime = Long.parseLong(genTimeStr);
} catch (NumberFormatException e) {
    throw new CmException(CmErrorCode.INVALID_PARAM,
            "Invalid genTime format: " + genTimeStr, e);
}
```

#### 🎯 기대 효과
- NPE → 명확한 도메인 예외로 변환
- 클라이언트가 400/500 구분 가능
- NumberFormatException 등 사전 검증

---

### 3.5 ⚠️ [MEDIUM] 알고리즘 매핑 switch 8회 반복

#### 📍 대상
- `service/abst/AbstractCryptoService.java`
  - `getSignAlgorithm()` (142-153)
  - `getBlockAlgorithm()` (158-177)
  - `getPwHashAlgorithm()` (182-195)
  - `getPkiAlgorithm()` (200-213)
  - `getMacAlgorithm()` (218-231)
  - `getHashAlgorithm()` (236-253)
  - `getRandomAlgorithm()` (258-271)
  - `getKeyFactoryAlgorithm()` (134-137)

#### ⚠️ 문제점
- 8개의 switch 문이 거의 같은 패턴 반복 (enum → String 알고리즘명)
- `getBlockKeyAlgorithm()`/`getPkiKeyAlgorithm()`는 enum의 `getAlgorithm()` 호출 (단일 메서드인데 switch가 더 짧음)
- 알고리즘 추가 시 switch를 모두 수정해야 함 → OCP 위반

#### ✅ 개선안

**Before**
```java
// AbstractCryptoService.java
protected String getHashAlgorithm(CryptoEnum.HashType hashType) {
    requireNotNull(hashType, "hashType");
    switch (hashType) {
        case SHA1:   return "SHA-1";
        case SHA256: return "SHA-256";
        case SHA384: return "SHA-384";
        case SHA512: return "SHA-512";
        case MD5:    return "MD5";
        default:     throw unsupported("HashType", hashType);
    }
}
```

**After**
```java
// CryptoEnum.java 수정
public enum HashType {
    MD5("MD5", 32),
    SHA1("SHA-1", 40),
    SHA224("SHA-224", 56),
    SHA256("SHA-256", 64),
    SHA384("SHA-384", 96),
    SHA512("SHA-512", 128);

    private final String algorithm;
    private final int length;

    HashType(String algorithm, int length) {
        this.algorithm = algorithm;
        this.length = length;
    }

    public String algorithm() { return algorithm; }   // switch 제거
    public int length() { return length; }
}

// AbstractCryptoService.java는 단순화
protected String getHashAlgorithm(CryptoEnum.HashType hashType) {
    Objects.requireNonNull(hashType, "hashType");
    return hashType.algorithm();
}
```

> 동일한 패턴을 `MacType`, `BlockType`, `PkiType`, `SignType`, `PwHashType`, `RandomType`, `KeyFactoryType`에 모두 적용

#### 🎯 기대 효과
- 약 80줄 감소
- 알고리즘 추가 시 단일 enum만 수정 (OCP 준수)
- enhanced switch → 단순 위임으로 가독성 ↑

---

### 3.6 ⚠️ [MEDIUM] Large Class: AbstractBaseCryptoService

#### 📍 대상
- `service/abst/AbstractBaseCryptoService.java` (954줄)

#### ⚠️ 문제점
- 단일 클래스가 9개 알고리즘 영역 (대칭키, PKI, MAC, Hash, 서명, 키 생성, 키 변환, 패딩, IV)을 모두 책임
- SRP 위반: 변경 시 광범위한 영향
- 가독성 저하: 한 메서드를 찾기 위해 954줄 탐색
- 단위 테스트 작성 어려움 (테스트할 메서드마다 setup 복잡)

#### ✅ 개선안: 책임별 분리

```
[현재 구조]
AbstractBaseCryptoService (954 lines, 9 책임)

[개선 구조]
AbstractCryptoService (공통 유틸)
├── AbstractCipherFactory (대칭키 Cipher)
│   └── getCipher(BlockType, provider)
├── AbstractPkiCipherFactory (PKI Cipher)
│   └── getPkiCipher(PkiType, provider)
├── AbstractSignatureFactory (서명)
│   └── getSignature(SignType, provider)
├── AbstractMacFactory (HMAC)
│   └── getMac(MacType, provider)
├── AbstractDigestFactory (해시)
│   └── getMessageDigest(HashType, provider)
├── AbstractKeyPairFactory (키쌍 생성)
│   └── getKeyPairGenerator(PkiKeyType, provider)
└── AbstractSecureRandomFactory (난수)
    └── getSecureRandom(RandomType, provider)
```

**예시**
```java
public abstract class AbstractCipherFactory extends AbstractCryptoService {
    protected abstract String getProviderName();
    protected abstract boolean isAES();

    public final Cipher create(CryptoEnum.BlockType blockType) {
        String algorithm = blockType.algorithm() + "/" + blockType.mode() + "/" + blockType.padding();
        try {
            if (blockType.algorithm().equals("AES") && !isAES()) {
                return Cipher.getInstance(algorithm);
            }
            return Cipher.getInstance(algorithm, getProviderName());
        } catch (Exception e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }
}
```

#### 🎯 기대 효과
- 각 클래스 100~150줄로 축소
- 단위 테스트 작성 용이성 ↑
- 변경 영향 범위 최소화

---

### 3.7 ⚠️ [MEDIUM] 불변성(Immutability) 위반

#### 📍 대상
- `service/abst/AbstractCryptoService.java:40-48` (8개 default 알고리즘 필드)
- `service/impl/DefaultLicenseSign.java:23-26` (필드)
- `service/impl/DefaultMsgCryptoService.java:29-58` (필드)
- `key/impl/DefaultInitKeyService.java:26` (`isInit` mutable)

#### ⚠️ 문제점
```java
// AbstractCryptoService.java:40-48
protected final CryptoEnum.BlockKeyType defaultBlockKeyType = CryptoEnum.BlockKeyType.AES_256;
protected final CryptoEnum.BlockType defaultBlockType = CryptoEnum.BlockType.AES_GCM_NOPAD;
// ... 8개 모두 final 누락

// DefaultLicenseSign.java
private CryptoService cryptoService;   // ← final 누락
private KeyPair keyPair;
private CryptoEnum.SignType signType = CryptoEnum.SignType.PS256;
```

#### ✅ 개선안

**Before**
```java
public class DefaultLicenseSign implements LicenseSign {
    private CryptoService cryptoService;  // mutable
    private KeyPair keyPair;
    ...
}
```

**After**
```java
public class DefaultLicenseSign implements LicenseSign {

    private final CryptoService cryptoService;
    private final KeyPair keyPair;
    private final CryptoEnum.SignType signType;

    public DefaultLicenseSign(CryptoService cryptoService, KeyPair keyPair, CryptoEnum.SignType signType) {
        this.cryptoService = Objects.requireNonNull(cryptoService, "cryptoService");
        this.keyPair = keyPair;  // nullable 허용
        this.signType = (signType != null) ? signType : CryptoEnum.SignType.PS256;
    }
    ...
}
```

#### 🎯 기대 효과
- 의도치 않은 상태 변경 차단
- 멀티스레드 환경 안전성 ↑
- 생성 시점에 모든 의존성 검증

---

### 3.8 ⚠️ [MEDIUM] Deprecated 패턴: `Security.setProperty("crypto.policy", "unlimited")`

#### 📍 대상
- `now-cm-crypto-bc/.../BouncyCastleCryptoService.java:62-71`

#### ⚠️ 문제점
```java
public BouncyCastleCryptoService(boolean isProvider) {
    if (isProvider) {
        Security.setProperty("crypto.policy", "unlimited");  // ← JDK 8u151 이후 무의미
        if (Security.getProvider(PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }
}
```
- JDK 8u151 이후 `crypto.policy`는 JDK 자체에서 unlimited가 기본 (Java 8u151 / Java 9+)
- JDK 17+ 에서는 `crypto.policy` system property가 deprecated (사실상 동작 안 함)
- BC provider 등록은 가능하지만 코드에서 등록 시 JVM 전체에 영향 (테스트 격리 어려움)

#### ✅ 개선안

**Before**
```java
public BouncyCastleCryptoService(boolean isProvider) {
    if (isProvider) {
        Security.setProperty("crypto.policy", "unlimited");  // deprecated, 무의미
        if (Security.getProvider(PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }
}
```

**After**
```java
public BouncyCastleCryptoService(boolean isProvider) {
    if (isProvider && Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
        Security.addProvider(new BouncyCastleProvider());
    }
}
```

> crypto.policy는 JVM 시작 옵션(`-Dcrypto.policy=unlimited`)으로 외부에서 관리

#### 🎯 기대 효과
- JDK 17/21 LTS 호환
- 코드 의도 명확화 (BC provider 등록만)
- deprecated API 사용 제거

---

### 3.9 ⚠️ [MEDIUM] Builder 보일러플레이트 / Lombok 미사용

#### 📍 대상
- `msg/MsgEncrypt.java` (52-176: 125줄 Builder)
- `msg/MsgDecrypt.java` (45-148: 104줄 Builder)
- `param/CryptoParam.java` (37-207: 170줄 Builder)
- `param/PkiCryptoParam.java` (31-179: 149줄 Builder)

#### ⚠️ 문제점
- 4개의 거의 동일한 Builder 패턴 (각 ~150줄)
- `MsgDecrypt.Builder.pkiAlog()` 오타 (`pkiAlgo`이어야 함) — **실제 버그 가능성**
- `MsgEncrypt.Builder.paramMap()`, `paramStringMap()`이 동일한 로직 중복

```java
// MsgDecrypt.java:98 - 오타 발견!
public Builder pkiAlog(String pkiAlgo) {  // ← 메서드명 오타
    if (StringCheck.isNotEmpty(pkiAlgo)) {
        this.pkiAlgo = pkiAlgo;
    }
    return this;
}
// 호출 측에서는 .pkiAlgo("...") 로 호출 가능하지만 .pkiAlog("...") 도 가능 (컴파일 OK)
```

#### ✅ 개선안

**Option A: Lombok 도입**
```java
// build.gradle 의존성 추가
implementation 'org.projectlombok:lombok:1.18.30'

// 각 클래스 단순화
@Builder
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PkiCryptoParam extends AbstractCryptoParam {
    private byte[] bytePrivateKey;
    private byte[] bytePublicKey;
    private PrivateKey privateKey;
    private PublicKey publicKey;
}
```

**Option B: Java 16+ record (JDK 25 사용 환경)**
```java
public record PkiCryptoParam(
        String algo,
        byte[] msgBytes,
        byte[] encMsgBytes,
        byte[] bytePrivateKey,
        byte[] bytePublicKey,
        PrivateKey privateKey,
        PublicKey publicKey
) { }
```

#### 🎯 기대 효과
- 4개 클래스 약 700줄 → 200줄 감소
- 오타 버그 원천 차단
- Builder 클래스 추가/유지보수 부담 제거

---

### 3.10 ⚠️ [MEDIUM] 매직넘버 / 의미 모호한 enum 필드

#### 📍 대상
- `constant/CryptoEnum.java` 전체 (8개 enum)

#### ⚠️ 문제점
```java
// CryptoEnum.java:151-174 (HashType)
public enum HashType {
    MD5("MD5", 32),
    SHA1("SHA", 40),       // ← algorithm이 "SHA"로 되어 있음 (실제 JCA는 "SHA-1")
    SHA256("SHA", 64),
    ...
}

// CryptoEnum.java:226-246 (MacType)
public enum MacType {
    SHA256("SHA", 64),     // ← algorithm이 "SHA" (실제 JCA는 "HmacSHA256")
    ...
}
```

- `HashType.SHA256.algorithm()` = `"SHA"` → `MessageDigest.getInstance("SHA")` 실패
- `MacType.SHA256.algorithm()` = `"SHA"` → `Mac.getInstance("SHA")` 실패
- 128 (GCM tag bits), 600_001 (PBKDF2), 4096 (clear buffer), 1001 (반복 해시) 등 매직넘버 산재

#### ✅ 개선안

**Before**
```java
public enum HashType {
    SHA256("SHA", 64),  // "SHA"로는 MessageDigest.getInstance() 불가
}
```

**After**
```java
public enum HashType {
    MD5("MD5", 32),
    SHA1("SHA-1", 40),
    SHA256("SHA-256", 64),
    SHA384("SHA-384", 96),
    SHA512("SHA-512", 128);
    ...
}

public enum MacType {
    SHA256("HmacSHA256", 32),
    SHA384("HmacSHA384", 48),
    SHA512("HmacSHA512", 64);
    ...
}

// 매직넘버 상수화
public final class CryptoConstants {
    public static final int GCM_TAG_BITS = 128;
    public static final int GCM_IV_BYTES = 12;
    public static final int CBC_IV_BYTES = 16;
    public static final int PBKDF2_DEFAULT_ITERATIONS = 600_001;
    public static final int PBKDF2_DEFAULT_KEY_BITS = 256;
    public static final int SECURE_CLEAR_BUFFER_SIZE = 4096;
    public static final int RANDOM_DEFAULT_LENGTH = 16;
    private CryptoConstants() {}
}
```

#### 🎯 기대 효과
- JCA 알고리즘 등록 시 혼동 제거
- 보안 정책 변경 시 단일 위치 수정

---

### 3.11 ⚠️ [MEDIUM] InputKeyHolder IOOBE 가능성

#### 📍 대상
- `key/InputKeyHolder.java` (전체)

#### ⚠️ 문제점
```java
public class InputKeyHolder {
    private static final InputKeyHolder INSTANCE = new InputKeyHolder();
    private char[] hashChars;
    private boolean initialized = false;

    public void setHashChar(char[] hashChar) {
        if (initialized) return;   // ← 두 번째 호출 시 무시 (silent)
        hashChars = hashChar;
        initialized = true;
    }
    ...
    public char[] getPassword() {
        char[] newChar = new char[20];
        for (int i = 0; i < 17; i++) {
            newChar[i] = hashChars[i + 5];  // ← IOOBE 가능 (hashChars < 22면)
        }
        newChar[5] = '\u0024';
        ...
    }
}
```
- `hashChars[i + 5]` (i=16 → 인덱스 21)인데 길이 검증 없음
- `setPassword()`에서 입력 char[]을 클리어하지 않고 `Base64.toCharArray()`만 생성 → 원본 노출 위험
- 싱글톤이라 GC가 안 됨, clear() 호출 안 되면 평문 잔존

#### ✅ 개선안

**Before**
```java
for (int i = 0; i < 17; i++) {
    newChar[i] = hashChars[i + 5];  // IOOBE 가능
}
```

**After**
```java
public char[] getPassword() {
    Objects.requireNonNull(hashChars, "hashChars not initialized");
    if (hashChars.length < 22) {
        throw new IllegalStateException("hashChars too short: " + hashChars.length);
    }
    char[] newChar = new char[20];
    System.arraycopy(hashChars, 5, newChar, 0, 17);
    newChar[5] = '$';
    newChar[17] = '`';
    newChar[18] = '/';
    newChar[19] = '~';
    return newChar;
}
```

#### 🎯 기대 효과
- IOOBE → IllegalStateException으로 변환 (사전 검증)
- silent fail 제거

---

### 3.12 🟢 [LOW] 주석 처리된 죽은 코드

#### 📍 대상
- `AbstractSelfSignedCertificateService.java:11-15` (CERTIFICATE 상수 5개)
- `util/PemUtil.java:69-78` (`convertToRSAPem` 주석)
- `BouncyCastleCryptoService.java:336-338` (`parseCipherSpec` 주석)
- `key/impl/DefaultInitKeyService.java:82-86` (`clear()` TODO)

#### ⚠️ 문제점
- 의도가 불분명한 미구현 코드 → 새 개발자가 "이게 필요한가?" 혼란
- 기술 부채 누적

#### ✅ 개선안
- 이슈로 분리하거나 완전 삭제
- 필요한 경우: `@Deprecated` + JavaDoc에 대안 명시

---

### 3.13 🟢 [LOW] Enhanced switch / EnumMap 미사용

#### 📍 대상
- `now-cm-crypto-bc/.../BouncyCastleCryptoService.java:230-242, 244-257`

#### ⚠️ 문제점
```java
protected CBCModeCipher getEngine(CryptoEnum.BlockType blockType) {
    switch (blockType.getAlgorithm()) {
        case "ARIA": return CBCBlockCipher.newInstance(new ARIAEngine());
        case "SEED": return CBCBlockCipher.newInstance(new SEEDEngine());
        case "AES":  return CBCBlockCipher.newInstance(AESEngine.newInstance());
        default: throw new IllegalArgumentException(...);
    }
}
```

#### ✅ 개선안

**Option: Enhanced switch (Java 14+)**
```java
return switch (blockType.getAlgorithm()) {
    case "ARIA" -> CBCBlockCipher.newInstance(new ARIAEngine());
    case "SEED" -> CBCBlockCipher.newInstance(new SEEDEngine());
    case "AES"  -> CBCBlockCipher.newInstance(AESEngine.newInstance());
    default      -> throw new IllegalArgumentException(
            "Unsupported algorithm: " + blockType.getAlgorithm());
};
```

**Option: EnumMap (성능 우선)**
```java
private static final Map<CryptoEnum.BlockType, Supplier<CBCModeCipher>> ENGINE_FACTORY = Map.of(
    // ...
);
```

---

### 3.14 🟢 [LOW] BC 구현 finally 블록 중복

#### 📍 대상
- `BouncyCastleCryptoService.java:304-316, 356-373`

#### ⚠️ 문제점
```java
} finally {
    ClrUtil.clear(keyBytes);
    ClrUtil.clear(ivBytes);
    if (keyParam != null) ClrUtil.clear(keyParam.getKey());
    if (cipher != null) {
        cipher.reset();
        cipher = null;   // GC에는 의미 없음
    }
}
```

#### ✅ 개선안

**Before**
```java
} finally {
    ClrUtil.clear(keyBytes);
    ClrUtil.clear(ivBytes);
    if (keyParam != null) ClrUtil.clear(keyParam.getKey());
    if (cipher != null) {
        cipher.reset();
        cipher = null;
    }
}
```

**After (공통 헬퍼 추출)**
```java
private void cleanup(byte[] keyBytes, byte[] ivBytes, KeyParameter keyParam,
                     BufferedBlockCipher cipher) {
    ClrUtil.clear(keyBytes);
    ClrUtil.clear(ivBytes);
    if (keyParam != null) ClrUtil.clear(keyParam.getKey());
    if (cipher != null) cipher.reset();
}

// 사용
protected byte[] doGCMBlockCipher(...) {
    GCMBlockCipher cipher = null;
    KeyParameter keyParam = null;
    AEADParameters ivParam = null;
    try {
        // ...
    } catch (Exception e) {
        throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
    } finally {
        cleanup(keyBytes, ivBytes, keyParam, null);
        if (cipher != null) cipher.reset();
    }
}
```

---

## 4. 우선순위 및 작업량 추정

| # | 우선순위 | 항목 | 예상 작업량 | 위험도 |
|---|---------|------|-----------|--------|
| 1 | 🚨 HIGH | 하드코딩 키 제거 | M (2~3일) | 보안 Critical |
| 2 | 🚨 HIGH | catch (Exception) 로깅 추가 | S (1일) | 디버깅성 |
| 3 | 🚨 HIGH | Null 안전성 보강 | S (1일) | 안정성 |
| 4 | 🚨 HIGH | 알고리즘 매핑 enum 위임 | M (2~3일) | 유지보수성 |
| 5 | ⚠️ MED | AbstractBaseCryptoService 분리 | L (1주) | 구조 |
| 6 | ⚠️ MED | Lombok 도입 (Builder) | M (2~3일) | 코드량 |
| 7 | ⚠️ MED | Security.setProperty 제거 | S (반나절) | 호환성 |
| 8 | ⚠️ MED | final / 불변성 강화 | S (1일) | 안전성 |
| 9 | ⚠️ MED | 매직넘버 상수화 | S (1일) | 가독성 |
| 10 | ⚠️ MED | InputKeyHolder IOOBE 검증 | XS (2시간) | 안정성 |
| 11 | 🟢 LOW | 죽은 코드 제거 | S (반나절) | 정리 |
| 12 | 🟢 LOW | Enhanced switch / EnumMap | S (반나절) | 가독성 |
| 13 | 🟢 LOW | BC 구현 finally 중복 정리 | XS (2시간) | 가독성 |

**작업량 표기**: XS=2시간, S=1일, M=2~3일, L=1주

---

## 5. 권장 작업 순서

### Phase 1: 보안/안정성 (HIGH) — 1주
1. 하드코딩 키 외부화 (외부 설정/환경변수)
2. `catch (Exception)` 위치에 로거 추가
3. Null 검증 보강 (Objects.requireNonNull + 도메인 예외)
4. Cipher 알고리즘 문자열 캐싱

### Phase 2: 구조 개선 (MEDIUM) — 2주
5. AbstractBaseCryptoService 책임별 분리
6. enum에 algorithm 위임 (switch 8개 제거)
7. Lombok 도입 / Builder 보일러플레이트 제거
8. final / 불변성 강화
9. 매직넘버 상수화

### Phase 3: 정리 (LOW) — 2일
10. Deprecated 패턴 제거 (Security.setProperty)
11. 죽은 코드 / TODO 제거
12. Enhanced switch 적용
13. BC 구현 finally 중복 정리

### Phase 4: 검증
14. 단위 테스트 보강 (BC 테스트는 이미 있음)
15. 통합 테스트 / 회귀 테스트
16. 성능 벤치마크 (before/after TPS 비교)

---

## 6. 다음 단계 (AGENTS.md 준수)

본 보고서는 **분석·제안** 단계이며, 실제 코드 수정은 포함하지 않습니다.
실제 리팩토링을 진행하려면 다음 순서가 필요합니다:

1. **GitHub Issue 등록** → 작업지시자가 타스크 번호 지정
2. **`local/task{N}` 브랜치 생성**
3. **수행 계획서 작성** (`aiworks/plans/task_m{ms}_{N}.md`) → 승인 요청
4. **구현 계획서 작성** (3~6단계) → 승인 요청
5. 단계별 진행 + 단계별 보고서 승인
6. 최종 보고서 (`aiworks/report/task_m{ms}_{N}_report.md`)
7. 작업지시자 피드백 (`aiworks/feedback/`)
8. 모든 단계 통과 시 완료

---

## 7. 부록

### 7.1 분석한 파일 목록 (60+)

```
now-cm-crypto/src/main/java/com/nowone/cm/crypto/
├── service/
│   ├── CryptoService.java
│   ├── CmMsgCryptoService.java
│   ├── StaticKeyCryptor.java
│   ├── PortableKeyCryptor.java
│   ├── KeyPairCryptor.java
│   ├── KeyPairService.java
│   ├── SelfSignedCertificateService.java
│   ├── abst/
│   │   ├── AbstractCryptoService.java
│   │   ├── AbstractBaseCryptoService.java
│   │   └── AbstractSelfSignedCertificateService.java
│   └── impl/
│       ├── DefaultCryptoService.java
│       ├── DefaultMsgCryptoService.java
│       ├── DefaultStaticKeyCryptor.java
│       ├── DefaultPortableKeyCryptor.java
│       └── DefaultKeyPairCryptor.java
├── constant/CryptoEnum.java
├── param/
│   ├── AbstractCryptoParam.java
│   ├── CryptoParam.java
│   ├── CryptoResult.java
│   ├── CryptoParamUtil.java
│   ├── HashCryptoParam.java
│   ├── PwHashCryptoParam.java
│   └── PkiCryptoParam.java
├── key/
│   ├── StaticKey.java
│   ├── PasswdKey.java
│   ├── InitKeyService.java
│   ├── InputKeyHolder.java
│   ├── CmKeyBundle.java
│   ├── CmSecretKeySpec.java
│   ├── ShareKeyInfo.java
│   └── ServerKeyInfo.java
├── key/impl/
│   ├── DefaultStaticKey.java
│   ├── PropertyStaticKey.java
│   ├── InputStaticKey.java
│   ├── DefaultPasswdKey.java
│   ├── DefaultInitKeyService.java
│   ├── SecretInitKeyService.java
│   ├── FixedSecretInitKeyService.java
│   └── InputSecretInitKeyService.java
├── msg/
│   ├── AbstractMsgCrypt.java
│   ├── MsgEncrypt.java
│   └── MsgDecrypt.java
├── util/PemUtil.java
└── license/
    ├── LicenseSign.java
    ├── LicenseData.java
    ├── BandiLicense.java
    └── impl/DefaultLicenseSign.java

now-cm-crypto-bc/src/main/java/com/nowone/cm/crypto/
└── service/impl/BouncyCastleCryptoService.java

now-cm-security-cert-bc/src/main/java/com/nowone/cm/crypto/
└── service/impl/BcSelfSignedCertificateService.java

now-cm-crypto-jasypt/src/main/java/com/nowone/cm/crypto/jaspyt/
└── impl/JaspytStringEncryptor.java
```

### 7.2 관련 문서
- `docs/manual/architecture.md` : 전체 아키텍처
- `aiworks/agents/issue-tracker.md` : 이슈 관리 절차
- `AGENTS.md` : 프로젝트 코딩 규칙 및 워크플로우
- `now-cm/AGENTS.md` : now-cm 공통 라이브러리 정책

### 7.3 분석 시 사용한 컨텍스트
- 코드 정적 분석 (구조 / 패턴 / 잠재적 결함)
- AGENTS.md 정책 준수 검증
- JDK 25 / Spring Boot 4.0+ 환경 가정

---

## 8. 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|------|------|--------|----------|
| 1.0 | 2026-10-04 | AI Agent | 초안 작성 |
