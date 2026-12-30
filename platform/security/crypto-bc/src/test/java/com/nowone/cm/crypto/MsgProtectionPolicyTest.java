package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmSecretKeySpec;
import com.nowone.cm.crypto.msg.AbstractMsgCrypt;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultMsgCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.DateUtil;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.AEADBadTagException;
import javax.crypto.Mac;
import javax.security.auth.DestroyFailedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.MockedStatic;

class MsgProtectionPolicyTest {

    private static final String SAMPLE = "합성 계약 검사";
    private static final String FIELD = "sample";
    private static final int DATA_KEY_BYTES = 32;
    private static final long NOW = 1_800_000_000_000L;

    @Test
    void publicServiceEmitsMacOnRequestAndReadsTheRsaEnvelope() throws GeneralSecurityException {
        // 공개 API의 기본 ARIA-GCM 및 RSA 전달을 확인한다. 비교 실패 시에도 값 자체는 출력하지 않는다.
        CryptoService cryptoService = new BouncyCastleCryptoService();
        DefaultMsgCryptoService defaultMsgCryptoService = new DefaultMsgCryptoService(cryptoService);
        KeyPair keyPair = generateRsaKeyPair();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> envelope = issueRsaEnvelope(defaultMsgCryptoService, keyPair, key, true);
            assertThat(envelope.containsKey(CmParam.ENC_SYM_KEY)).isTrue();
            assertThat(envelope.containsKey(CmParam.ENCRYPT_DATA_MAC)).isTrue();
            assertThat(referenceMac(envelope.get(CmParam.ENCRYPT_DATA), key, "HmacSHA256", EncodeType.BASE64URL)
                            .equals(envelope.get(CmParam.ENCRYPT_DATA_MAC)))
                    .isTrue();

            MsgDecrypt msgDecrypt = defaultMsgCryptoService.msgDecrypt(envelope, keyPair.getPrivate());
            try {
                assertThat(SAMPLE.equals(msgDecrypt.decrypt().get(FIELD))).isTrue();
            } finally {
                msgDecrypt.clear();
            }
            Map<String, String> withoutMac = issueRsaEnvelope(defaultMsgCryptoService, keyPair, key, false);
            assertThat(withoutMac.containsKey(CmParam.ENCRYPT_DATA_MAC)).isFalse();
        } finally {
            ClrUtil.clear(key);
            clearRsaKeyPair(keyPair);
        }
    }

    @Test
    void independentMacMatchesSha512AndBothConfiguredBinaryEncodings() throws GeneralSecurityException {
        CryptoService cryptoService = new BouncyCastleCryptoService();
        // 40바이트는 기존 CryptoParam이 앞 32바이트로 제한하는 계약을 구별한다.
        byte[] key = cryptoService.getRandomByte(40);
        try {
            for (EncodeType encoding : new EncodeType[] {EncodeType.BASE64, EncodeType.HEX}) {
                MsgEncrypt msgEncrypt = writer(cryptoService, key, encoding)
                        .isMac(true)
                        .macAlgo(CryptoEnum.MAC_SHA512)
                        .build();
                try {
                    Map<String, String> envelope = msgEncrypt.encrypt();
                    String encData = envelope.get(CmParam.ENCRYPT_DATA);
                    String expected = referenceMac(encData, key, "HmacSHA512", encoding);
                    assertThat(expected.equals(envelope.get(CmParam.ENCRYPT_DATA_MAC)))
                            .isTrue();
                    // 라이브러리가 발급한 값이 아닌, 독립 경로의 MAC을 넣어 호환 읽기를 확인한다.
                    MsgDecrypt msgDecrypt = reader(cryptoService, key, encoding)
                            .macAlgo(CryptoEnum.MAC_SHA512)
                            .encData(encData)
                            .encDataMac(expected)
                            .build();
                    try {
                        assertThat(SAMPLE.equals(msgDecrypt.decryptString())).isTrue();
                    } finally {
                        msgDecrypt.clear();
                    }
                } finally {
                    msgEncrypt.clear();
                }
            }
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void absentEmptyAndTrimBlankMacKeepLegacyRawStringReadable() {
        // 기본 플래그의 문자열은 봉투 없이 왕복하며, 부재·빈 값·trim 공백 세 경우를 구별해 검증한다.
        CryptoService cryptoService = new DefaultCryptoService();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            MsgEncrypt msgEncrypt =
                    writer(cryptoService, key, EncodeType.BASE64URL).build();
            try {
                String encData = msgEncrypt.encryptString();
                assertThat(msgEncrypt.encrypt().containsKey(CmParam.ENCRYPT_DATA_MAC))
                        .isFalse();
                for (String absent : new String[] {null, "", " \t "}) {
                    MsgDecrypt msgDecrypt = reader(cryptoService, key, EncodeType.BASE64URL)
                            .encData(encData)
                            .encDataMac(absent)
                            .build();
                    try {
                        assertThat(SAMPLE.equals(msgDecrypt.decryptString())).isTrue();
                    } finally {
                        msgDecrypt.clear();
                    }
                }
            } finally {
                msgEncrypt.clear();
            }
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void macCannotBeRequestedWithRawStringOrTextFallbackEncoding() {
        CryptoService cryptoService = spy(new DefaultCryptoService());
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            MsgEncrypt signer =
                    writer(cryptoService, key, EncodeType.BASE64URL).isMac(true).build();
            try {
                assertError(CmErrorCode.CRYPTO_ERROR, signer::encryptString);
            } finally {
                signer.clear();
            }
            // 두 텍스트 폴백은 바이너리 MAC을 가역적으로 담지 못하므로 암호화 전에 실패해야 한다.
            for (EncodeType encoding : new EncodeType[] {EncodeType.NONE, EncodeType.BASE62}) {
                MsgEncrypt writer =
                        writer(cryptoService, key, encoding).isMac(true).build();
                try {
                    assertError(CmErrorCode.CRYPTO_ERROR, writer::encrypt);
                } finally {
                    writer.clear();
                }
            }
            assertThat(calls(cryptoService, "encrypt", CryptoParam.class)).isZero();
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void rejectsMalformedMacBeforeBodyWhileRsaKeyIsActuallyUnwrapped() throws GeneralSecurityException {
        CryptoService cryptoService = new BouncyCastleCryptoService();
        CryptoService watched = spy(cryptoService);
        DefaultMsgCryptoService defaultMsgCryptoService = new DefaultMsgCryptoService(watched);
        KeyPair keyPair = generateRsaKeyPair();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> signed = issueRsaEnvelope(defaultMsgCryptoService, keyPair, key, true);
            Map<String, String> badMac = new HashMap<>(signed);
            badMac.put(CmParam.ENCRYPT_DATA_MAC, "%%%");
            MsgDecrypt msgDecrypt = defaultMsgCryptoService.msgDecrypt(badMac, keyPair.getPrivate());
            try {
                assertError(CmErrorCode.VERIFY_MAC_INVALID, msgDecrypt::decrypt);
                assertThat(calls(watched, "decryptPki", PkiCryptoParam.class)).isEqualTo(1);
                assertThat(calls(watched, "decrypt", CryptoParam.class)).isZero();
            } finally {
                msgDecrypt.clear();
            }
        } finally {
            ClrUtil.clear(key);
            clearRsaKeyPair(keyPair);
        }
    }

    @Test
    void invalidMacDecodingAndCiphertextOrIvMismatchAreNotAuthentication() {
        CryptoService cryptoService = spy(new DefaultCryptoService());
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            for (EncodeType encoding : new EncodeType[] {EncodeType.BASE64URL, EncodeType.BASE64, EncodeType.HEX}) {
                MsgEncrypt msgEncrypt =
                        writer(cryptoService, key, encoding).isMac(true).build();
                try {
                    Map<String, String> envelope = msgEncrypt.encrypt();
                    String data = envelope.get(CmParam.ENCRYPT_DATA);
                    String signed = envelope.get(CmParam.ENCRYPT_DATA_MAC);
                    // 불량 문법과 디코딩 가능한 불일치를 따로 확인한다. 두 경우 모두 본문 진입이 없어야 한다.
                    checkReadError(cryptoService, key, encoding, data, "%%%", CmErrorCode.VERIFY_MAC_INVALID);
                    checkReadError(
                            cryptoService,
                            key,
                            encoding,
                            data,
                            flipLastByte(signed, encoding),
                            CmErrorCode.VERIFY_MAC_INVALID);
                    String[] fields = data.split(":", 2);
                    checkReadError(
                            cryptoService,
                            key,
                            encoding,
                            flipLastByte(fields[0], encoding) + ":" + fields[1],
                            signed,
                            CmErrorCode.VERIFY_MAC_INVALID);
                    checkReadError(
                            cryptoService,
                            key,
                            encoding,
                            fields[0] + ":" + flipLastByte(fields[1], encoding),
                            signed,
                            CmErrorCode.VERIFY_MAC_INVALID);
                } finally {
                    msgEncrypt.clear();
                }
            }
            assertThat(calls(cryptoService, "decrypt", CryptoParam.class)).isZero();
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void validSeparateMacCannotReplaceGcmAuthentication() throws GeneralSecurityException {
        CryptoService cryptoService = spy(new DefaultCryptoService());
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            MsgEncrypt msgEncrypt =
                    writer(cryptoService, key, EncodeType.BASE64URL).build();
            try {
                String[] fields = msgEncrypt.encryptString().split(":", 2);
                // 마지막 태그 바이트만 바꾼 두 사례: 무MAC과 변조 본문에 대한 유효한 독립 MAC.
                String tampered = flipLastByte(fields[0], EncodeType.BASE64URL) + ":" + fields[1];
                String validMac = referenceMac(tampered, key, "HmacSHA256", EncodeType.BASE64URL);
                for (String mac : new String[] {null, validMac}) {
                    CmException error = checkReadError(
                            cryptoService, key, EncodeType.BASE64URL, tampered, mac, CmErrorCode.CRYPTO_ERROR);
                    assertThat(error.getCause() instanceof AEADBadTagException).isTrue();
                }
                assertThat(calls(cryptoService, "decrypt", CryptoParam.class)).isEqualTo(2);
            } finally {
                msgEncrypt.clear();
            }
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void nonThrowingCheckStillRejectsBadMacAndDoesNotHideConfigurationFailure() {
        CryptoService cryptoService = new DefaultCryptoService();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            MacProbe probe = new MacProbe(cryptoService, key);
            try {
                assertThat(probe.verify("%%%")).isFalse();
                assertThat(probe.verify("AA")).isFalse();
                // 문법적으로 유효한 태그의 HMAC 설정 오류는 isThrow=false로도 숨기지 않는다.
                probe.useInvalidAlgorithm();
                assertThrows(IllegalArgumentException.class, () -> probe.verify("AA"));
            } finally {
                probe.clear();
            }
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void acceptsFreshAuthenticatedPacketsAcrossSixSupportedProviderProfiles() {
        // 각 제공자의 실제 블록 암복호화 및 HMAC을 사용하며 JVM 전역 제공자 목록을 변경하지 않는다.
        CryptoService jdk = new DefaultCryptoService();
        CryptoService bc = new BouncyCastleCryptoService();
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(NOW);
            verifyProtectedProfile(jdk, CryptoEnum.BLOCK_AES_GCM_NOPAD);
            verifyProtectedProfile(bc, CryptoEnum.BLOCK_AES_GCM_NOPAD);
            verifyProtectedProfile(bc, CryptoEnum.BLOCK_ARIA_GCM_NOPAD);
            verifyProtectedProfile(jdk, CryptoEnum.BLOCK_AES_CBC_PKCS5);
            verifyProtectedProfile(bc, CryptoEnum.BLOCK_AES_CBC_PKCS5);
            verifyProtectedProfile(bc, CryptoEnum.BLOCK_ARIA_CBC_PKCS5);
            clock.verify(DateUtil::currentTime, times(6));
        }
    }

    @Test
    void rejectsInvalidProtectionSettingsBeforeUnwrappingAnyKey() throws GeneralSecurityException {
        CryptoService watched = spy(new DefaultCryptoService());
        KeyPair keyPair = generateRsaKeyPair();
        try {
            // 잘못된 정책이 먼저 거부돼야 한다. 가짜 봉투를 해제하면 다른 원인으로 실패한다.
            MsgDecrypt.Builder builder = MsgDecrypt.builder(watched)
                    .privateKey(keyPair.getPrivate())
                    .encDataKey("AA")
                    .requireFreshness(true);
            assertError(CmErrorCode.CRYPTO_ERROR, builder::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.blockAlgo(" \t ")::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.blockAlgo(CryptoEnum.BLOCK_AES_CBC_NOPAD)::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.blockAlgo(CryptoEnum.BLOCK_SEED_CBC_PKCS5)::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.blockAlgo(CryptoEnum.BLOCK_AES_CBC_PKCS5)::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.blockAlgo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)::build);
            builder.blockAlgo(CryptoEnum.BLOCK_AES_GCM_NOPAD);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.dataValidTime(0)::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.dataValidTime(-1)::build);
            assertError(CmErrorCode.CRYPTO_ERROR, builder.dataValidTime(120).maxFutureSkewSeconds(-1)::build);
            assertThat(calls(watched, "decryptPki", PkiCryptoParam.class)).isZero();
            assertThat(calls(watched, "decrypt", CryptoParam.class)).isZero();
        } finally {
            clearRsaKeyPair(keyPair);
        }
    }

    @Test
    void allowedAriaModeDoesNotSwitchProvidersForJdk() {
        CryptoService bc = new BouncyCastleCryptoService();
        CryptoService jdk = spy(new DefaultCryptoService());
        byte[] key = bc.getRandomByte(DATA_KEY_BYTES);
        try {
            String block = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;
            Map<String, String> envelope = issuePayload(bc, key, block, payload(Long.toString(NOW)), true);
            // 정책 검사를 통과하더라도 실제 JDK 제공자에서는 ARIA 본문을 복호할 수 없다.
            checkMap(
                    packetReader(jdk, key, block, envelope).requireMac(true).requireFreshness(true),
                    CmErrorCode.CRYPTO_ERROR);
            assertThat(calls(jdk, "decrypt", CryptoParam.class)).isEqualTo(1);
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void guardsBothEntryPointsAndDoesNotIgnoreFreshnessOnRawStrings() {
        CryptoService watched = spy(new DefaultCryptoService());
        byte[] key = watched.getRandomByte(DATA_KEY_BYTES);
        String block = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        try {
            Map<String, String> envelope = issuePayload(watched, key, block, SAMPLE, true);
            for (String absent : new String[] {null, "", " \t "}) {
                MsgDecrypt msgDecrypt = packetReader(watched, key, block, envelope)
                        .encDataMac(absent)
                        .requireMac(true)
                        .build();
                try {
                    assertError(CmErrorCode.VERIFY_MAC_INVALID, msgDecrypt::decrypt);
                    assertError(CmErrorCode.VERIFY_MAC_INVALID, msgDecrypt::decryptString);
                } finally {
                    msgDecrypt.clear();
                }
            }
            MsgDecrypt freshString = packetReader(watched, key, block, envelope)
                    .requireMac(true)
                    .requireFreshness(true)
                    .build();
            try {
                assertError(CmErrorCode.CRYPTO_ERROR, freshString::decryptString);
            } finally {
                freshString.clear();
            }
            MsgDecrypt badMac = packetReader(watched, key, block, envelope)
                    .encDataMac("%%%")
                    .requireMac(true)
                    .build();
            try {
                assertError(CmErrorCode.VERIFY_MAC_INVALID, badMac::decryptString);
            } finally {
                badMac.clear();
            }
            assertThat(calls(watched, "decrypt", CryptoParam.class)).isZero();

            // MAC만 필요한 수신자는 같은 기존 문자열 형식을 검증하고 복원할 수 있다.
            MsgDecrypt macOnly =
                    packetReader(watched, key, block, envelope).requireMac(true).build();
            try {
                assertThat(SAMPLE.equals(macOnly.decryptString())).isTrue();
            } finally {
                macOnly.clear();
            }
            assertThat(calls(watched, "decrypt", CryptoParam.class)).isEqualTo(1);
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void protectedCbcDoesNotAcceptAnUnsignedPayload() {
        CryptoService watched = spy(new DefaultCryptoService());
        byte[] key = watched.getRandomByte(DATA_KEY_BYTES);
        String block = CryptoEnum.BLOCK_AES_CBC_PKCS5;
        try {
            // CBC 봉투는 보호 설정에서 MAC이 필수이며 빈 태그는 본문 진입 전에 거부해야 한다.
            Map<String, String> envelope = issuePayload(watched, key, block, payload(Long.toString(NOW)), false);
            checkMap(packetReader(watched, key, block, envelope).requireMac(true), CmErrorCode.VERIFY_MAC_INVALID);
            assertThat(calls(watched, "decrypt", CryptoParam.class)).isZero();
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void protectedGcmStillAuthenticatesBeforeReadingTimeForOptionalAndRequiredMac() throws GeneralSecurityException {
        CryptoService watched = spy(new DefaultCryptoService());
        byte[] key = watched.getRandomByte(DATA_KEY_BYTES);
        String block = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(NOW);
            Map<String, String> envelope = issuePayload(watched, key, block, payload(Long.toString(NOW)), false);
            checkMap(packetReader(watched, key, block, envelope).requireFreshness(true), null);
            clock.clearInvocations();
            String[] fields = envelope.get(CmParam.ENCRYPT_DATA).split(":", 2);
            String tampered = flipLastByte(fields[0], EncodeType.BASE64URL) + ":" + fields[1];
            String validMac = referenceMac(tampered, key, "HmacSHA256", EncodeType.BASE64URL);
            for (boolean requireMac : new boolean[] {false, true}) {
                CmException error = checkMap(
                        packetReader(watched, key, block, envelope)
                                .encData(tampered)
                                .encDataMac(requireMac ? validMac : null)
                                .requireMac(requireMac)
                                .requireFreshness(true),
                        CmErrorCode.CRYPTO_ERROR);
                assertThat(error.getCause() instanceof AEADBadTagException).isTrue();
            }
            // 별도 MAC 유무와 관계없이 인증 실패 뒤에는 시각을 읽지 않는다.
            clock.verifyNoInteractions();
            assertThat(calls(watched, "decrypt", CryptoParam.class)).isEqualTo(3);
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void strictWindowIncludesBothDefaultBoundariesAndReadsTheClockOncePerPacket() {
        CryptoService cryptoService = new DefaultCryptoService();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(NOW);
            // 하한은 JSON 정수, 상한은 10진 문자열도 허용한다.
            checkMap(strictPacket(cryptoService, key, payload(Long.toString(NOW - 120_000))), null);
            clock.verify(DateUtil::currentTime, times(1));
            checkMap(strictPacket(cryptoService, key, payload("\"" + (NOW + 30_000) + "\"")), null);
            clock.verify(DateUtil::currentTime, times(2));
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(NOW - 120_001))),
                    CmErrorCode.HTTP_CALL_TIME_OUT);
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(NOW + 30_001))),
                    CmErrorCode.HTTP_CALL_TIME_OUT);
            clock.verify(DateUtil::currentTime, times(4));
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void honorsCustomValidityZeroFutureSkewAndOverflowSafeLongBounds() {
        CryptoService cryptoService = new DefaultCryptoService();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(NOW);
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(NOW - 1_000)))
                            .dataValidTime(1),
                    null);
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(NOW - 1_001)))
                            .dataValidTime(1),
                    CmErrorCode.HTTP_CALL_TIME_OUT);
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(NOW)))
                            .maxFutureSkewSeconds(0),
                    null);
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(NOW + 1)))
                            .maxFutureSkewSeconds(0),
                    CmErrorCode.HTTP_CALL_TIME_OUT);
            long lowerBound = NOW - Integer.MAX_VALUE * 1_000L;
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(lowerBound)))
                            .dataValidTime(Integer.MAX_VALUE),
                    null);
            checkMap(
                    strictPacket(cryptoService, key, payload(Long.toString(lowerBound - 1)))
                            .dataValidTime(Integer.MAX_VALUE),
                    CmErrorCode.HTTP_CALL_TIME_OUT);
            // 현재 시각도 long 끝값이면 경계를 epoch 밀리초 long에 다시 담을 수 없다.
            clock.when(DateUtil::currentTime).thenReturn(Long.MAX_VALUE);
            checkMap(strictPacket(cryptoService, key, payload(Long.toString(Long.MAX_VALUE))), null);
            clock.when(DateUtil::currentTime).thenReturn(Long.MIN_VALUE);
            checkMap(strictPacket(cryptoService, key, payload(Long.toString(Long.MIN_VALUE))), null);
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void normalizesOnlyMalformedOrOutOfWindowTimeValuesWithoutInputCause() {
        CryptoService cryptoService = new DefaultCryptoService();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(NOW);
            for (String literal : new String[] {
                null,
                "null",
                "\"\"",
                "\"  \"",
                "\"not-time\"",
                "true",
                "1.5",
                "1e9",
                "{\"bad\":1}",
                "[1]",
                Long.toString(Long.MIN_VALUE),
                Long.toString(Long.MAX_VALUE),
                "9223372036854775808",
                "\"-9223372036854775809\""
            }) {
                CmException error =
                        checkMap(strictPacket(cryptoService, key, payload(literal)), CmErrorCode.HTTP_CALL_TIME_OUT);
                assertThat(error.getCause()).isNull();
            }
            checkMap(strictPacket(cryptoService, key, "null"), CmErrorCode.HTTP_CALL_TIME_OUT);
            // 시간 필드 외의 JSON 문법·구조 오류는 원래 오류로 전달한다.
            checkMap(strictPacket(cryptoService, key, "{"), CmErrorCode.JSON_SYNTAX_ERROR);
            checkMap(
                    strictPacket(cryptoService, key, "{\"sample\":[],\"" + CmParam.GEN_TIME + "\":" + NOW + "}"),
                    CmErrorCode.JSON_SYNTAX_ERROR);
        } finally {
            ClrUtil.clear(key);
        }
    }

    @Test
    void compatibilityKeepsTimeOptionalAndParsesNonEmptyValuesBeforeExpiryDisable() {
        CryptoService cryptoService = new BouncyCastleCryptoService();
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        String defaultBlock = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;
        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(NOW);
            for (String optionalTime : new String[] {null, "\" \"", Long.toString(Long.MAX_VALUE)}) {
                Map<String, String> envelope =
                        issuePayload(cryptoService, key, defaultBlock, payload(optionalTime), false);
                checkMap(
                        packetReader(cryptoService, key, defaultBlock, envelope).blockAlgo(" "), null);
            }
            Map<String, String> old =
                    issuePayload(cryptoService, key, defaultBlock, payload(Long.toString(NOW - 120_001)), false);
            checkMap(packetReader(cryptoService, key, defaultBlock, old), CmErrorCode.HTTP_CALL_TIME_OUT);
            checkMap(packetReader(cryptoService, key, defaultBlock, old).dataValidTime(0), null);
            checkMap(packetReader(cryptoService, key, defaultBlock, old).dataValidTime(-1), null);
            Map<String, String> bad = issuePayload(cryptoService, key, defaultBlock, payload("\"not-time\""), false);
            MsgDecrypt msgDecrypt = packetReader(cryptoService, key, defaultBlock, bad)
                    .dataValidTime(0)
                    .build();
            try {
                assertThrows(NumberFormatException.class, msgDecrypt::decrypt);
            } finally {
                msgDecrypt.clear();
            }
        } finally {
            ClrUtil.clear(key);
        }
    }

    private static void verifyProtectedProfile(CryptoService cryptoService, String blockAlgo) {
        byte[] key = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> envelope =
                    issuePayload(cryptoService, key, blockAlgo, payload(Long.toString(NOW)), true);
            checkMap(
                    packetReader(cryptoService, key, blockAlgo, envelope)
                            .requireMac(true)
                            .requireFreshness(true),
                    null);
        } finally {
            ClrUtil.clear(key);
        }
    }

    private static MsgDecrypt.Builder strictPacket(CryptoService cryptoService, byte[] key, String plaintext) {
        String blockAlgo = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        Map<String, String> envelope = issuePayload(cryptoService, key, blockAlgo, plaintext, false);
        return packetReader(cryptoService, key, blockAlgo, envelope).requireFreshness(true);
    }

    private static String payload(String timeLiteral) {
        String timeField = timeLiteral == null ? "" : ",\"" + CmParam.GEN_TIME + "\":" + timeLiteral;
        return "{\"sample\":\"" + SAMPLE + "\"" + timeField + "}";
    }

    private static Map<String, String> issuePayload(
            CryptoService cryptoService, byte[] key, String blockAlgo, String plaintext, boolean mac) {
        MsgEncrypt msgEncrypt = writer(cryptoService, key, EncodeType.BASE64URL)
                .blockAlgo(blockAlgo)
                .source(plaintext)
                .isMac(mac)
                .build();
        try {
            return msgEncrypt.encrypt();
        } finally {
            msgEncrypt.clear();
        }
    }

    private static MsgDecrypt.Builder packetReader(
            CryptoService cryptoService, byte[] key, String blockAlgo, Map<String, String> envelope) {
        return reader(cryptoService, key, EncodeType.BASE64URL)
                .blockAlgo(blockAlgo)
                .encData(envelope.get(CmParam.ENCRYPT_DATA))
                .encDataMac(envelope.get(CmParam.ENCRYPT_DATA_MAC));
    }

    private static CmException checkMap(MsgDecrypt.Builder builder, CmErrorCode expectedError) {
        MsgDecrypt msgDecrypt = builder.build();
        try {
            if (expectedError != null) {
                return assertError(expectedError, msgDecrypt::decrypt);
            }
            assertThat(SAMPLE.equals(msgDecrypt.decrypt().get(FIELD))).isTrue();
            return null;
        } finally {
            msgDecrypt.clear();
        }
    }

    private static MsgEncrypt.Builder writer(CryptoService cryptoService, byte[] key, EncodeType encoding) {
        return MsgEncrypt.builder(cryptoService)
                .blockAlgo(CryptoEnum.BLOCK_AES_GCM_NOPAD)
                .encoding(encoding)
                .dataKey(key)
                .source(SAMPLE)
                .isEncKey(false);
    }

    private static MsgDecrypt.Builder reader(CryptoService cryptoService, byte[] key, EncodeType encoding) {
        return MsgDecrypt.builder(cryptoService)
                .blockAlgo(CryptoEnum.BLOCK_AES_GCM_NOPAD)
                .encoding(encoding)
                .dataKey(key);
    }

    private static Map<String, String> issueRsaEnvelope(
            DefaultMsgCryptoService defaultMsgCryptoService, KeyPair keyPair, byte[] key, boolean mac) {
        MsgEncrypt msgEncrypt =
                defaultMsgCryptoService.msgEncrypt(Map.of(FIELD, SAMPLE), key, keyPair.getPublic(), true, mac);
        try {
            return msgEncrypt.encrypt();
        } finally {
            msgEncrypt.clear();
        }
    }

    private static KeyPair generateRsaKeyPair() throws GeneralSecurityException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static void clearRsaKeyPair(KeyPair keyPair) {
        try {
            keyPair.getPrivate().destroy();
        } catch (DestroyFailedException unsupported) {
            // JDK RSA 키가 폐기를 구현하지 않으면 별도 인코딩 사본을 만들지 않고 로컬 참조만 놓는다.
        }
    }

    private static CmException checkReadError(
            CryptoService cryptoService, byte[] key, EncodeType encoding, String data, String mac, CmErrorCode code) {
        MsgDecrypt msgDecrypt = reader(cryptoService, key, encoding)
                .encData(data)
                .encDataMac(mac)
                .build();
        try {
            return assertError(code, msgDecrypt::decryptString);
        } finally {
            msgDecrypt.clear();
        }
    }

    private static CmException assertError(CmErrorCode code, Executable attempt) {
        CmException error = assertThrows(CmException.class, attempt);
        assertThat(error.getErrorId()).isEqualTo(code.getErrorId());
        return error;
    }

    private static long calls(CryptoService cryptoService, String name, Class<?> parameterType) {
        // Mockito 인수 진단을 사용하지 않고 공개 호출의 시그니처와 횟수만 관측한다.
        return mockingDetails(cryptoService).getInvocations().stream()
                .filter(invocation -> name.equals(invocation.getMethod().getName())
                        && Arrays.equals(invocation.getMethod().getParameterTypes(), new Class<?>[] {parameterType}))
                .count();
    }

    private static String referenceMac(String data, byte[] key, String algorithm, EncodeType encoding)
            throws GeneralSecurityException {
        byte[] effectiveKey = Arrays.copyOf(key, Math.min(key.length, DATA_KEY_BYTES));
        byte[] message = data.getBytes(StandardCharsets.UTF_8);
        CmSecretKeySpec keySpec = new CmSecretKeySpec(effectiveKey, algorithm);
        byte[] tag = null;
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(keySpec);
            tag = mac.doFinal(message);
            return encode(tag, encoding);
        } finally {
            keySpec.destroy();
            ClrUtil.clear(effectiveKey);
            ClrUtil.clear(message);
            ClrUtil.clear(tag);
        }
    }

    private static String flipLastByte(String encoded, EncodeType encoding) {
        byte[] decoded = switch (encoding) {
            case BASE64URL -> Base64.getUrlDecoder().decode(encoded);
            case BASE64 -> Base64.getDecoder().decode(encoded);
            case HEX -> HexFormat.of().parseHex(encoded);
            default -> throw new IllegalArgumentException();
        };
        try {
            decoded[decoded.length - 1] ^= 1;
            return encode(decoded, encoding);
        } finally {
            ClrUtil.clear(decoded);
        }
    }

    private static String encode(byte[] bytes, EncodeType encoding) {
        return switch (encoding) {
            case BASE64URL -> Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            case BASE64 -> Base64.getEncoder().encodeToString(bytes);
            case HEX -> HexFormat.of().formatHex(bytes);
            default -> throw new IllegalArgumentException();
        };
    }

    private static final class MacProbe extends AbstractMsgCrypt {
        MacProbe(CryptoService cryptoService, byte[] dataKey) {
            this.cryptoService = cryptoService;
            this.dataKey = dataKey.clone();
        }

        boolean verify(String encodedMac) {
            return checkVerifyMac("synthetic:fixture", encodedMac, false);
        }

        void useInvalidAlgorithm() {
            macAlgo = "UNSUPPORTED";
        }
    }
}
