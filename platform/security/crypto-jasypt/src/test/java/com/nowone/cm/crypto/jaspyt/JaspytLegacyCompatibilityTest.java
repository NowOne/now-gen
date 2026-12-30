package com.nowone.cm.crypto.jaspyt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.jasypt.impl.JasyptStringEncryptor;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.Test;

/**
 * 생성 출처가 불명확한 기존 벡터를 복사하지 않고 raw 합성 키·IV와 실행 중 산출한 JCA 기대값을 사용한다.
 * 이름은 유지하되 현재 ciphertext:IV 레코드의 CBC 입출력을 검증하며 과거 운영 암호문 복구나 CBC 인증을 보장하지 않는다.
 */
class JaspytLegacyCompatibilityTest {

    /** JDK SunJCE의 AES-CBC 기대값으로 BC lightweight 어댑터의 암호화와 복호화를 양방향 대조한다. */
    @Test
    void matchesIndependentJdkAesCbc() throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding", "SunJCE");
        assertJcaCompatibility(CryptoEnum.BLOCK_AES_CBC_PKCS5, "AES", cipher);
    }

    /**
     * 전역 provider 등록 없이 명시한 BC JCA ARIA-CBC와 lightweight 경로를 교차 대조한다.
     * API 경로 교차 검증이며 서로 독립적인 암호 엔진의 검증이라고 해석하지 않는다.
     */
    @Test
    void matchesExplicitBcJcaAriaCbc() throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("ARIA/CBC/PKCS5Padding", new BouncyCastleProvider());
        assertJcaCompatibility(CryptoEnum.BLOCK_ARIA_CBC_PKCS5, "ARIA", cipher);
    }

    /** 검사 대상 서비스가 아닌 JCA Cipher로 기대 암호문을 만들고 반대 방향의 복호화도 직접 비교한다. */
    private void assertJcaCompatibility(String algorithm, String keyAlgorithm, Cipher cipher)
            throws GeneralSecurityException {
        SyntheticStaticKey syntheticStaticKey = new SyntheticStaticKey(algorithm);
        String plaintext = "CBC 합성 호환성 표본 🧪\nUTF-8 / 0123456789";
        byte[] plaintextBytes = plaintext.getBytes(StandardCharsets.UTF_8);
        byte[] keyBytes = syntheticStaticKey.getValue();
        byte[] actualIv = null;
        byte[] expectedCiphertext = null;
        byte[] actualCiphertext = null;
        byte[] jcaPlaintext = null;
        try {
            StringEncryptor stringEncryptor =
                    new JasyptStringEncryptor(new BouncyCastleCryptoService(), syntheticStaticKey);
            String[] fields = assertCbcRecord(stringEncryptor.encrypt(plaintext));
            actualCiphertext = HexFormat.of().parseHex(fields[0]);
            actualIv = HexFormat.of().parseHex(fields[1]);
            assertEquals(16, actualIv.length);

            // 등록 IV가 아니라 실제 레코드의 IV로 독립 JCA 기대값을 계산한다.
            SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, keyAlgorithm);
            IvParameterSpec ivParameterSpec = new IvParameterSpec(actualIv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec);
            expectedCiphertext = cipher.doFinal(plaintextBytes);

            assertArrayEquals(expectedCiphertext, actualCiphertext);
            // 제품 암호문을 복사하지 않은 JCA 레코드를 새 reader로 읽어 연결 오류를 분리한다.
            StringEncryptor reader = new JasyptStringEncryptor(new BouncyCastleCryptoService(), syntheticStaticKey);
            String jcaRecord = HexFormat.of().formatHex(expectedCiphertext) + ":"
                    + HexFormat.of().formatHex(actualIv);
            assertEquals(plaintext, reader.decrypt(jcaRecord));

            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec);
            jcaPlaintext = cipher.doFinal(actualCiphertext);
            assertArrayEquals(plaintextBytes, jcaPlaintext);
        } finally {
            clear(plaintextBytes);
            clear(keyBytes);
            clear(actualIv);
            clear(expectedCiphertext);
            clear(actualCiphertext);
            clear(jcaPlaintext);
            syntheticStaticKey.clear();
        }
    }

    /** 출력 계약만 검사한다. 빈 필드를 보존해 누락 IV·추가 구분자를 숨기지 않으며 운영 파서 정책은 변경하지 않는다. */
    static String[] assertCbcRecord(String record) {
        assertNotNull(record);
        String[] fields = record.split(":", -1);
        assertEquals(2, fields.length);
        for (String field : fields) {
            assertNotNull(field);
            assertTrue(!field.isEmpty(), "CBC 레코드의 HEX 필드는 비어 있으면 안 된다.");
            assertEquals(0, field.length() % 2);
            assertTrue(field.matches("[0-9a-fA-F]+"), "CBC 레코드에는 HEX 문자만 허용한다.");
        }
        assertEquals(32, fields[1].length());
        return fields;
    }

    /** 호출자가 소유한 배열만 소거하며 String이나 제공자 내부 메모리의 완전 소거를 주장하지 않는다. */
    private static void clear(byte[] bytes) {
        if (bytes != null) {
            Arrays.fill(bytes, (byte) 0);
        }
    }

    /**
     * 외부 설정·비밀을 읽지 않는 테스트 전용 raw 32바이트 키와 16바이트 IV다.
     * 각 바이트는 인덱스 기반 합성 규칙으로 만들며 getter는 항상 사본을 반환한다.
     */
    static final class SyntheticStaticKey implements StaticKey {
        private final String algorithm;
        private final byte[] keyBytes = new byte[32];
        private final byte[] ivBytes = new byte[16];
        private final List<byte[]> issuedCopies = new ArrayList<>();

        SyntheticStaticKey(String algorithm) {
            this.algorithm = algorithm;
            for (int index = 0; index < keyBytes.length; index++) {
                keyBytes[index] = (byte) (index + 1);
            }
            for (int index = 0; index < ivBytes.length; index++) {
                ivBytes[index] = (byte) (0x60 + index);
            }
        }

        /** 어댑터가 정리해도 원본 합성 키가 훼손되지 않도록 사본을 제공한다. */
        @Override
        public byte[] getValue() {
            byte[] copy = keyBytes.clone();
            issuedCopies.add(copy);
            return copy;
        }

        /** 고정 CBC 검증에만 사용하는 합성 IV 사본을 제공한다. 운영 IV 공급 예제가 아니다. */
        @Override
        public byte[] getIValue() {
            byte[] copy = ivBytes.clone();
            issuedCopies.add(copy);
            return copy;
        }

        /** 테스트가 명시한 CBC 알고리즘을 반환하며 암묵적인 기본 알고리즘을 사용하지 않는다. */
        @Override
        public String getAlgo() {
            return algorithm;
        }

        /** 원본과 취득 사본을 모두 소거한다. 파라미터 생성 중 예외가 나도 테스트 소유 자료는 정리한다. */
        @Override
        public void clear() {
            JaspytLegacyCompatibilityTest.clear(keyBytes);
            JaspytLegacyCompatibilityTest.clear(ivBytes);
            for (byte[] copy : issuedCopies) {
                JaspytLegacyCompatibilityTest.clear(copy);
            }
            issuedCopies.clear();
        }
    }
}
