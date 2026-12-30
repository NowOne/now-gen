package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PwHashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.util.ClrUtil;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.junit.jupiter.api.Test;

public class PasswordHashTest {

    private static final String PBKDF2_SHA256 = "PBKDF2WithHmacSHA256";
    private static final int DEFAULT_LENGTH_BITS = 256;
    private static final int DEFAULT_ITERATIONS = 600_000;

    // RFC 7914 §11의 첫 PBKDF2-HMAC-SHA256 벡터: https://www.rfc-editor.org/rfc/rfc7914#section-11
    private static final int VECTOR_LENGTH_BITS = 512;
    private static final int VECTOR_ITERATIONS = 1;
    private static final String VECTOR_OUTPUT_HEX = "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc"
            + "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783";

    @Test
    public void matchesPublicVectorOnRepeatedDerivations() {
        // 동일 입력을 별도로 두 번 파생해 매번 RFC의 고정 결과에 일치하는지 검증한다.
        assertThat(matchesPublicVector("passwd")).as("첫 파생 결과가 공개 벡터와 일치").isTrue();
        assertThat(matchesPublicVector("passwd")).as("반복 파생 결과가 공개 벡터와 일치").isTrue();
    }

    @Test
    public void doesNotMatchPublicVectorForDifferentPassword() {
        // 솔트, 길이 및 반복 횟수는 고정하고 비밀번호 한 글자만 바꾼다.
        assertThat(matchesPublicVector("passwD")).as("다른 비밀번호의 결과가 공개 벡터와 불일치").isFalse();
    }

    @Test
    public void hashPasswordUsesDefaultAlgorithmLengthAndIterations() throws GeneralSecurityException {
        CryptoService cryptoService = new DefaultCryptoService();
        char[] password = "default-mapping-fixture".toCharArray();
        byte[] salt = "default-mapping-salt".getBytes(StandardCharsets.US_ASCII);
        // 빌더 옵션은 지정하지 않고, 비교 기준은 서비스의 설정을 읽지 않는 별도 JCA 호출로 계산한다.
        PwHashCryptoParam param =
                PwHashCryptoParam.builder().msgChars(password).saltBytes(salt).build();
        PBEKeySpec referenceSpec = new PBEKeySpec(password, salt, DEFAULT_ITERATIONS, DEFAULT_LENGTH_BITS);
        byte[] expected = null;
        CryptoResult actual = null;
        try {
            expected = SecretKeyFactory.getInstance(PBKDF2_SHA256)
                    .generateSecret(referenceSpec)
                    .getEncoded();
            actual = cryptoService.hashPassword(param);
            byte[] actualBytes = actual.getResult(false);
            assertThat(actualBytes.length * Byte.SIZE).as("기본 파생 길이(비트)").isEqualTo(DEFAULT_LENGTH_BITS);
            // 실패 메시지에 배열을 노출하지 않도록 비교 결과만 단언한다.
            assertThat(MessageDigest.isEqual(expected, actualBytes))
                    .as("기본 해시가 지정된 SHA-256, 길이 및 반복 횟수로 파생됨")
                    .isTrue();
        } finally {
            if (actual != null) {
                actual.destroy();
            }
            ClrUtil.clear(expected);
            referenceSpec.clearPassword();
            param.destroy();
        }
    }

    private boolean matchesPublicVector(String passwordText) {
        CryptoService cryptoService = new DefaultCryptoService();
        char[] password = passwordText.toCharArray();
        byte[] salt = "salt".getBytes(StandardCharsets.US_ASCII);
        byte[] expected = HexFormat.of().parseHex(VECTOR_OUTPUT_HEX);
        CryptoResult actual = null;
        try {
            // 낮은 반복 횟수와 512비트 출력은 공개 벡터에만 적용한다.
            actual = cryptoService.hashPBKDF2(PBKDF2_SHA256, password, salt, VECTOR_LENGTH_BITS, VECTOR_ITERATIONS);
            return MessageDigest.isEqual(expected, actual.getResult(false));
        } finally {
            if (actual != null) {
                actual.destroy();
            }
            ClrUtil.clear(expected);
            ClrUtil.clear(salt);
            ClrUtil.clear(password);
        }
    }
}
