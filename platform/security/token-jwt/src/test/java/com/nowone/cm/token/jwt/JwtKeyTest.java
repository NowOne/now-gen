package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.dto.JwtKey;
import com.nowone.cm.util.json.JsonUtil;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.WildcardType;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.RSAPublicKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 운영 키·네트워크 없이 공개키 복원, 표준 봉투 및 외부 변경 격리 계약을 확인한다. */
class JwtKeyTest {

    private static RSAPublicKey firstKey;
    private static RSAPublicKey secondKey;
    private static List<PublicKey> ecKeys;
    private static List<PublicKey> mldsaKeys;

    /** 일반 왕복에는 실제 합성 RSA2048 키를 사용하며 개인키는 출력하거나 보관하지 않는다. */
    @BeforeAll
    static void generatePublicFixtures() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        firstKey = (RSAPublicKey) keyPairGenerator.generateKeyPair().getPublic();
        secondKey = (RSAPublicKey) keyPairGenerator.generateKeyPair().getPublic();
        List<PublicKey> generatedEc = new ArrayList<>();
        for (String curve : List.of("secp256r1", "secp384r1", "secp521r1")) {
            KeyPairGenerator ecGenerator = KeyPairGenerator.getInstance("EC");
            ecGenerator.initialize(new ECGenParameterSpec(curve));
            generatedEc.add(ecGenerator.generateKeyPair().getPublic());
        }
        ecKeys = List.copyOf(generatedEc);
        List<PublicKey> generatedMldsa = new ArrayList<>();
        for (String algorithm : List.of("ML-DSA-44", "ML-DSA-65", "ML-DSA-87")) {
            generatedMldsa.add(
                    KeyPairGenerator.getInstance(algorithm).generateKeyPair().getPublic());
        }
        mldsaKeys = List.copyOf(generatedMldsa);
    }

    /** 단일 키의 n/e와 문자열 메타데이터가 표준 봉투를 거쳐 두 번 복원되어도 유지된다. */
    @Test
    void roundTripsSingleRsaKeyAndMetadata() {
        JwtKey original =
                JwtKey.builder().addKey(firstKey, "first", "sig", "RS256").build();
        JwtKey restored = parse(original.toJwkString());
        JwtKey restoredAgain = parse(restored.getToken());

        assertEquals(List.of(firstKey), restored.getKeyList());
        assertEquals(original.getJwkList(), restored.getJwkList());
        assertEquals(restored.getJwkList(), restoredAgain.getJwkList());
        assertEquals("first", restored.getKid(firstKey));
        assertEquals("sig", restored.getUse(firstKey));
        assertEquals("RS256", restored.getAlgo(firstKey));
        assertEquals(restored.toJwkString(), restored.getToken());
        Object envelope = JsonUtil.stringToObject(restored.getToken(), Object.class);
        assertTrue(envelope instanceof Map<?, ?>);
        assertTrue(((Map<?, ?>) envelope).get("keys") instanceof List<?>);
    }

    /** 다중 키의 삽입 순서와 각 키의 메타데이터를 왕복 후에도 구별할 수 있어야 한다. */
    @Test
    void roundTripsMultipleKeysInOrder() {
        JwtKey original = JwtKey.builder()
                .addKey(firstKey, "one", "sig", "PS256")
                .addKey(secondKey, "two", "enc", "RS512")
                .build();
        JwtKey restored = parse(original.getToken());

        assertEquals(List.of(firstKey, secondKey), restored.getKeyList());
        assertEquals(original.getJwkList(), restored.getJwkList());
        assertEquals("two", restored.getKid(secondKey));
        assertEquals("enc", restored.getUse(secondKey));
        assertEquals("RS512", restored.getAlgo(secondKey));
        // 실제 RSA2048 modulus의 부호용 0이 JWK에 들어가지 않는지도 별도로 확인한다.
        for (Map<String, String> jwk : restored.getJwkList()) {
            byte[] modulus = Base64.getUrlDecoder().decode(jwk.get("n"));
            assertEquals(256, modulus.length);
            assertTrue((modulus[0] & 0x80) != 0);
            assertFalse(jwk.get("n").contains("="));
        }
    }

    /** 빈 keys는 정상 빈 집합이며 null 입력과 null Builder 키도 기존 빈 경로를 유지한다. */
    @Test
    void acceptsEmptyKeysAndNullBuilderOnlyInput() {
        JwtKey emptyInput = parse("{\"keys\":[]}");
        JwtKey emptyBuilder = JwtKey.builder().addKey(null).token(null).build();
        JwtKey builderOnly = JwtKey.builder().addKey(firstKey).token(null).build();

        assertTrue(emptyInput.getKeyList().isEmpty());
        assertEquals("{\"keys\":[]}", emptyInput.toJwkString());
        assertEquals(emptyInput.getToken(), emptyBuilder.getToken());
        assertEquals(List.of(firstKey), builderOnly.getKeyList());
        assertNull(builderOnly.getKid(firstKey));
        assertNull(builderOnly.getUse(firstKey));
        assertNull(builderOnly.getAlgo(firstKey));
        assertThrows(
                UnsupportedOperationException.class,
                () -> emptyInput.getKeyList().add(firstKey));
    }

    /** 입력 복원이 Builder를 오염시키지 않고, 후속 Builder 변경도 이전 결과를 바꾸지 않는다. */
    @Test
    void preservesBuilderReuseAndSerializesUnionInsteadOfRawInput() {
        String input = JwtKey.builder().addKey(secondKey, "input").build().getToken();
        JwtKey.Builder builder = JwtKey.builder().addKey(firstKey, "builder").token(input);
        JwtKey firstBuild = builder.build();
        JwtKey secondBuild = builder.build();

        assertEquals(List.of(firstKey, secondKey), firstBuild.getKeyList());
        assertEquals(firstBuild.getJwkList(), secondBuild.getJwkList());
        assertEquals(firstBuild.getKeyList(), parse(firstBuild.getToken()).getKeyList());
        assertEquals(firstBuild.toJwkString(), firstBuild.getToken());
        assertEquals("builder", firstBuild.getKid(firstKey));
        assertEquals("input", firstBuild.getKid(secondKey));
        assertEquals(List.of(firstKey), builder.token(null).build().getKeyList());

        JwtKey laterBuild = builder.token(null).addKey(secondKey, "later").build();
        assertEquals(List.of(firstKey, secondKey), laterBuild.getKeyList());
        assertEquals("later", laterBuild.getKid(secondKey));
        assertEquals("input", firstBuild.getKid(secondKey));
    }

    /** 중복은 제거하지 않으며 뒤 입력의 non-null 값만 동일 공개키의 메타데이터를 덮어쓴다. */
    @Test
    void preservesDuplicateOrderAndLastNonNullMetadata() {
        Map<String, Object> inputFirst = keyMap(firstKey);
        inputFirst.put("kid", "input");
        inputFirst.put("use", null);
        inputFirst.put("alg", "PS512");
        Map<String, Object> inputLast = keyMap(firstKey);
        inputLast.put("kid", null);
        inputLast.put("use", "enc");
        inputLast.put("alg", null);
        JwtKey result = JwtKey.builder()
                .addKey(firstKey, "old", "sig", "RS256")
                .addKey(secondKey, "middle")
                .addKey(firstKey, "builder-new", null, null)
                .token(envelope(List.of(inputFirst, inputLast)))
                .build();

        assertEquals(List.of(firstKey, secondKey, firstKey, firstKey, firstKey), result.getKeyList());
        assertEquals("input", result.getKid(firstKey));
        assertEquals("enc", result.getUse(firstKey));
        assertEquals("PS512", result.getAlgo(firstKey));
        assertEquals(result.getJwkList(), parse(result.getToken()).getJwkList());
    }

    /** 공개키 목록은 불변이며 반환 JWK 목록과 맵의 변경은 내부 메타데이터·캐시에 전파되지 않는다. */
    @Test
    void isolatesReturnedCollections() {
        JwtKey result =
                JwtKey.builder().addKey(firstKey, "stable", "sig", "RS256").build();
        String cached = result.getToken();
        List<Map<String, String>> copy = result.getJwkList();
        assertThrows(
                UnsupportedOperationException.class, () -> result.getKeyList().clear());
        assertThrows(
                UnsupportedOperationException.class, () -> result.getKeyList().set(0, secondKey));
        copy.getFirst().put("kid", "changed");
        copy.getFirst().put("n", "AA");
        copy.clear();

        assertEquals(List.of(firstKey), result.getKeyList());
        assertEquals("stable", result.getKid(firstKey));
        assertEquals("stable", result.getJwkList().getFirst().get("kid"));
        assertEquals(cached, result.getToken());
        assertEquals(cached, result.toJwkString());
    }

    /** null 참조 이외의 빈 값·원시값·배열·잘못된 봉투와 요소는 원인 보존 오류로 거부한다. */
    @Test
    void rejectsInvalidEnvelopeAndElementShapes() {
        List<String> invalidInputs = List.of(
                "",
                " ",
                "null",
                "[]",
                "[{}]",
                "\"text\"",
                "true",
                "1",
                "{",
                "{}",
                "{\"keys\":null}",
                "{\"keys\":{}}",
                "{\"keys\":\"[]\"}",
                "{\"keys\":1}",
                "{\"keys\":true}",
                "{\"keys\":[null]}",
                "{\"keys\":[[]]}",
                "{\"keys\":[\"key\"]}",
                "{\"keys\":[1]}",
                "{\"keys\":[true]}",
                "{\"keys\":[{}]}");
        for (String input : invalidInputs) {
            assertRejected(input);
        }
    }

    /** 숫자·불리언·배열·객체를 문자열로 강제 변환하지 않고 모든 알려진 필드에서 거부한다. */
    @Test
    void rejectsNonStringKeyFieldsAndAcceptsNullMetadata() {
        for (String field : List.of("kty", "n", "e", "kid", "use", "alg", "crv", "x", "y", "pub")) {
            for (Object invalidValue : List.of(123, true, List.of("value"), Map.of("value", "text"))) {
                Map<String, Object> invalid = keyMap(firstKey);
                invalid.put(field, invalidValue);
                assertRejected(envelope(List.of(invalid)));
            }
        }
        Map<String, Object> nullable = keyMap(firstKey);
        nullable.put("kid", null);
        nullable.put("use", null);
        nullable.put("alg", null);
        JwtKey result = parse(envelope(List.of(nullable)));
        assertNull(result.getKid(firstKey));
        assertNull(result.getUse(firstKey));
        assertNull(result.getAlgo(firstKey));
    }

    /** RSA 이외 kty와 누락·null·0·잘못된 Base64URL 정수는 조용히 건너뛰지 않는다. */
    @Test
    void rejectsUnsupportedOrMalformedRsaParameters() {
        for (String field : List.of("kty", "n", "e")) {
            Map<String, Object> missing = keyMap(firstKey);
            missing.remove(field);
            assertRejected(envelope(List.of(missing)));
            missing.put(field, null);
            assertRejected(envelope(List.of(missing)));
        }
        for (String kty : List.of("DSA", "oct", "rsa", "")) {
            Map<String, Object> invalid = keyMap(firstKey);
            invalid.put("kty", kty);
            assertRejected(envelope(List.of(invalid)));
        }
        for (String field : List.of("n", "e")) {
            for (String value : List.of("", "AA", "AAA", "A", "AQ==", "AQ+", "AQ/", "AQ ", "!")) {
                Map<String, Object> invalid = keyMap(firstKey);
                invalid.put(field, value);
                assertRejected(envelope(List.of(invalid)));
            }
        }
    }

    /** Builder에서도 미지원 DSA 공개키 및 0·음수 RSA 매개변수를 원인 있는 오류로 거부한다. */
    @Test
    void rejectsNonRsaBuilderKeysAndNonPositiveParameters() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("DSA");
        PublicKey unsupportedPublicKey = keyPairGenerator.generateKeyPair().getPublic();
        CmException unsupported =
                assertThrows(CmException.class, () -> JwtKey.builder().addKey(unsupportedPublicKey));
        assertNotNull(unsupported.getCause());
        for (BigInteger invalid : List.of(BigInteger.ZERO, BigInteger.valueOf(-1))) {
            RSAPublicKey invalidModulus = mock(RSAPublicKey.class);
            when(invalidModulus.getModulus()).thenReturn(invalid);
            when(invalidModulus.getPublicExponent()).thenReturn(BigInteger.valueOf(65537));
            CmException modulusError =
                    assertThrows(CmException.class, () -> JwtKey.builder().addKey(invalidModulus));
            assertNotNull(modulusError.getCause());
            RSAPublicKey invalidExponent = mock(RSAPublicKey.class);
            when(invalidExponent.getModulus()).thenReturn(firstKey.getModulus());
            when(invalidExponent.getPublicExponent()).thenReturn(invalid);
            CmException exponentError =
                    assertThrows(CmException.class, () -> JwtKey.builder().addKey(invalidExponent));
            assertNotNull(exponentError.getCause());
        }
    }

    /**
     * 고정 공개 바이트 벡터로 unsigned 표현을 독립 확인한다. modulus는 첫 바이트 0x80,
     * 끝 두 바이트 0x30/0x39인 256바이트이며 e는 01/00/01이다. 이 벡터는 인코딩 검증용이고
     * 소인수·개인키를 가진 서명용 RSA 키라고 주장하지 않는다.
     */
    @Test
    void matchesIndependentUnsignedPublicVector() throws GeneralSecurityException {
        byte[] modulusBytes = new byte[256];
        modulusBytes[0] = (byte) 0x80;
        modulusBytes[254] = 0x30;
        modulusBytes[255] = 0x39;
        byte[] exponentBytes = new byte[] {1, 0, 1};
        String expectedModulus = Base64.getUrlEncoder().withoutPadding().encodeToString(modulusBytes);
        String expectedExponent = "AQAB";
        RSAPublicKey publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(
                        new RSAPublicKeySpec(new BigInteger(1, modulusBytes), new BigInteger(1, exponentBytes)));
        Map<String, String> jwk =
                JwtKey.builder().addKey(publicKey).build().getJwkList().getFirst();

        assertEquals(expectedModulus, jwk.get("n"));
        assertEquals(expectedExponent, jwk.get("e"));
        assertArrayEquals(modulusBytes, Base64.getUrlDecoder().decode(jwk.get("n")));
        assertArrayEquals(exponentBytes, Base64.getUrlDecoder().decode(jwk.get("e")));
        JwtKey restored = parse(envelope(List.of(Map.of("kty", "RSA", "n", expectedModulus, "e", expectedExponent))));
        RSAPublicKey restoredKey = (RSAPublicKey) restored.getKeyList().getFirst();
        assertEquals(new BigInteger(1, modulusBytes), restoredKey.getModulus());
        assertEquals(new BigInteger(1, exponentBytes), restoredKey.getPublicExponent());
        assertEquals(publicKey, restoredKey);
        // 입력의 추가 선행 0은 양수로 읽고 출력은 부호용 0이 없는 표준 표현으로 정리한다.
        byte[] paddedModulus = new byte[modulusBytes.length + 1];
        System.arraycopy(modulusBytes, 0, paddedModulus, 1, modulusBytes.length);
        JwtKey padded = parse(envelope(List.of(Map.of(
                "kty",
                "RSA",
                "n",
                Base64.getUrlEncoder().withoutPadding().encodeToString(paddedModulus),
                "e",
                expectedExponent))));
        assertEquals(expectedModulus, padded.getJwkList().getFirst().get("n"));
    }

    /** RSA와 EC 세 곡선, ML-DSA 세 세트 혼합 JWKS의 공개값·메타데이터·순서를 반복 왕복한다. */
    @Test
    void roundTripsMixedJwksForEveryCurveAndParameterSet() {
        List<PublicKey> keys = new ArrayList<>();
        keys.add(firstKey);
        keys.addAll(ecKeys);
        keys.addAll(mldsaKeys);
        JwtKey.Builder builder = JwtKey.builder();
        for (int index = 0; index < keys.size(); index++) {
            builder.addKey(keys.get(index), "key-" + index, index % 2 == 0 ? "sig" : "enc", null);
        }
        JwtKey original = builder.build();
        JwtKey restored = parse(original.getToken());
        JwtKey restoredAgain = parse(restored.getToken());
        assertEquals(7, restored.getKeyList().size());
        assertEquals(original.getJwkList(), restored.getJwkList());
        assertEquals(restored.getJwkList(), restoredAgain.getJwkList());
        assertEquals(
                List.of("RSA", "EC", "EC", "EC", "AKP", "AKP", "AKP"),
                restored.getJwkList().stream().map(jwk -> jwk.get("kty")).toList());
        for (int index = 0; index < keys.size(); index++) {
            PublicKey key = keys.get(index);
            PublicKey restoredKey = restored.getKeyList().get(index);
            assertArrayEquals(key.getEncoded(), restoredKey.getEncoded());
            assertEquals("key-" + index, restored.getKid(restoredKey));
            assertEquals(index % 2 == 0 ? "sig" : "enc", restored.getUse(restoredKey));
        }
        for (int index = 0; index < 3; index++) {
            String algorithm = List.of("ML-DSA-44", "ML-DSA-65", "ML-DSA-87").get(index);
            PublicKey key = mldsaKeys.get(index);
            assertEquals(algorithm, original.getAlgo(key));
            assertEquals(algorithm, original.getJwkList().get(index + 4).get("alg"));
            assertEquals(algorithm, restored.getAlgo(restored.getKeyList().get(index + 4)));
            assertNull(original.getAlgo(ecKeys.get(index)));
        }
    }

    /** EC/AKP에서도 중복·마지막 non-null 값·Builder 재사용·최종 합집합 캐시를 유지한다. */
    @Test
    void preservesMixedDuplicatesMetadataAndBuilderReuse() {
        PublicKey ec = ecKeys.getFirst();
        PublicKey akp = mldsaKeys.getFirst();
        Map<String, Object> ecInput = keyMap(ec);
        ecInput.put("kid", "input-ec");
        ecInput.put("alg", null);
        ecInput.put("use", null);
        Map<String, Object> akpInput = keyMap(akp);
        akpInput.put("kid", null);
        akpInput.put("use", "enc");
        String input = envelope(List.of(ecInput, akpInput));
        JwtKey.Builder builder = JwtKey.builder()
                .addKey(ec, "old-ec", "sig", "ES256")
                .addKey(akp, "old-akp", "sig", "ML-DSA-44")
                .addKey(ec, null, null, null)
                .addKey(akp, null, null, null)
                .token(input);
        JwtKey first = builder.build();
        JwtKey second = builder.build();
        assertEquals(6, first.getKeyList().size());
        assertEquals(first.getJwkList(), second.getJwkList());
        assertEquals("input-ec", first.getKid(ec));
        assertEquals("sig", first.getUse(ec));
        assertEquals("ES256", first.getAlgo(ec));
        assertEquals("old-akp", first.getKid(akp));
        assertEquals("enc", first.getUse(akp));
        assertEquals("ML-DSA-44", first.getAlgo(akp));
        assertEquals(first.getJwkList(), parse(first.getToken()).getJwkList());
        assertEquals(first.toJwkString(), first.getToken());
        builder.token(null).addKey(firstKey);
        assertEquals(5, builder.build().getKeyList().size());
        assertEquals(6, first.getKeyList().size());
        List<Map<String, String>> copy = first.getJwkList();
        copy.getFirst().put("x", "changed");
        copy.clear();
        assertEquals(first.getJwkList(), second.getJwkList());
        assertThrows(
                UnsupportedOperationException.class, () -> first.getKeyList().clear());
    }

    /** 무효 EC 점과 AKP alg 불일치를 거부한 뒤에도 목록·메타데이터를 부분 변경하지 않는다. */
    @Test
    void keepsBuilderAtomicAfterRejectedKeyOrMetadata() {
        PublicKey ec = ecKeys.getFirst();
        PublicKey akp = mldsaKeys.getFirst();
        JwtKey.Builder builder =
                JwtKey.builder().addKey(ec, "ec", "enc", "ES256").addKey(akp, "akp", "sig", null);
        JwtKey before = builder.build();
        assertThrows(CmException.class, () -> builder.addKey(akp, "changed", "enc", "ML-DSA-87"));
        ECPublicKey invalidEc = mock(ECPublicKey.class);
        when(invalidEc.getParams()).thenReturn(((ECPublicKey) ec).getParams());
        when(invalidEc.getW()).thenReturn(ECPoint.POINT_INFINITY);
        assertThrows(CmException.class, () -> builder.addKey(invalidEc, "bad", "sig", "ES256"));
        PublicKey unsupported = mock(PublicKey.class);
        when(unsupported.getAlgorithm()).thenReturn("DSA");
        assertThrows(CmException.class, () -> builder.addKey(unsupported));
        JwtKey after = builder.build();
        assertEquals(before.getKeyList(), after.getKeyList());
        assertEquals(before.getJwkList(), after.getJwkList());
        assertEquals("akp", after.getKid(akp));
        assertEquals("sig", after.getUse(akp));
        assertEquals("ML-DSA-44", after.getAlgo(akp));
        builder.addKey(firstKey);
        assertEquals(3, builder.build().getKeyList().size());
        assertEquals(2, before.getKeyList().size());
    }

    /** raw 맵에서 개인키 필드의 존재를 검사하며 null·문자열·다른 JSON 값도 모두 거부한다. */
    @Test
    void rejectsPrivateMembersAndMissingNewRequiredParameters() {
        for (PublicKey key : List.of(ecKeys.getFirst(), mldsaKeys.getFirst())) {
            String privateField = key instanceof ECPublicKey ? "d" : "priv";
            Map<String, Object> invalid = keyMap(key);
            invalid.put(privateField, null);
            assertRejected(envelope(List.of(invalid)));
            for (Object value : List.of("private-not-allowed", 123, Map.of("value", "text"))) {
                invalid.put(privateField, value);
                assertRejected(envelope(List.of(invalid)));
            }
            List<String> required = key instanceof ECPublicKey ? List.of("crv", "x", "y") : List.of("alg", "pub");
            for (String field : required) {
                Map<String, Object> missing = keyMap(key);
                missing.remove(field);
                assertRejected(envelope(List.of(missing)));
                missing.put(field, null);
                assertRejected(envelope(List.of(missing)));
            }
        }
        Map<String, Object> ignored = keyMap(ecKeys.getFirst());
        ignored.put("unrecognized", Map.of("ignored", true));
        assertEquals(1, parse(envelope(List.of(ignored))).getKeyList().size());
    }

    /** List 소거형은 유지하면서 RSA/EC/AKP 및 subtype 목록을 수용하는 wildcard Signature를 확인한다. */
    @Test
    void acceptsPublicKeySubtypeListsAndRetainsErasedDescriptor() throws Exception {
        List<ECPublicKey> subtypeList = List.of((ECPublicKey) ecKeys.getFirst());
        assertEquals(subtypeList, JwtKey.builder().keyList(subtypeList).build().getKeyList());
        List<PublicKey> mixed = new ArrayList<>();
        mixed.add(firstKey);
        mixed.add(ecKeys.getFirst());
        mixed.add(null);
        mixed.add(mldsaKeys.getFirst());
        assertEquals(3, JwtKey.builder().keyList(mixed).build().getKeyList().size());
        assertTrue(JwtKey.builder().keyList(null).build().getKeyList().isEmpty());
        ParameterizedType parameter = (ParameterizedType)
                JwtKey.Builder.class.getMethod("keyList", List.class).getGenericParameterTypes()[0];
        WildcardType wildcard = (WildcardType) parameter.getActualTypeArguments()[0];
        assertArrayEquals(new java.lang.reflect.Type[] {PublicKey.class}, wildcard.getUpperBounds());
        assertEquals(
                JwtKey.Builder.class,
                JwtKey.Builder.class.getMethod("keyList", List.class).getReturnType());
    }

    /** 정상 공개키를 오류 입력별로 독립 변경할 수 있도록 JWK 맵 사본을 만든다. */
    private Map<String, Object> keyMap(PublicKey publicKey) {
        return new HashMap<String, Object>(
                JwtKey.builder().addKey(publicKey).build().getJwkList().getFirst());
    }

    /** 타입을 강제하지 않는 실제 JSON 직렬화로 keys 봉투 fixture를 구성한다. */
    private String envelope(List<?> keys) {
        return JsonUtil.objectToString(Map.of("keys", new ArrayList<Object>(keys)));
    }

    /** 공개 Builder 진입점만 이용해 복원하여 private 구현 세부에 의존하지 않는다. */
    private JwtKey parse(String input) {
        return JwtKey.builder().token(input).build();
    }

    /** 모든 잘못된 입력에서 기존 CmException과 보존된 원인이 함께 존재해야 한다. */
    private void assertRejected(String input) {
        CmException error = assertThrows(CmException.class, () -> parse(input));
        assertNotNull(error.getCause());
    }
}
