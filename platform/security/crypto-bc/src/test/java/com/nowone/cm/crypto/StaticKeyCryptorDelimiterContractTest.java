package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class StaticKeyCryptorDelimiterContractTest {

    private static final HexFormat HEX = HexFormat.of();
    private static final String KEY = "d00102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f";
    private static final String PLAINTEXT = "0022446688aaccee1133557799bbddff";

    @Test
    void defaultConstructorsAndExplicitColonInteroperate() {
        // 세 생성 방식으로 각각 쓰고, 그때마다 별도 인스턴스에서 기본 형식을 읽는다.
        for (int writerMode = 0; writerMode < 3; writerMode++) {
            DefaultStaticKeyCryptor writer = defaultCryptor(writerMode, writerMode + 1);
            String record = writer.encrypt(plaintext(), EncodeType.HEX);
            assertThat(record.split(":", -1)).hasSize(2);
            for (int readerMode = 0; readerMode < 3; readerMode++) {
                DefaultStaticKeyCryptor reader = defaultCryptor(readerMode, 0);
                assertThat(reader.decrypt(record, EncodeType.HEX)).isEqualTo(plaintext());
            }
        }
    }

    @Test
    void literalDelimitersRoundTripAcrossSupportedProfiles() {
        // 정규식 메타문자와 여러 문자 구분자를 세 실제 제공 경로 및 인코딩에 각각 적용한다.
        String[] delimiters = {".", "|", "$", ".|"};
        int nonce = 10;
        for (String delimiter : delimiters) {
            assertRoundTrip(BlockType.AES_GCM_NOPAD, EncodeType.HEX, delimiter, nonce++);
            assertRoundTrip(BlockType.AES_CBC_NOPAD, EncodeType.BASE64, delimiter, nonce++);
            assertRoundTrip(BlockType.ARIA_GCM_NOPAD, EncodeType.BASE64URL, delimiter, nonce++);
        }
    }

    @Test
    void rejectsInvalidDelimiterConfigurationWithoutConsultingDependencies() {
        CryptoService cryptoService = mock(CryptoService.class);
        StaticKey staticKey = mock(StaticKey.class);

        // 빈 값, 가시 범위 밖 문자, 기본 구분자 혼합, 인코딩 문자와 공백을 정규화하지 않는다.
        for (String delimiter :
                new String[] {"", " ", ". ", "\t", "\n", "！", ".:", "a", "9", "+", "/", "=", "-", "_"}) {
            assertThatThrownBy(() -> new DefaultStaticKeyCryptor(cryptoService, staticKey, delimiter))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        verifyNoInteractions(cryptoService, staticKey);
    }

    @Test
    void rejectsUnsupportedStringEncodingsBeforeAnyDependencyCall() {
        CryptoService cryptoService = mock(CryptoService.class);
        StaticKey staticKey = mock(StaticKey.class);
        DefaultStaticKeyCryptor cryptor = new DefaultStaticKeyCryptor(cryptoService, staticKey, ".|");

        // 키와 IV는 물론 난수·암호 호출이 없어야 하고, 해석 불가 문자열도 인코딩 검사에서 먼저 실패한다.
        for (EncodeType encodeType : new EncodeType[] {EncodeType.NONE, EncodeType.BASE62, null}) {
            assertThatThrownBy(() -> cryptor.encrypt(plaintext(), encodeType))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> cryptor.decrypt("해석 불가.|입력", encodeType))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        verifyNoInteractions(cryptoService, staticKey);
    }

    @Test
    void customReaderRejectsColonRecordsWithoutFallback() {
        DefaultStaticKeyCryptor writer = defaultCryptor(0, 30);
        String colonRecord = writer.encrypt(plaintext(), EncodeType.HEX);
        assertThat(defaultCryptor(0, 0).decrypt(colonRecord, EncodeType.HEX)).isEqualTo(plaintext());

        // 실제 기본 레코드와 디코딩할 수 없는 콜론 입력 모두 같은 오류로 키 접근 전에 거부한다.
        CryptoService cryptoService = mock(CryptoService.class);
        StaticKey staticKey = mock(StaticKey.class);
        DefaultStaticKeyCryptor customReader = new DefaultStaticKeyCryptor(cryptoService, staticKey, "|");
        for (String input : new String[] {colonRecord, "잘못된:필드"}) {
            CmException error = assertThrows(CmException.class, () -> customReader.decrypt(input, EncodeType.HEX));
            assertThat(error.getErrorId()).isEqualTo(CmErrorCode.CRYPTO_ERROR.getErrorId());
        }
        verifyNoInteractions(cryptoService, staticKey);
    }

    @Test
    void byteOverloadsInteroperateIndependentlyOfStringDelimiter() {
        // 바이트 경로는 구분자와 무관하다. 같은 키에 서로 다른 IV로 양방향 호환을 확인한다.
        DefaultStaticKeyCryptor customWriter = cryptor(BlockType.AES_GCM_NOPAD, ".", 0);
        DefaultStaticKeyCryptor defaultReader = defaultCryptor(0, 0);
        byte[] ciphertext = customWriter.encrypt(plaintext(), testIv(12, 40));
        assertThat(defaultReader.decrypt(ciphertext, testIv(12, 40))).isEqualTo(plaintext());

        DefaultStaticKeyCryptor defaultWriter = defaultCryptor(0, 0);
        DefaultStaticKeyCryptor customReader = cryptor(BlockType.AES_GCM_NOPAD, "$", 0);
        byte[] defaultCiphertext = defaultWriter.encrypt(plaintext(), testIv(12, 41));
        assertThat(customReader.decrypt(defaultCiphertext, testIv(12, 41))).isEqualTo(plaintext());
    }

    @Test
    void customGcmDistinguishesOmittedAndEmptyIvWhileCbcKeepsTrailingDelimiter() {
        String delimiter = ".|";
        TestStaticKey gcmKey = new TestStaticKey(BlockType.AES_GCM_NOPAD, 12, 50);
        DefaultStaticKeyCryptor gcmWriter = cryptor(BlockType.AES_GCM_NOPAD, delimiter, 50);
        String gcmRecord = gcmWriter.encrypt(plaintext(), EncodeType.HEX);
        String gcmCiphertext = gcmRecord.substring(0, gcmRecord.indexOf(delimiter));
        DefaultStaticKeyCryptor gcmReader = new DefaultStaticKeyCryptor(new DefaultCryptoService(), gcmKey, delimiter);

        // 같은 합성 암호문에 대해 누락만 등록 IV로 처리한다. 빈 필드와 인증 실패는 재시도하지 않는다.
        assertThat(gcmReader.decrypt(gcmCiphertext, EncodeType.HEX)).isEqualTo(plaintext());
        assertThat(gcmKey.registeredIvReads).isEqualTo(1);
        assertThatThrownBy(() -> gcmReader.decrypt(gcmCiphertext + delimiter, EncodeType.HEX))
                .isInstanceOf(CmException.class);
        assertThatThrownBy(() ->
                        gcmReader.decrypt(gcmCiphertext + delimiter + HEX.formatHex(testIv(12, 51)), EncodeType.HEX))
                .isInstanceOf(CmException.class);
        assertThat(gcmKey.registeredIvReads).isEqualTo(1);

        // CBC는 마지막 빈 요소를 버리는 기존 동작을 사용자 지정 리터럴에도 보존한다.
        TestStaticKey cbcKey = new TestStaticKey(BlockType.AES_CBC_NOPAD, 16, 60);
        DefaultStaticKeyCryptor cbcWriter = cryptor(BlockType.AES_CBC_NOPAD, delimiter, 60);
        String cbcRecord = cbcWriter.encrypt(plaintext(), EncodeType.HEX);
        String cbcCiphertext = cbcRecord.substring(0, cbcRecord.indexOf(delimiter));
        DefaultStaticKeyCryptor cbcReader = new DefaultStaticKeyCryptor(new DefaultCryptoService(), cbcKey, delimiter);
        assertThat(cbcReader.decrypt(cbcCiphertext + delimiter, EncodeType.HEX)).isEqualTo(plaintext());
        assertThat(cbcKey.registeredIvReads).isEqualTo(1);
    }

    private static void assertRoundTrip(BlockType blockType, EncodeType encoding, String delimiter, int nonce) {
        DefaultStaticKeyCryptor writer = cryptor(blockType, delimiter, nonce);
        DefaultStaticKeyCryptor reader = cryptor(blockType, delimiter, 0);
        String record = writer.encrypt(plaintext(), encoding);
        assertThat(record.split(Pattern.quote(delimiter), -1)).hasSize(2);
        assertThat(reader.decrypt(record, encoding)).isEqualTo(plaintext());
    }

    private static DefaultStaticKeyCryptor defaultCryptor(int mode, int nonce) {
        CryptoService cryptoService = jdkService(nonce);
        StaticKey staticKey = new TestStaticKey(BlockType.AES_GCM_NOPAD, 12, 0);
        return switch (mode) {
            case 0 -> new DefaultStaticKeyCryptor(cryptoService, staticKey);
            case 1 -> new DefaultStaticKeyCryptor(cryptoService, staticKey, null);
            case 2 -> new DefaultStaticKeyCryptor(cryptoService, staticKey, ":");
            default -> throw new IllegalArgumentException("지원하지 않는 테스트 생성 방식");
        };
    }

    private static DefaultStaticKeyCryptor cryptor(BlockType blockType, String delimiter, int nonce) {
        // 암복호는 실제 서비스에 맡기고 쓰기 난수만 대체한다. BC 제공자를 전역 등록하지 않는다.
        CryptoService cryptoService = blockType == BlockType.ARIA_GCM_NOPAD
                ? new BouncyCastleCryptoService() {
                    @Override
                    public byte[] getRandomByte(int length) {
                        return testIv(length, nonce);
                    }
                }
                : jdkService(nonce);
        int registeredIvLength = blockType == BlockType.AES_CBC_NOPAD ? 16 : 12;
        return new DefaultStaticKeyCryptor(
                cryptoService, new TestStaticKey(blockType, registeredIvLength, 0), delimiter);
    }

    private static CryptoService jdkService(int nonce) {
        return new DefaultCryptoService() {
            @Override
            public byte[] getRandomByte(int length) {
                return testIv(length, nonce);
            }
        };
    }

    private static byte[] testIv(int length, int nonce) {
        // 고정 합성 키의 모든 GCM 쓰기에 서로 다른 마지막 바이트를 배정한다.
        byte[] iv = new byte[length];
        iv[length - 1] = (byte) nonce;
        return iv;
    }

    private static byte[] plaintext() {
        return HEX.parseHex(PLAINTEXT);
    }

    private static final class TestStaticKey implements StaticKey {
        private final BlockType blockType;
        private final int ivLength;
        private final int registeredNonce;
        private int registeredIvReads;

        private TestStaticKey(BlockType blockType, int ivLength, int registeredNonce) {
            this.blockType = blockType;
            this.ivLength = ivLength;
            this.registeredNonce = registeredNonce;
        }

        @Override
        public byte[] getValue() {
            return HEX.parseHex(KEY);
        }

        @Override
        public byte[] getIValue() {
            registeredIvReads++;
            return testIv(ivLength, registeredNonce);
        }

        @Override
        public String getAlgo() {
            return blockType.name();
        }

        @Override
        public void clear() {
            // 저장된 배열은 없으며 호출마다 반환 사본을 만든다.
        }
    }
}
