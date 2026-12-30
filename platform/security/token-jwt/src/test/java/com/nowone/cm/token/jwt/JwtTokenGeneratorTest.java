package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.crypto.constant.CryptoEnum.SignType;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.dto.JwtToken;
import com.nowone.cm.token.jwt.impl.DefaultJwtTokenGenerator;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class JwtTokenGeneratorTest {

    // Integer 범위를 넘는 초 단위 만료값을 사용해 기존 Long 클레임 처리를 그대로 검증한다.
    private static final long FUTURE_EXPIRY = 4_102_444_800L;
    private static KeyPair signingKey;
    private static KeyPair otherKey;
    private final JwtTokenGenerator jwtTokenGenerator = new DefaultJwtTokenGenerator(new DefaultCryptoService());

    @BeforeAll
    static void generateFixtures() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        signingKey = keyPairGenerator.generateKeyPair();
        otherKey = keyPairGenerator.generateKeyPair();
    }

    /** 합성 키로 발급한 토큰을 명시적 타입으로 검증하고 공개 조회 계약을 확인한다. */
    @Test
    void acceptsMatchingProtectedTypeAndPreservesClaims() {
        String token = generate(FUTURE_EXPIRY);
        assertEquals("PS256", jwtTokenGenerator.getHeader(token).get("alg"));
        assertEquals("synthetic", jwtTokenGenerator.getPayload(token).get("sub"));
        assertEquals("fixture-key", jwtTokenGenerator.getData(token).get("kid"));
        assertEquals("synthetic", jwtTokenGenerator.getData(token).get("sub"));
        assertTrue(jwtTokenGenerator.validate(check(token, configuration(SignType.PS256, signingKey), false)));
    }

    /** 타입이 없거나 지원되지 않거나 보호 헤더와 다르면 서명 제공자를 호출하지 않는다. */
    @Test
    void rejectsAbsentUnsupportedAndMismatchedExpectedTypes() {
        String token = generate(FUTURE_EXPIRY);
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        assertInvalid(verifier, token, null);
        assertInvalid(verifier, token, configuration(null, signingKey));
        assertInvalid(verifier, token, configuration(SignType.HS256, signingKey));
        assertInvalid(verifier, token, configuration(SignType.RS384, signingKey));
        verifyNoInteractions(cryptoService);
    }

    /** 미지원 발급물을 만들지 않고 헤더 조회 대역으로 누락·문자열이 아닌 값의 거부를 확인한다. */
    @Test
    void rejectsMissingAndNonStringProtectedAlgorithm() {
        String token = generate(FUTURE_EXPIRY);
        JwtToken.Sign expected = configuration(SignType.PS256, signingKey);
        CryptoService cryptoService = mock(CryptoService.class);
        DefaultJwtTokenGenerator verifier = spy(new DefaultJwtTokenGenerator(cryptoService));
        doReturn(Map.of()).when(verifier).getHeader(token);
        assertInvalid(verifier, token, expected);
        doReturn(Map.of("alg", 42)).when(verifier).getHeader(token);
        assertInvalid(verifier, token, expected);
        verifyNoInteractions(cryptoService);
    }

    /** 알맞은 타입이어도 검증 키가 다르면 기존 서명 실패 계약을 적용한다. */
    @Test
    void rejectsWrongKey() {
        assertInvalid(jwtTokenGenerator, generate(FUTURE_EXPIRY), configuration(SignType.PS256, otherKey));
    }

    /** 올바른 서명의 과거 만료값은 이전과 같이 false 또는 TOKEN_EXPIRED를 반환한다. */
    @Test
    void preservesExpiryBehavior() {
        String token = generate(-3_000_000_000L);
        JwtToken.Sign expected = configuration(SignType.PS256, signingKey);
        assertFalse(jwtTokenGenerator.validate(check(token, expected, false)));
        CmException error =
                assertThrows(CmException.class, () -> jwtTokenGenerator.validate(check(token, expected, true)));
        assertEquals(CmErrorCode.TOKEN_EXPIRED.getErrorId(), error.getErrorId());
    }

    /** 제공자 실패는 검증 불일치로 바꾸거나 throwError=false에서 삼키지 않는다. */
    @Test
    void propagatesProviderFailure() {
        String token = generate(FUTURE_EXPIRY);
        CryptoService cryptoService = mock(CryptoService.class);
        CmException failure = new CmException(CmErrorCode.CRYPTO_ERROR);
        when(cryptoService.verifySign(any(PkiCryptoParam.class))).thenThrow(failure);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        assertSame(
                failure,
                assertThrows(
                        CmException.class,
                        () -> verifier.validate(check(token, configuration(SignType.PS256, signingKey), false))));
    }

    /**
     * U+FFFF 앞의 ASCII 접두 길이를 0·1·2로 바꾸어 Base64의 세 바이트 정렬을 모두 검사한다.
     * 각 fixture의 헤더·payload에는 URL-safe 전용 문자가 실제로 있어야 하며, 세 fixture 전체에서
     * 각 세그먼트가 '-'와 '_'를 모두 포함했는지 별도로 확인한다. 모든 토큰의 조회·검증도 유지한다.
     */
    @Test
    void readsUrlSafeUnicodeHeaderAndPayload() {
        boolean[] observedHyphen = new boolean[2];
        boolean[] observedUnderscore = new boolean[2];
        for (String prefix : List.of("", "a", "aa")) {
            String unicode = prefix + "\uffff\uffff\uffff";
            JwtToken.Sign sign = JwtToken.Sign.builder()
                    .signType(SignType.PS256)
                    .keyPair(signingKey)
                    .kid(unicode)
                    .build();
            String token = jwtTokenGenerator.generate(JwtToken.Token.builder()
                    .sign(sign)
                    .payload(Map.of("sub", unicode, "kid", "payload-priority", "exp", FUTURE_EXPIRY))
                    .build());
            String[] segments = token.split("\\.");
            for (int index = 0; index < 2; index++) {
                boolean hasHyphen = segments[index].contains("-");
                boolean hasUnderscore = segments[index].contains("_");
                assertTrue(hasHyphen || hasUnderscore, "각 헤더와 payload에 실제 URL-safe 전용 문자가 필요하다.");
                observedHyphen[index] |= hasHyphen;
                observedUnderscore[index] |= hasUnderscore;
            }
            assertEquals(unicode, jwtTokenGenerator.getHeader(token).get("kid"));
            assertEquals(unicode, jwtTokenGenerator.getPayload(token).get("sub"));
            assertEquals("payload-priority", jwtTokenGenerator.getData(token).get("kid"));
            assertTrue(jwtTokenGenerator.validate(check(token, sign, false)));
        }
        for (int index = 0; index < 2; index++) {
            assertTrue(observedHyphen[index], "세 정렬 전체에서 헤더와 payload 각각의 실제 '-'가 필요하다.");
            assertTrue(observedUnderscore[index], "세 정렬 전체에서 헤더와 payload 각각의 실제 '_'가 필요하다.");
        }
    }

    /**
     * 구분자 수·빈 세그먼트·실제 디코딩 불가 길이를 조회 세 API와 양 검증 모드에서 확인한다.
     * 서명을 검사하기 전 파싱에서 거부해야 하므로 제공자는 전혀 호출되지 않아야 한다.
     */
    @Test
    void rejectsMalformedCompactTokensAcrossAllEntryPoints() {
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        JwtToken.Sign expected = configuration(SignType.PS256, signingKey);
        assertMalformedCompact(verifier, null, expected);
        for (String token : List.of("", "e30", "e30.e30", "e30.e30.AA.AA", ".e30.AA", "e30..AA", "e30.e30.")) {
            assertMalformedCompact(verifier, token, expected);
        }
        // 문자 집합이 정상이더라도 길이 1인 Base64URL 세그먼트는 실제 디코딩할 수 없다.
        for (int index = 0; index < 3; index++) {
            String[] segments = {"e30", "e30", "AA"};
            segments[index] = "A";
            assertMalformedCompact(verifier, String.join(".", segments), expected);
        }
        verifyNoInteractions(cryptoService);
    }

    /** 디코더의 관대한 패딩 수용에 의존하지 않고 세 위치 모두에서 금지 문자를 거부한다. */
    @Test
    void rejectsPaddingWhitespaceAndStandardBase64InEverySegment() {
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        JwtToken.Sign expected = configuration(SignType.PS256, signingKey);
        for (String forbidden : List.of("=", " ", "\n", "\t", "+", "/", "!")) {
            for (int index = 0; index < 3; index++) {
                String[] segments = {"e30", "e30", "AA"};
                segments[index] += forbidden;
                assertMalformedCompact(verifier, String.join(".", segments), expected);
            }
        }
        verifyNoInteractions(cryptoService);
    }

    /**
     * Base64URL 형식은 정상이지만 JSON 객체가 아닌 입력을 해당 조회 API와 병합 조회에서 거부한다.
     * 유효 길이의 합성 서명을 유지하여 검증 실패가 우연한 서명 길이 검사 때문이 아님을 보장한다.
     */
    @Test
    void rejectsMalformedJsonAndNonObjectHeaderOrPayload() {
        String[] original = generate(FUTURE_EXPIRY).split("\\.");
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        JwtToken.Sign expected = configuration(SignType.PS256, signingKey);
        // 중복 키는 Object 파서의 덮어쓰기로 정상화하지 않고 기존 Map 파서의 거부를 유지한다.
        for (String json :
                List.of("{", "{\"key\":", "null", "[]", "[1]", "42", "true", "\"text\"", "{\"key\":1,\"key\":2}")) {
            String encoded = encodeJson(json);
            String badHeader = encoded + "." + original[1] + "." + original[2];
            assertTokenInvalid(() -> verifier.getHeader(badHeader));
            assertTokenInvalid(() -> verifier.getData(badHeader));
            assertInvalid(verifier, badHeader, expected);
            String badPayload = original[0] + "." + encoded + "." + original[2];
            assertTokenInvalid(() -> verifier.getPayload(badPayload));
            assertTokenInvalid(() -> verifier.getData(badPayload));
            assertInvalid(verifier, badPayload, expected);
        }
        verifyNoInteractions(cryptoService);
    }

    /** 길이가 다른 서명은 제공자 전단에서 거부하고 같은 길이의 변조는 실제 제공자의 false로 거부한다. */
    @Test
    void distinguishesWrongSignatureLengthFromSameLengthTampering() {
        String[] segments = generate(FUTURE_EXPIRY).split("\\.");
        String prefix = segments[0] + "." + segments[1] + ".";
        JwtToken.Sign expected = configuration(SignType.PS256, signingKey);
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        assertInvalid(verifier, prefix + "AA", expected);
        byte[] signature = Base64.getUrlDecoder().decode(segments[2]);
        assertInvalid(
                verifier, prefix + Base64.getUrlEncoder().withoutPadding().encodeToString(new byte[257]), expected);
        verifyNoInteractions(cryptoService);
        signature[signature.length - 1] ^= 1;
        assertInvalid(
                jwtTokenGenerator,
                prefix + Base64.getUrlEncoder().withoutPadding().encodeToString(signature),
                expected);
    }

    /** null Check 및 지원 타입의 키 설정 오류를 TOKEN_INVALID로 삼키지 않고 호출 오류로 노출한다. */
    @Test
    void rejectsMissingAndNonRsaKeyConfigurationExplicitly() {
        String token = generate(FUTURE_EXPIRY);
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        assertThrows(IllegalArgumentException.class, () -> verifier.validate(null));
        PublicKey nonRsaPublicKey = mock(PublicKey.class);
        for (JwtToken.Sign expected : List.of(
                configuration(SignType.PS256, null),
                configuration(SignType.PS256, new KeyPair(null, null)),
                configuration(SignType.PS256, new KeyPair(nonRsaPublicKey, null)))) {
            for (boolean throwError : List.of(false, true)) {
                assertThrows(
                        IllegalArgumentException.class, () -> verifier.validate(check(token, expected, throwError)));
            }
        }
        verifyNoInteractions(cryptoService);
    }

    /** 실제 제공자 호출 위치의 RuntimeException과 CmException 원 객체를 양 오류 모드에서 보존한다. */
    @Test
    void preservesProviderExceptionIdentityInBothModes() {
        String token = generate(FUTURE_EXPIRY);
        CryptoService cryptoService = mock(CryptoService.class);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        for (RuntimeException failure : List.of(
                new IllegalStateException("synthetic provider failure"), new CmException(CmErrorCode.CRYPTO_ERROR))) {
            doThrow(failure).when(cryptoService).verifySign(any(PkiCryptoParam.class));
            for (boolean throwError : List.of(false, true)) {
                assertSame(
                        failure,
                        assertThrows(
                                RuntimeException.class,
                                () -> verifier.validate(
                                        check(token, configuration(SignType.PS256, signingKey), throwError))));
            }
        }
    }

    /** 형식 실패는 모든 조회 및 양 검증 모드에서 동일한 TOKEN_INVALID 계약을 갖는다. */
    private static void assertMalformedCompact(JwtTokenGenerator verifier, String token, JwtToken.Sign expected) {
        assertTokenInvalid(() -> verifier.getHeader(token));
        assertTokenInvalid(() -> verifier.getPayload(token));
        assertTokenInvalid(() -> verifier.getData(token));
        assertInvalid(verifier, token, expected);
    }

    private static void assertTokenInvalid(Executable action) {
        CmException error = assertThrows(CmException.class, action);
        assertEquals(CmErrorCode.TOKEN_INVALID.getErrorId(), error.getErrorId());
    }

    private static String encodeJson(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static void assertInvalid(JwtTokenGenerator verifier, String token, JwtToken.Sign expected) {
        assertFalse(verifier.validate(check(token, expected, false)));
        CmException error = assertThrows(CmException.class, () -> verifier.validate(check(token, expected, true)));
        assertEquals(CmErrorCode.TOKEN_INVALID.getErrorId(), error.getErrorId());
    }

    private String generate(long expiry) {
        return jwtTokenGenerator.generate(JwtToken.Token.builder()
                .sign(configuration(SignType.PS256, signingKey))
                .payload(Map.of("sub", "synthetic", "exp", expiry))
                .build());
    }

    private static JwtToken.Sign configuration(SignType type, KeyPair keyPair) {
        return JwtToken.Sign.builder()
                .signType(type)
                .keyPair(keyPair)
                .kid("fixture-key")
                .build();
    }

    private static JwtToken.Check check(String token, JwtToken.Sign expected, boolean throwError) {
        return JwtToken.Check.builder()
                .token(token)
                .sign(expected)
                .throwError(throwError)
                .build();
    }
}
