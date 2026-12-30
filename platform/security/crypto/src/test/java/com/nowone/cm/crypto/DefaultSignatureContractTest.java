package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.constant.CryptoEnum.SignType;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class DefaultSignatureContractTest {

    private static final byte[] MESSAGE = "synthetic JDK signature contract".getBytes(StandardCharsets.UTF_8);
    private static KeyPair keyPair;

    @BeforeAll
    static void generateFixture() throws GeneralSecurityException {
        assertEquals(25, Runtime.version().feature(), "JDK 25 테스트 워커");
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        keyPair = keyPairGenerator.generateKeyPair();
    }

    /** 제품 매핑을 참조하지 않는 JCA 기준값으로 모든 지원 프로필의 양방향 호환성을 확인한다. */
    @ParameterizedTest
    @CsvSource({
        "RS256, SHA256withRSA, SHA-256, 0",
        "RS384, SHA384withRSA, SHA-384, 0",
        "RS512, SHA512withRSA, SHA-512, 0",
        "PS256, RSASSA-PSS, SHA-256, 32",
        "PS384, RSASSA-PSS, SHA-384, 48",
        "PS512, RSASSA-PSS, SHA-512, 64"
    })
    void verifiesInBothDirections(String type, String algorithm, String digest, int saltLength)
            throws GeneralSecurityException {
        ObservedService service = new ObservedService();
        PkiCryptoParam.Builder request = PkiCryptoParam.builder().algo(type).msgBytes(MESSAGE);

        // 독립 JCA 서명을 제품에서 검증한다. 초기화가 끝난 제품 객체에서 실제 제공자를 검사한다.
        Signature independentSigner = reference(algorithm, digest, saltLength);
        independentSigner.initSign(keyPair.getPrivate());
        assertEquals("SunRsaSign", independentSigner.getProvider().getName());
        independentSigner.update(MESSAGE);
        request.publicKey(keyPair.getPublic()).encMsgBytes(independentSigner.sign());
        assertTrue(service.verifySign(request.build()));
        assertProfile(service.signature, algorithm, digest, saltLength);
        request.msgBytes(new byte[] {1});
        assertFalse(service.verifySign(request.build()), "다른 메시지는 검증에 실패한다");

        // 제품 서명을 독립 JCA에서 검증한다. 무작위 PSS 서명 바이트끼리는 비교하지 않는다.
        request.msgBytes(MESSAGE).privateKey(keyPair.getPrivate());
        byte[] signed = service.sign(request.build()).getResult();
        assertProfile(service.signature, algorithm, digest, saltLength);
        Signature independentVerifier = reference(algorithm, digest, saltLength);
        independentVerifier.initVerify(keyPair.getPublic());
        assertEquals("SunRsaSign", independentVerifier.getProvider().getName());
        independentVerifier.update(MESSAGE);
        assertTrue(independentVerifier.verify(signed));
        System.out.printf(
                "JDK %s %s: %s%n",
                Runtime.version(), type, service.signature.getProvider().getName());
    }

    /** 미지원 타입은 키/메시지 해석이나 Signature 인스턴스 생성 전에 거부한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"HS256", "HS384", "HS512", "RS_SHA1", "", "unknown"})
    void rejectsUnsupportedTypesBeforeCrypto(String type) {
        ObservedService service = new ObservedService();
        PkiCryptoParam request = PkiCryptoParam.builder().algo(type).build();
        assertTrue(assertThrows(CmException.class, () -> service.sign(request))
                .getMessage()
                .contains("signature type"));
        assertTrue(assertThrows(CmException.class, () -> service.verifySign(request))
                .getMessage()
                .contains("signature type"));
        assertNull(service.signature);
    }

    private static Signature reference(String algorithm, String digest, int saltLength)
            throws GeneralSecurityException {
        Signature signature = Signature.getInstance(algorithm);
        if (saltLength != 0) {
            signature.setParameter(new PSSParameterSpec(digest, "MGF1", new MGF1ParameterSpec(digest), saltLength, 1));
        }
        return signature;
    }

    private static void assertProfile(Signature signature, String algorithm, String digest, int saltLength)
            throws GeneralSecurityException {
        assertEquals("SunRsaSign", signature.getProvider().getName());
        assertEquals(algorithm, signature.getAlgorithm());
        if (saltLength != 0) {
            PSSParameterSpec parameters = signature.getParameters().getParameterSpec(PSSParameterSpec.class);
            assertEquals(digest, parameters.getDigestAlgorithm());
            assertEquals("MGF1", parameters.getMGFAlgorithm());
            assertEquals(digest, ((MGF1ParameterSpec) parameters.getMGFParameters()).getDigestAlgorithm());
            assertEquals(saltLength, parameters.getSaltLength());
            assertEquals(1, parameters.getTrailerField());
        }
    }

    private static final class ObservedService extends DefaultCryptoService {
        private Signature signature;

        @Override
        protected Signature getSignature(SignType signType, String provider) {
            signature = super.getSignature(signType, provider);
            return signature;
        }
    }
}
