package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
import com.nowone.cm.token.jwt.impl.MLDSAJwkGenerator;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 운영 키·개인값·리소스 파일 없이 raw/SPKI와 세트 식별의 엄격한 공개키 계약을 검증한다. */
class MLDSAJwkGeneratorTest {
    private final MLDSAJwkGenerator mldsaJwkGenerator = new MLDSAJwkGenerator();

    /**
     * RFC 9964 Appendix A.1 Figure 3의 공개 pub만 저장한다.
     * RFC 원문의 줄바꿈을 제거했으며 개인 seed/priv/JWS는 복사하지 않았다.
     */
    private static final String RFC_9964_PUBLIC_44 = """
            unH59k4RuutY-pxvu24U5h8YZD2rSVtHU5qRZsoBmBMcRPgmu9VuNOVdteXi1zNIXjnqJg_GAAxepLqA00Vc3lO0bzRIKu39VFD8
            Lhuk8l0V-cFEJC-zm7UihxiQMMUEmOFxe3x1ixkKZ0jqmqP3rKryx8tSbtcXyfea64QhT6XNje2SoMP6FViBDxLHBQo2dwjRls0k
            5a-XSQSu2OTOiHLoaWsLe8pQ5FLNfTDqmkrawDEdZyxr3oSWJAsHQxRjcIiVzZuvwxYy1zl2STiP2vy_fTBaPemkleynQzqPg7oP
            CyXEE8bjnJbrfWkbNNN8438e6tHPIX4l7zTuzz98YPhLjt_d6EBdT4MldsYe-Y4KLyjaGHcAlTkk9oa5RhRwW89T0z_t1DSO3dvf
            KLUGXh8gd1BD6Fz5MfgpF5NjoafnQEqDjsAAhrCXY4b-Y3yYJEdX4_dp3dRGdHG_rWcPmgX4JG7lCnser4f8QGnDriqiAzJYEXeS
            8LzUngg_0bx0lqv_KcyU5IaLISFO0xZSU5mmEPvdSoDnyAcV8pV44qhLtAvd29n0ehG259oRihtljTWeiu9V60a1N2tbZVl5mEqS
            K-6_xZvNYA1TCdzNctvweH24unV7U3wer9XA9Q6kvJWDVJ4oKaQsKMrCSMlteBJMRxWbGK7ddUq6F7GdQw-3j2M-qdJvVKm9UPjY
            9rc1lPgol25-oJxTu7nxGlbJUH-4m5pevAN6NyZ6lfhbjWTKlxkrEKZvQXs_Yf6cpXEwpI_ZJeriq1UC1XHIpRkDwdOY9MH3an4R
            dDl2r9vGl_IwlKPNdh_5aF3jLgn7PCit1FNJAwC8fIncAXgAlgcXIpRXdfJk4bBiO89GGccSyDh2EgXYdpG3XvNgGWy7npuSoNTE
            7WIyblAk13UQuO4sdCbMIuriCdyfE73mvwj15xgb07RZRQtFGlFTmnFcIdZ90zDrWXDbANntv7KCKwNvoTuv64bY3HiGbj-NQ-U9
            eMylWVpvr4hrXcES8c9K3PqHWADZC0iIOvlzFv4VBoc_wVflcOrL_SIoaNFCNBAZZq-2v5lAgpJTqVOtqJ_HVraoSfcKy5g45p-q
            ULunXj6Jwq21fobQiKubBKKOZwcJFyJD7F4ACKXOrz-HIvSHMCWW_9dVrRuCpJw0s0aVFbRqopDNhu446nqb4_EDYQM1tTHMozPd
            _jKxRRD0sH75X8ZoToxFSpLBDbtdWcenxj-zBf6IGWfZnmaetjKEBYJWC7QDQx1A91pJVJCEgieCkoIfTqkeQuePpIyu48g2FG3P
            1zjRF-kumhUTfSjo5qS0YiZQy0E1BMs6M11EvuxXRsHClLHoy5nLYI2Sj4zjVjYyxSHyPRPGGo9hwB34yWxzYNtPPGiqXS_dNCpi
            _zRZwRY4lCGrQ-hYTEWIK1Dm5OlttvC4_eiQ1dv63NiGkLRJ5kJA3bICN0fzCDY-MBqnd1cWn8YVBijVkgtaoascjL9EywDgJdeH
            nXK0eeOvUxHHhXJVkNqcibn8O4RQdpVU60TSA-uiu675ytIjcBHC6kTv8A8pmkj_4oypPd-F92YIJC741swkYQoeIHj8rE-ThcMU
            kF7KqC5VORbZTRp8HsZSqgiJcIPaouuxd1-8Rxrid3fXkE6p8bkrysPYoxWEJgh7ZFsRCPDWX-yTeJwFN0PKFP1j0F6YtlLfK5wv
            -c4F8ZQHA_-yc_gODicy7KmWDZgbTP07e7gEWzw4MFRrndjbDQ
            """.replaceAll("\\s", "");

    /** 공식 pub를 독립 SPKI로 읽은 키의 출력과 비교하고 공식 raw의 SHA-256도 대조한다. */
    @Test
    void matchesIndependentRfc9964PublicVector() throws Exception {
        byte[] raw = Base64.getUrlDecoder().decode(RFC_9964_PUBLIC_44);
        assertEquals(1312, raw.length);
        // 이 기대값은 RFC의 raw_public_key 공개 hex에 대해 독립적으로 계산했다.
        assertEquals(
                "eb4e7302842153b0fa19e8620739ad258af4929c26dd89079a7ec7d4282208e1",
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw)));
        byte[] spki = spki("ML-DSA-44", raw);
        PublicKey independent = KeyFactory.getInstance("ML-DSA-44").generatePublic(new X509EncodedKeySpec(spki));
        Map<String, String> expected = Map.of("kty", "AKP", "alg", "ML-DSA-44", "pub", RFC_9964_PUBLIC_44);
        assertEquals(expected, mldsaJwkGenerator.toJwk(independent, null, null, null));
        assertArrayEquals(spki, mldsaJwkGenerator.toPublicKey(expected).getEncoded());
    }

    /** 세 세트의 실제 SUN 키를 사용하며 기대 raw는 JCA SPKI에서 독립적으로 얻는다. */
    @ParameterizedTest
    @ValueSource(strings = {"ML-DSA-44", "ML-DSA-65", "ML-DSA-87"})
    void roundTripsAllParameterSetsAndMetadata(String algorithm) throws Exception {
        PublicKey key =
                KeyPairGenerator.getInstance(algorithm).generateKeyPair().getPublic();
        byte[] expectedRaw = Arrays.copyOfRange(key.getEncoded(), 22, key.getEncoded().length);
        assertEquals(rawLength(algorithm), expectedRaw.length);
        Map<String, String> jwk = mldsaJwkGenerator.toJwk(key, "public", "sig", null);
        assertEquals("AKP", jwk.get("kty"));
        assertEquals(algorithm, jwk.get("alg"));
        assertEquals("public", jwk.get("kid"));
        assertEquals("sig", jwk.get("use"));
        assertFalse(jwk.containsKey("priv"));
        assertArrayEquals(expectedRaw, Base64.getUrlDecoder().decode(jwk.get("pub")));
        assertArrayEquals(key.getEncoded(), mldsaJwkGenerator.toPublicKey(jwk).getEncoded());
        assertEquals(jwk, mldsaJwkGenerator.toJwk(key, "public", "sig", algorithm));
        jwk.clear();
        assertEquals(algorithm, mldsaJwkGenerator.toJwk(key, null, null, null).get("alg"));
    }

    /** family명·세트명·NamedParameterSpec을 교차검증하고 BC 형태의 null params도 허용한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ML-DSA-44", "ML-DSA-65", "ML-DSA-87"})
    void crossChecksAlgorithmAndParametersButAllowsNullParams(String algorithm) {
        byte[] encoded = spki(algorithm, new byte[rawLength(algorithm)]);
        for (String javaName : List.of("ML-DSA", algorithm)) {
            PublicKey key = key(javaName, "X.509", encoded, null);
            assertEquals(
                    algorithm, mldsaJwkGenerator.toJwk(key, null, null, null).get("alg"));
            assertEquals(
                    algorithm,
                    mldsaJwkGenerator
                            .toJwk(key(javaName, "X.509", encoded, new NamedParameterSpec(algorithm)), null, null, null)
                            .get("alg"));
        }
        String other = algorithm.equals("ML-DSA-44") ? "ML-DSA-65" : "ML-DSA-44";
        assertRejectedKey(key(other, "X.509", encoded, null));
        assertRejectedKey(key("ML-DSA", "X.509", encoded, new NamedParameterSpec(other)));
        assertRejectedKey(key("ML-DSA", "X.509", encoded, mock(AlgorithmParameterSpec.class)));
        assertNotNull(assertThrows(
                        CmException.class,
                        () -> mldsaJwkGenerator.toJwk(key("ML-DSA", "X.509", encoded, null), null, null, other))
                .getCause());
    }

    /** 22바이트 접두부 모든 바이트를 각각 변조하여 OID뿐 아니라 모든 DER 구조를 검증한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ML-DSA-44", "ML-DSA-65", "ML-DSA-87"})
    void rejectsEveryPrefixMutationAndWrongSpkiLength(String algorithm) {
        byte[] encoded = spki(algorithm, new byte[rawLength(algorithm)]);
        for (int index = 0; index < 22; index++) {
            byte[] mutated = encoded.clone();
            mutated[index] ^= 1;
            assertRejectedKey(key("ML-DSA", "X.509", mutated, null));
        }
        assertRejectedKey(key("ML-DSA", "X.509", Arrays.copyOf(encoded, encoded.length - 1), null));
        assertRejectedKey(key("ML-DSA", "X.509", Arrays.copyOf(encoded, encoded.length + 1), null));
        assertRejectedKey(key("ML-DSA", "X.509", Arrays.copyOf(encoded, 21), null));
        assertRejectedKey(key("ML-DSA", "X.509", new byte[0], null));
        // 명시적인 NULL parameters를 삽입한 비정규 SPKI도 공개키로 수용하지 않는다.
        byte[] nullParameters = new byte[encoded.length + 2];
        System.arraycopy(encoded, 0, nullParameters, 0, 17);
        nullParameters[17] = 5;
        nullParameters[18] = 0;
        System.arraycopy(encoded, 17, nullParameters, 19, encoded.length - 17);
        assertRejectedKey(key("ML-DSA", "X.509", nullParameters, null));
    }

    /** raw 대신 SPKI를 pub에 넣은 오류 및 각종 비정규 Base64url을 모든 세트에서 거부한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ML-DSA-44", "ML-DSA-65", "ML-DSA-87"})
    void rejectsMalformedRawAndNonCanonicalEncoding(String algorithm) {
        String valid = Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[rawLength(algorithm)]);
        for (String invalid : List.of(
                "",
                valid + "=",
                valid.substring(1),
                valid + "A",
                "+" + valid.substring(1),
                "/" + valid.substring(1),
                "\n" + valid.substring(1),
                Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(spki(algorithm, new byte[rawLength(algorithm)])))) {
            assertFailure(Map.of("kty", "AKP", "alg", algorithm, "pub", invalid));
        }
        // 44/65는 남는 비트가 있으므로 마지막 문자의 미사용 비트만 바꾼 입력도 거부한다.
        if (!algorithm.equals("ML-DSA-87")) {
            assertFailure(Map.of("kty", "AKP", "alg", algorithm, "pub", valid.substring(0, valid.length() - 1) + "B"));
        }
    }

    /** 필수 필드 누락·다른 key type·미지원 세트·null priv 존재를 모두 명시적으로 거부한다. */
    @Test
    void rejectsMissingFieldsWrongTypeAndPrivateFieldPresence() {
        Map<String, String> valid = Map.of("kty", "AKP", "alg", "ML-DSA-44", "pub", RFC_9964_PUBLIC_44);
        assertFailure(null);
        for (String field : List.of("kty", "alg", "pub")) {
            Map<String, String> missing = new HashMap<>(valid);
            missing.remove(field);
            assertFailure(missing);
            missing.put(field, null);
            assertFailure(missing);
        }
        Map<String, String> privateField = new HashMap<>(valid);
        privateField.put("priv", null);
        assertFailure(privateField);
        for (String algorithm : List.of("ML-DSA", "Dilithium2", "HashML-DSA-44", "ML-KEM-512", "")) {
            Map<String, String> wrong = new HashMap<>(valid);
            wrong.put("alg", algorithm);
            assertFailure(wrong);
        }
        Map<String, String> wrongType = new HashMap<>(valid);
        wrongType.put("kty", "ML-DSA");
        assertFailure(wrongType);
    }

    /** 키 종류·format·encoded 누락을 거부하고 null 공개키 계약 및 예외 원인을 보존한다. */
    @Test
    void handlesNullAndRejectsUnsupportedKeysWhilePreservingCause() {
        assertNull(mldsaJwkGenerator.toJwk(null, null, null, null));
        byte[] encoded = spki("ML-DSA-44", new byte[1312]);
        for (String algorithm : List.of("RSA", "EC", "Dilithium2", "HashML-DSA-44", "ML-KEM")) {
            assertRejectedKey(key(algorithm, "X.509", encoded, null));
        }
        assertRejectedKey(key(null, "X.509", encoded, null));
        assertRejectedKey(key("ML-DSA", null, encoded, null));
        assertRejectedKey(key("ML-DSA", "RAW", encoded, null));
        assertRejectedKey(key("ML-DSA", "X.509", null, null));
        PublicKey broken = mock(PublicKey.class);
        IllegalStateException cause = new IllegalStateException("provider failure");
        when(broken.getAlgorithm()).thenThrow(cause);
        assertSame(
                cause,
                assertThrows(CmException.class, () -> mldsaJwkGenerator.toJwk(broken, null, null, null))
                        .getCause());
        CmException existing = new CmException(cause);
        doThrow(existing).when(broken).getAlgorithm();
        assertSame(existing, assertThrows(CmException.class, () -> mldsaJwkGenerator.toJwk(broken, null, null, null)));
    }

    private void assertRejectedKey(PublicKey key) {
        assertNotNull(assertThrows(CmException.class, () -> mldsaJwkGenerator.toJwk(key, null, null, null))
                .getCause());
    }

    private void assertFailure(Map<String, String> jwk) {
        assertNotNull(assertThrows(CmException.class, () -> mldsaJwkGenerator.toPublicKey(jwk))
                .getCause());
    }

    private static PublicKey key(String algorithm, String format, byte[] encoded, AlgorithmParameterSpec params) {
        PublicKey key = mock(PublicKey.class);
        when(key.getAlgorithm()).thenReturn(algorithm);
        when(key.getFormat()).thenReturn(format);
        when(key.getEncoded()).thenReturn(encoded);
        when(key.getParams()).thenReturn(params);
        return key;
    }

    /** RFC 9881 규격값을 테스트에 독립적으로 보관하고 제품의 private descriptor를 참조하지 않는다. */
    private static byte[] spki(String algorithm, byte[] raw) {
        String prefixHex = switch (algorithm) {
            case "ML-DSA-44" -> "30820532300b06096086480165030403110382052100";
            case "ML-DSA-65" -> "308207b2300b0609608648016503040312038207a100";
            case "ML-DSA-87" -> "30820a32300b060960864801650304031303820a2100";
            default -> throw new IllegalArgumentException(algorithm);
        };
        byte[] prefix = HexFormat.of().parseHex(prefixHex);
        byte[] result = Arrays.copyOf(prefix, prefix.length + raw.length);
        System.arraycopy(raw, 0, result, prefix.length, raw.length);
        return result;
    }

    private static int rawLength(String algorithm) {
        return switch (algorithm) {
            case "ML-DSA-44" -> 1312;
            case "ML-DSA-65" -> 1952;
            case "ML-DSA-87" -> 2592;
            default -> throw new IllegalArgumentException(algorithm);
        };
    }
}
