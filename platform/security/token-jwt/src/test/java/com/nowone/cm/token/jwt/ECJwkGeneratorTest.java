package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.impl.ECJwkGenerator;
import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECFieldFp;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.EllipticCurve;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 개인키 없이 고정된 공개점과 JCA 도메인을 사용하여 좌표·도메인 검증을 독립적으로 확인한다. */
class ECJwkGeneratorTest {
    private final ECJwkGenerator ecJwkGenerator = new ECJwkGenerator();

    /** RFC 7518 Appendix C Alice의 공개 좌표만 복사한다. 제품 변환으로 기대값을 만들지 않는다. */
    @Test
    void matchesIndependentRfc7518PublicVector() throws Exception {
        Map<String, String> jwk = rfcPublicJwk();
        ECParameterSpec params = parameters("P-256");
        ECPoint expected = new ECPoint(
                new BigInteger(1, Base64.getUrlDecoder().decode(jwk.get("x"))),
                new BigInteger(1, Base64.getUrlDecoder().decode(jwk.get("y"))));
        ECPublicKey restored = (ECPublicKey) ecJwkGenerator.toPublicKey(jwk);
        assertEquals(expected, restored.getW());
        PublicKey independent = KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(expected, params));
        assertEquals(jwk, ecJwkGenerator.toJwk(independent, null, null, null));
    }

    /** 세 곡선의 표준 생성점을 사용하여 고정 폭, 전체 도메인 및 선택적 메타데이터를 확인한다. */
    @ParameterizedTest
    @ValueSource(strings = {"P-256", "P-384", "P-521"})
    void roundTripsAllCurvesWithoutInferringAlgorithm(String curve) throws Exception {
        ECParameterSpec params = parameters(curve);
        ECPublicKey key = publicKey(params.getGenerator(), params);
        Map<String, String> jwk = ecJwkGenerator.toJwk(key, "public", "enc", null);
        int width = width(curve);
        assertEquals(curve, jwk.get("crv"));
        assertEquals(width, Base64.getUrlDecoder().decode(jwk.get("x")).length);
        assertEquals(width, Base64.getUrlDecoder().decode(jwk.get("y")).length);
        assertFalse(jwk.containsKey("alg"));
        assertFalse(jwk.containsKey("d"));
        assertEquals("public", jwk.get("kid"));
        assertEquals("enc", jwk.get("use"));
        ECPublicKey restored = (ECPublicKey) ecJwkGenerator.toPublicKey(jwk);
        assertEquals(key.getW(), restored.getW());
        assertDomainEquals(params, restored.getParams());
        assertEquals(
                "caller-alg",
                ecJwkGenerator.toJwk(key, null, null, "caller-alg").get("alg"));
        jwk.clear();
        assertEquals("EC", ecJwkGenerator.toJwk(key, null, null, null).get("kty"));
    }

    /** 고정된 P-256 공개점(표준 생성점의 379배)의 x 선행 0 및 y 부호 바이트를 보존한다. */
    @Test
    void preservesLeadingZeroAndUnsignedCoordinates() throws Exception {
        BigInteger x = new BigInteger("005543894af3d00ed7d740abdbd75c96b06877b787db5f70eea78b90a8d7c00a", 16);
        BigInteger y = new BigInteger("bb4c85a3d8ea29efaafa24406912dd84d5b14dc32bf656ef6c6bd58a5d943f92", 16);
        ECPublicKey key = publicKey(new ECPoint(x, y), parameters("P-256"));
        Map<String, String> jwk = ecJwkGenerator.toJwk(key, null, null, null);
        byte[] encodedX = Base64.getUrlDecoder().decode(jwk.get("x"));
        byte[] encodedY = Base64.getUrlDecoder().decode(jwk.get("y"));
        assertEquals(32, encodedX.length);
        assertEquals(0, encodedX[0]);
        assertEquals(32, encodedY.length);
        assertEquals(0xbb, encodedY[0] & 0xff);
        assertEquals(key.getW(), ((ECPublicKey) ecJwkGenerator.toPublicKey(jwk)).getW());
    }

    /** 같은 비트 수라도 p/a/b/생성점/차수/cofactor 하나라도 다르면 허용 곡선이 아니다. */
    @ParameterizedTest
    @ValueSource(strings = {"p", "a", "b", "gx", "gy", "order", "cofactor"})
    void rejectsEveryAlteredDomainComponent(String component) throws Exception {
        ECParameterSpec expected = parameters("P-256");
        EllipticCurve curve = expected.getCurve();
        BigInteger p = ((ECFieldFp) curve.getField()).getP();
        EllipticCurve alteredCurve = new EllipticCurve(
                new ECFieldFp(component.equals("p") ? p.subtract(BigInteger.TWO) : p),
                component.equals("a") ? curve.getA().subtract(BigInteger.ONE) : curve.getA(),
                component.equals("b") ? curve.getB().subtract(BigInteger.ONE) : curve.getB());
        ECPoint generator = new ECPoint(
                component.equals("gx")
                        ? expected.getGenerator().getAffineX().add(BigInteger.ONE)
                        : expected.getGenerator().getAffineX(),
                component.equals("gy")
                        ? expected.getGenerator().getAffineY().add(BigInteger.ONE)
                        : expected.getGenerator().getAffineY());
        ECParameterSpec altered = new ECParameterSpec(
                alteredCurve,
                generator,
                component.equals("order") ? expected.getOrder().subtract(BigInteger.ONE) : expected.getOrder(),
                component.equals("cofactor") ? 2 : expected.getCofactor());
        assertRejectedKey(expected.getGenerator(), altered);
    }

    /** 무한원점·null·음수·p 이상·곡선 밖 점을 KeyFactory에 의존하지 않고 거부한다. */
    @Test
    void rejectsInvalidPublicPointsAndMissingParameters() throws Exception {
        ECParameterSpec params = parameters("P-256");
        BigInteger p = ((ECFieldFp) params.getCurve().getField()).getP();
        assertRejectedKey(null, params);
        assertRejectedKey(ECPoint.POINT_INFINITY, params);
        assertRejectedKey(new ECPoint(BigInteger.valueOf(-1), BigInteger.ONE), params);
        assertRejectedKey(new ECPoint(BigInteger.ONE, BigInteger.valueOf(-1)), params);
        assertRejectedKey(new ECPoint(p, BigInteger.ONE), params);
        assertRejectedKey(new ECPoint(BigInteger.ONE, p), params);
        assertRejectedKey(new ECPoint(BigInteger.ZERO, BigInteger.ZERO), params);
        assertRejectedKey(params.getGenerator(), null);
    }

    /** 누락·키 종류·곡선·개인키 필드·좌표 인코딩 오류는 원인 있는 공통 예외로 반환한다. */
    @Test
    void rejectsMalformedJwkFieldsAndPrivateFieldPresence() {
        assertFailure(null);
        for (String field : List.of("kty", "crv", "x", "y")) {
            Map<String, String> missing = new HashMap<>(rfcPublicJwk());
            missing.remove(field);
            assertFailure(missing);
            Map<String, String> empty = new HashMap<>(rfcPublicJwk());
            empty.put(field, "");
            assertFailure(empty);
        }
        for (String value : List.of("RSA", "ec")) {
            Map<String, String> wrong = new HashMap<>(rfcPublicJwk());
            wrong.put("kty", value);
            assertFailure(wrong);
        }
        Map<String, String> privateField = new HashMap<>(rfcPublicJwk());
        privateField.put("d", null);
        assertFailure(privateField);
        Map<String, String> unsupported = new HashMap<>(rfcPublicJwk());
        unsupported.put("crv", "secp256k1");
        assertFailure(unsupported);
        String x = rfcPublicJwk().get("x");
        for (String invalid : List.of(
                x + "=",
                x.substring(1),
                x + "A",
                "+" + x.substring(1),
                "/" + x.substring(1),
                " " + x.substring(1),
                x.substring(0, x.length() - 1) + "1")) {
            Map<String, String> wrong = new HashMap<>(rfcPublicJwk());
            for (String field : List.of("x", "y")) {
                wrong.put(field, invalid);
                assertFailure(wrong);
                wrong = new HashMap<>(rfcPublicJwk());
            }
        }
    }

    /** P-521 최상위 미사용 비트 및 정확한 p 경계, 곡선 밖 점을 JWK 입력에서도 거부한다. */
    @Test
    void rejectsP521HighBitsAndOutOfRangeOrOffCurveJwk() throws Exception {
        ECParameterSpec params = parameters("P-521");
        Map<String, String> jwk = ecJwkGenerator.toJwk(publicKey(params.getGenerator(), params), null, null, null);
        byte[] bytes = Base64.getUrlDecoder().decode(jwk.get("x"));
        bytes[0] = 2;
        jwk.put("x", Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        assertFailure(jwk);
        byte[] p = ((ECFieldFp) params.getCurve().getField()).getP().toByteArray();
        jwk.put("x", Base64.getUrlEncoder().withoutPadding().encodeToString(p));
        assertFailure(jwk);
        jwk.put("x", Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[66]));
        jwk.put("y", jwk.get("x"));
        assertFailure(jwk);
    }

    /** null 공개키는 null이고, 다른 키 종류와 제공자 예외는 원인을 보존한다. */
    @Test
    void handlesNullUnsupportedKeyAndPreservesCause() {
        assertNull(ecJwkGenerator.toJwk(null, null, null, null));
        assertNotNull(assertThrows(
                        CmException.class, () -> ecJwkGenerator.toJwk(mock(PublicKey.class), null, null, null))
                .getCause());
        ECPublicKey broken = mock(ECPublicKey.class);
        IllegalStateException cause = new IllegalStateException("provider failure");
        when(broken.getParams()).thenThrow(cause);
        assertSame(
                cause,
                assertThrows(CmException.class, () -> ecJwkGenerator.toJwk(broken, null, null, null))
                        .getCause());
        CmException existing = new CmException(cause);
        doThrow(existing).when(broken).getParams();
        assertSame(existing, assertThrows(CmException.class, () -> ecJwkGenerator.toJwk(broken, null, null, null)));
    }

    private void assertRejectedKey(ECPoint point, ECParameterSpec params) {
        ECPublicKey key = mock(ECPublicKey.class);
        when(key.getParams()).thenReturn(params);
        when(key.getW()).thenReturn(point);
        assertNotNull(assertThrows(CmException.class, () -> ecJwkGenerator.toJwk(key, null, null, null))
                .getCause());
    }

    private void assertFailure(Map<String, String> jwk) {
        assertNotNull(assertThrows(CmException.class, () -> ecJwkGenerator.toPublicKey(jwk))
                .getCause());
    }

    private static Map<String, String> rfcPublicJwk() {
        return Map.of(
                "kty",
                "EC",
                "crv",
                "P-256",
                "x",
                "gI0GAILBdu7T53akrFmMyGcsF3n5dO7MmwNBHKW5SV0",
                "y",
                "SLW_xSffzlPWrHEVI30DHM_4egVwt3NQqeUD7nMFpps");
    }

    private static ECParameterSpec parameters(String name) throws Exception {
        String javaName = switch (name) {
            case "P-256" -> "secp256r1";
            case "P-384" -> "secp384r1";
            case "P-521" -> "secp521r1";
            default -> throw new IllegalArgumentException(name);
        };
        AlgorithmParameters params = AlgorithmParameters.getInstance("EC");
        params.init(new ECGenParameterSpec(javaName));
        return params.getParameterSpec(ECParameterSpec.class);
    }

    private static int width(String name) {
        return switch (name) {
            case "P-256" -> 32;
            case "P-384" -> 48;
            case "P-521" -> 66;
            default -> throw new IllegalArgumentException(name);
        };
    }

    private static ECPublicKey publicKey(ECPoint point, ECParameterSpec params) throws Exception {
        return (ECPublicKey) KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(point, params));
    }

    private static void assertDomainEquals(ECParameterSpec expected, ECParameterSpec actual) {
        assertEquals(expected.getCurve().getField(), actual.getCurve().getField());
        assertEquals(expected.getCurve().getA(), actual.getCurve().getA());
        assertEquals(expected.getCurve().getB(), actual.getCurve().getB());
        assertEquals(expected.getGenerator(), actual.getGenerator());
        assertEquals(expected.getOrder(), actual.getOrder());
        assertEquals(expected.getCofactor(), actual.getCofactor());
    }
}
