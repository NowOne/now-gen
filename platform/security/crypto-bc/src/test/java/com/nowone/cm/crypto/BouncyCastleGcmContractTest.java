package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmException;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.Test;

class BouncyCastleGcmContractTest {

    private static final HexFormat HEX = HexFormat.of();
    private static final String SAMPLE_KEY = "00112233445566778899aabbccddeeff";
    private static final String GCM_IV = "000102030405060708090a0b";
    private static final String LEGACY_IV = "000102030405060708090a0b0c0d0e0f";
    private final BouncyCastleCryptoService bouncyCastleCryptoService = new BouncyCastleCryptoService();

    @Test
    void matchesIndependentPublicAesGcmVector() {
        // 공개 AES-GCM 테스트 케이스 1: 영 키·96비트 영 IV, 빈 평문·AAD, 128비트 태그.
        String zeroKey = "00000000000000000000000000000000";
        String zeroIv = "000000000000000000000000";
        byte[] tag = HEX.parseHex("58e2fccefa7e3061367f1d57a4e7455a");
        assertThat(bouncyCastleCryptoService
                        .encrypt(parameters(BlockType.AES_GCM_NOPAD, zeroKey, zeroIv)
                                .msgBytes(new byte[0])
                                .build())
                        .getResult())
                .isEqualTo(tag);
        assertThat(bouncyCastleCryptoService
                        .decrypt(parameters(BlockType.AES_GCM_NOPAD, zeroKey, zeroIv)
                                .encMsgBytes(tag)
                                .build())
                        .getResult())
                .isEmpty();
    }

    @Test
    void exchangesAesGcmCiphertextInBothProviderDirections() {
        DefaultCryptoService defaultCryptoService = new DefaultCryptoService();
        byte[] plaintext = {3, 1, 4, 1, 5};
        // 두 쓰기는 같은 합성 키에 서로 다른 12바이트 IV를 사용한다.
        CryptoParam.Builder jdkWriter = parameters(BlockType.AES_GCM_NOPAD, SAMPLE_KEY, GCM_IV);
        byte[] jdkCiphertext = defaultCryptoService
                .encrypt(jdkWriter.msgBytes(plaintext).build())
                .getResult();
        assertThat(bouncyCastleCryptoService
                        .decrypt(parameters(BlockType.AES_GCM_NOPAD, SAMPLE_KEY, GCM_IV)
                                .encMsgBytes(jdkCiphertext)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);

        String bcIv = "101112131415161718191a1b";
        CryptoParam.Builder bcWriter = parameters(BlockType.AES_GCM_NOPAD, SAMPLE_KEY, bcIv);
        byte[] bcCiphertext = bouncyCastleCryptoService
                .encrypt(bcWriter.msgBytes(plaintext).build())
                .getResult();
        assertThat(defaultCryptoService
                        .decrypt(parameters(BlockType.AES_GCM_NOPAD, SAMPLE_KEY, bcIv)
                                .encMsgBytes(bcCiphertext)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);
    }

    @Test
    void verifiesAriaGcmAgainstIndependentJcaInvocation() throws GeneralSecurityException {
        byte[] plaintext = {2, 7, 1, 8};
        byte[] expected = referenceEncryption(BlockType.ARIA_GCM_NOPAD, GCM_IV, plaintext);
        // 별도의 JCA 입력으로 계산한 기대값과 가벼운 BC 서비스의 암복호화 계약을 비교한다.
        assertThat(bouncyCastleCryptoService
                        .encrypt(parameters(BlockType.ARIA_GCM_NOPAD, SAMPLE_KEY, GCM_IV)
                                .msgBytes(plaintext)
                                .build())
                        .getResult())
                .isEqualTo(expected);
        assertThat(bouncyCastleCryptoService
                        .decrypt(parameters(BlockType.ARIA_GCM_NOPAD, SAMPLE_KEY, GCM_IV)
                                .encMsgBytes(expected)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);
    }

    @Test
    void readsAuthenticatedLegacyIvForAesAndAriaButRejectsTampering() throws GeneralSecurityException {
        byte[] plaintext = {1, 6, 1, 8};
        // 16바이트 IV 자료는 독립 JCA 경로에서 준비하고, 공개 서비스로 이 길이의 신규 쓰기는 하지 않는다.
        for (BlockType blockType : new BlockType[] {BlockType.AES_GCM_NOPAD, BlockType.ARIA_GCM_NOPAD}) {
            byte[] cipher = referenceEncryption(blockType, LEGACY_IV, plaintext);
            CryptoParam.Builder reader = parameters(blockType, SAMPLE_KEY, LEGACY_IV);
            assertThat(bouncyCastleCryptoService
                            .decrypt(reader.encMsgBytes(cipher).build())
                            .getResult())
                    .isEqualTo(plaintext);
            byte[] modified = cipher.clone();
            modified[modified.length - 1] ^= 1;
            CryptoParam tampered = reader.encMsgBytes(modified).build();
            assertThatThrownBy(() -> bouncyCastleCryptoService.decrypt(tampered))
                    .isInstanceOf(CmException.class)
                    .hasCauseInstanceOf(InvalidCipherTextException.class);
        }
    }

    @Test
    void rejectsMissingEmptyAndWrongWriteIvBeforeEnteringBc() {
        BouncyCastleCryptoService guardedService = new BouncyCastleCryptoService() {
            @Override
            protected byte[] doCrypt(
                    int cipherMode, byte[] encSourceBytes, byte[] keyBytes, byte[] ivBytes, BlockType blockType) {
                throw new AssertionError("잘못된 IV가 BC의 암복호화 경계에 도달함");
            }
        };
        for (BlockType blockType : new BlockType[] {BlockType.AES_GCM_NOPAD, BlockType.ARIA_GCM_NOPAD}) {
            CryptoParam.Builder builder = parameters(blockType, SAMPLE_KEY, GCM_IV)
                    .msgBytes(new byte[] {1})
                    .encMsgBytes(new byte[17])
                    .useIvFromKey(true);
            assertInvalidMissingIv(guardedService, builder.ivBytes(null).build());
            assertInvalidMissingIv(guardedService, builder.ivBytes(new byte[0]).build());
            CryptoParam longWrite = builder.ivBytes(HEX.parseHex(LEGACY_IV)).build();
            assertThatThrownBy(() -> guardedService.encrypt(longWrite))
                    .isInstanceOf(CmException.class)
                    .hasMessage("GCM encryption IV must be 12 bytes")
                    .hasNoCause();
        }
    }

    @Test
    void preservesBcAesCbcWithoutPadding() {
        // NIST SP 800-38A F.2.1 AES-128 CBC의 첫 블록은 공통 GCM 입구 검사와 무관하다.
        String key = "2b7e151628aed2a6abf7158809cf4f3c";
        byte[] plaintext = HEX.parseHex("6bc1bee22e409f96e93d7e117393172a");
        byte[] expected = HEX.parseHex("7649abac8119b246cee98e9b12e9197d");
        assertThat(bouncyCastleCryptoService
                        .encrypt(parameters(BlockType.AES_CBC_NOPAD, key, LEGACY_IV)
                                .msgBytes(plaintext)
                                .build())
                        .getResult())
                .isEqualTo(expected);
        assertThat(bouncyCastleCryptoService
                        .decrypt(parameters(BlockType.AES_CBC_NOPAD, key, LEGACY_IV)
                                .encMsgBytes(expected)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);
    }

    private static void assertInvalidMissingIv(BouncyCastleCryptoService cryptoService, CryptoParam param) {
        assertThatThrownBy(() -> cryptoService.encrypt(param))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV")
                .hasNoCause();
        assertThatThrownBy(() -> cryptoService.decrypt(param))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV")
                .hasNoCause();
    }

    private static byte[] referenceEncryption(BlockType blockType, String ivHex, byte[] plaintext)
            throws GeneralSecurityException {
        String algorithm = blockType.getAlgorithm();
        String transformation = algorithm + "/GCM/NoPadding";
        // ARIA 제공자는 이 호출에만 전달하고 JVM 전역 제공자 설정을 바꾸지 않는다.
        Cipher cipher = blockType == BlockType.ARIA_GCM_NOPAD
                ? Cipher.getInstance(transformation, new BouncyCastleProvider())
                : Cipher.getInstance(transformation);
        cipher.init(
                Cipher.ENCRYPT_MODE,
                new SecretKeySpec(HEX.parseHex(SAMPLE_KEY), algorithm),
                new GCMParameterSpec(128, HEX.parseHex(ivHex)));
        return cipher.doFinal(plaintext);
    }

    private static CryptoParam.Builder parameters(BlockType blockType, String keyHex, String ivHex) {
        byte[] key = HEX.parseHex(keyHex);
        return CryptoParam.builder()
                .algo(blockType.name())
                .keyLength(key.length)
                .keyBytes(key)
                .ivBytes(HEX.parseHex(ivHex))
                .useIvFromKey(false);
    }
}
