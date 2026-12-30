package com.nowone.cm.token.jwt.impl;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.JwkGenerator;
import com.nowone.cm.token.jwt.constant.JwtConst;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.NamedParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** RFC 9964 AKP 공개키와 RFC 9881 canonical SPKI를 JDK 공개 API만으로 상호 변환한다. */
public class MLDSAJwkGenerator implements JwkGenerator {
    // 접두부 전체에 OID, DER 길이, parameters 부재, BIT STRING unused bits=0이 포함된다.
    private static final List<ParameterSet> SETS = List.of(
            new ParameterSet("ML-DSA-44", 1312, "30820532300b06096086480165030403110382052100"),
            new ParameterSet("ML-DSA-65", 1952, "308207b2300b0609608648016503040312038207a100"),
            new ParameterSet("ML-DSA-87", 2592, "30820a32300b060960864801650304031303820a2100"));

    private record ParameterSet(String algorithm, int rawLength, String prefixHex) {
        private byte[] prefix() {
            return HexFormat.of().parseHex(prefixHex);
        }
    }

    /** 검증된 SPKI의 raw 공개 바이트만 출력하며 생략된 alg는 실제 OID의 세트명으로 정규화한다. */
    @Override
    public Map<String, String> toJwk(PublicKey publicKey, String kid, String use, String alg) {
        if (publicKey == null) {
            return null;
        }
        try {
            ParameterSet parameterSet = inspect(publicKey);
            if (alg != null && !parameterSet.algorithm().equals(alg)) {
                throw new IllegalArgumentException("ML-DSA alg does not match public key");
            }
            byte[] encoded = publicKey.getEncoded();
            // 가변적인 사용자 구현 키도 두 번째 조회 결과까지 검증한다.
            validateEncoding(encoded, parameterSet);
            byte[] raw = Arrays.copyOfRange(encoded, parameterSet.prefix().length, encoded.length);
            Map<String, String> result = new HashMap<>();
            result.put(JwtConst.JWK_KTY, "AKP");
            result.put(JwtConst.JWK_ALG, parameterSet.algorithm());
            result.put(JwtConst.JWK_PUB, Base64.getUrlEncoder().withoutPadding().encodeToString(raw));
            if (kid != null) {
                result.put(JwtConst.JWK_KID, kid);
            }
            if (use != null) {
                result.put(JwtConst.JWK_USE, use);
            }
            return result;
        } catch (CmException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new CmException(exception);
        }
    }

    /** 공개키 전용 AKP를 검증하고 canonical SPKI를 조립한 뒤 복원 결과도 대조한다. */
    @Override
    public PublicKey toPublicKey(Map<String, String> map) {
        try {
            Objects.requireNonNull(map, "AKP JWK required");
            if (!"AKP".equals(map.get(JwtConst.JWK_KTY)) || map.containsKey("priv")) {
                throw new IllegalArgumentException("Public AKP JWK required");
            }
            ParameterSet parameterSet = forAlgorithm(map.get(JwtConst.JWK_ALG));
            String value = map.get(JwtConst.JWK_PUB);
            if (value == null
                    || value.length() != (parameterSet.rawLength() * 8 + 5) / 6
                    || !value.matches("[A-Za-z0-9_-]+")) {
                throw new IllegalArgumentException("Unpadded ML-DSA raw public key required");
            }
            byte[] raw = Base64.getUrlDecoder().decode(value);
            if (raw.length != parameterSet.rawLength()
                    || !Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(raw)
                            .equals(value)) {
                throw new IllegalArgumentException("Canonical ML-DSA raw public key required");
            }
            byte[] prefix = parameterSet.prefix();
            byte[] encoded = Arrays.copyOf(prefix, prefix.length + raw.length);
            System.arraycopy(raw, 0, encoded, prefix.length, raw.length);
            PublicKey result =
                    KeyFactory.getInstance(parameterSet.algorithm()).generatePublic(new X509EncodedKeySpec(encoded));
            if (!parameterSet.equals(inspect(result)) || !Arrays.equals(encoded, result.getEncoded())) {
                throw new IllegalArgumentException("ML-DSA restored key mismatch");
            }
            return result;
        } catch (CmException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new CmException(exception);
        }
    }

    private static ParameterSet forAlgorithm(String algorithm) {
        return SETS.stream()
                .filter(candidate -> candidate.algorithm().equals(algorithm))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported ML-DSA algorithm"));
    }

    private static ParameterSet inspect(PublicKey publicKey) {
        String algorithm = publicKey.getAlgorithm();
        if (!"ML-DSA".equals(algorithm)
                && SETS.stream().noneMatch(set -> set.algorithm().equals(algorithm))) {
            throw new IllegalArgumentException("ML-DSA public key required");
        }
        if (!"X.509".equalsIgnoreCase(publicKey.getFormat())) {
            throw new IllegalArgumentException("X.509 ML-DSA public key required");
        }
        byte[] encoded = Objects.requireNonNull(publicKey.getEncoded(), "ML-DSA encoding required");
        ParameterSet parameterSet = SETS.stream()
                .filter(candidate -> matchesEncoding(encoded, candidate))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Canonical ML-DSA SPKI required"));
        if (!"ML-DSA".equals(algorithm) && !parameterSet.algorithm().equals(algorithm)) {
            throw new IllegalArgumentException("ML-DSA algorithm and OID mismatch");
        }
        AlgorithmParameterSpec params = publicKey.getParams();
        // BC 1.80은 params=null을 반환한다. SPKI로 세트가 확인됐으면 이 경우를 허용한다.
        if (params != null
                && (!(params instanceof NamedParameterSpec named)
                        || !parameterSet.algorithm().equals(named.getName()))) {
            throw new IllegalArgumentException("ML-DSA parameters and OID mismatch");
        }
        return parameterSet;
    }

    private static boolean matchesEncoding(byte[] encoded, ParameterSet parameterSet) {
        byte[] prefix = parameterSet.prefix();
        return encoded.length == prefix.length + parameterSet.rawLength()
                && Arrays.equals(encoded, 0, prefix.length, prefix, 0, prefix.length);
    }

    private static void validateEncoding(byte[] encoded, ParameterSet parameterSet) {
        if (encoded == null || !matchesEncoding(encoded, parameterSet)) {
            throw new IllegalArgumentException("Canonical ML-DSA SPKI required");
        }
    }
}
