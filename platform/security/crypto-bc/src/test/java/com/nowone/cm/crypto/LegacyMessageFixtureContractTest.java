package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.key.impl.DefaultStaticKey;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultPortableKeyCryptor;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.HexUtil;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Test;

/**
 * 초기키 저장 recipe의 프로필 차이를 공개 합성 자료로 분리 검증한다.
 * 아래 key/IV/48바이트 원문은 이 검사에서 정의한 자료이며 기존 출처 미확인 fixture를 대체하지 않는다.
 * 독립 MessageDigest/JCA 호출로 기대값을 만들지만 같은 BC 제공자를 사용하므로 다른 구현체 검증은 아니다.
 */
public class LegacyMessageFixtureContractTest {

    private static final String FAILURE = "레거시 초기키 계약 검증 실패";
    private static final String SYNTHETIC_KEY = "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f";
    private static final String SYNTHETIC_INITIAL_IV = "00112233445566778899aabbccddeeff";
    private static final String SYNTHETIC_PLAINTEXT =
            "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f" + "202122232425262728292a2b2c2d2e2f";

    /**
     * 2026-06-09 저장 GCM fixture의 역사적 SHA512/16바이트 파생 조건을 테스트 안에서 읽는다.
     * 당시 getDdd는 SHA512 결과 앞 16바이트를 사용했으며 현행 GCM의 SHA256/12바이트와 다르다.
     * 현재 제품의 isGCM·기본값·공개 API를 변경하거나 운영 데이터 호환을 보장하지 않는다.
     *
     * @param savedRecord 당시 교차 삽입 형식의 hex 저장 문자열(콜론 IV 접미사 없음)
     * @param initialIv 별도로 보존한 초기 IV hex 문자열; 기본값·추정·폴백은 없다
     * @return 호출자가 소유하고 사용 후 정리해야 하는 복호 결과 배열
     * @throws IllegalStateException 입력 또는 인증 실패; 원문·원인 예외는 노출하지 않는다
     */
    public static byte[] decryptLegacyGcmInitRecord(String savedRecord, String initialIv) {
        return decryptLegacyInitRecord(savedRecord, initialIv, true);
    }

    /**
     * 초기 저장소 CBC/SHA512 저장 자료를 독립 JCA 경로로 읽는 테스트 전용 oracle이다.
     * 초기 IV는 해시 입력 문자열이므로 hex 길이·문자 제한을 추가하지 않는다.
     * 운영 호환 보장이 아니며 반환 배열의 정리 책임은 호출자에게 있다.
     *
     * @param savedRecord 기존 11/7 교차 삽입 hex 저장 자료
     * @param initialIv 기본값 없이 제공하는 비어 있지 않은 해시 입력 문자열
     * @return 호출자가 소유하는 전체 복호 결과
     * @throws IllegalStateException 자료 또는 복호 오류; 값·cause는 노출하지 않는다
     */
    public static byte[] decryptLegacyCbcInitRecord(String savedRecord, String initialIv) {
        return decryptLegacyInitRecord(savedRecord, initialIv, false);
    }

    /** 두 역사 reader의 파싱·배열 수명은 공유하되 기대값 생성용 파생 함수와는 분리한다. */
    private static byte[] decryptLegacyInitRecord(String savedRecord, String initialIv, boolean gcm) {
        byte[] key = null;
        byte[] iv = null;
        byte[] ciphertext = null;
        byte[] defaultIv = null;
        byte[] digestInput = null;
        byte[] digest = null;
        try {
            if (savedRecord == null
                    || !savedRecord.matches("[0-9a-fA-F]+\\.[0-9a-fA-F]+")
                    || initialIv == null
                    || initialIv.isBlank()
                    || (gcm && !initialIv.matches("(?:[0-9a-fA-F]{2})+"))) {
                throw new IllegalStateException(FAILURE);
            }
            String[] parts = savedRecord.split("\\.", -1);
            if (parts.length != 2 || parts[0].length() < 11 || parts[1].length() < 7) {
                throw new IllegalStateException(FAILURE);
            }
            String cipherHex = parts[0].substring(0, 11) + parts[1].substring(7);
            String keyHex = parts[1].substring(0, 7) + parts[0].substring(11);
            if (!(keyHex.length() == 32 || keyHex.length() == 48 || keyHex.length() == 64)
                    || cipherHex.length() < 32
                    || cipherHex.length() % 2 != 0) {
                throw new IllegalStateException(FAILURE);
            }
            key = HexUtil.fromHex(keyHex);
            ciphertext = HexUtil.fromHex(cipherHex);
            // 기대값 생성용 deriveIv와 공유하지 않고 reader의 역사 파생 절차를 직접 수행한다.
            defaultIv = new DefaultStaticKey().getIValue();
            digestInput =
                    (initialIv.toUpperCase(Locale.ROOT) + HexUtil.toHex(defaultIv)).getBytes(StandardCharsets.UTF_8);
            digest = MessageDigest.getInstance("SHA-512").digest(digestInput);
            iv = Arrays.copyOf(digest, 16);
            Cipher cipher = Cipher.getInstance(
                    gcm ? "ARIA/GCM/NoPadding" : "ARIA/CBC/PKCS7Padding", new BouncyCastleProvider());
            if (gcm) {
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "ARIA"), new GCMParameterSpec(128, iv));
            } else {
                cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "ARIA"), new IvParameterSpec(iv));
            }
            // 반환된 원문은 이 메서드 소유의 임시 입력 배열과 별개이며 finally에서 지우지 않는다.
            return cipher.doFinal(ciphertext);
        } catch (GeneralSecurityException | RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            clear(key);
            clear(iv);
            clear(ciphertext);
            clear(defaultIv);
            clear(digestInput);
            clear(digest);
        }
    }

    /**
     * 고정 서버 secret의 Base64URL 암호문을 독립 JCA CBC 경로로 읽는다.
     * PropertyStaticKey의 생성자와 getter의 교환 연산은 서로 상쇄되므로 실제 키는 전달 자료 그대로,
     * 실제 IV는 전달 자료의 [5, 21) 구간이다. 제품 파싱·키 파생·복호 메서드를 호출하지 않는다.
     *
     * @param encodedCiphertext Base64URL 인코딩된 서버 저장 암호문
     * @param staticMaterial 호출자가 소유하는 32바이트 역사 static 자료; 이 입력은 변경하지 않는다
     * @return 호출자가 소유하고 정리해야 하는 전체 복호 결과
     * @throws IllegalStateException 입력 또는 복호 실패; 원문·cause는 노출하지 않는다
     */
    public static byte[] decryptLegacyStoredServerSecret(String encodedCiphertext, byte[] staticMaterial) {
        byte[] key = null;
        byte[] iv = null;
        byte[] ciphertext = null;
        try {
            if (encodedCiphertext == null
                    || encodedCiphertext.isBlank()
                    || staticMaterial == null
                    || staticMaterial.length != 32) {
                throw new IllegalStateException(FAILURE);
            }
            key = staticMaterial.clone();
            iv = Arrays.copyOfRange(staticMaterial, 5, 21);
            ciphertext = Base64.getUrlDecoder().decode(encodedCiphertext);
            Cipher cipher = Cipher.getInstance("ARIA/CBC/PKCS7Padding", new BouncyCastleProvider());
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "ARIA"), new IvParameterSpec(iv));
            return cipher.doFinal(ciphertext);
        } catch (GeneralSecurityException | RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            clear(key);
            clear(iv);
            clear(ciphertext);
        }
    }

    /** 현행 CBC의 3인자 기본 해시 SHA256과 독립 JCA 기대 저장 문자열 및 원문 왕복을 확인한다. */
    @Test
    void currentCbcDefaultMatchesIndependentRecipe() {
        SecretInitKeyService service = new SecretInitKeyService(
                new BouncyCastleCryptoService(), SYNTHETIC_INITIAL_IV, CryptoEnum.BlockType.ARIA_CBC_PKCS5);
        assertProfile(service, "SHA-256", false, 16);
    }

    /** 초기 저장소 CBC 벡터 프로필만 4인자 SHA512로 고정하고 기대값을 독립 계산한다. */
    @Test
    void explicitLegacyCbcMatchesIndependentRecipe() {
        SecretInitKeyService service = new SecretInitKeyService(
                new BouncyCastleCryptoService(),
                SYNTHETIC_INITIAL_IV,
                CryptoEnum.BlockType.ARIA_CBC_PKCS5,
                CryptoEnum.HashType.SHA512);
        assertProfile(service, "SHA-512", false, 16);
    }

    /**
     * CBC의 동일 키·다른 IV는 첫 블록만 훼손한다. 48바이트 원문과 별도 패딩 블록을 사용하므로
     * 패딩 예외를 기대하지 않는다. 복호된 키의 첫 블록 훼손이 하위 복호 실패로 이어질 수 있음을 분리한다.
     */
    @Test
    void crossProfileCbcChangesOnlyFirstPlaintextBlock() {
        byte[] expected = HexUtil.fromHex(SYNTHETIC_PLAINTEXT);
        byte[] actual = null;
        byte[] independentWrongProfile = null;
        byte[] legacyPlaintext = null;
        try {
            String legacyRecord = independentRecord(expected, "SHA-512", false, 16);
            SecretInitKeyService current = new SecretInitKeyService(
                    new BouncyCastleCryptoService(), SYNTHETIC_INITIAL_IV, CryptoEnum.BlockType.ARIA_CBC_PKCS5);
            actual = current.decrypt(legacyRecord);
            independentWrongProfile = independentCbcRead(legacyRecord, "SHA-256");
            assertTrue(Arrays.equals(independentWrongProfile, actual), "잘못된 CBC 프로필의 독립 호출 일치");
            assertTrue(actual.length == expected.length, "CBC 프로필 차이에도 원문 길이 유지");
            assertFalse(
                    Arrays.equals(Arrays.copyOfRange(expected, 0, 16), Arrays.copyOfRange(actual, 0, 16)),
                    "CBC 프로필 차이로 첫 블록 불일치");
            assertTrue(
                    Arrays.equals(
                            Arrays.copyOfRange(expected, 16, expected.length),
                            Arrays.copyOfRange(actual, 16, actual.length)),
                    "CBC 나머지 블록 보존");
            SecretInitKeyService legacy = new SecretInitKeyService(
                    new BouncyCastleCryptoService(),
                    SYNTHETIC_INITIAL_IV,
                    CryptoEnum.BlockType.ARIA_CBC_PKCS5,
                    CryptoEnum.HashType.SHA512);
            legacyPlaintext = legacy.decrypt(legacyRecord);
            assertTrue(Arrays.equals(expected, legacyPlaintext), "명시적 레거시 CBC 원문 복구");
        } finally {
            clear(expected);
            clear(actual);
            clear(independentWrongProfile);
            clear(legacyPlaintext);
        }
    }

    /** 현행 GCM 3인자 기본 SHA256·파생 IV 12바이트 writer와 독립 인증 암호문을 대조한다. */
    @Test
    void currentGcmDefaultMatchesIndependentRecipe() {
        SecretInitKeyService service = new SecretInitKeyService(
                new BouncyCastleCryptoService(), SYNTHETIC_INITIAL_IV, CryptoEnum.BlockType.ARIA_GCM_NOPAD);
        assertProfile(service, "SHA-256", true, 12);
    }

    /** 역사적 GCM SHA512·16바이트 저장 형식을 독립 생성하여 테스트 전용 reader를 확인한다. */
    @Test
    void legacyGcmReaderAcceptsIndependentSyntheticRecord() {
        byte[] expected = HexUtil.fromHex(SYNTHETIC_PLAINTEXT);
        byte[] actual = null;
        try {
            String record = independentRecord(expected, "SHA-512", true, 16);
            actual = decryptLegacyGcmInitRecord(record, SYNTHETIC_INITIAL_IV);
            assertTrue(Arrays.equals(expected, actual), "레거시 GCM 독립 합성 원문 일치");
            byte[] wrong = expected.clone();
            try {
                wrong[0] ^= 1;
                assertFalse(Arrays.equals(wrong, actual), "레거시 GCM 오답 거부");
            } finally {
                clear(wrong);
            }
        } finally {
            clear(expected);
            clear(actual);
        }
    }

    /**
     * 두 신규 oracle을 공개 합성 원문의 전체 출력으로 확인한다. 기대 암호문은 helper/SUT가 아니라
     * 독립 MessageDigest recipe 및 직접 JCA 호출로 준비한다. 입력 static 자료의 소유권도 확인한다.
     */
    @Test
    void legacyCbcAndStoredServerReadersMatchKnownSyntheticPlaintext() {
        byte[] expected = HexUtil.fromHex(SYNTHETIC_PLAINTEXT);
        byte[] material = HexUtil.fromHex(SYNTHETIC_KEY);
        byte[] materialBefore = material.clone();
        byte[] serverIv = Arrays.copyOfRange(material, 5, 21);
        byte[] ciphertext = null;
        byte[] initPlaintext = null;
        byte[] serverPlaintext = null;
        try {
            String record = independentRecord(expected, "SHA-512", false, 16);
            initPlaintext = decryptLegacyCbcInitRecord(record, SYNTHETIC_INITIAL_IV);
            assertTrue(Arrays.equals(expected, initPlaintext), "독립 합성 CBC 초기키 reader 전체 원문 일치");
            Cipher cipher = Cipher.getInstance("ARIA/CBC/PKCS7Padding", new BouncyCastleProvider());
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(material, "ARIA"), new IvParameterSpec(serverIv));
            ciphertext = cipher.doFinal(expected);
            String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(ciphertext);
            serverPlaintext = decryptLegacyStoredServerSecret(encoded, material);
            assertTrue(Arrays.equals(expected, serverPlaintext), "독립 합성 서버 secret reader 전체 원문 일치");
            assertTrue(Arrays.equals(materialBefore, material), "서버 oracle의 호출자 static 자료 보존");
        } catch (GeneralSecurityException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            clear(expected);
            clear(material);
            clear(materialBefore);
            clear(serverIv);
            clear(ciphertext);
            clear(initPlaintext);
            clear(serverPlaintext);
        }
    }

    /**
     * 동일한 공개 합성 원문을 서버·portable 두 표현으로 독립 생성하여 원래 비교 검사의 긍정 계약을 보존한다.
     * 출처 미확정 기존 샘플의 상호 동등성을 추정하지 않으며 두 SUT의 전체 결과를 알려진 원문과 각각 대조한다.
     */
    @Test
    void serverAndPortableEncodingsAgreeForSameSyntheticSecret() {
        byte[] expected = HexUtil.fromHex(SYNTHETIC_PLAINTEXT);
        byte[] material = HexUtil.fromHex(SYNTHETIC_KEY);
        byte[] serverIv = Arrays.copyOfRange(material, 5, 21);
        byte[] ciphertext = null;
        byte[] serverPlaintext = null;
        byte[] portablePlaintext = null;
        byte[] wrong = expected.clone();
        StaticKey staticKey = null;
        try {
            Cipher cipher = Cipher.getInstance("ARIA/CBC/PKCS7Padding", new BouncyCastleProvider());
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(material, "ARIA"), new IvParameterSpec(serverIv));
            ciphertext = cipher.doFinal(expected);
            String serverEncoded = Base64.getUrlEncoder().withoutPadding().encodeToString(ciphertext);
            String portableRecord = independentRecord(expected, "SHA-512", false, 16);

            BouncyCastleCryptoService bouncyCastleCryptoService = new BouncyCastleCryptoService();
            // PropertyStaticKey는 전달 배열을 소거하므로 별도 소유 사본을 전달한다.
            staticKey = new PropertyStaticKey(CryptoEnum.BLOCK_ARIA_CBC_PKCS5, material.clone());
            serverPlaintext = new DefaultStaticKeyCryptor(bouncyCastleCryptoService, staticKey)
                    .decrypt(serverEncoded, EncodeType.BASE64URL);
            SecretInitKeyService secretInitKeyService = new SecretInitKeyService(
                    bouncyCastleCryptoService,
                    SYNTHETIC_INITIAL_IV,
                    CryptoEnum.BlockType.ARIA_CBC_PKCS5,
                    CryptoEnum.HashType.SHA512);
            portablePlaintext = new DefaultPortableKeyCryptor(bouncyCastleCryptoService, secretInitKeyService)
                    .decode(portableRecord, SYNTHETIC_INITIAL_IV);

            assertTrue(Arrays.equals(expected, serverPlaintext), "합성 서버 표현의 알려진 원문 전체 일치");
            assertTrue(Arrays.equals(expected, portablePlaintext), "합성 portable 표현의 알려진 원문 전체 일치");
            assertTrue(Arrays.equals(serverPlaintext, portablePlaintext), "동일 합성 원문의 두 표현 동등성");
            wrong[0] ^= 1;
            assertFalse(Arrays.equals(wrong, serverPlaintext), "합성 서버 표현 오답 거부");
            assertFalse(Arrays.equals(wrong, portablePlaintext), "합성 portable 표현 오답 거부");
        } catch (GeneralSecurityException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            clear(expected);
            clear(material);
            clear(serverIv);
            clear(ciphertext);
            clear(serverPlaintext);
            clear(portablePlaintext);
            clear(wrong);
            if (staticKey != null) {
                staticKey.clear();
            }
        }
    }

    /** 검사 대상 호출로 기대값을 만들지 않고 독립 Cipher/MessageDigest recipe와 교차 확인한다. */
    private void assertProfile(SecretInitKeyService service, String hash, boolean gcm, int ivLength) {
        byte[] expected = HexUtil.fromHex(SYNTHETIC_PLAINTEXT);
        byte[] actual = null;
        try {
            String expectedRecord = independentRecord(expected, hash, gcm, ivLength);
            String actualRecord = service.encrypt(expected.clone(), SYNTHETIC_KEY + "=" + SYNTHETIC_INITIAL_IV);
            assertTrue(expectedRecord.equals(actualRecord), "독립 recipe 저장 문자열 일치");
            String[] expectedParts = expectedRecord.split("\\.", -1);
            String[] actualParts = actualRecord.split("\\.", -1);
            String expectedCipherHex = expectedParts[0].substring(0, 11) + expectedParts[1].substring(7);
            String actualCipherHex = actualParts[0].substring(0, 11) + actualParts[1].substring(7);
            assertTrue(expectedCipherHex.equals(actualCipherHex), "독립 JCA 암호문 일치");
            actual = service.decrypt(expectedRecord);
            assertTrue(Arrays.equals(expected, actual), "독립 저장 문자열의 원문 왕복 일치");
            byte[] wrong = expected.clone();
            try {
                wrong[0] ^= 1;
                assertFalse(Arrays.equals(wrong, actual), "초기키 프로필 오답 거부");
            } finally {
                clear(wrong);
            }
        } finally {
            clear(expected);
            clear(actual);
        }
    }

    /** 교차 삽입 직렬화까지 직접 구현한 독립 기대값 경로다. 제공자는 전역 등록하지 않는다. */
    private static String independentRecord(byte[] plaintext, String hash, boolean gcm, int ivLength) {
        byte[] key = HexUtil.fromHex(SYNTHETIC_KEY);
        byte[] iv = null;
        byte[] ciphertext = null;
        try {
            iv = deriveIv(SYNTHETIC_INITIAL_IV, hash, ivLength);
            Cipher cipher = Cipher.getInstance(
                    gcm ? "ARIA/GCM/NoPadding" : "ARIA/CBC/PKCS7Padding", new BouncyCastleProvider());
            if (gcm) {
                cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "ARIA"), new GCMParameterSpec(128, iv));
            } else {
                cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "ARIA"), new IvParameterSpec(iv));
            }
            ciphertext = cipher.doFinal(plaintext);
            String cipherHex = HexUtil.toHex(ciphertext);
            return cipherHex.substring(0, 11) + SYNTHETIC_KEY.substring(7) + "." + SYNTHETIC_KEY.substring(0, 7)
                    + cipherHex.substring(11);
        } catch (GeneralSecurityException | RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            clear(key);
            clear(iv);
            clear(ciphertext);
        }
    }

    /** cross-profile 비교에서도 기대 평문을 대상 서비스의 같은 호출로 생성하지 않는다. */
    private static byte[] independentCbcRead(String record, String hash) {
        byte[] key = HexUtil.fromHex(SYNTHETIC_KEY);
        byte[] iv = null;
        byte[] ciphertext = null;
        try {
            String[] parts = record.split("\\.", -1);
            ciphertext = HexUtil.fromHex(parts[0].substring(0, 11) + parts[1].substring(7));
            iv = deriveIv(SYNTHETIC_INITIAL_IV, hash, 16);
            Cipher cipher = Cipher.getInstance("ARIA/CBC/PKCS7Padding", new BouncyCastleProvider());
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "ARIA"), new IvParameterSpec(iv));
            return cipher.doFinal(ciphertext);
        } catch (GeneralSecurityException | RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            clear(key);
            clear(iv);
            clear(ciphertext);
        }
    }

    /** 역사 recipe의 입력 문자열과 digest는 임시 소유 배열로 정리하고 IV 사본만 반환한다. */
    private static byte[] deriveIv(String initialIv, String hash, int length) throws GeneralSecurityException {
        byte[] defaultIv = null;
        byte[] digestInput = null;
        byte[] digest = null;
        try {
            defaultIv = new DefaultStaticKey().getIValue();
            digestInput =
                    (initialIv.toUpperCase(Locale.ROOT) + HexUtil.toHex(defaultIv)).getBytes(StandardCharsets.UTF_8);
            digest = MessageDigest.getInstance(hash).digest(digestInput);
            return Arrays.copyOf(digest, length);
        } finally {
            clear(defaultIv);
            clear(digestInput);
            clear(digest);
        }
    }

    /** 소유한 임시 배열만 소거하며 호출자에게 반환할 결과에는 적용하지 않는다. */
    private static void clear(byte[] value) {
        if (value != null) {
            Arrays.fill(value, (byte) 0);
        }
    }
}
