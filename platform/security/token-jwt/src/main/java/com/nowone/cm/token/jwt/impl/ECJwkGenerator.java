package com.nowone.cm.token.jwt.impl;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.JwkGenerator;
import com.nowone.cm.token.jwt.constant.JwtConst;
import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECFieldFp;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** RFC 7518의 세 소수체 곡선에 한정한 공개키 변환기. JCA 파라미터는 변환 시에만 읽는다. */
public class ECJwkGenerator implements JwkGenerator {
    private static final List<Curve> CURVES = List.of(
            new Curve("P-256", "secp256r1", 32),
            new Curve("P-384", "secp384r1", 48),
            new Curve("P-521", "secp521r1", 66));

    private record Curve(String joseName, String javaName, int width) {}

    /** 키의 전체 도메인과 공개점을 검증하고 좌표의 선행 0을 보존한다. alg는 추론하지 않는다. */
    @Override
    public Map<String, String> toJwk(PublicKey publicKey, String kid, String use, String alg) {
        if (publicKey == null) {
            return null;
        }
        try {
            if (!(publicKey instanceof ECPublicKey ecPublicKey)) {
                throw new IllegalArgumentException("EC public key required");
            }
            ECParameterSpec actual = ecPublicKey.getParams();
            Curve curve = identify(actual);
            ECPoint point = ecPublicKey.getW();
            validatePoint(point, actual);
            Map<String, String> result = new HashMap<>();
            result.put(JwtConst.JWK_KTY, "EC");
            result.put(JwtConst.JWK_CRV, curve.joseName());
            result.put(JwtConst.JWK_X, encodeCoordinate(point.getAffineX(), curve.width()));
            result.put(JwtConst.JWK_Y, encodeCoordinate(point.getAffineY(), curve.width()));
            if (kid != null) {
                result.put(JwtConst.JWK_KID, kid);
            }
            if (use != null) {
                result.put(JwtConst.JWK_USE, use);
            }
            if (alg != null) {
                result.put(JwtConst.JWK_ALG, alg);
            }
            return result;
        } catch (CmException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new CmException(exception);
        }
    }

    /** 고정 폭의 정규 Base64url과 유효한 공개점만 기본 EC KeyFactory에 전달한다. */
    @Override
    public PublicKey toPublicKey(Map<String, String> map) {
        try {
            Objects.requireNonNull(map, "EC JWK required");
            if (!"EC".equals(map.get(JwtConst.JWK_KTY)) || map.containsKey("d")) {
                throw new IllegalArgumentException("Public EC JWK required");
            }
            Curve curve = CURVES.stream()
                    .filter(candidate -> candidate.joseName().equals(map.get(JwtConst.JWK_CRV)))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unsupported EC curve"));
            ECParameterSpec params = parameters(curve);
            ECPoint point = new ECPoint(
                    decodeCoordinate(map.get(JwtConst.JWK_X), curve.width()),
                    decodeCoordinate(map.get(JwtConst.JWK_Y), curve.width()));
            validatePoint(point, params);
            return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(point, params));
        } catch (CmException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new CmException(exception);
        }
    }

    private static ECParameterSpec parameters(Curve curve) throws GeneralSecurityException {
        AlgorithmParameters algorithmParameters = AlgorithmParameters.getInstance("EC");
        algorithmParameters.init(new ECGenParameterSpec(curve.javaName()));
        return algorithmParameters.getParameterSpec(ECParameterSpec.class);
    }

    private static Curve identify(ECParameterSpec actual) throws GeneralSecurityException {
        Objects.requireNonNull(actual, "EC parameters required");
        for (Curve curve : CURVES) {
            ECParameterSpec expected = parameters(curve);
            // 비트 수나 이름 대신 p/a/b/G/n/h 전체를 비교한다. seed는 도메인 식별자가 아니다.
            if (actual.getCurve().getField() instanceof ECFieldFp actualField
                    && expected.getCurve().getField() instanceof ECFieldFp expectedField
                    && actualField.getP().equals(expectedField.getP())
                    && actual.getCurve().getA().equals(expected.getCurve().getA())
                    && actual.getCurve().getB().equals(expected.getCurve().getB())
                    && actual.getGenerator().equals(expected.getGenerator())
                    && actual.getOrder().equals(expected.getOrder())
                    && actual.getCofactor() == expected.getCofactor()) {
                return curve;
            }
        }
        throw new IllegalArgumentException("Unsupported EC domain parameters");
    }

    private static void validatePoint(ECPoint point, ECParameterSpec params) {
        Objects.requireNonNull(point, "EC point required");
        if (ECPoint.POINT_INFINITY.equals(point) || !(params.getCurve().getField() instanceof ECFieldFp field)) {
            throw new IllegalArgumentException("Finite prime-field EC point required");
        }
        BigInteger x = Objects.requireNonNull(point.getAffineX(), "EC x required");
        BigInteger y = Objects.requireNonNull(point.getAffineY(), "EC y required");
        BigInteger p = field.getP();
        if (x.signum() < 0 || y.signum() < 0 || x.compareTo(p) >= 0 || y.compareTo(p) >= 0) {
            throw new IllegalArgumentException("EC coordinate out of range");
        }
        BigInteger rhs = x.modPow(BigInteger.valueOf(3), p)
                .add(params.getCurve().getA().multiply(x))
                .add(params.getCurve().getB())
                .mod(p);
        if (!y.multiply(y).mod(p).equals(rhs)) {
            throw new IllegalArgumentException("EC point not on curve");
        }
    }

    private static String encodeCoordinate(BigInteger coordinate, int width) {
        byte[] signed = coordinate.toByteArray();
        int start = signed.length > 1 && signed[0] == 0 ? 1 : 0;
        int size = signed.length - start;
        if (size > width) {
            throw new IllegalArgumentException("EC coordinate too wide");
        }
        byte[] fixed = new byte[width];
        System.arraycopy(signed, start, fixed, width - size, size);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(fixed);
    }

    private static BigInteger decodeCoordinate(String value, int width) {
        if (value == null || value.length() != (width * 8 + 5) / 6 || !value.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Fixed-width unpadded EC coordinate required");
        }
        byte[] bytes = Base64.getUrlDecoder().decode(value);
        if (bytes.length != width
                || !Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(bytes)
                        .equals(value)) {
            throw new IllegalArgumentException("Canonical EC coordinate required");
        }
        return new BigInteger(1, bytes);
    }
}
