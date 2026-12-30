package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.constant.CryptoEnum.SignType;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Provider;
import java.security.Security;
import java.security.Signature;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BouncyCastleSignatureContractTest {

    private static final byte[] MESSAGE = "synthetic BC signature contract".getBytes(StandardCharsets.UTF_8);
    private static final Provider REFERENCE_PROVIDER = new BouncyCastleProvider();
    private static KeyPair keyPair;

    @BeforeAll
    static void generateFixture() throws GeneralSecurityException {
        assertEquals(25, Runtime.version().feature(), "JDK 25 테스트 워커");
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        keyPair = keyPairGenerator.generateKeyPair();
    }

    /** 명시적 BC 인스턴스의 독립 JCA 서명과 검증으로 6개 프로필을 확인한다. */
    @ParameterizedTest
    @CsvSource({
        "RS256, SHA256withRSA, SHA-256, 0",
        "RS384, SHA384withRSA, SHA-384, 0",
        "RS512, SHA512withRSA, SHA-512, 0",
        "PS256, RSASSA-PSS, SHA-256, 32",
        "PS384, RSASSA-PSS, SHA-384, 48",
        "PS512, RSASSA-PSS, SHA-512, 64"
    })
    void verifiesInBothDirectionsWithoutGlobalRegistration(String type, String algorithm, String digest, int saltLength)
            throws GeneralSecurityException {
        Provider registeredProvider = Security.getProvider("BC");
        ObservedService service = new ObservedService();
        PkiCryptoParam.Builder request = PkiCryptoParam.builder().algo(type).msgBytes(MESSAGE);

        // 독립 BC JCA로 생성한 서명을 제품으로 검증한다.
        Signature independentSigner = reference(algorithm, digest, saltLength);
        independentSigner.initSign(keyPair.getPrivate());
        assertSame(REFERENCE_PROVIDER, independentSigner.getProvider());
        independentSigner.update(MESSAGE);
        request.publicKey(keyPair.getPublic()).encMsgBytes(independentSigner.sign());
        assertTrue(service.verifySign(request.build()));
        assertProfile(service.signature, algorithm, digest, saltLength);
        request.msgBytes(new byte[] {1});
        assertFalse(service.verifySign(request.build()), "다른 메시지는 검증에 실패한다");

        // 제품 서명을 독립 BC JCA로 검증하고, 전역 제공자 등록 상태가 그대로인지 확인한다.
        request.msgBytes(MESSAGE).privateKey(keyPair.getPrivate());
        byte[] signed = service.sign(request.build()).getResult();
        assertProfile(service.signature, algorithm, digest, saltLength);
        Signature independentVerifier = reference(algorithm, digest, saltLength);
        independentVerifier.initVerify(keyPair.getPublic());
        assertSame(REFERENCE_PROVIDER, independentVerifier.getProvider());
        independentVerifier.update(MESSAGE);
        assertTrue(independentVerifier.verify(signed));
        assertSame(registeredProvider, Security.getProvider("BC"));
        System.out.printf(
                "JDK %s %s: %s%n",
                Runtime.version(), type, service.signature.getProvider().getInfo());
    }

    private static Signature reference(String algorithm, String digest, int saltLength)
            throws GeneralSecurityException {
        Signature signature = Signature.getInstance(algorithm, REFERENCE_PROVIDER);
        if (saltLength != 0) {
            signature.setParameter(new PSSParameterSpec(digest, "MGF1", new MGF1ParameterSpec(digest), saltLength, 1));
        }
        return signature;
    }

    private static void assertProfile(Signature signature, String algorithm, String digest, int saltLength)
            throws GeneralSecurityException {
        Provider provider = signature.getProvider();
        assertEquals("BC", provider.getName());
        assertTrue(provider.getInfo().contains("v1.80"), "실제 BC 1.80 제공자");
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

    private static final class ObservedService extends BouncyCastleCryptoService {
        private Signature signature;

        @Override
        protected Signature getSignature(SignType signType, String provider) {
            signature = super.getSignature(signType, provider);
            return signature;
        }
    }
}
