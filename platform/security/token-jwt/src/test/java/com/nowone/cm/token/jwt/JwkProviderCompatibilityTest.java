package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.token.jwt.dto.JwtKey;
import com.nowone.cm.token.jwt.impl.ECJwkGenerator;
import com.nowone.cm.token.jwt.impl.MLDSAJwkGenerator;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.Provider;
import java.security.PublicKey;
import java.security.Security;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECFieldFp;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.NamedParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * 기존 런타임 BC와 JDK 제공자의 공개 파라미터 상호운용을 검증한다.
 * 제공자는 명시적으로 전달하고 Security 전역 목록을 변경하지 않으며 개인키를 보관·출력하지 않는다.
 */
class JwkProviderCompatibilityTest {
    private static Provider[] originalProviders;
    private static Provider sunProvider;
    private static Provider sunEcProvider;
    private static Provider bouncyCastleProvider;

    /** BC는 테스트 부트스트랩에서만 반사 로딩한다. 부재는 예외로 실패하며 skip하지 않는다. */
    @BeforeAll
    static void loadExplicitProvidersWithoutRegistration() throws Exception {
        originalProviders = Security.getProviders();
        sunProvider = Security.getProvider("SUN");
        sunEcProvider = Security.getProvider("SunEC");
        assertNotNull(sunProvider);
        assertNotNull(sunEcProvider);
        bouncyCastleProvider = (Provider) Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider")
                .getConstructor()
                .newInstance();
        assertEquals("BC", bouncyCastleProvider.getName());
        assertProviderRegistryUnchanged();
    }

    /** 각 조합 종료 시 전역 제공자의 순서와 인스턴스가 모두 그대로인지 확인한다. */
    @AfterEach
    void keepsGlobalProviderRegistryUnchangedAfterEachCase() {
        assertProviderRegistryUnchanged();
    }

    /** 모든 조합 종료 후에도 제공자 등록이나 제거 부작용이 없어야 한다. */
    @AfterAll
    static void keepsGlobalProviderRegistryUnchangedAfterAllCases() {
        assertProviderRegistryUnchanged();
    }

    /**
     * ML-DSA 세 세트 × SUN/BC를 직접 생성기 및 JwtKey/JWKS 경로로 왕복한다.
     * 다른 제공자의 명시적 KeyFactory로도 복원하며 equals 대신 raw/SPKI 바이트를 비교한다.
     */
    @ParameterizedTest
    @CsvSource({
        "ML-DSA-44, SUN, 1312",
        "ML-DSA-65, SUN, 1952",
        "ML-DSA-87, SUN, 2592",
        "ML-DSA-44, BC, 1312",
        "ML-DSA-65, BC, 1952",
        "ML-DSA-87, BC, 2592"
    })
    void interoperatesMldsaAcrossExplicitProviders(String algorithm, String sourceName, int rawLength)
            throws Exception {
        Provider sourceProvider = sourceName.equals("SUN") ? sunProvider : bouncyCastleProvider;
        Provider otherProvider = sourceName.equals("SUN") ? bouncyCastleProvider : sunProvider;
        PublicKey source = KeyPairGenerator.getInstance(algorithm, sourceProvider)
                .generateKeyPair()
                .getPublic();
        if (sourceName.equals("SUN")) {
            assertEquals("ML-DSA", source.getAlgorithm());
            assertTrue(source.getParams() instanceof NamedParameterSpec);
            assertEquals(algorithm, ((NamedParameterSpec) source.getParams()).getName());
        } else {
            assertEquals(algorithm, source.getAlgorithm());
            assertNull(source.getParams());
        }
        byte[] expectedSpki = source.getEncoded();
        assertEquals(rawLength + 22, expectedSpki.length);
        byte[] expectedRaw = Arrays.copyOfRange(expectedSpki, 22, expectedSpki.length);
        MLDSAJwkGenerator mldsaJwkGenerator = new MLDSAJwkGenerator();
        Map<String, String> directJwk = mldsaJwkGenerator.toJwk(source, "public", "sig", null);
        assertEquals("AKP", directJwk.get("kty"));
        assertEquals(algorithm, directJwk.get("alg"));
        assertEquals("public", directJwk.get("kid"));
        assertEquals("sig", directJwk.get("use"));
        assertArrayEquals(expectedRaw, Base64.getUrlDecoder().decode(directJwk.get("pub")));
        PublicKey directRestored = mldsaJwkGenerator.toPublicKey(directJwk);
        assertArrayEquals(expectedSpki, directRestored.getEncoded());
        assertMldsaCrossDecoded(expectedSpki, directRestored, algorithm, otherProvider);

        JwtKey built = JwtKey.builder().addKey(source, "public", "sig", null).build();
        assertEquals(algorithm, built.getAlgo(source));
        assertEquals(directJwk, built.getJwkList().getFirst());
        JwtKey parsed = JwtKey.builder().token(built.getToken()).build();
        PublicKey parsedKey = parsed.getKeyList().getFirst();
        assertEquals(algorithm, parsed.getAlgo(parsedKey));
        assertEquals("public", parsed.getKid(parsedKey));
        assertEquals("sig", parsed.getUse(parsedKey));
        assertEquals(directJwk, parsed.getJwkList().getFirst());
        assertArrayEquals(expectedSpki, parsedKey.getEncoded());
        assertMldsaCrossDecoded(expectedSpki, parsedKey, algorithm, otherProvider);
        JwtKey parsedAgain = JwtKey.builder().token(parsed.getToken()).build();
        assertArrayEquals(expectedSpki, parsedAgain.getKeyList().getFirst().getEncoded());
    }

    /**
     * EC 세 곡선 × SunEC/BC에서 생성한 공개점을 왕복한다.
     * SPKI의 제공자별 표현이나 PublicKey.equals에 의존하지 않고 p/a/b/G/n/h와 x/y를 비교한다.
     */
    @ParameterizedTest
    @CsvSource({
        "secp256r1, P-256, SunEC",
        "secp384r1, P-384, SunEC",
        "secp521r1, P-521, SunEC",
        "secp256r1, P-256, BC",
        "secp384r1, P-384, BC",
        "secp521r1, P-521, BC"
    })
    void interoperatesEcAcrossExplicitProviders(String javaCurve, String joseCurve, String sourceName)
            throws Exception {
        Provider sourceProvider = sourceName.equals("SunEC") ? sunEcProvider : bouncyCastleProvider;
        Provider otherProvider = sourceName.equals("SunEC") ? bouncyCastleProvider : sunEcProvider;
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("EC", sourceProvider);
        keyPairGenerator.initialize(new ECGenParameterSpec(javaCurve));
        ECPublicKey source = (ECPublicKey) keyPairGenerator.generateKeyPair().getPublic();
        assertEquals("EC", source.getAlgorithm());
        ECJwkGenerator ecJwkGenerator = new ECJwkGenerator();
        Map<String, String> directJwk = ecJwkGenerator.toJwk(source, "public", "enc", null);
        assertEquals("EC", directJwk.get("kty"));
        assertEquals(joseCurve, directJwk.get("crv"));
        assertNull(directJwk.get("alg"));
        ECPublicKey directRestored = (ECPublicKey) ecJwkGenerator.toPublicKey(directJwk);
        assertEcValues(source, directRestored);
        ECPublicKey crossDecoded = (ECPublicKey) KeyFactory.getInstance("EC", otherProvider)
                .generatePublic(new X509EncodedKeySpec(directRestored.getEncoded()));
        assertEcValues(source, crossDecoded);
        ECPublicKey sourceCrossDecoded = (ECPublicKey)
                KeyFactory.getInstance("EC", otherProvider).generatePublic(new X509EncodedKeySpec(source.getEncoded()));
        assertEcValues(source, sourceCrossDecoded);

        JwtKey built = JwtKey.builder().addKey(source, "public", "enc", null).build();
        assertNull(built.getAlgo(source));
        assertEquals(directJwk, built.getJwkList().getFirst());
        JwtKey parsed = JwtKey.builder().token(built.getToken()).build();
        ECPublicKey parsedKey = (ECPublicKey) parsed.getKeyList().getFirst();
        assertEcValues(source, parsedKey);
        assertEquals("public", parsed.getKid(parsedKey));
        assertEquals("enc", parsed.getUse(parsedKey));
        assertNull(parsed.getAlgo(parsedKey));
        assertEquals(directJwk, parsed.getJwkList().getFirst());
        ECPublicKey parsedCrossDecoded = (ECPublicKey) KeyFactory.getInstance("EC", otherProvider)
                .generatePublic(new X509EncodedKeySpec(parsedKey.getEncoded()));
        assertEcValues(source, parsedCrossDecoded);
        JwtKey parsedAgain = JwtKey.builder().token(parsed.getToken()).build();
        assertEcValues(source, (ECPublicKey) parsedAgain.getKeyList().getFirst());
    }

    /** 결과뿐 아니라 원본 SPKI도 상대 제공자가 해석할 수 있어야 한다. */
    private static void assertMldsaCrossDecoded(
            byte[] expectedSpki, PublicKey actual, String algorithm, Provider otherProvider) throws Exception {
        KeyFactory keyFactory = KeyFactory.getInstance(algorithm, otherProvider);
        PublicKey crossDecoded = keyFactory.generatePublic(new X509EncodedKeySpec(actual.getEncoded()));
        assertArrayEquals(expectedSpki, crossDecoded.getEncoded());
        PublicKey sourceCrossDecoded = keyFactory.generatePublic(new X509EncodedKeySpec(expectedSpki));
        assertArrayEquals(expectedSpki, sourceCrossDecoded.getEncoded());
        assertArrayEquals(
                Arrays.copyOfRange(expectedSpki, 22, expectedSpki.length),
                Arrays.copyOfRange(crossDecoded.getEncoded(), 22, crossDecoded.getEncoded().length));
    }

    /** 곡선 비트 수만 비교하지 않고 전체 도메인 및 공개점 좌표를 각각 대조한다. */
    private static void assertEcValues(ECPublicKey expected, ECPublicKey actual) {
        assertEquals(expected.getW().getAffineX(), actual.getW().getAffineX());
        assertEquals(expected.getW().getAffineY(), actual.getW().getAffineY());
        ECParameterSpec expectedParams = expected.getParams();
        ECParameterSpec actualParams = actual.getParams();
        assertTrue(expectedParams.getCurve().getField() instanceof ECFieldFp);
        assertTrue(actualParams.getCurve().getField() instanceof ECFieldFp);
        assertEquals(
                ((ECFieldFp) expectedParams.getCurve().getField()).getP(),
                ((ECFieldFp) actualParams.getCurve().getField()).getP());
        assertEquals(expectedParams.getCurve().getA(), actualParams.getCurve().getA());
        assertEquals(expectedParams.getCurve().getB(), actualParams.getCurve().getB());
        assertEquals(
                expectedParams.getGenerator().getAffineX(),
                actualParams.getGenerator().getAffineX());
        assertEquals(
                expectedParams.getGenerator().getAffineY(),
                actualParams.getGenerator().getAffineY());
        assertEquals(expectedParams.getOrder(), actualParams.getOrder());
        assertEquals(expectedParams.getCofactor(), actualParams.getCofactor());
    }

    private static void assertProviderRegistryUnchanged() {
        Provider[] current = Security.getProviders();
        assertEquals(originalProviders.length, current.length);
        for (int index = 0; index < originalProviders.length; index++) {
            assertSame(originalProviders[index], current[index]);
        }
    }
}
