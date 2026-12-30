package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum.SignType;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.constant.JwtConst;
import com.nowone.cm.token.jwt.dto.JwtToken;
import com.nowone.cm.token.jwt.impl.DefaultJwtTokenGenerator;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.DateUtil;
import java.math.BigDecimal;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class JwtValidationContractTest {

    private static final long NOW = 1_700_000_000_123L;
    private static final long FUTURE = 1_700_000_100L;
    private static KeyPair signingKey;
    private final FixtureGenerator generator = new FixtureGenerator(new DefaultCryptoService(), Map.of());

    /** 운영 키 없이 테스트 전용 RSA 키를 만들고 이후에는 기존 키 정리 계약을 그대로 사용한다. */
    @BeforeAll
    static void generateKey() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        signingKey = keyPairGenerator.generateKeyPair();
    }

    /** 정수와 소수 exp를 같은 고정 시각에서 검사한다. 현재 밀리초와 같아도 만료이며 소수를 절삭하지 않는다. */
    @Test
    void comparesIntegerAndFractionalExpiryWithoutTruncation() {
        for (Object expiry : List.of(-1L, 0L, 1_700_000_000L, 1_700_000_000.122, 1_700_000_000.123)) {
            assertOutcome(token(Map.of("exp", expiry)), CmErrorCode.TOKEN_EXPIRED);
        }
        for (Object expiry : List.of(1_700_000_001L, 1_700_000_000.124, new BigDecimal("1700000000.1235"))) {
            assertOutcome(token(Map.of("exp", expiry)), null);
        }
    }

    /** nbf는 현재와 같으면 활성이다. 정수·소수 및 밀리초 미만 차이를 sleep 없이 실제 서명 토큰으로 확인한다. */
    @Test
    void comparesNotBeforeAtAndAroundCurrentMillisecond() {
        for (Object notBefore : List.of(-1L, 0L, 1_700_000_000L, 1_700_000_000.122, 1_700_000_000.123)) {
            assertOutcome(token(Map.of("exp", FUTURE, "nbf", notBefore)), null);
        }
        for (Object notBefore : List.of(1_700_000_001L, 1_700_000_000.124, new BigDecimal("1700000000.1235"))) {
            assertOutcome(token(Map.of("exp", FUTURE, "nbf", notBefore)), CmErrorCode.TOKEN_INVALID);
        }
    }

    /** 초 범위 양 끝을 long 밀리초로 곱하지 않는다. 범위를 넘는 유한 JSON 숫자는 무효로 거부한다. */
    @Test
    void preservesSignedLongSecondBoundsWithoutOverflow() {
        assertOutcome(token(Map.of("exp", Long.MAX_VALUE)), null);
        assertOutcome(token(Map.of("exp", Long.MIN_VALUE)), CmErrorCode.TOKEN_EXPIRED);
        assertOutcome(token(Map.of("exp", FUTURE, "nbf", Long.MIN_VALUE)), null);
        assertOutcome(token(Map.of("exp", FUTURE, "nbf", Long.MAX_VALUE)), CmErrorCode.TOKEN_INVALID);
        for (Object outside : List.of(1e30, -1e30, new BigDecimal("9223372036854775808"))) {
            assertOutcome(token(Map.of("exp", outside)), CmErrorCode.TOKEN_INVALID);
            assertOutcome(token(Map.of("exp", FUTURE, "nbf", outside)), CmErrorCode.TOKEN_INVALID);
        }
    }

    /** exp는 필수이고 nbf는 미존재만 생략한다. null 및 문자열·불리언·배열·객체를 임의 수치로 변환하지 않는다. */
    @Test
    void rejectsMissingExpiryAndExplicitInvalidNumericDates() {
        assertOutcome(token(Map.of()), CmErrorCode.TOKEN_INVALID);
        assertOutcome(token(Map.of("exp", FUTURE)), null);
        for (String claim : List.of("exp", "nbf")) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("exp", FUTURE);
            payload.put(claim, null);
            assertOutcome(token(payload), CmErrorCode.TOKEN_INVALID);
            for (Object invalid : List.of("1700000100", true, List.of(1L), Map.of("seconds", 1L))) {
                payload.put(claim, invalid);
                assertOutcome(token(payload), CmErrorCode.TOKEN_INVALID);
            }
        }
    }

    /** 표준 JSON의 과대 지수는 파서가 거부하거나 비유한 Double로 복원하더라도 최종 TOKEN_INVALID다. */
    @Test
    void rejectsUnboundedJsonExponentWithoutAssumingParserRepresentation() {
        assertOutcome(generator.rawPayload("{\"exp\":1e400}"), CmErrorCode.TOKEN_INVALID);
        assertOutcome(generator.rawPayload("{\"exp\":1700000100,\"nbf\":1e400}"), CmErrorCode.TOKEN_INVALID);
    }

    /**
     * 헤더 exp·nbf·provider hash는 조회에는 남아도 검증 클레임이 아니다.
     * payload alg는 보호 헤더 알고리즘을 덮어쓸 수 없으며, exp 없는 generate 자체는 계속 허용된다.
     */
    @Test
    void separatesConvenienceMergedDataFromValidationClaims() {
        FixtureGenerator headerGenerator = new FixtureGenerator(
                new DefaultCryptoService(),
                Map.of("exp", FUTURE, "nbf", Long.MAX_VALUE, JwtConst.BDS_CHKHS, "header-only"));
        String missingExpiry = headerGenerator.generate(info(Map.of("sub", "synthetic")));
        assertEquals(FUTURE, headerGenerator.getData(missingExpiry).get("exp"));
        assertOutcome(missingExpiry, CmErrorCode.TOKEN_INVALID);
        String payloadWins = headerGenerator.generate(info(Map.of("exp", FUTURE + 1, "alg", "none")));
        assertEquals(FUTURE + 1, headerGenerator.getData(payloadWins).get("exp"));
        assertEquals("none", headerGenerator.getData(payloadWins).get("alg"));
        assertEquals("PS256", headerGenerator.getHeader(payloadWins).get("alg"));
        assertOutcome(payloadWins, null);
        String noExpiry = token(Map.of("sub", "arbitrary"));
        assertEquals("arbitrary", generator.getPayload(noExpiry).get("sub"));
        assertOutcome(noExpiry, CmErrorCode.TOKEN_INVALID);
    }

    /** iss/aud/iat의 업무 적합성과 replay·키 회전은 상위 책임이므로 이 검증기가 새 제한을 부과하지 않는다. */
    @Test
    void leavesBusinessClaimsToUpperPolicy() {
        assertOutcome(
                token(Map.of("exp", FUTURE, "iss", "synthetic-issuer", "aud", List.of("other"), "iat", "upper-policy")),
                null);
    }

    /** 서명 후 exp와 nbf를 같은 현재 시각으로 검사하며 DateUtil을 validate당 정확히 한 번만 호출한다. */
    @Test
    void capturesCurrentTimeOnceForBothClaims() {
        String token = token(Map.of("exp", FUTURE, "nbf", 1_700_000_000.123));
        try (MockedStatic<DateUtil> dateUtil = mockStatic(DateUtil.class)) {
            dateUtil.when(DateUtil::currentTime).thenReturn(NOW);
            assertTrue(generator.validate(check(token, false, null)));
            dateUtil.verify(DateUtil::currentTime);
            dateUtil.verifyNoMoreInteractions();
        }
    }

    /** 기존 protected 밀리초 wrapper도 만료 시각과 같은 순간에는 만료로 처리한다. */
    @Test
    void retainsMillisecondExpiryWrapperWithInclusiveBoundary() {
        try (MockedStatic<DateUtil> dateUtil = mockStatic(DateUtil.class)) {
            dateUtil.when(DateUtil::currentTime).thenReturn(NOW);
            assertTrue(generator.legacyExpiry(check(null, false, null), NOW + 1));
            assertFalse(generator.legacyExpiry(check(null, false, null), NOW));
            CmException error =
                    assertThrows(CmException.class, () -> generator.legacyExpiry(check(null, true, null), NOW));
            assertEquals(CmErrorCode.TOKEN_EXPIRED.getErrorId(), error.getErrorId());
        }
    }

    /** 실제 SHA-256 반복 해시 fixture로 누락·일치·불일치와 호출자 값 부재의 오류 계약을 양 모드에서 검사한다. */
    @Test
    void validatesPayloadProviderHashAndMissingCallerValue() {
        String providerValue = "synthetic-provider";
        String hash = generator.hash(providerValue);
        String matching = token(Map.of("exp", FUTURE, JwtConst.BDS_CHKHS, hash));
        assertOutcome(generator, matching, providerValue, null);
        assertOutcome(generator, matching, "different-provider", CmErrorCode.TOKEN_PROVIDER_NOT_EQUAL);
        assertOutcome(generator, matching, null, CmErrorCode.TOKEN_PROVIDER_NOT_EQUAL);
        assertOutcome(generator, token(Map.of("exp", FUTURE)), null, null);
        Map<String, Object> payload = new HashMap<>();
        payload.put("exp", FUTURE);
        payload.put(JwtConst.BDS_CHKHS, null);
        assertOutcome(token(payload), CmErrorCode.TOKEN_INVALID);
        for (Object invalid : List.of(42L, true, List.of("hash"), Map.of("hash", "value"))) {
            payload.put(JwtConst.BDS_CHKHS, invalid);
            assertOutcome(token(payload), CmErrorCode.TOKEN_INVALID);
        }
    }

    /** providerValue가 없으면 digest 호출 전에 단락한다. 서명만 정상인 대역으로 digest 미호출을 직접 확인한다. */
    @Test
    void rejectsMissingCallerBeforeDigestInvocation() {
        String token = token(Map.of("exp", FUTURE, JwtConst.BDS_CHKHS, "synthetic-hash"));
        CryptoService cryptoService = mock(CryptoService.class);
        when(cryptoService.verifySign(any(PkiCryptoParam.class))).thenReturn(true);
        assertOutcome(new DefaultJwtTokenGenerator(cryptoService), token, null, CmErrorCode.TOKEN_PROVIDER_NOT_EQUAL);
        verify(cryptoService, never()).digestMsg(any(HashCryptoParam.class));
    }

    /** 파싱·클레임 오류와 달리 digest 제공자의 실제 실패는 양 모드 모두 원 예외 객체 그대로 전파한다. */
    @Test
    void propagatesDigestProviderFailuresByIdentity() {
        String token = token(Map.of("exp", FUTURE, JwtConst.BDS_CHKHS, "synthetic-hash"));
        CryptoService cryptoService = mock(CryptoService.class);
        when(cryptoService.verifySign(any(PkiCryptoParam.class))).thenReturn(true);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        for (RuntimeException failure : List.of(
                new IllegalStateException("synthetic digest failure"), new CmException(CmErrorCode.CRYPTO_ERROR))) {
            doThrow(failure).when(cryptoService).digestMsg(any(HashCryptoParam.class));
            try (MockedStatic<DateUtil> dateUtil = mockStatic(DateUtil.class)) {
                dateUtil.when(DateUtil::currentTime).thenReturn(NOW);
                for (boolean throwError : List.of(false, true)) {
                    assertSame(
                            failure,
                            assertThrows(
                                    RuntimeException.class,
                                    () -> verifier.validate(check(token, throwError, "synthetic-provider"))));
                }
            }
        }
    }

    /** exp의 의미가 잘못되어도 서명 제공자의 장애를 먼저 전파하며 현재 시각이나 digest를 읽지 않는다. */
    @Test
    void verifiesSignatureBeforeClaimSemantics() {
        String token = token(Map.of("exp", "invalid-date"));
        CryptoService cryptoService = mock(CryptoService.class);
        RuntimeException failure = new IllegalStateException("synthetic signature failure");
        when(cryptoService.verifySign(any(PkiCryptoParam.class))).thenThrow(failure);
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(cryptoService);
        try (MockedStatic<DateUtil> dateUtil = mockStatic(DateUtil.class)) {
            for (boolean throwError : List.of(false, true)) {
                assertSame(
                        failure,
                        assertThrows(RuntimeException.class, () -> verifier.validate(check(token, throwError, null))));
            }
            dateUtil.verifyNoInteractions();
        }
        verify(cryptoService, never()).digestMsg(any(HashCryptoParam.class));
    }

    private String token(Map<String, Object> payload) {
        return generator.generate(info(payload));
    }

    private void assertOutcome(String token, CmErrorCode expectedError) {
        assertOutcome(generator, token, null, expectedError);
    }

    /** 토큰 생성은 호출 전에 완료하며 고정 시각은 각 검증 스코프 안으로만 한정한다. */
    private static void assertOutcome(
            JwtTokenGenerator verifier, String token, String providerValue, CmErrorCode expectedError) {
        try (MockedStatic<DateUtil> dateUtil = mockStatic(DateUtil.class)) {
            dateUtil.when(DateUtil::currentTime).thenReturn(NOW);
            if (expectedError == null) {
                assertTrue(verifier.validate(check(token, false, providerValue)));
                assertTrue(verifier.validate(check(token, true, providerValue)));
            } else {
                assertFalse(verifier.validate(check(token, false, providerValue)));
                CmException error =
                        assertThrows(CmException.class, () -> verifier.validate(check(token, true, providerValue)));
                assertEquals(expectedError.getErrorId(), error.getErrorId());
            }
        }
    }

    private static JwtToken.Sign sign() {
        return JwtToken.Sign.builder()
                .signType(SignType.PS256)
                .keyPair(signingKey)
                .build();
    }

    private static JwtToken.Token info(Map<String, Object> payload) {
        return JwtToken.Token.builder().sign(sign()).payload(payload).build();
    }

    private static JwtToken.Check check(String token, boolean throwError, String providerValue) {
        return JwtToken.Check.builder()
                .token(token)
                .sign(sign())
                .throwError(throwError)
                .providerValue(providerValue)
                .build();
    }

    /** 보호 헤더 추가·원문 JSON 서명·protected 호환 API 노출만 담당하는 테스트 전용 확장이다. */
    private static class FixtureGenerator extends DefaultJwtTokenGenerator {
        private final Map<String, Object> header;

        FixtureGenerator(CryptoService cryptoService, Map<String, Object> header) {
            super(cryptoService);
            this.header = header;
        }

        @Override
        protected Map<String, Object> toHeaderMap(JwtToken.Token tokenInfo) {
            Map<String, Object> result = super.toHeaderMap(tokenInfo);
            result.putAll(header);
            return result;
        }

        String hash(String value) {
            return toHash(value);
        }

        boolean legacyExpiry(JwtToken.Check checkInfo, long expiryMillis) {
            return checkExpireTime(checkInfo, expiryMillis);
        }

        String rawPayload(String json) {
            String source = toBase64Url(toHeaderMap(info(Map.of()))) + "." + Base64Util.toBase64Url(json);
            PkiCryptoParam param = PkiCryptoParam.builder()
                    .algo(SignType.PS256.name())
                    .msg(source)
                    .msgEncode(EncodeType.NONE)
                    .privateKey(signingKey.getPrivate())
                    .build();
            CryptoResult result = null;
            try {
                result = cryptoService.sign(param);
                return source + "." + result.toStr(EncodeType.BASE64URL);
            } finally {
                param.clear();
                if (result != null) {
                    result.clear();
                }
            }
        }
    }
}
