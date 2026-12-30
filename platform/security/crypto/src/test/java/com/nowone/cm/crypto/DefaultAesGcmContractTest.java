package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmException;
import java.security.Key;
import java.util.HexFormat;
import javax.crypto.AEADBadTagException;
import org.junit.jupiter.api.Test;

class DefaultAesGcmContractTest {

    private static final HexFormat HEX = HexFormat.of();
    // 공개 AES-GCM 테스트 케이스 2: AES-128, 96비트 IV, 한 블록, AAD 없음.
    private static final String GCM_KEY = "00000000000000000000000000000000";
    private static final String GCM_IV = "000000000000000000000000";
    private static final String GCM_PLAINTEXT = "00000000000000000000000000000000";
    private static final String GCM_CIPHERTEXT_AND_TAG =
            "0388dace60b6a392f328c2b971b2fe78ab6e47d42cec13bdf53a67b21257bddf";

    private final DefaultCryptoService defaultCryptoService = new DefaultCryptoService();

    @Test
    void encryptsAndDecryptsPublicGcmVector() {
        byte[] plaintext = HEX.parseHex(GCM_PLAINTEXT);
        byte[] expected = HEX.parseHex(GCM_CIPHERTEXT_AND_TAG);
        // 암호화와 복호화를 각각 공개 결과와 비교해, 같은 구현의 왕복만으로 통과하지 않게 한다.
        assertThat(defaultCryptoService
                        .encrypt(parameters(BlockType.AES_GCM_NOPAD, GCM_KEY, GCM_IV)
                                .msgBytes(plaintext)
                                .build())
                        .getResult())
                .isEqualTo(expected);
        assertThat(defaultCryptoService
                        .decrypt(parameters(BlockType.AES_GCM_NOPAD, GCM_KEY, GCM_IV)
                                .encMsgBytes(expected)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);
    }

    @Test
    void rejectsModifiedTagWithoutReturningPlaintext() {
        byte[] modified = HEX.parseHex(GCM_CIPHERTEXT_AND_TAG);
        // 합성 자료의 인증 태그만 변경해 인증 실패가 복호화 결과 대신 전달되는지 확인한다.
        modified[modified.length - 1] ^= 1;
        CryptoParam param = parameters(BlockType.AES_GCM_NOPAD, GCM_KEY, GCM_IV)
                .encMsgBytes(modified)
                .build();
        assertThatThrownBy(() -> defaultCryptoService.decrypt(param))
                .isInstanceOf(CmException.class)
                .hasCauseInstanceOf(AEADBadTagException.class);
    }

    @Test
    void rejectsUnsupportedBlockTypesBeforeKeyOrProviderInitialization() {
        DefaultCryptoService guardedService = new DefaultCryptoService() {
            @Override
            protected Key getSecretKey(byte[] keyBytes, String algorithm) {
                throw new AssertionError("지원하지 않는 조합이 키 초기화에 도달함");
            }

            @Override
            protected String getProviderName() {
                throw new AssertionError("지원하지 않는 조합이 제공자 선택에 도달함");
            }
        };
        // 정상 길이의 GCM/CBC IV를 주고, 키·제공자 경계보다 지원 범위 검사가 먼저임을 확인한다.
        for (BlockType blockType : BlockType.values()) {
            if (blockType == BlockType.AES_CBC_NOPAD
                    || blockType == BlockType.AES_CBC_PKCS5
                    || blockType == BlockType.AES_GCM_NOPAD) {
                continue;
            }
            String iv = blockType.getMode().equals("GCM") ? GCM_IV : GCM_KEY;
            CryptoParam param = parameters(blockType, GCM_KEY, iv)
                    .msgBytes(new byte[16])
                    .encMsgBytes(new byte[16])
                    .build();
            assertThatThrownBy(() -> guardedService.encrypt(param))
                    .isInstanceOf(CmException.class)
                    .hasMessageContaining("Not Supported JDK BlockType: " + blockType)
                    .hasNoCause();
            assertThatThrownBy(() -> guardedService.decrypt(param))
                    .isInstanceOf(CmException.class)
                    .hasMessageContaining("Not Supported JDK BlockType: " + blockType)
                    .hasNoCause();
        }
    }

    @Test
    void preservesCbcNoPaddingKnownAnswer() {
        // NIST SP 800-38A F.2.1 AES-128 CBC의 첫 블록.
        String key = "2b7e151628aed2a6abf7158809cf4f3c";
        String iv = "000102030405060708090a0b0c0d0e0f";
        byte[] plaintext = HEX.parseHex("6bc1bee22e409f96e93d7e117393172a");
        byte[] expected = HEX.parseHex("7649abac8119b246cee98e9b12e9197d");
        assertThat(defaultCryptoService
                        .encrypt(parameters(BlockType.AES_CBC_NOPAD, key, iv)
                                .msgBytes(plaintext)
                                .build())
                        .getResult())
                .isEqualTo(expected);
        assertThat(defaultCryptoService
                        .decrypt(parameters(BlockType.AES_CBC_NOPAD, key, iv)
                                .encMsgBytes(expected)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);
    }

    @Test
    void preservesCbcPkcs5RoundTrip() {
        // 한 블록보다 짧은 합성 입력으로 패딩 있는 기존 CBC 분기를 검증한다.
        byte[] plaintext = {1, 2, 3};
        byte[] encrypted = defaultCryptoService
                .encrypt(parameters(BlockType.AES_CBC_PKCS5, GCM_KEY, GCM_KEY)
                        .msgBytes(plaintext)
                        .build())
                .getResult();
        assertThat(encrypted).hasSize(16);
        assertThat(defaultCryptoService
                        .decrypt(parameters(BlockType.AES_CBC_PKCS5, GCM_KEY, GCM_KEY)
                                .encMsgBytes(encrypted)
                                .build())
                        .getResult())
                .isEqualTo(plaintext);
    }

    @Test
    void rejectsMissingAndEmptyGcmIvForBothOperations() {
        // 기본 키 유래 옵션이 켜져 있어도 GCM에서는 IV를 암묵적으로 생성하지 않는다.
        CryptoParam.Builder builder = parameters(BlockType.AES_GCM_NOPAD, GCM_KEY, GCM_IV)
                .useIvFromKey(true)
                .msgBytes(HEX.parseHex(GCM_PLAINTEXT))
                .encMsgBytes(HEX.parseHex(GCM_CIPHERTEXT_AND_TAG));
        CryptoParam missing = builder.ivBytes(null).build();
        assertThat(missing.getIvBytes()).isNull();
        assertMissingIv(missing);

        CryptoParam empty = builder.ivBytes(new byte[0]).build();
        assertThat(empty.getIvBytes()).isEmpty();
        assertMissingIv(empty);
    }

    @Test
    void rejectsWrongWriteLengthAndRetainsJdkReadLength() {
        // 16바이트 쓰기는 공유 입구에서, 같은 길이의 읽기는 기존 JDK 제한에서 각각 거부한다.
        CryptoParam param = parameters(BlockType.AES_GCM_NOPAD, GCM_KEY, GCM_KEY)
                .msgBytes(HEX.parseHex(GCM_PLAINTEXT))
                .encMsgBytes(HEX.parseHex(GCM_CIPHERTEXT_AND_TAG))
                .build();
        assertThatThrownBy(() -> defaultCryptoService.encrypt(param))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM encryption IV must be 12 bytes")
                .hasNoCause();
        assertThatThrownBy(() -> defaultCryptoService.decrypt(param))
                .isInstanceOf(CmException.class)
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dropsDerivedIvOnModeChangeAfterCopyOrBuilderReuse() {
        // CBC에서 길이가 이미 12인 키 유래 IV도 길이만 맞는다고 GCM으로 승격되면 안 된다.
        CryptoParam.Builder legacyBuilder = parameters(BlockType.AES_CBC_NOPAD, GCM_KEY, GCM_KEY)
                .ivBytes(null)
                .ivLength(12)
                .useIvFromKey(true);
        CryptoParam legacy = legacyBuilder.build();
        byte[] originalIv = legacy.getIvBytes();
        assertThat(originalIv).hasSize(12);
        CryptoParam copied = CryptoParam.builder(legacy).useIvFromKey(false).build();
        assertThat(copied.getIvBytes()).isEqualTo(originalIv);
        assertThat(CryptoParam.builder(copied)
                        .algo(BlockType.AES_GCM_NOPAD.name())
                        .build()
                        .getIvBytes())
                .isNull();
        assertThat(legacyBuilder.algo(BlockType.ARIA_GCM_NOPAD.name()).build().getIvBytes())
                .isNull();
        assertThat(legacyBuilder.ivBytes(HEX.parseHex(GCM_IV)).build().getIvBytes())
                .isEqualTo(HEX.parseHex(GCM_IV));
        assertThat(legacy.getIvBytes()).isEqualTo(originalIv);
    }

    @Test
    void retainsExplicitIvAcrossCopyAndModeChangeEvenWithFallbackOptionSet() {
        // 옵션이 켜져 있어도 실제로 명시된 IV인지 구별하고 새 문자열 IV 교체도 허용한다.
        String explicit = "0102030405060708090a0b0c";
        CryptoParam legacy = parameters(BlockType.AES_CBC_NOPAD, GCM_KEY, explicit)
                .useIvFromKey(true)
                .build();
        CryptoParam.Builder copy = CryptoParam.builder(legacy).algo(BlockType.AES_GCM_NOPAD.name());
        assertThat(copy.build().getIvBytes()).isEqualTo(HEX.parseHex(explicit));
        assertThat(copy.keyEncode(EncodeType.HEX).iv(GCM_IV).build().getIvBytes())
                .isEqualTo(HEX.parseHex(GCM_IV));
        assertThat(legacy.getIvBytes()).isEqualTo(HEX.parseHex(explicit));
    }

    private void assertMissingIv(CryptoParam param) {
        assertThatThrownBy(() -> defaultCryptoService.encrypt(param))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV")
                .hasNoCause();
        assertThatThrownBy(() -> defaultCryptoService.decrypt(param))
                .isInstanceOf(CmException.class)
                .hasMessage("GCM requires an explicit, non-empty IV")
                .hasNoCause();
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
