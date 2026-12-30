package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.security.GeneralSecurityException;
import java.security.spec.AlgorithmParameterSpec;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Test;

class StaticKeyCryptorIvContractTest {

    private static final HexFormat HEX = HexFormat.of();
    private static final String KEY = "00112233445566778899aabbccddeeffffeeddccbbaa99887766554433221100";
    private static final String IV_12 = "0102030405060708090a0b0c";
    private static final String SECOND_IV_12 = "1112131415161718191a1b1c";
    private static final String IV_16 = "2122232425262728292a2b2c2d2e2f30";
    private static final String OTHER_IV_16 = "3132333435363738393a3b3c3d3e3f40";
    private static final String PLAINTEXT = "c001d00dcafe";

    @Test
    void generatesOnceAndSerializesTheIvUsedBeforeTheBufferIsCleared() {
        SyntheticCryptoService cryptoService = new SyntheticCryptoService();
        TestStaticKey staticKey = new TestStaticKey(BlockType.AES_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        // 같은 등록 키로 연속 쓰기하되 대역은 각각 서로 다른 결정적 12바이트 IV를 반환한다.
        assertThat(cryptor.encrypt(HEX.parseHex(PLAINTEXT), EncodeType.HEX)).isEqualTo("5aa5:" + IV_12);
        assertThat(cryptoService.generatedCalls).isEqualTo(1);
        assertThat(cryptoService.usedIvHex).isEqualTo(IV_12);
        assertThat(cryptoService.generatedIv).containsOnly((byte) 0);
        assertThat(cryptoService.resultBuffer).containsOnly((byte) 0);
        assertThat(staticKey.lastKeyCopy).containsOnly((byte) 0);

        assertThat(cryptor.encrypt(HEX.parseHex(PLAINTEXT), EncodeType.HEX)).isEqualTo("5aa5:" + SECOND_IV_12);
        assertThat(cryptoService.generatedCalls).isEqualTo(2);
        assertThat(cryptoService.encryptCalls).isEqualTo(2);
        assertThat(cryptoService.usedIvHex).isEqualTo(SECOND_IV_12);
        assertThat(cryptoService.generatedIv).containsOnly((byte) 0);
        assertThat(staticKey.registeredIvReads).isZero();
    }

    @Test
    void clearsOwnedIvAndKeyWhenEncryptionFails() {
        SyntheticCryptoService cryptoService = new SyntheticCryptoService();
        cryptoService.failEncryption = true;
        TestStaticKey staticKey = new TestStaticKey(BlockType.ARIA_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        // 실패 시에는 직렬화된 결과가 반환되지 않으며 이미 할당한 IV와 키 사본이 모두 지워진다.
        assertThatThrownBy(() -> cryptor.encrypt(HEX.parseHex(PLAINTEXT), EncodeType.HEX))
                .isInstanceOf(CmException.class)
                .hasMessage("합성 암호화 실패");
        assertThat(cryptoService.generatedCalls).isEqualTo(1);
        assertThat(cryptoService.encryptCalls).isEqualTo(1);
        assertThat(cryptoService.generatedIv).containsOnly((byte) 0);
        assertThat(staticKey.lastKeyCopy).containsOnly((byte) 0);
        assertThat(staticKey.registeredIvReads).isZero();
    }

    @Test
    void byteWritesRequireExplicitTwelveBytesWithoutFallbackOrGeneration() {
        SyntheticCryptoService cryptoService = new SyntheticCryptoService();
        TestStaticKey staticKey = new TestStaticKey(BlockType.AES_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);

        for (byte[] iv : new byte[][] {null, new byte[0], HEX.parseHex(IV_16)}) {
            assertThatThrownBy(() -> cryptor.encrypt(HEX.parseHex(PLAINTEXT), iv))
                    .isInstanceOf(CmException.class)
                    .hasMessage("GCM encryption IV must be 12 bytes");
        }
        assertThat(cryptoService.encryptCalls).isZero();
        assertThat(staticKey.lastKeyCopy).isNull();
        assertThat(cryptor.encrypt(HEX.parseHex(PLAINTEXT), HEX.parseHex(IV_12)))
                .isEqualTo(HEX.parseHex("5aa5"));
        assertThat(cryptoService.usedIvHex).isEqualTo(IV_12);
        assertThat(cryptoService.generatedCalls).isZero();
        assertThat(staticKey.registeredIvReads).isZero();
    }

    @Test
    void jdkAesStringRoundTripMatchesIndependentJcaFixture() throws GeneralSecurityException {
        DefaultCryptoService cryptoService = new DefaultCryptoService() {
            @Override
            public byte[] getRandomByte(int length) {
                assertThat(length).isEqualTo(12);
                return HEX.parseHex(IV_12);
            }
        };
        TestStaticKey staticKey = new TestStaticKey(BlockType.AES_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey);
        byte[] expected = referenceCiphertext(BlockType.AES_GCM_NOPAD, IV_12, PLAINTEXT);

        String serialized = cryptor.encrypt(HEX.parseHex(PLAINTEXT), EncodeType.HEX);
        assertThat(serialized).isEqualTo(HEX.formatHex(expected) + ":" + IV_12);
        assertThat(cryptor.decrypt(serialized, EncodeType.HEX)).isEqualTo(HEX.parseHex(PLAINTEXT));
        assertThat(staticKey.registeredIvReads).isZero();
    }

    @Test
    void bcAriaByteRoundTripUsesTheSuppliedIv() throws GeneralSecurityException {
        TestStaticKey staticKey = new TestStaticKey(BlockType.ARIA_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(new BouncyCastleCryptoService(), staticKey);
        byte[] expected = referenceCiphertext(BlockType.ARIA_GCM_NOPAD, SECOND_IV_12, PLAINTEXT);

        byte[] actual = cryptor.encrypt(HEX.parseHex(PLAINTEXT), HEX.parseHex(SECOND_IV_12));
        assertThat(actual).isEqualTo(expected);
        assertThat(cryptor.decrypt(actual, HEX.parseHex(SECOND_IV_12))).isEqualTo(HEX.parseHex(PLAINTEXT));
        assertThat(staticKey.registeredIvReads).isZero();
    }

    @Test
    void bcLegacyReadAcceptsAuthenticatedSixteenBytesForExplicitAndOmittedFields() throws GeneralSecurityException {
        byte[] expected = referenceCiphertext(BlockType.ARIA_GCM_NOPAD, IV_16, PLAINTEXT);
        String ciphertext = HEX.formatHex(expected);
        TestStaticKey otherKey = new TestStaticKey(BlockType.ARIA_GCM_NOPAD, OTHER_IV_16);
        DefaultStaticKeyCryptor explicit = new DefaultStaticKeyCryptor(new BouncyCastleCryptoService(), otherKey);

        // 명시된 필드가 등록 IV와 달라도 실제 인증에 사용된 16바이트를 그대로 읽는다.
        assertThat(explicit.decrypt(ciphertext + ":" + IV_16, EncodeType.HEX)).isEqualTo(HEX.parseHex(PLAINTEXT));
        assertThat(otherKey.registeredIvReads).isZero();

        TestStaticKey legacyKey = new TestStaticKey(BlockType.ARIA_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor legacy = new DefaultStaticKeyCryptor(new BouncyCastleCryptoService(), legacyKey);
        assertThat(legacy.decrypt(ciphertext, EncodeType.HEX)).isEqualTo(HEX.parseHex(PLAINTEXT));
        assertThat(legacy.decrypt(expected.clone(), (byte[]) null)).isEqualTo(HEX.parseHex(PLAINTEXT));
        assertThat(legacyKey.registeredIvReads).isEqualTo(2);
        assertThat(legacyKey.lastRegisteredIvCopy).containsOnly((byte) 0);
    }

    @Test
    void emptyOrInvalidExplicitIvDoesNotUseTheRegisteredIv() throws GeneralSecurityException {
        byte[] expected = referenceCiphertext(BlockType.ARIA_GCM_NOPAD, IV_16, PLAINTEXT);
        String ciphertext = HEX.formatHex(expected);
        TestStaticKey staticKey = new TestStaticKey(BlockType.ARIA_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(new BouncyCastleCryptoService(), staticKey);

        // 등록 IV라면 인증되는 자료라도 빈 필드 또는 해석 불가능한 필드는 실패해야 한다.
        assertThatThrownBy(() -> cryptor.decrypt(ciphertext + ":", EncodeType.HEX))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV");
        assertThatThrownBy(() -> cryptor.decrypt(ciphertext + ":zz", EncodeType.HEX))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV");
        assertThatThrownBy(() -> cryptor.decrypt(expected.clone(), new byte[0]))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV");
        assertThat(staticKey.registeredIvReads).isZero();
        assertThat(staticKey.lastKeyCopy).isNull();
    }

    @Test
    void authenticationFailureDoesNotRetryWithRegisteredIv() throws GeneralSecurityException {
        byte[] ciphertext = referenceCiphertext(BlockType.ARIA_GCM_NOPAD, IV_16, PLAINTEXT);
        TestStaticKey staticKey = new TestStaticKey(BlockType.ARIA_GCM_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(new BouncyCastleCryptoService(), staticKey);

        // 등록 IV로 재시도하면 성공할 수 있는 고정 자료를 사용해 명시적 IV 인증 실패가 최종임을 확인한다.
        assertThatThrownBy(() -> cryptor.decrypt(HEX.formatHex(ciphertext) + ":" + OTHER_IV_16, EncodeType.HEX))
                .isInstanceOf(CmException.class)
                .hasCauseInstanceOf(InvalidCipherTextException.class);
        assertThat(staticKey.registeredIvReads).isZero();
        assertThat(staticKey.lastKeyCopy).containsOnly((byte) 0);
    }

    @Test
    void cbcRetainsRegisteredIvFallbackAndExistingTrailingDelimiterRead() throws GeneralSecurityException {
        String plaintext = "00112233445566778899aabbccddeeff";
        byte[] expected = referenceCiphertext(BlockType.AES_CBC_NOPAD, IV_16, plaintext);
        TestStaticKey staticKey = new TestStaticKey(BlockType.AES_CBC_NOPAD, IV_16);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(new DefaultCryptoService(), staticKey);

        assertThat(cryptor.encrypt(HEX.parseHex(plaintext), (byte[]) null)).isEqualTo(expected);
        assertThat(cryptor.decrypt(HEX.formatHex(expected), EncodeType.HEX)).isEqualTo(HEX.parseHex(plaintext));
        assertThat(cryptor.decrypt(HEX.formatHex(expected) + ":", EncodeType.HEX))
                .isEqualTo(HEX.parseHex(plaintext));
        assertThat(staticKey.registeredIvReads).isEqualTo(3);
    }

    private static byte[] referenceCiphertext(BlockType blockType, String ivHex, String plaintextHex)
            throws GeneralSecurityException {
        String transformation = blockType.getAlgorithm() + "/" + blockType.getMode() + "/NoPadding";
        Cipher cipher = blockType == BlockType.ARIA_GCM_NOPAD
                ? Cipher.getInstance(transformation, new BouncyCastleProvider())
                : Cipher.getInstance(transformation);
        byte[] ivBytes = HEX.parseHex(ivHex);
        AlgorithmParameterSpec parameters =
                "GCM".equals(blockType.getMode()) ? new GCMParameterSpec(128, ivBytes) : new IvParameterSpec(ivBytes);
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(HEX.parseHex(KEY), blockType.getAlgorithm()), parameters);
        return cipher.doFinal(HEX.parseHex(plaintextHex));
    }

    private static final class SyntheticCryptoService extends DefaultCryptoService {
        private int generatedCalls;
        private int encryptCalls;
        private boolean failEncryption;
        private byte[] generatedIv;
        private byte[] resultBuffer;
        private String usedIvHex;

        @Override
        public byte[] getRandomByte(int length) {
            assertThat(length).isEqualTo(12);
            generatedIv = HEX.parseHex(generatedCalls == 0 ? IV_12 : SECOND_IV_12);
            generatedCalls++;
            return generatedIv;
        }

        @Override
        public CryptoResult encrypt(CryptoParam param) {
            encryptCalls++;
            usedIvHex = HEX.formatHex(param.getIvBytes());
            if (failEncryption) {
                throw new CmException(CmErrorCode.CRYPTO_ERROR, "합성 암호화 실패");
            }
            resultBuffer = HEX.parseHex("5aa5");
            return new CryptoResult(resultBuffer);
        }
    }

    private static final class TestStaticKey implements StaticKey {
        private final BlockType blockType;
        private final String registeredIvHex;
        private int registeredIvReads;
        private byte[] lastRegisteredIvCopy;
        private byte[] lastKeyCopy;

        private TestStaticKey(BlockType blockType, String registeredIvHex) {
            this.blockType = blockType;
            this.registeredIvHex = registeredIvHex;
        }

        @Override
        public byte[] getValue() {
            lastKeyCopy = HEX.parseHex(KEY);
            return lastKeyCopy;
        }

        @Override
        public byte[] getIValue() {
            registeredIvReads++;
            lastRegisteredIvCopy = HEX.parseHex(registeredIvHex);
            return lastRegisteredIvCopy;
        }

        @Override
        public String getAlgo() {
            return blockType.name();
        }

        @Override
        public void clear() {
            // 합성 키는 고정 테스트 자료이며 반환 사본의 정리만 검증한다.
        }
    }

    /** 공개·내부 표본은 그대로 저장하며 개인·민감·비밀 표본에만 실제 저장 보호기를 적용한다. */
    @Test
    void protectsStoredFieldsByGrade() {
        var cryptor = new DefaultStaticKeyCryptor(
                new DefaultCryptoService(), new TestStaticKey(BlockType.AES_GCM_NOPAD, IV_16));
        for (String name : java.util.List.of("publicTitle", "status", "userEmail", "payload", "privateKey")) {
            String stored = FieldGrade.of(name)
                    .protect(PLAINTEXT, value -> cryptor.encrypt(HEX.parseHex(value), EncodeType.HEX));
            if (name.equals("publicTitle") || name.equals("status")) {
                assertThat(stored).isEqualTo(PLAINTEXT);
            } else {
                assertThat(stored).doesNotContain(PLAINTEXT);
                assertThat(cryptor.decrypt(stored, EncodeType.HEX)).isEqualTo(HEX.parseHex(PLAINTEXT));
            }
        }
    }
}
