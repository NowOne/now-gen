package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.constant.CryptoEnum.SignType;
import com.nowone.cm.crypto.license.LicenseSign;
import com.nowone.cm.crypto.license.impl.DefaultLicenseSign;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LicenseSignatureCompatibilityTest {

    private static final String SOURCE = "synthetic license compatibility";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static KeyPair signingKey;
    private static KeyPair otherKey;

    @BeforeAll
    static void generateFixtures() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        signingKey = keyPairGenerator.generateKeyPair();
        otherKey = keyPairGenerator.generateKeyPair();
    }

    /** 기본 발급이 PS256이며, 메시지·서명·공개키 순서의 3분할 형식을 유지하는지 확인한다. */
    @Test
    void issuesExactPs256InExistingFormat() throws GeneralSecurityException {
        LicenseSign issuer = new DefaultLicenseSign(new DefaultCryptoService(), signingKey);
        String license = issuer.sign(SOURCE);
        String[] parts = license.split("\\.", -1);
        assertEquals(3, parts.length);
        assertArrayEquals(SOURCE.getBytes(StandardCharsets.UTF_8), DECODER.decode(parts[0]));
        assertTrue(
                MessageDigest.isEqual(signingKey.getPublic().getEncoded(), DECODER.decode(parts[2])),
                "세 번째 부분은 발급 공개키다");

        Signature independentVerifier = ps256();
        independentVerifier.initVerify(signingKey.getPublic());
        assertEquals("SunRsaSign", independentVerifier.getProvider().getName());
        independentVerifier.update(DECODER.decode(parts[0]));
        assertTrue(independentVerifier.verify(DECODER.decode(parts[1])));
    }

    /** 독립 JCA로 발급한 합성 PS256만 사용해 기존 형식과 신뢰된 외부 키 조건을 확인한다. */
    @Test
    void acceptsExactSupportedProfileWithTrustedExternalKey() throws GeneralSecurityException {
        byte[] content = SOURCE.getBytes(StandardCharsets.UTF_8);
        Signature independentSigner = ps256();
        independentSigner.initSign(signingKey.getPrivate());
        independentSigner.update(content);
        String trustedKey = ENCODER.encodeToString(signingKey.getPublic().getEncoded());
        String wrongKey = ENCODER.encodeToString(otherKey.getPublic().getEncoded());
        String license = ENCODER.encodeToString(content) + "." + ENCODER.encodeToString(independentSigner.sign()) + "."
                + trustedKey;

        LicenseSign defaultVerifier = new DefaultLicenseSign(new BouncyCastleCryptoService(), otherKey);
        assertTrue(defaultVerifier.verify(license, trustedKey));
        assertFalse(defaultVerifier.verify(license, wrongKey));

        LicenseSign wrongProfile = new DefaultLicenseSign(new BouncyCastleCryptoService(), otherKey, SignType.PS384);
        assertFalse(wrongProfile.verify(license, trustedKey));
        assertFalse(defaultVerifier.verify(license.substring(0, license.lastIndexOf('.')), trustedKey));
    }

    private static Signature ps256() throws GeneralSecurityException {
        Signature signature = Signature.getInstance("RSASSA-PSS");
        signature.setParameter(new PSSParameterSpec("SHA-256", "MGF1", new MGF1ParameterSpec("SHA-256"), 32, 1));
        return signature;
    }
}
