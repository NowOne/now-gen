package com.nowone.web.cm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.web.cm.service.impl.DefaultWebScriptCrypto;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class WebScriptCryptoContractTest {

    private final WebScriptCrypto webScriptCrypto = new DefaultWebScriptCrypto(new BouncyCastleCryptoService());

    @Test
    void decryptsBrowserFieldsWithSessionBundle() throws GeneralSecurityException {
        // 브라우저와 같은 순서로 합성 키·시간·필드를 인코딩하고 기본 서비스로 복원한다.
        KeyPair keyPair = webScriptCrypto.generateKeyPair();
        byte[] keyBytes = newKeyBytes();
        byte[] plaintext = "합성 필드".getBytes(StandardCharsets.UTF_8);
        Map<String, byte[]> decrypted = Map.of();
        try {
            String encKey =
                    sessionBundle(keyPair, keyBytes, Long.toString(Instant.now().toEpochMilli()));
            String encField = encryptField(plaintext, keyBytes, randomBytes(12));
            decrypted = webScriptCrypto.decryptMap(Map.of("field", encField), encKey, keyPair.getPrivate());

            assertThat(decrypted).containsOnlyKeys("field");
            assertThat(decrypted.get("field")).containsExactly(plaintext);
        } finally {
            decrypted.values().forEach(ClrUtil::clear);
            ClrUtil.clear(plaintext);
            ClrUtil.clear(keyBytes);
        }
    }

    @Test
    void keepsUsingBundleIvWhenFieldIvIsOmitted() throws GeneralSecurityException {
        // 개별 IV가 없거나 비어 있으면 번들 IV를 사용하며, 개별 IV는 해당 호출에만 적용한다.
        byte[] keyBytes = newKeyBytes();
        byte[] bundleIv = randomBytes(12);
        byte[] plaintext = "번들 IV 사용".getBytes(StandardCharsets.UTF_8);
        CmKeyBundle keyBundle = new CmKeyBundle(keyBytes, bundleIv, CryptoEnum.BLOCK_AES_GCM_NOPAD);
        try {
            String ciphertext = encryptField(plaintext, keyBytes, bundleIv).split(":", 2)[0];
            String withFieldIv = encryptField(plaintext, keyBytes, randomBytes(12));
            assertPlaintext(withFieldIv, keyBundle, plaintext);
            assertPlaintext(ciphertext, keyBundle, plaintext);
            assertPlaintext(ciphertext + ":", keyBundle, plaintext);
            assertThat(keyBundle.isDestroyed()).isFalse();
        } finally {
            keyBundle.destroy();
            ClrUtil.clear(plaintext);
            ClrUtil.clear(keyBytes);
        }
    }

    @Test
    void keepsEmptyMapForAbsentOptionalEncryptionInputs() {
        // 기존 선택 처리에서는 맵 또는 세션 자격 재료가 없으면 복호화를 시도하지 않는다.
        KeyPair keyPair = webScriptCrypto.generateKeyPair();
        Map<String, String> fields = Map.of("field", "not-used");
        assertThat(webScriptCrypto.decryptMap(null, "not-used", keyPair.getPrivate()))
                .isEmpty();
        assertThat(webScriptCrypto.decryptMap(Map.of(), "not-used", keyPair.getPrivate()))
                .isEmpty();
        assertThat(webScriptCrypto.decryptMap(fields, "", keyPair.getPrivate())).isEmpty();
        assertThat(webScriptCrypto.decryptMap(fields, "not-used", null)).isEmpty();
        assertThat(webScriptCrypto.decryptMap(Map.of("field", ""), (CmKeyBundle) null))
                .isEmpty();
    }

    @Test
    void classifiesMalformedSessionBundleAndTimestampWithoutDetails() throws GeneralSecurityException {
        // 필수 항목의 구조·인코딩·복원된 시간 형식 오류는 같은 안전한 코드여야 한다.
        KeyPair keyPair = webScriptCrypto.generateKeyPair();
        byte[] keyBytes = newKeyBytes();
        try {
            assertSafeFailure(CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.getKeyBundle(null, keyPair.getPrivate()));
            assertSafeFailure(
                    CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.getKeyBundle("YQ==:Yg==", keyPair.getPrivate()));
            assertSafeFailure(
                    CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.getKeyBundle("YQ==:Yg==:", keyPair.getPrivate()));
            assertSafeFailure(
                    CmErrorCode.CRYPTO_ERROR,
                    () -> webScriptCrypto.getKeyBundle("YQ==:invalid value:Yw==", keyPair.getPrivate()));
            String encKey = sessionBundle(keyPair, keyBytes, "synthetic-not-a-timestamp");
            assertSafeFailure(
                    CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.getKeyBundle(encKey, keyPair.getPrivate()));
        } finally {
            ClrUtil.clear(keyBytes);
        }
    }

    @Test
    void classifiesMalformedFieldWithoutDetails() {
        // 필드 형식 경계에서 누락 또는 잘못된 Base64 값을 공급자 메시지 없이 분류한다.
        byte[] keyBytes = newKeyBytes();
        CmKeyBundle keyBundle = new CmKeyBundle(keyBytes, randomBytes(12), CryptoEnum.BLOCK_AES_GCM_NOPAD);
        try {
            assertSafeFailure(CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.decrypt(null, keyBundle));
            assertSafeFailure(CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.decrypt(":YQ==", keyBundle));
            assertSafeFailure(CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.decrypt("invalid value", keyBundle));
            assertSafeFailure(CmErrorCode.CRYPTO_ERROR, () -> webScriptCrypto.decrypt("YQ==:invalid value", keyBundle));
        } finally {
            keyBundle.destroy();
            ClrUtil.clear(keyBytes);
        }
    }

    @Test
    void preservesExpiredSessionError() throws GeneralSecurityException {
        // 허용 경계에서 충분히 떨어진 과거 시간을 사용해 만료 분류만 확인한다.
        KeyPair keyPair = webScriptCrypto.generateKeyPair();
        byte[] keyBytes = newKeyBytes();
        try {
            String expiredTime = Long.toString(Instant.now().minusSeconds(300).toEpochMilli());
            String encKey = sessionBundle(keyPair, keyBytes, expiredTime);
            assertSafeFailure(
                    CmErrorCode.TIME_EXPIRED, () -> webScriptCrypto.getKeyBundle(encKey, keyPair.getPrivate()));
        } finally {
            ClrUtil.clear(keyBytes);
        }
    }

    @Test
    void clearsTemporaryFieldArraysAndHidesProviderDetailsOnFailure() {
        // 실제 암호화 실패를 유도하지 않고 공급자 대역으로 오류 및 정리 경로를 확인한다.
        FailingCryptoService failingCryptoService = new FailingCryptoService();
        WebScriptCrypto failingWebScriptCrypto = new DefaultWebScriptCrypto(failingCryptoService);
        byte[] keyBytes = newKeyBytes();
        CmKeyBundle keyBundle = new CmKeyBundle(keyBytes, randomBytes(12), CryptoEnum.BLOCK_AES_GCM_NOPAD);
        try {
            String encField = "AQID:" + Base64.getEncoder().encodeToString(randomBytes(12));
            assertSafeFailure(CmErrorCode.CRYPTO_ERROR, () -> failingWebScriptCrypto.decrypt(encField, keyBundle));

            CryptoParam cryptoParam = failingCryptoService.cryptoParam;
            assertThat(cryptoParam).isNotNull();
            assertThat(cryptoParam.getEncMsgBytes()).containsExactly(new byte[3]);
            assertThat(cryptoParam.getKeyBytes()).containsExactly(new byte[32]);
            assertThat(cryptoParam.getIvBytes()).containsExactly(new byte[12]);
            assertThat(keyBundle.isDestroyed()).isFalse();
        } finally {
            keyBundle.destroy();
            ClrUtil.clear(keyBytes);
        }
    }

    private void assertPlaintext(String encField, CmKeyBundle keyBundle, byte[] expected) {
        byte[] plaintext = webScriptCrypto.decrypt(encField, keyBundle);
        try {
            assertThat(plaintext).containsExactly(expected);
        } finally {
            ClrUtil.clear(plaintext);
        }
    }

    private static void assertSafeFailure(CmErrorCode errorCode, Executable operation) {
        CmException failure = assertThrows(CmException.class, operation);
        assertThat(failure.getErrorId()).isEqualTo(errorCode.getErrorId());
        assertThat(failure.getMsgId()).isEqualTo(errorCode.getMsgId());
        assertThat(failure.getMessage()).isNull();
        assertThat(failure.getCause()).isNull();
        assertThat(failure.getMsgArgs()).isNull();
        assertThat(failure.getDataMap()).isEmpty();
    }

    private static byte[] newKeyBytes() {
        return randomBytes(32);
    }

    private static byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    private static String sessionBundle(KeyPair keyPair, byte[] keyBytes, String timestamp)
            throws GeneralSecurityException {
        // 브라우저의 RSA-OAEP는 해시와 MGF1에 SHA-256을 사용한다.
        Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        cipher.init(
                Cipher.ENCRYPT_MODE,
                keyPair.getPublic(),
                new OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
        String wrappedKey = Base64.getEncoder().encodeToString(cipher.doFinal(keyBytes));
        return wrappedKey + ":" + encryptField(timestamp.getBytes(StandardCharsets.UTF_8), keyBytes, randomBytes(12));
    }

    private static String encryptField(byte[] plaintext, byte[] keyBytes, byte[] ivBytes)
            throws GeneralSecurityException {
        // Web Crypto의 기본 128비트 인증 태그를 포함한 암호문과 IV를 각각 Base64로 인코딩한다.
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(128, ivBytes));
        Base64.Encoder encoder = Base64.getEncoder();
        return encoder.encodeToString(cipher.doFinal(plaintext)) + ":" + encoder.encodeToString(ivBytes);
    }

    private static final class FailingCryptoService extends DefaultCryptoService {

        private CryptoParam cryptoParam;

        @Override
        public CryptoResult decrypt(CryptoParam cryptoParam) {
            this.cryptoParam = cryptoParam;
            throw new CmException(CmErrorCode.CRYPTO_ERROR, new IllegalArgumentException("synthetic provider detail"));
        }
    }
}
